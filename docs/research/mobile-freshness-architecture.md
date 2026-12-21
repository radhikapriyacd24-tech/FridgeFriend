# FridgeFriend: Mobile Freshness Architecture and Evaluation Plan

**Research date:** 21 December 2026  
**Scope:** an Android user takes one photo of one item from Apple, Banana, Carrot, Cucumber, Grape, Onion, Orange, Potato, or Tomato and gets a useful visual-condition result.  
**Status:** design recommendation only; no app code or model was changed.

## Recommendation in one sentence

Build a small, on-device **two-stage, class-conditioned visual-condition system**: first verify image quality and identify/localize the produce; then run food-specific maturity and visible-decay heads on the object crop, with class-wise calibrated abstention. Present the result as **visible condition in this photo**, never as days left or a food-safety verdict. Add a days-remaining estimate only after a separate longitudinal, storage-aware study supports it.

This design makes identity an explicit dependency of freshness while preventing a weak identity guess from silently selecting the wrong food-specific rubric. It also keeps the product promise inside what one RGB image can observe. The existing research inventory reports candidate public data for all nine classes, but describes incompatible labels, weak specimen provenance, and especially poor comparability for onion; it is a starting point for audit, not evidence of production readiness. See [freshness-data-inventory.md](freshness-data-inventory.md) and [freshness-literature-survey.md](freshness-literature-survey.md).

## Define what “fresh” means before choosing a model

“Freshness” combines different things that should not be collapsed into one label:

1. **Identity:** which of the nine foods is pictured?
2. **Maturity/ripeness:** is it unripe, at a preferred stage, or overripe? This is meaningful for some foods and not interchangeable with decay.
3. **Visible condition:** are there observable signs of deterioration on the photographed surface?
4. **Remaining usable life:** how long until a defined endpoint under a stated storage condition?

For the first shippable visual feature, use a modest output such as `Looks visually okay`, `Visible deterioration`, or `Can't assess this photo`, plus a food-specific maturity note only where the training labels support it. Explicitly say “based on visible appearance.” A single exterior photo cannot establish hidden/internal damage or food safety, and it cannot infer days remaining without item history, endpoint definitions, and storage context. This distinction is consistent with the project’s literature review and with longitudinal work that requires individually tracked items and a defined end-of-shelf-life endpoint.

## Proposed on-device pipeline

```text
Camera or gallery image
  → decode pixels and apply all EXIF orientation/mirror transforms
  → input-quality / supported-item check
  → detect the produce object (or ask user to center one item)
  → classify identity with an explicit unknown/ambiguous option
  → crop object with a small context margin; preserve original and crop
  → route to the food-specific visual-condition head
  → calibrate by class and apply decision/abstention thresholds
  → show a short result and, when needed, a helpful capture prompt
```

### 1. Orientation and image handling

