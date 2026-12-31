const express = require('express');
const admin = require('firebase-admin');
const { spawn } = require('child_process');
const fs = require('fs');
const path = require('path');
const os = require('os');

const PROJECT_ID = process.env.FIREBASE_PROJECT_ID || 'gen-lang-client-0407823988';
const STORAGE_BUCKET =
  process.env.FIREBASE_STORAGE_BUCKET || `${PROJECT_ID}.firebasestorage.app`;
const FIRESTORE_DB_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  'ai-studio-android-friendsb-10ef2c26-d76a-4ed4-b746-a4bbdc603201';
const TRANSCODER_SECRET = process.env.TRANSCODER_SHARED_SECRET || '';

admin.initializeApp({
  projectId: PROJECT_ID,
  storageBucket: STORAGE_BUCKET,
});

const db = admin.firestore();
db.settings({ databaseId: FIRESTORE_DB_ID });
const bucket = admin.storage().bucket();

const app = express();
app.use(express.json({ limit: '1mb' }));

function runCommand(cmd, args) {
  return new Promise((resolve, reject) => {
    const proc = spawn(cmd, args, { stdio: ['ignore', 'pipe', 'pipe'] });
    let stdout = '';
    let stderr = '';
    proc.stdout.on('data', (chunk) => {
      stdout += chunk.toString();
    });
    proc.stderr.on('data', (chunk) => {
      stderr += chunk.toString();
    });
    proc.on('error', reject);
    proc.on('close', (code) => {
      if (code === 0) resolve({ stdout, stderr });
      else reject(new Error(`${cmd} exited with code ${code}: ${stderr.slice(-600)}`));
    });
  });
}

function isSafePathSegment(val) {
  return typeof val === 'string' && /^[A-Za-z0-9_-]{1,128}$/.test(val);
}

app.get('/health', (_req, res) => {
  res.json({ status: 'ok', service: 'friendsbook-reel-transcoder' });
});

