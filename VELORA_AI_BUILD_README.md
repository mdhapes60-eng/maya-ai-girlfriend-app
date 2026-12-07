# VELORA AI APK build

This branch keeps VELORA AI separate from the existing Maya app source.

1. Add the file `VELORA_AI_Source_1234_PIN_v2.zip` to the repository root.
2. Open **Actions → Build VELORA AI APK → Run workflow**.
3. When the build succeeds, download the `velora-ai-debug-apk` artifact.

The workflow extracts the supplied source ZIP, generates the Gradle wrapper on the runner, and builds the debug APK with JDK 17 and Android SDK 35.

The APK has not been device-tested. A successful CI build is not the same as confirming all runtime features.
