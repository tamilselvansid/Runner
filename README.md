# RunTrack — Android GPS running tracker

A minimal native Android app using Kotlin, Android LocationManager and OpenStreetMap tiles (osmdroid).

## Included
- GPS distance accumulation with a basic GPS-jump filter
- Elapsed time and average pace
- Foreground location service with persistent notification while tracking
- Live route polyline on an OpenStreetMap map
- Recent run summaries saved locally in app preferences

## Build an installable debug APK

### Option A — GitHub Actions (recommended)
1. Create a GitHub repository and upload the contents of this folder.
2. Push the files to the `main` branch.
3. Open **Actions → Build Android APK → Run workflow** (or let the push trigger it).
4. Download the `RunTrack-debug-apk` artifact. Inside is `app-debug.apk`.
5. Transfer the APK to your Android phone and install it. Android may ask you to allow installation from that source.

### Option B — Android Studio
1. Open this folder in Android Studio (JDK 17; Android SDK Platform 35).
2. Let Gradle sync, then choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
3. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Phone permissions
Allow **Precise location** and notifications when prompted. Turn on device Location and allow internet access for map tiles. For a run, keep the foreground notification active; Android may still apply manufacturer-specific battery restrictions.

## Important limitations
- This is a starter implementation, not a medically or competitively certified tracker.
- GPS accuracy, battery optimization, tunnels, tall buildings and device hardware affect distance accuracy.
- The app currently records while a run is active; pause/resume, export/backup, GPX export, and richer run-history screens are not implemented yet.
- OpenStreetMap map tiles require internet. Respect the OpenStreetMap tile usage policy; do not bulk-download tiles.
- The APK produced by the workflow is a debug-signed APK, suitable for personal testing, not Play Store release.
