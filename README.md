# GrabTube v1.2.0-snaplite

Lightweight SnapTube-style video downloader focused on **1–1.5 GB RAM** devices (Android 6+).

## Why this version

- Progressive formats preferred → **avoids FFmpeg merge** on most downloads (huge RAM win)
- Tiny HTTP buffers + single fragment concurrency
- Glide memory cache disabled
- Engine ready wait (no first-launch crash)
- Only arm64-v8a + armeabi-v7a
- Minify + resource shrink
- largeHeap enabled
- Clear status messages for slow first boot

## Reality on 1 GB / 1.5 GB phones

| Situation | Expected |
|-----------|----------|
| First launch | 15–40 seconds while Python runtime unpacks. Keep app open. |
| Progressive quality (label shows “fast • no merge”) | Best choice – lowest RAM |
| “needs merge” quality | Higher chance of lag / OOM on 1 GB |
| After first successful init | Much faster next launches |

**Tip for 1 GB devices:** Always pick the quality that says **“fast • no merge”**. Prefer 360p / 480p.

## Build

1. Open in Android Studio
2. Sync Gradle
3. Build → Generate Signed APK → release

Or:
```bash
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`

## Download location

`Android/data/com.grabtube.app/files/Movies/GrabTube/`

## Name / Package

- App name: **GrabTube**
- Package: `com.grabtube.app`

---
Optimized for low-end • Nov 2026
