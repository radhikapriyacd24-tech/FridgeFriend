# Freshness model experiment

The Android debug build includes an experimental visual-condition classifier for Apple, Banana, Carrot, Cucumber, Grape, Orange, Potato and Tomato. Onion has food identification only. A photograph cannot determine internal quality, food safety or days remaining.

## Data and attribution

Training used [Freshness44 v1, published by siavash93](https://www.kaggle.com/datasets/siavash93/freshness44), listed as [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). The source is a merged corpus. We selected eight food categories, combined the source's `Grape` and `Grapes` labels, and retained its binary fresh/rotten labels. Images were decoded, deduplicated, grouped by perceptual similarity and partitioned. Training applied flips, rotations, zoom and contrast augmentation. No source photographs are bundled in the app. Review upstream provenance and license obligations before public or commercial distribution. The applicability of ShareAlike to trained weights needs legal review.

The 30,581 selected images yielded 30,580 decodable images. Four conflicting exact duplicates were quarantined. After near-duplicate grouping and conflicting-group quarantine, 13,718 training, 2,999 validation and 4,370 test images remained. Exact hashes do not overlap across splits. Physical specimen IDs are unavailable, so these results may overestimate performance on new household items. The recorded split list and original label mapping are in `freshness44-exploratory-splits.csv.gz` and `freshness44-label-map.json`.

## Results

MobileNetV3Small with ImageNet initialization and a frozen backbone was trained for eight epochs on an RTX 4060 Laptop GPU. The float16-weight TFLite model is 1,928,172 bytes. Its top-one joint food/condition accuracy on the exploratory test split is 93.25%. The known-food majority-condition baseline is 50.34%. These measures have different targets and are not directly comparable. The unquantized Keras joint accuracy was 93.30%. The Android app additionally requires agreement with its identity model and applies confidence thresholds. Coverage and error rates after those gates have not been measured on a prospective phone set.

| Food | Test images | Joint accuracy | Rotten recall given food |
|---|---:|---:|---:|
| Apple | 1,036 | 87.9% | 91.9% |
| Banana | 1,005 | 98.3% | 99.2% |
| Carrot | 203 | 90.1% | 88.6% |
| Cucumber | 184 | 91.8% | 92.9% |
| Grape | 495 | 99.6% | 99.1% |
| Orange | 942 | 92.9% | 94.0% |
| Potato | 185 | 84.9% | 87.1% |
| Tomato | 320 | 93.4% | 95.5% |

Full confusion matrices and counts are in `freshness-model-report.json`. Recall given food uses the highest scoring condition within the true food's pair. No prospective specimen-disjoint evaluation or food-safety validation has been completed. Onion has no trained condition output. The app abstains when scores are uncertain or the joint model disagrees with food recognition.

When the two identity models' averaged score is below 0.60, the app can accept a joint-model identity if its food probability is at least 0.85, its lead over the runner-up is at least 0.30, and one identity model assigns it at least 0.75. These thresholds are provisional. The app still applies the condition gate separately.

## Reproduction

Download Freshness44 v1 from the source and point `DATA_ROOT` to its extracted `Freshness44` directory. Install `tools/freshness-model-requirements.txt` in a Python environment first. The commands below restore and verify the recorded split, then train and export. GPU availability depends on the TensorFlow runtime.

```bash
python tools/restore_freshness_splits.py --root "$DATA_ROOT" --output /tmp/ff-splits
python tools/train_freshness_model.py \
  --train-manifest /tmp/ff-splits/freshness_train.csv \
  --validation-manifest /tmp/ff-splits/freshness_validation.csv \
  --test-manifest /tmp/ff-splits/freshness_test.csv \
  --allow-prepared-exploratory-splits --epochs 8 --batch-size 64 \
  --quantization float16 --model-output /tmp/freshness.tflite \
  --report-output /tmp/freshness-report.json
```

The app assets are `fridgefriend_freshness.tflite` and `freshness_labels.txt`. The export writes labels alongside its output model. Real-world validation should use independent specimens, multiple phones and lighting conditions, multiple views, and a locked prospective test set.
