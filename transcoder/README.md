# FriendsBook Reels FFmpeg Transcoder (Optional Cloud Run Service)

This standalone service transcodes uploaded FriendsBook Reels into:
- Normalized H.264/AAC MP4 (`faststart`, max 720p width)
- 720p HLS playlist and segments (`master.m3u8` + `seg_*.ts`)
- JPEG cover thumbnail (`thumb.jpg`)

And updates `posts/{reelId}` in the named Firestore database
`ai-studio-android-friendsb-10ef2c26-d76a-4ed4-b746-a4bbdc603201`.

The Android app works immediately with direct Firebase Storage progressive MP4 uploads
without deploying this service. Deploy this service to enable server-side FFmpeg trimming,
compression, and HLS adaptive streaming.

## Prerequisites
1. Google Cloud project `gen-lang-client-0407823988` on Blaze billing.
2. Firebase Storage bucket `gen-lang-client-0407823988.firebasestorage.app` enabled.
3. Cloud Run API & Cloud Build API enabled.
4. IAM role granting the Cloud Run service account Storage Object Admin + Datastore User.

## Deploy
```bash
gcloud run deploy friendsbook-reel-transcoder \
  --source ./transcoder \
  --region asia-southeast1 \
  --project gen-lang-client-0407823988 \
  --memory 2Gi \
  --cpu 2 \
  --timeout 300 \
  --no-allow-unauthenticated \
  --set-env-vars "FIREBASE_PROJECT_ID=gen-lang-client-0407823988,FIREBASE_STORAGE_BUCKET=gen-lang-client-0407823988.firebasestorage.app,FIRESTORE_DATABASE_ID=ai-studio-android-friendsb-10ef2c26-d76a-4ed4-b746-a4bbdc603201"
```
Set `TRANSCODER_SHARED_SECRET` if invoking from Cloud Functions via HTTPS.
