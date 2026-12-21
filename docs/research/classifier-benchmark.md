# FridgeFriend nine-food classifier benchmark

**Run date:** 2026-12-21  
**Device:** Moto G82 5G (Android 13), plus Android 15 emulator  
**Classes:** Apple, Banana, Carrot, Cucumber, Grape, Onion, Orange, Potato, Tomato

## Evaluation setup

Three ImageNet-pretrained backbones were adapted with the same seed, training
images, augmentation, validation split, and class weighting: MobileNetV3-Small,
MobileNetV3-Large, and EfficientNetB0. The exported TFLite files were measured,
not only the Keras training models. Inference results average four right-angle
views.

Training used 16,715 images, including up to 2,500 Fruits-360 Training images
per class and the deduplicated natural-photo training partition. Validation
used 2,949 images. The untouched Fruits-360 Test partition contains 16,191
images. SHA-256 audits found no duplicates within or between its Training and
Test splits.

The separate natural-photo holdout contains 143 images: Apple 14, Banana 15,
Carrot 16, Cucumber 17, Grape 19, Onion 16, Orange 13, Potato 15, Tomato 18.
The source's advertised train, validation, and test folders repeated exact
files. We merged those folders, removed exact duplicates, and made a
deterministic per-class 80/20 split. The resulting 143-image holdout has zero
exact-image overlap with either Fruits-360 split. It is too small to establish
production accuracy; each mistake moves a class score by roughly 5–8 points.

## Candidate results

| Candidate | TFLite size | Natural-photo accuracy | Accuracy when confidence ≥ 0.60 | Coverage at 0.60 | Lowest natural class |
|---|---:|---:|---:|---:|---|
| MobileNetV3-Small | 1.12 MB | 79.7% | 85.7% | 83.2% | Apple 57.1% |
| MobileNetV3-Large | 3.29 MB | 91.6% | 94.9% | 95.1% | Tomato 77.8% |
| EfficientNetB0 | 4.56 MB | 93.7% | 97.0% | 93.0% | Apple 78.6% |
| **Large + EfficientNetB0 ensemble** | **7.86 MB total** | **93.7%** | **99.2%** | **90.2%** | **Apple 85.7%** |

Natural-photo per-class top-1 accuracy, with support shown in parentheses:

| Food | MobileNetV3-Large | EfficientNetB0 | Ensemble |
|---|---:|---:|---:|
| Apple (14) | 100.0% | 78.6% | 85.7% |
| Banana (15) | 93.3% | 100.0% | 93.3% |
| Carrot (16) | 93.8% | 93.8% | 93.8% |
| Cucumber (17) | 100.0% | 100.0% | 100.0% |
| Grape (19) | 78.9% | 84.2% | 89.5% |
| Onion (16) | 87.5% | 100.0% | 93.8% |
| Orange (13) | 100.0% | 92.3% | 100.0% |
| Potato (15) | 100.0% | 100.0% | 100.0% |
| Tomato (18) | 77.8% | 94.4% | 88.9% |

At the 0.60 cutoff, ensemble accepted accuracy by class was Apple 100%, Banana
100%, Carrot 100%, Cucumber 100%, Grape 100%, Onion 100%, Orange 100%, Potato
100%, and Tomato 94.1%. These are small sample counts, not guarantees.

On the Fruits-360 Test set, exported TFLite four-view accuracy was 99.39% for
MobileNetV3-Large and 99.07% for EfficientNetB0. The Small model reached
97.60%. Those clean-background scores are not used as a proxy for kitchen-photo
performance. Candidate source reports:

- [MobileNetV3-Small report](food-model-report.json)
- [MobileNetV3-Large report](food-model-large-report.json)
- [EfficientNetB0 report](food-model-efficientnet-report.json)

## Selected app behavior and speed

The app ships the Large + EfficientNetB0 ensemble. It averages each model's
four rotated predictions, then averages both model scores. It asks the user to
retake the photo if the highest combined score is below 60%.

On the connected Moto G82, 20 warm eight-view runs measured **211 ms p50 / 247
ms p95**. On the Android 15 emulator they measured **69 ms p50 / 85 ms p95**.
The supplied apple photo produced Apple at 78.5% for all four tested
orientations.

This is the strongest candidate among the three tested on this local benchmark.
It is not a state-of-the-art claim: no public leaderboard uses this exact
nine-class, deduplicated natural-photo split, and the natural holdout is small.
More independent photos—especially apples and grapes, and kitchen captures for
all classes—are needed before making a broad reliability claim.
