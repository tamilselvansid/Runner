# RunTrack Android GPS Tracker

A minimal native Android GPS running tracker MVP.

## Included
- Start and stop run tracking.
- Foreground location service for continued tracking while the app is backgrounded.
- Live distance, elapsed duration, average pace, and GPS coordinates.
- Runtime location and notification permission requests.
- GitHub Actions workflow to build and upload a debug APK.

## Build
The workflow runs `gradle assembleDebug`. On GitHub, open **Actions → Build Android APK**. After a successful run, download the `RunTrack-debug-apk` artifact.

## Current MVP limitations
This first version does not yet include a map display, pause/resume, saved run history, or GPX export. GPS distance is estimated from accepted location updates and should be tested outdoors.
