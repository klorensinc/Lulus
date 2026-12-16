# Glairen Code — Android

Android terminal app using an Alpine Linux ARM64 root filesystem, PRoot and the `glairen-api` Android bridge.
The launcher icon uses the portrait image supplied by the user.

## Build an installable APK with GitHub Actions

This project includes `.github/workflows/build.yml`. It downloads the ARM64 Alpine root filesystem, PRoot, the musl loader and BusyBox, then builds a debug APK.

1. Extract this ZIP.
2. Create a GitHub repository and upload the **contents of the `GlairenCode` folder** to its root (including `.github`).
3. Open the repository's **Actions** tab and enable workflows if GitHub asks.
4. Run **Build Android APK** using **Run workflow**, or push a commit.
5. When the workflow succeeds, open its run and download the `Glairen-Code-Android-APK` artifact.
6. Extract the artifact ZIP on your Android phone and install `app-debug.apk`. If Android asks, allow installation from that source.

## Device requirements and notes

- ARM64 / `arm64-v8a` Android device (the bundled PRoot binary is ARM64).
- Android 7.0 (API 24) or newer.
- Internet access for the first Alpine setup and package installation.
- The app asks for storage and Android-feature permissions only as needed by its current implementation. Android may require the user to grant all-files access in Settings for shared-storage mounting.
- This is a debug build, not a Play Store release. It is not signed with a personal release key.
- First launch extracts the Linux environment into the app's private storage and may take a while.

## Included Android features

- Termux terminal view and extra-key row.
- Alpine Linux ARM64 userspace under PRoot.
- `gpkg` helper for Alpine package operations.
- Localhost-only `glairen-api` bridge for the Android features implemented in `ApiHandler.kt`.

## Important

The APK must be built by the workflow before installation. The source ZIP itself is not an APK. The build has not been executed on a physical Android device in this workspace.
