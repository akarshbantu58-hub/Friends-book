import * as admin from "firebase-admin";
import { onDocumentCreated, onDocumentDeleted, onDocumentUpdated } from "firebase-functions/v2/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";

admin.initializeApp();

// Matches the named Firestore database configured in firebase.json.
const DATABASE_ID = "ai-studio-android-friendsb-10ef2c26-d76a-4ed4-b746-a4bbdc603201";
const db = admin.firestore();
db.settings({ databaseId: DATABASE_ID });

/**
 * Scheduled cleanup: archive/expire stories older than 24 hours so active feeds stay clean.
 */
export const expireOldStories = onSchedule(
  { schedule: "every 60 minutes", timeZone: "UTC" },
  async () => {
    const cutoff = admin.firestore.Timestamp.fromMillis(Date.now() - 24 * 60 * 60 * 1000);
    const snapshot = await db
      .collection("stories")
      .where("createdAt", "<", cutoff)
      .limit(200)
      .get();

    if (snapshot.empty) return;

    const batch = db.batch();
    snapshot.docs.forEach((doc) => {
      batch.update(doc.ref, { archived: true });
    });
    await batch.commit();
  }
);

/**
 * Maintain authoritative followers/following counts on follow edge creation.
 */
export const onFollowCreated = onDocumentCreated(
  { document: "follows/{followId}", database: DATABASE_ID },
  async (event) => {
    const data = event.data?.data();
    if (!data || data.status !== "active") return;
    const followerId = String(data.followerId || "");
    const followingId = String(data.followingId || "");
    if (!followerId || !followingId || followerId === followingId) return;

    const batch = db.batch();
    batch.update(db.collection("users").doc(followerId), {
      followingCount: admin.firestore.FieldValue.increment(1),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    batch.update(db.collection("users").doc(followingId), {
      followersCount: admin.firestore.FieldValue.increment(1),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    await batch.commit();
  }
);

export const onFollowDeleted = onDocumentDeleted(
  { document: "follows/{followId}", database: DATABASE_ID },
  async (event) => {
    const data = event.data?.data();
    if (!data || data.status !== "active") return;
    const followerId = String(data.followerId || "");
    const followingId = String(data.followingId || "");
    if (!followerId || !followingId || followerId === followingId) return;

    const batch = db.batch();
    batch.update(db.collection("users").doc(followerId), {
      followingCount: admin.firestore.FieldValue.increment(-1),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    batch.update(db.collection("users").doc(followingId), {
      followersCount: admin.firestore.FieldValue.increment(-1),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    await batch.commit();
  }
);

/**
 * When a follow request transitions from pending -> active, increment counts once.
 */
export const onFollowAccepted = onDocumentUpdated(
  { document: "follows/{followId}", database: DATABASE_ID },
  async (event) => {
    const before = event.data?.before.data();
    const after = event.data?.after.data();
    if (!before || !after) return;
    if (before.status === "pending" && after.status === "active") {
      const followerId = String(after.followerId || "");
      const followingId = String(after.followingId || "");
      if (!followerId || !followingId) return;
      const batch = db.batch();
      batch.update(db.collection("users").doc(followerId), {
        followingCount: admin.firestore.FieldValue.increment(1),
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      batch.update(db.collection("users").doc(followingId), {
        followersCount: admin.firestore.FieldValue.increment(1),
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      await batch.commit();
    }
  }
);

/**
 * Dispatch FCM push notification when a notification document is created (if recipient has fcmTokens).
 */
export const onNotificationCreated = onDocumentCreated(
  { document: "notifications/{notificationId}", database: DATABASE_ID },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;
    const recipientId = String(data.recipientId || "");
    if (!recipientId) return;

    const settingsSnap = await db
      .collection("users")
      .doc(recipientId)
      .collection("private")
      .doc("settings")
      .get();

    const settings = settingsSnap.data();
    const tokens: string[] = Array.isArray(settings?.fcmTokens) ? settings.fcmTokens : [];
    if (tokens.length === 0) return;

    const type = String(data.type || "like");
    if (type === "like" && settings?.pushLikes === false) return;
    if ((type === "comment" || type === "reply") && settings?.pushComments === false) return;
    if ((type === "follow" || type === "follow_request") && settings?.pushFollows === false) return;
    if (type === "message" && settings?.pushMessages === false) return;

    await admin.messaging().sendEachForMulticast({
      tokens,
      notification: {
        title: "FriendsBook",
        body: String(data.text || "New activity on FriendsBook"),
      },
      data: {
        type,
        targetId: String(data.targetId || ""),
      },
    });
  }
);

/**
 * Log moderation audit entry when a report status changes.
 */
export const onReportUpdated = onDocumentUpdated(
  { document: "reports/{reportId}", database: DATABASE_ID },
  async (event) => {
    const before = event.data?.before.data();
    const after = event.data?.after.data();
    if (!before || !after || before.status === after.status) return;

    await db.collection("moderationLogs").add({
      action: `report_${after.status}`,
      targetType: String(after.targetType || "post"),
      targetId: String(after.targetId || ""),
      adminId: "system_trigger",
      reason: String(after.reason || ""),
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }
);

/**
 * Aggregate reel watch-time, views, completions, and skips from reelInteractions.
 */
export const onReelInteractionCreated = onDocumentCreated(
  { document: "reelInteractions/{eventId}", database: DATABASE_ID },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;
    const reelId = String(data.reelId || "");
    const eventType = String(data.eventType || "");
    if (!reelId || !eventType) return;

    const updates: Record<string, admin.firestore.FieldValue | unknown> = {
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    };
    const watchMs = Number(data.watchDurationMs || 0);
    if (eventType === "playback_start") {
      updates.viewsCount = admin.firestore.FieldValue.increment(1);
    } else if (eventType === "completion") {
      updates.completionsCount = admin.firestore.FieldValue.increment(1);
      if (watchMs > 0 && watchMs < 600_000) {
        updates.totalWatchTimeMs = admin.firestore.FieldValue.increment(watchMs);
      }
    } else if (eventType === "watch_duration" && watchMs > 0 && watchMs < 600_000) {
      updates.totalWatchTimeMs = admin.firestore.FieldValue.increment(watchMs);
    } else if (eventType === "skip") {
      updates.skipsCount = admin.firestore.FieldValue.increment(1);
    } else if (eventType === "save") {
      updates.savesCount = admin.firestore.FieldValue.increment(1);
    } else {
      return;
    }

    await db.collection("posts").doc(reelId).update(updates).catch(() => undefined);
  }
);

/**
 * Scheduled retention cleanup: delete reelInteractions and profileVisits older than 90 days.
 */
export const cleanupOldRecommendationEvents = onSchedule(
  { schedule: "every 24 hours", timeZone: "UTC" },
  async () => {
    const cutoff = admin.firestore.Timestamp.fromMillis(Date.now() - 90 * 24 * 60 * 60 * 1000);
    for (const collectionName of ["reelInteractions", "profileVisits"]) {
      const snap = await db
        .collection(collectionName)
        .where("createdAt", "<", cutoff)
        .limit(400)
        .get();
      if (snap.empty) continue;
      const batch = db.batch();
      snap.docs.forEach((doc) => batch.delete(doc.ref));
      await batch.commit();
    }
  }
);

