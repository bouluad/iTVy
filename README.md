# iTVy (Android TV / Android box)

Login with your provider's Server URL (http://host:port), username and password.
Works with Xtream-Codes style providers. Live TV, Movies, Series, Search, full-screen player.

## Build
1. Install Android Studio (free) and open this folder.
2. Wait for Gradle sync (needs internet).
3. Build > Build APK(s). Find it in app/build/outputs/apk/debug/app-debug.apk
4. Copy the APK to your Android box (USB stick, or "Send Files to TV" app) and install it.

## Use
Remote: arrows to move, OK to select, Back to go back. In the player, press OK to show controls.

## Build without Android Studio (GitHub)
1. Create a free GitHub account and a new repository.
2. Upload all files of this folder (including the .github folder).
3. Open the Actions tab, wait for "Build APK" to finish (about 5 minutes).
4. Open the run, download "iTVy-apk" at the bottom, unzip it: app-debug.apk is your app.
