# Focus
Build: open in Android Studio and Run, or push to GitHub and download the APK from the APK workflow.
Setup: Settings tab > allow Usage access and Accessibility. Limits tab > set 1 min. Videos tab > choose a video. Open that app.

## Permissions
- Usage access: measures time per app.
- Accessibility: detects the open app and lets Focus launch the video from the background. No overlay or notification permission is needed.

## Android restrictions
- Home, Recents and power can't be blocked. Reopening the limited app replays the reminder.
- The user can disable the service, force-stop or uninstall Focus.
- Sideloaded apps need "Allow restricted settings" (Android 13+). Advanced Protection mode may block the service.
- Some phones (Xiaomi, Oppo, Huawei and others) kill services: set Focus battery use to Unrestricted.
- Google Play requires an accessibility declaration and may reject this use.
- Split screen and picture-in-picture may not be caught.
