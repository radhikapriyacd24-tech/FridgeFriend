# FridgeFriend development guide

Read [README.md](README.md) for setup, model details and dataset attribution.

## Build

Use the checked-in Gradle wrapper from the repository root. Install Android SDK Platform 37 and the SDK build tools, and set `ANDROID_HOME` or configure the SDK in Android Studio. The wrapper requests a Java 25 daemon. The first build needs internet access for Gradle and Maven dependencies.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Use `gradlew.bat` on Windows. For instrumentation tests, connect an Android device or start an emulator and run `./gradlew :app:connectedDebugAndroidTest`.

## Project layout

- `app/src/main/java/` contains the Kotlin app.
- `app/src/main/res/` contains Android layouts and resources.
- `app/src/main/assets/` contains the models and labels used at runtime. Keep these files with the app.
- `gradle/libs.versions.toml` declares dependency versions.
- `tools/` contains optional Python training scripts and requirements.
- `docs/` contains training instructions, evaluation reports and dataset notes.

## Training

Training datasets are not needed for the Android build. To reproduce training, follow [the food classifier guide](docs/food-classifier.md) and [the freshness benchmark](docs/research/freshness-model-benchmark.md). Download the datasets from the linked sources and review their terms. Do not assume the exploratory freshness results establish food safety.