Normalize the stored image using EXIF **before** inference, including mirrored orientations. For CameraX, pass the correct target rotation and use the returned `ImageProxy.imageInfo.rotationDegrees` or saved-file EXIF consistently; Android documents that the buffer can remain unrotated while metadata describes the transform. AndroidX ExifInterface also exposes mirrored orientations, which a rotation-only fix misses. [CameraX rotation guidance](https://developer.android.com/media/camera/camerax/orientation-rotation), [CameraX configuration](https://developer.android.com/media/camera/camerax/configuration), [ExifInterface orientation API](https://developer.android.com/reference/androidx/exifinterface/media/ExifInterface).

Do not equate correct EXIF handling with orientation robustness. The food itself may be turned, upside down, partly hidden, or shown at an unfamiliar angle. Train with physically plausible random rotations, flips where the class/label is invariant, scale, perspective, crop, mild blur, exposure/white-balance and background changes. Avoid transformations that alter color-based targets or create impossible views. In evaluation, make a paired orientation set from each held-out specimen (0/90/180/270 and selected arbitrary angles), then measure identity and condition prediction consistency and score changes. Use EXIF-corrected source pixels, not only synthetic rotations.

The current classifier's four-rotation averaging can be an inference-time augmentation baseline, but it adds roughly four passes and does not solve wrong crops, lighting, hidden surfaces, or dataset shift. Keep it only if a measured accuracy/latency gain survives a paired test on the target phone.

### 2. Quality gate and object localization

Before returning a condition, detect cases the model should not assess: no supported food, multiple overlapping items, object too small, severe blur, strong glare/shadow, image too dark, or too much occlusion. UI copy should explain the next useful action (for example, “Move closer and show one item in good light”) rather than showing an internal model error.

For one item per photo, compare these options:

| Option | Strength | Cost / failure mode | Recommendation |
|---|---|---|---|
| Centered-photo instructions + whole-image classifier | Smallest and fastest; low annotation burden | Background and framing shortcuts; partial/offset items can fail | Maintain as a baseline and fallback while collecting data. |
| Generic on-device detector + crop classifier | Finds object location; can separate crop from context | Generic “food” category does not tell the nine classes; detector can miss small/occluded objects | Useful only if the detector box is validated on this capture domain. ML Kit’s built-in classes include coarse “food,” not all nine produce labels. [ML Kit object detection](https://developers.google.com/ml-kit/vision/object-detection/android) |
| Custom nine-class detector, then class-specific assessment | Handles off-center items and can reject multiple-item cases | Requires box annotations, more latency/model size, and detector false negatives | Preferred mature path if ordinary user framing is a known problem and the benchmark shows benefit. MediaPipe Tasks supports custom on-device object-detection models on Android. [MediaPipe Object Detector](https://developers.google.com/edge/mediapipe/solutions/vision/object_detector) |

Do not crop tightly around every box. Preserve a context margin and make a second, higher-resolution surface crop optional for localized marks. A detector can hide visual cues by clipping stems, ends, peel, or the surrounding tissue. For a first release, classify the entire RGB image plus detector crop and compare; more model complexity is justified only by item-held-out results.

### 3. Identity and class-specific visual heads

Use a compact shared visual encoder with two logically separate outputs:

- **Identity head:** nine supported classes plus `other/uncertain` (and potentially multiple-object/ambiguous handling from the quality stage).
- **Per-class condition head:** each class has a small head or class-conditioned output for maturity and visible decay. Gate this output only when identity confidence and crop quality pass their independently calibrated thresholds.

This shares learned color/texture/shape features while allowing different label definitions and decision boundaries. Compare it against (a) one shared multi-task head with food identity as an input and (b) nine independent small heads. Choose on the same grouped validation split; do not assume a particular architecture is best without data. Each food should have a written rubric, with annotated cues as supporting evidence, not an unvalidated rule list. Candidate examples to guide annotation include banana peel color and brown spotting, tomato color and surface lesions, apple bruising/wrinkling, cucumber shriveling/yellowing, grape berry shrivel/browning, carrot soft/wrinkled or discolored surfaces, orange rind mold/soft lesions, potato sprouting/greening separately from decay, and onion sprouting/dry outer skin separately from wet/soft rot. Have domain reviewers adapt these definitions; cultivar, lighting, peel, and normal cosmetic variation can make simplistic color thresholds misleading.

Train maturity and decay as separate targets where applicable. For example, unripe banana is not rotten, and potato greening/sprouting is not identical to rot. Favor an ordinal maturity target when stages have a meaningful order; use a separate binary/multilabel deterioration output for multiple visible symptoms. The final UI can map these outputs to a short message per food, but that mapping must be documented and tested against adjudicated labels.

An interpretable auxiliary task can predict visible attributes (e.g., mold-like patches, shriveling, bruising, sprout) and help audit errors. It should not be marketed as a causal explanation unless attribution is actually validated. Avoid a large vision-language model as a substitute for ground truth: free-form answers can sound certain without resolving the dataset, label, or hidden-condition limitations.

### 4. Uncertainty and abstention

Use separate gates for (a) supported item / image quality, (b) identity, and (c) condition. If identity is ambiguous between two classes, do not send the top guess through one class’s freshness rubric. If condition is out of distribution, show “I can identify this as a [food], but can’t assess its visible condition from this photo.” If it is a multiple-item/poor-view case, give a capture instruction. These are normal product outcomes, not errors.

Calibrate confidence on a dedicated, specimen/source-disjoint calibration set, not on the training set. Report reliability curves, Brier score or log loss, classwise calibration, and selective risk-versus-coverage (error rate among answered photos versus fraction answered). Tune class-specific thresholds to the product’s error costs, particularly the cost of falsely saying an item looks fine. A 0.60 softmax threshold is not an assurance of 60% correctness. Selective classification research motivates abstaining where predictions are unreliable, while conformal methods can produce prediction sets under exchangeability assumptions; neither protects against arbitrary household/domain shift, so disclose the benchmark domain and test shifts directly. [Calibrated Selective Classification (TMLR)](https://openreview.net/forum?id=zFhNBs8GaV), [Conformal prediction for image classifiers](https://people.eecs.berkeley.edu/~angelopoulos/publications/downloads/conformal-classification.pdf).

For nine-class identity, a small prediction set `{apple, tomato}` can trigger a tap-to-confirm prompt. For freshness, a set spanning materially different labels should abstain rather than collapse to the most likely grade. If calibration data per food is too small, thresholded abstention can be reported as exploratory and should not be described as statistically guaranteed.

### 5. Temporal and metadata inputs

The initial one-photo path should remain valid without history. Optional context can improve a separate remaining-life feature later:

- **User-confirmed acquisition date and storage location/temperature** can condition a future estimate; they should be treated as uncertain inputs, not silently inferred from the photo.
- **Repeated photos with the same specimen ID** can estimate change over time, but the app must capture the same object and ideally comparable views. A sequence is more informative than a lone photo, but not a substitute for storage history.
- **Longitudinal training data** must follow physical items through a class-specific endpoint and record storage transitions. A state label at time `t` does not by itself establish “days left.”

Keep metadata optional with a clear “visual estimate only” fallback. Never use EXIF capture date as food purchase date. Don’t put a countdown in the product until the endpoint and out-of-sample error are established per class and storage regime.

## Data and label plan that supports this architecture

Use the public sources in the existing inventory only after archive, license, provenance, and duplicate audit. New data is essential for ordinary phone capture and for filling class/condition gaps. Assign a stable ID to each physical specimen and retain: class/variety, source/store/lot, acquired date, storage conditions and transitions, image time, phone, view/orientation, image hash, annotator IDs, per-attribute labels, adjudication, and—if claiming shelf life—the endpoint time. Capture multiple sides and normal household backgrounds; preserve raw images and source relationships. Keep one physical item, all its views, video frames, crops, and augmented descendants in exactly one data partition.

Use food-specific annotation manuals and at least two independent annotators for ambiguous states, with an adjudication process. Record uncertainty and annotator disagreement rather than forcing weak images into a crisp label. Build balanced sampling around stages and failure modes, not just food-class counts. Include normal variation (varieties, cosmetic marks, ripeness, storage conditions) to prevent the model learning “brown means bad” universally.

## Rigorous benchmark and go/no-go gates

### Split design

1. **Training:** grouped by specimen, with source/image lineage retained.
2. **Development/validation:** different specimens and preferably different purchase lots/stores.
3. **Calibration:** independent specimens used only for probability/abstention calibration.
4. **Locked internal test:** never used for model, threshold, or rubric tuning.
5. **External phone test:** later household images from different users/devices/locations, captured after the protocol is frozen.

If collection size permits, add leave-one-source/store/device-out tests. Group web/video frames by original URL/video/channel or specimen as far as provenance permits. Hash exact files and use perceptual similarity review to catch resized/recompressed/augmented copies crossing partitions. A random image split is invalid when multiple views or frames of one item can land on both sides.

### Report these metrics by class and overall

- Identity: per-class precision/recall/F1, macro F1, confusion matrix, unknown rejection, and performance on multiple/unsupported foods.
- Condition/maturity: per-class confusion matrices and macro F1; class-specific recall and precision for visible deterioration; ordinal MAE or weighted kappa only for truly ordered stages.
- Calibration/selective use: Brier/log loss, reliability plots, per-class answered coverage and error, risk-coverage curves, and worst-class/worst-group behavior.
- Robustness: paired prediction stability under orientation transforms, lighting/exposure/white-balance, background, scale, blur, occlusion, crop shifts, camera/device and store/lot shifts. Report failures and sample counts, not only mean accuracy.
- Deployment: Android device model/OS, model/runtime version, warm and cold p50/p95 end-to-end latency, memory, battery/thermal behavior in a repeated session, APK/model size, and accuracy delta after quantization/delegate conversion. Use the user’s actual phone plus at least one low/mid-range Android target.
- Uncertainty: confidence intervals bootstrapped over **specimens or lots**, not image rows. State when a class has too few independent specimens for a credible estimate.

### Suggested release gates (set numerical targets before looking at locked-test results)

- No false confident answer on unsupported/poor-quality/multiple-object test cases beyond the pre-agreed tolerance.
- Every class meets a minimum deterioration recall and precision at a stated answered coverage; no hidden class is allowed to fail because macro average looks fine.
- Orientation perturbations preserve identity and condition within pre-registered tolerances.
- The user-facing confidence/abstention policy has acceptable selective risk on both internal and external phone sets.
- Quantized/on-device output preserves the quality and calibration gates, and p95 latency and model-size limits are met on target Android devices.

The thresholds must be derived from the product’s acceptable error trade-offs and sample sizes. There is no universal numerical target that makes a produce freshness model SOTA or safe by itself.

## Android deployment direction

Keep decoding, preprocessing, inference, and postprocessing in a versioned, testable module, separate from the UI. Keep the model and label/rubric metadata version together. For runtime, evaluate **LiteRT on Android** and MediaPipe Tasks for the detector/model interface. Current Android guidance presents LiteRT as the custom on-device inference path and supports acceleration delegates; MediaPipe’s object detector task supports Android single-image inference with a model file. [Android LiteRT overview](https://developer.android.com/ai/custom), [MediaPipe Android object detector](https://developers.google.com/edge/mediapipe/solutions/vision/object_detector).

Benchmark CPU first as a reliable fallback, then evaluate GPU/NPU acceleration on the actual target devices. Available delegate/operator support and performance vary by model and device; acceleration can fall back or introduce output differences. Compare output logits, calibration, and end-to-end latency on real phones. The current LiteRT documentation describes quantization recipes and recommends selecting based on deployment target; do not take a model-size reduction as proof of preserved accuracy. [LiteRT delegates](https://developers.google.com/edge/litert/performance/delegates), [LiteRT model optimization / quantization](https://developers.google.cn/edge/litert/quantization/model_optimization), [LiteRT Android](https://developer.android.com/ai/custom).

Candidate deployment order:

1. Establish an unquantized CPU reference with deterministic preprocessing and golden image-output checks.
2. Export the best grouped-validation model; verify exact class order, input color/layout/normalization, image dimensions, and metadata.
3. Benchmark dynamic/weight quantization and calibrated integer quantization as appropriate. Re-evaluate classwise quality and calibration after conversion.
4. Benchmark CPU/GPU (and supported NPU) on real devices and choose a safe fallback path. Record delegate actually used; requested GPU does not mean all operators ran there.
5. Test capture, gallery/EXIF, rotation/mirror, low memory, inference failure, and user messages in the built app. Don’t ship until the on-device model and UI thresholds are the same artifacts measured in the benchmark.

## What we can claim and what remains unproven

On-device detection and inference are technically practical on Android using current Google mobile ML runtimes. The hard work is not getting a model file into the APK: it is defining comparable labels, collecting independent real specimens and contexts, rejecting uncertain inputs, and proving that each food works on unseen phones and items.

The reviewed literature and inventory do **not** establish a comparable SOTA winner for these nine classes on one-photo, household RGB freshness. Report the best model only against a reproducible FridgeFriend benchmark with a locked split, classwise metrics, provenance audit, and device latency. Until that benchmark exists, a SOTA claim would overstate the evidence.

## Sources

- [Android CameraX image rotation](https://developer.android.com/media/camera/camerax/orientation-rotation)
- [Android CameraX configuration and rotation metadata](https://developer.android.com/media/camera/camerax/configuration)
- [AndroidX ExifInterface orientation API](https://developer.android.com/reference/androidx/exifinterface/media/ExifInterface)
- [ML Kit object detection and tracking for Android](https://developers.google.com/ml-kit/vision/object-detection/android)
- [MediaPipe Object Detector, including Android](https://developers.google.com/edge/mediapipe/solutions/vision/object_detector)
- [Android LiteRT overview](https://developer.android.com/ai/custom)
- [LiteRT delegates](https://developers.google.com/edge/litert/performance/delegates)
- [LiteRT model optimization and quantization](https://developers.google.cn/edge/litert/quantization/model_optimization)
- [Fisch, Jaakkola & Barzilay, *Calibrated Selective Classification*, TMLR](https://openreview.net/forum?id=zFhNBs8GaV)
- [Angelopoulos et al., *Uncertainty Sets for Image Classifiers Using Conformal Prediction*](https://people.eecs.berkeley.edu/~angelopoulos/publications/downloads/conformal-classification.pdf)
- Project context: [Freshness literature survey](freshness-literature-survey.md), [Freshness data inventory](freshness-data-inventory.md)
