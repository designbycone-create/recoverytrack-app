# RecoveryTrack (Still Rising)

Free, private Android recovery companion app for [recoverytrack.org](https://recoverytrack.org).

- Download page: https://recoverytrack.org/app
- Latest release: https://github.com/designbycone-create/recoverytrack-app/releases/latest
- Package: `org.recoverytrack.app`

This repository hosts the Android app and its release builds. Each release lists a SHA-256 checksum so you can verify your download.

## Build

The app module is a private, offline-first Kotlin project. Version 1.0.1 is `versionCode` 2.

```
./gradlew test lintRelease assembleRelease
```

The unsigned release APK is written to `app/build/outputs/apk/release/`. No keystore, account, or personal data belongs in this repository.
