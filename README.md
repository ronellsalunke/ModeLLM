# ModeLLM

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)

ModeLLM browses the [models.dev](https://models.dev) AI model catalog offline on Android.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="screenshots/models.png" width="240" alt="Model list with search, sort, and filter controls" /><br />Models</td>
    <td align="center"><img src="screenshots/model-detail.png" width="240" alt="Model detail with specs and provider list" /><br />Model detail</td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/providers.png" width="240" alt="Provider list with logos and model counts" /><br />Providers</td>
    <td align="center"><img src="screenshots/labs.png" width="240" alt="Lab list with model and provider counts" /><br />Labs</td>
  </tr>
</table>

## Requirements

- Android Studio with Android Gradle Plugin 9.4 support
- JDK 17 or newer on `PATH` or `JAVA_HOME` for the Gradle wrapper
- Android SDK 37.2
- An Android 7.0 (API 24) or newer device or emulator

Gradle provisions JDK 25 automatically for the build daemon.

## Build and run

Clone the repository and build the debug APK:

```bash
git clone https://github.com/ronellsalunke/ModeLLM.git
cd ModeLLM
./gradlew assembleDebug
```

Use `gradlew.bat` instead of `./gradlew` on Windows.

## Release builds

Create `keystore.properties` in the repository root to sign a release build:

```properties
storeFile=path/to/your-keystore.jks
storePassword=your-store-password
keyAlias=your-key-alias
keyPassword=your-key-password
```

Provide non-empty values for all four keys.
An incomplete `keystore.properties` file aborts Gradle configuration for every task.
Omit `keystore.properties` to build an unsigned release APK.

Build the release APK:

```bash
./gradlew assembleRelease
```

## Contribute

Run `./gradlew test detekt` before you open a pull request.
Report bugs and request features in [GitHub Issues](https://github.com/ronellsalunke/ModeLLM/issues).

## Credits

- [models.dev](https://models.dev) provides the catalog data and logos.
- Rubik and IBM Plex Mono use the SIL Open Font License 1.1.

## License

The [MIT License](LICENSE) covers ModeLLM.

Copyright (c) 2026 Ronell Salunke
