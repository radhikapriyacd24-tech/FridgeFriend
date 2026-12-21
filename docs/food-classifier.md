# Food classifier

FridgeFriend runs a two-model TFLite ensemble locally: ImageNet-pretrained
MobileNetV3-Large and EfficientNetB0, each adapted to the nine supported foods.
The combined model assets are 7.86 MB. Each model has a 160 × 160 RGB input and
nine float scores in the order listed in `app/src/main/assets/food_labels.txt`.
Each scan averages both models across four right-angle views.

## Training and export

The training pipeline uses only the nine classes already supported by
FridgeFriend. It keeps the source `Training` and `Test` folders separate,
selects up to 2,500 training images per class, uses a validation subset from
training, and reports the untouched test split. It uses class weights because
the source has fewer Carrot images than the other classes.

Create a Python environment and prepare the source data:

```bash
python3 -m venv .venv
.venv/bin/python -m pip install -r tools/food-model-requirements.txt
tools/download_food_dataset.sh
TF_NUM_INTRAOP_THREADS=4 TF_NUM_INTEROP_THREADS=2 \
  .venv/bin/python tools/train_food_model.py \
    --dataset /tmp/fridgefriend-fruits360 \
    --supplemental-dataset \
      /path/to/fruit-and-vegetable-image-recognition
```

For Linux with a supported NVIDIA GPU and driver, install the GPU build with
`.venv/bin/python -m pip install -r tools/food-model-gpu-requirements.txt`.
The CPU requirements remain in `tools/food-model-requirements.txt`.

The training command writes one model variant, ordered labels, a 60% confidence
setting, and a per-class test report into `app/src/main/assets/`. The deployed
two-model ensemble is recorded in
[classifier benchmark](research/classifier-benchmark.md).

## Data and limits

The source is the 100 × 100 branch of [Fruits-360](https://github.com/fruits-360/fruits-360-100x100),
the same dataset family named by FridgeFriend’s original notebook. Its license
is CC BY-SA 4.0; distribution of the derived model should preserve the
required attribution and share-alike terms. The set shows centered produce
against a cleaned white background. A high score on its held-out split alone
does not establish performance on varied kitchen backgrounds, lighting, or
multiple foods in one frame.

For the December 2026 build, training also used the nine matching classes from
Kritik Seth's [Fruits and Vegetables Image Recognition dataset](https://www.kaggle.com/datasets/kritikseth/fruit-and-vegetable-image-recognition).
Its original train/validation/test folders contained repeated exact images, so
the pipeline merged those folders, deduplicated by SHA-256, then made a clean
stratified train/test split. The held-out natural-photo test contains 143
images. It is useful as a reality check, but is too small to claim broad
real-world performance. The dataset listing reports CC0; verify the current
listing before redistribution.

The scanner center-crops a photo to preserve food shape and refuses to fill the
food name when the ensemble score is below 60%. A low score asks the user to
center one supported food and retry. The displayed score is a model score, not
a statistical guarantee.

On the connected Moto G82 5G, the two-model eight-view inference measured 211 ms
p50 and 247 ms p95 over 20 warm runs. On the Android 15 emulator it measured 69
ms p50 and 85 ms p95. These measurements exclude camera capture and image
decoding. Unit tests passed, and all 10 instrumentation tests passed on both
the Moto G82 5G and the Android 15 emulator.
