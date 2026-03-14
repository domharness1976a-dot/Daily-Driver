# Build the APK from your phone using GitHub Actions

This is the easiest phone-only route.

## What to do
1. In your phone browser, go to GitHub and create a new repository.
2. Upload the contents of this project into that repository.
3. Open the **Actions** tab in GitHub.
4. Run **Build Android APK**.
5. Wait for the workflow to finish.
6. Open the workflow run.
7. Download the artifact called **watch-selector-debug-apk**.
8. Extract it on your phone.
9. Tap `app-debug.apk` to install.

## Android install setting
On Android you may need to allow installs from your browser or file manager:
- Settings
- Security or Apps
- Install unknown apps
- Allow for the app you used to open the APK

## Important note
This project includes a GitHub Actions workflow because the APK could not be built directly inside the ChatGPT environment.

## If the upload gives you trouble
A simpler route is:
- Upload the ZIP to Google Drive
- Use a PC later for 2 minutes
- Or use GitHub in desktop mode in your phone browser
