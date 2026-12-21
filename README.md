# FridgeFriend

An Android app for tracking food and estimating visible produce condition from a photo. Inventory and accounts are stored locally on the device.

## Build and run

Clone the repository and enter the project directory

```bash
git clone https://github.com/radhikapriyacd24-tech/FridgeFriend.git
cd FridgeFriend
```

Install Android Studio, Android SDK Platform 37 and the Android SDK build tools. For command line builds, install a JDK to launch Gradle and make sure `java` is on your PATH. Set the SDK location in Android Studio or set `ANDROID_HOME` to the SDK directory. The Gradle wrapper uses Gradle 9.6.0 and requests a Java 25 daemon. Gradle can provision the daemon if a compatible JDK is not installed. An internet connection is needed to download Gradle, the JDK if needed, and Android dependencies on the first build.

Open the project root in Android Studio and sync Gradle, or run these commands from the root on Linux or macOS.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

On Windows use `gradlew.bat`. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. For device tests, run `./gradlew :app:connectedDebugAndroidTest` with an unlocked Android device or emulator. The minimum Android version is 7.0 (API 24).

The Android dependencies and plugin versions are declared in [the version catalog](gradle/libs.versions.toml) and [the Gradle build](app/build.gradle.kts). The app includes the TFLite model files and labels in `app/src/main/assets/`; building and running the app does not require downloading training datasets or installing Python. Release signing instructions are in [DEPLOYMENT.md](DEPLOYMENT.md).

## Use the app

1. Create a local account and sign in.
2. Tap **Add Food Item → Scan food**. Capture a photo or choose one from the gallery.
3. Review the food match and visual condition estimate. Tap **Use this food name** to continue adding the item and its expiry date.
4. Use **Settings** for theme, expiry reminders and sign-out.

The app identifies nine produce types. Experimental condition estimates cover Apple, Banana, Carrot, Cucumber, Grape, Orange, Potato and Tomato. Onion has identification only. A photo cannot establish food safety or days remaining. Expiry reminders use the date entered in the inventory.

## Datasets and models

| Purpose | Data and model |
| --- | --- |
| Food identification | [Fruits-360](https://github.com/fruits-360/fruits-360-100x100) by Mihai Oltean, plus the nine matching classes from [Kritik Seth's Fruits and Vegetables Image Recognition dataset](https://www.kaggle.com/datasets/kritikseth/fruit-and-vegetable-image-recognition). The app averages ImageNet pretrained MobileNetV3-Large and EfficientNetB0 predictions across four rotations. |
| Visible condition | [Freshness44 v1](https://www.kaggle.com/datasets/siavash93/freshness44), published by siavash93. A MobileNetV3Small model initialized from ImageNet predicts food and fresh or rotten condition jointly. Eight food categories are included; the app checks agreement with its identity predictions and can abstain. |

Fruits-360 provides separate training and test folders with mostly white backgrounds. The natural photo dataset's original splits contained repeated images. The training pipeline deduplicated them and made a deterministic split. The natural photo holdout contains only 143 images. Freshness44 was filtered to the supported foods, with Grape and Grapes merged. Exact duplicates and similar image groups were handled before splitting. Physical specimen IDs were unavailable, so the freshness evaluation is exploratory.

### Quantization

- The two food identity models use TensorFlow Lite dynamic range quantization. The converter uses `tf.lite.Optimize.DEFAULT` to quantize eligible weights to int8. Inputs and activations remain float32.
- The condition model uses TensorFlow Lite float16 weight quantization. The converter enables `Optimize.DEFAULT` and sets `target_spec.supported_types = [tf.float16]`. This reduces weight storage. It does not imply every operation runs in float16.

See the [classifier benchmark](docs/research/classifier-benchmark.md), [food training guide](docs/food-classifier.md) and [freshness benchmark and reproduction steps](docs/research/freshness-model-benchmark.md) for results and limitations.

### Training dependencies

Training is optional for app builds. Create a Python environment and install the relevant requirements. For example, on Linux or macOS

```bash
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r tools/food-model-requirements.txt
```

For condition training install `tools/freshness-model-requirements.txt` instead. For NVIDIA GPU training on supported Linux systems, use `tools/food-model-gpu-requirements.txt` for the food models or install `tensorflow[and-cuda]==2.19.1` alongside the freshness requirements. Dataset downloads are separate and may require Kaggle access. Follow the linked training guides for dataset preparation and commands.

### Attribution and distribution

Fruits-360 is listed under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). The freshness dataset is also listed as CC BY-SA 4.0 in the project records. The natural photo dataset was recorded as CC0. Check the source listings and constituent image rights before redistributing data or models. Freshness44 combines sources whose individual provenance may be incomplete. The application does not bundle source photos. The applicability of ShareAlike to trained weights requires separate review.

The debug APK and experimental models are intended for evaluation. A public app release needs independent validation and release preparation.