app.post('/transcode', async (req, res) => {
  if (TRANSCODER_SECRET) {
    const provided = req.get('x-transcoder-secret') || '';
    if (provided !== TRANSCODER_SECRET) {
      return res.status(401).json({ error: 'Unauthorized' });
    }
  }

  const { uid, reelId, storagePath, trimStartMs = 0, trimEndMs = 0 } = req.body || {};
  if (!isSafePathSegment(uid) || !isSafePathSegment(reelId) || typeof storagePath !== 'string') {
    return res.status(400).json({ error: 'Invalid uid, reelId, or storagePath' });
  }
  const expectedPrefix = `reels/${uid}/${reelId}/`;
  if (!storagePath.startsWith(expectedPrefix) || storagePath.includes('..')) {
    return res.status(400).json({ error: 'storagePath must stay inside reels/{uid}/{reelId}/' });
  }

  const workDir = fs.mkdtempSync(path.join(os.tmpdir(), `fb-reel-${reelId}-`));
  const inputFile = path.join(workDir, 'input.mp4');
  const mp4Out = path.join(workDir, 'reel.mp4');
  const thumbOut = path.join(workDir, 'thumb.jpg');
  const hlsDir = path.join(workDir, 'hls');
  fs.mkdirSync(hlsDir, { recursive: true });

  try {
    await db.collection('posts').doc(reelId).set(
      { processingStatus: 'processing' },
      { merge: true }
    );

    await bucket.file(storagePath).download({ destination: inputFile });

    // Probe source metadata
    const probe = await runCommand('ffprobe', [
      '-v', 'error',
      '-select_streams', 'v:0',
      '-show_entries', 'stream=width,height,duration',
      '-show_entries', 'format=duration',
      '-of', 'json',
      inputFile,
    ]);
    const meta = JSON.parse(probe.stdout || '{}');
    const stream = (meta.streams && meta.streams[0]) || {};
    const rawDurationSec = Number(stream.duration || (meta.format && meta.format.duration) || 0);
    const startSec = Math.max(0, Number(trimStartMs) / 1000);
    const endSec = Number(trimEndMs) > startSec ? Number(trimEndMs) / 1000 : rawDurationSec;
    const targetDurationSec = Math.max(0.5, Math.min(180, endSec - startSec || rawDurationSec || 10));

    const trimArgs = [];
    if (startSec > 0) trimArgs.push('-ss', startSec.toFixed(2));
    if (targetDurationSec > 0) trimArgs.push('-t', targetDurationSec.toFixed(2));

    // Transcode normalized H.264/AAC MP4 (720p max width, faststart)
    await runCommand('ffmpeg', [
      '-y',
      ...trimArgs,
      '-i', inputFile,
      '-vf', "scale='min(720,iw)':-2",
      '-c:v', 'libx264',
      '-preset', 'veryfast',
      '-crf', '24',
      '-pix_fmt', 'yuv420p',
      '-c:a', 'aac',
      '-b:a', '128k',
      '-movflags', '+faststart',
      mp4Out,
    ]);

    // Extract JPEG thumbnail at 0.2s
    await runCommand('ffmpeg', [
      '-y',
      '-ss', Math.min(0.2, targetDurationSec / 2).toFixed(2),
      '-i', mp4Out,
      '-frames:v', '1',
      '-q:v', '4',
      thumbOut,
    ]);

    // Generate 720p HLS adaptive playlist + segments
    const hlsPlaylist = path.join(hlsDir, 'master.m3u8');
    await runCommand('ffmpeg', [
      '-y',
      '-i', mp4Out,
      '-c', 'copy',
      '-start_number', '0',
      '-hls_time', '3',
      '-hls_list_size', '0',
      '-hls_segment_filename', path.join(hlsDir, 'seg_%03d.ts'),
      '-f', 'hls',
      hlsPlaylist,
    ]);

    const baseOut = `reels/${uid}/${reelId}/transcoded`;
    const mp4Path = `${baseOut}/reel.mp4`;
    const thumbPath = `${baseOut}/thumb.jpg`;
    const hlsPath = `${baseOut}/hls/master.m3u8`;

    const [mp4File] = await bucket.upload(mp4Out, {
      destination: mp4Path,
      metadata: { contentType: 'video/mp4', cacheControl: 'public,max-age=31536000' },
    });
    const [thumbFile] = await bucket.upload(thumbOut, {
      destination: thumbPath,
      metadata: { contentType: 'image/jpeg', cacheControl: 'public,max-age=31536000' },
    });

    const hlsEntries = fs.readdirSync(hlsDir);
    for (const file of hlsEntries) {
      const contentType = file.endsWith('.m3u8')
        ? 'application/vnd.apple.mpegurl'
        : 'video/MP2T';
      await bucket.upload(path.join(hlsDir, file), {
        destination: `${baseOut}/hls/${file}`,
        metadata: { contentType, cacheControl: 'public,max-age=31536000' },
      });
    }

    const [mp4Url] = await mp4File.getSignedUrl({
      action: 'read',
      expires: '2099-12-31',
    });
    const [thumbUrl] = await thumbFile.getSignedUrl({
      action: 'read',
      expires: '2099-12-31',
    });

    const width = Number(stream.width || 720);
    const height = Number(stream.height || 1280);
    const aspectRatio = height > 0 ? Math.max(0.5, Math.min(2.0, width / height)) : 0.5625;

    await db.collection('posts').doc(reelId).set(
      {
        processingStatus: 'ready',
        videoUrl: mp4Url,
        thumbnailUrl: thumbUrl,
        storagePath: mp4Path,
        hlsPath,
        durationMs: Math.round(targetDurationSec * 1000),
        width,
        height,
        aspectRatio,
      },
      { merge: true }
    );

    return res.json({
      status: 'ready',
      videoUrl: mp4Url,
      thumbnailUrl: thumbUrl,
      hlsPath,
      durationMs: Math.round(targetDurationSec * 1000),
    });
  } catch (err) {
    console.error('Transcode failed:', err);
    await db.collection('posts').doc(reelId).set(
      { processingStatus: 'failed' },
      { merge: true }
    ).catch(() => {});
    return res.status(500).json({ error: String(err.message || err) });
  } finally {
    fs.rmSync(workDir, { recursive: true, force: true });
  }
});

const port = Number(process.env.PORT || 8080);
app.listen(port, () => {
  console.log(`FriendsBook Reels transcoder listening on :${port}`);
});
