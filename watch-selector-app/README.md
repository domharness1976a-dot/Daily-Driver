# Watch Selector Android App

Native Android app in Kotlin and Jetpack Compose.

## Included in this version
- Preloaded with Dom's current watch collection
- Add and remove watches locally on device
- Day filters: Office Day, WFH, Weekend, Social
- Mood filters: Professional, Productive, Relaxed, Reserved, Making an Impact
- One-line watch reason for the daily pick
- Premium dark watch-led UI
- Rotation memory that tries not to repeat recently worn watches
- Reset button to restore the default collection
- GitHub Actions workflow to build an APK from your phone

## Best phone-only build route
Use the included GitHub Actions workflow.
Full steps are in `PHONE_BUILD_GUIDE.md`.

## Important limitation
The ChatGPT container could not generate a signed installable APK directly because the Android SDK and signing toolchain are not available here.

## Local PC build
1. Open the `watch-selector-app` folder in Android Studio
2. Let Gradle sync finish
3. Build the app or create an APK from the Build menu

## Release and signing
See `APK_SIGNING_GUIDE.md`.
