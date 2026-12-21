# Android release checklist

The Play target is API 36. `compileSdk` stays at 37 because the current AndroidX Core dependency requires it; targeting API 36 avoids opting into Android 17 beta behavior.

## Sign an upload build

Keep the upload keystore outside the repository. Supply these environment variables in the release build environment:

- `FRIDGEFRIEND_UPLOAD_KEYSTORE_PATH`
- `FRIDGEFRIEND_UPLOAD_STORE_PASSWORD`
- `FRIDGEFRIEND_UPLOAD_KEY_ALIAS`
- `FRIDGEFRIEND_UPLOAD_KEY_PASSWORD`

Then build the Play bundle with `./gradlew bundleRelease`. With all four values present, Gradle signs the bundle. With none present, Gradle produces an unsigned bundle that cannot be submitted. Partial configuration fails the build.

Before publication, set the final application identity and version, enroll in Play App Signing, and complete the Play Console privacy/data-safety declarations. Account and inventory data are stored locally. The app identifies nine produce types and provides experimental visual-condition estimates for eight. Review the model validation and dataset rights in `docs/research/freshness-model-benchmark.md` before release.
