# APP SERVER EDITOR PRO

Android APK utility for inspecting readable URL strings in APK assets and editing text-based endpoints in APK files you own or are authorized to modify.

## Build

GitHub Actions runs `gradle assembleDebug` on pushes to `main` and uploads `app-debug.apk` as the `APP-SERVER-EDITOR-PRO-debug` artifact.

## Limitations

The scanner detects readable URL strings in supported text resources. It cannot guarantee discovery of dynamically fetched, encrypted, native-code, or certificate-pinned endpoints. Rebuilt target APKs are exported unsigned; use the original owner's authorized signing key to sign them before installation. This tool does not bypass app protections or licensing.
