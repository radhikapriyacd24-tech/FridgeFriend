#!/usr/bin/env python3
"""Train and export FridgeFriend's compact nine-class food model.

Only the Fruits-360 source named by the checked-in FridgeFriend notebook is
used. Training and test source directories stay separate; no image is moved
from the Kaggle Test split into training.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import random
import shutil
import tempfile
from pathlib import Path

import numpy as np
import tensorflow as tf
import kagglehub


CLASSES = [
    "Apple",
    "Banana",
    "Carrot",
    "Cucumber",
    "Grape",
    "Onion",
    "Orange",
    "Potato",
    "Tomato",
]
IMAGE_EXTENSIONS = {".jpg", ".jpeg", ".png"}
IMAGE_SIZE = 160
TRAIN_LIMIT_PER_CLASS = 2500
SEED = 42
MINIMUM_CONFIDENCE = 0.6


def source_splits(dataset_root: Path) -> tuple[Path, Path]:
    training: list[Path] = []
    testing: list[Path] = []
    for path in dataset_root.rglob("*"):
        if not path.is_dir():
            continue
        if path.name.lower() == "training":
            training.append(path)
        elif path.name.lower() == "test":
            testing.append(path)

    def populated(path: Path) -> bool:
        return sum(child.is_dir() for child in path.iterdir()) >= 50

    training = [path for path in training if populated(path)]
    testing = [path for path in testing if populated(path)]
    if not training or not testing:
        raise FileNotFoundError(
            f"Could not find separate Fruits-360 Training/Test folders under {dataset_root}"
        )
    # Prefer source directories that include the original, highest-resolution data.
    training.sort(key=lambda p: ("100x100" not in str(p).lower(), len(str(p))))
    testing.sort(key=lambda p: ("100x100" not in str(p).lower(), len(str(p))))
    return training[0], testing[0]


def class_folders(parent: Path, label: str) -> list[Path]:
    aliases = {"grape": {"grape", "grapes"}}.get(label.casefold(), {label.casefold()})
    candidates = [
        path
        for path in parent.iterdir()
        if path.is_dir()
        and (
            path.name.casefold() in aliases
            or path.name.casefold().startswith(label.casefold() + " ")
        )
    ]
    if not candidates:
        raise FileNotFoundError(f"No folder for {label!r} in {parent}")
    candidates.sort(key=lambda p: (p.name.casefold() != label.casefold(), p.name))
    return candidates


def source_images(parent: Path) -> list[Path]:
    return sorted(
        image
        for label in CLASSES
        for folder in class_folders(parent, label)
        for image in folder.iterdir()
        if image.suffix.lower() in IMAGE_EXTENSIONS
    )


def audit_exact_split(training: Path, testing: Path) -> dict[str, int]:
    """Fail if exact duplicate files could cross train, validation, or test."""
    digests: dict[str, set[bytes]] = {}
    for name, folder in (("training", training), ("test", testing)):
        current: set[bytes] = set()
        count = 0
        for image in source_images(folder):
            current.add(hashlib.sha256(image.read_bytes()).digest())
            count += 1
        if len(current) != count:
            raise ValueError(f"Exact duplicate images found inside the source {name} split.")
        digests[name] = current

    overlap = digests["training"] & digests["test"]
    if overlap:
        raise ValueError(
            f"Found {len(overlap)} exact duplicate images between source Training and Test."
        )
    return {
        "Training_files": len(digests["training"]),
        "Test_files": len(digests["test"]),
        "duplicates_within_training": 0,
        "duplicates_within_test": 0,
        "duplicates_across_splits": 0,
    }


def exact_image_hashes(root: Path) -> set[bytes]:
    return {
        hashlib.sha256(image.read_bytes()).digest()
        for image in source_images(root)
    }


def copy_split(source: Path, target: Path, limit: int | None, seed: int) -> dict[str, int]:
    counts: dict[str, int] = {}
    rng = random.Random(seed)
    for label in CLASSES:
        folders = class_folders(source, label)
        images = sorted(
            image
            for folder in folders
            for image in folder.iterdir()
            if image.suffix.lower() in IMAGE_EXTENSIONS
        )
        rng.shuffle(images)
        if limit is not None:
            images = images[:limit]
        if not images:
            raise ValueError(f"No images found for {label} in {folder}")
        out = target / label
        out.mkdir(parents=True, exist_ok=True)
        offset = sum(1 for image in out.iterdir() if image.is_file())
        for index, image in enumerate(images, start=offset):
            shutil.copyfile(image, out / f"{label}_{index:05d}{image.suffix.lower()}")
        counts[label] = len(images)
    return counts


def find_named_split(root: Path, names: set[str]) -> Path:
    candidates = [
        path
        for path in root.rglob("*")
        if path.is_dir()
        and path.name.casefold() in names
        and sum(child.is_dir() for child in path.iterdir()) >= len(CLASSES)
    ]
    if not candidates:
        raise FileNotFoundError(f"Could not find {sorted(names)} class folders under {root}")
    candidates.sort(key=lambda path: (len(path.parts), str(path)))
    return candidates[0]


def deduplicated_image_holdout(
    split_roots: list[Path], output_root: Path, test_fraction: float = 0.2
) -> tuple[Path, Path, dict[str, dict[str, int]]]:
    """Merge mislabeled source splits by class, dedupe, then make a clean holdout."""
    train_root = output_root / "train"
    test_root = output_root / "test"
    counts: dict[str, dict[str, int]] = {"train": {}, "test": {}}
    for label in CLASSES:
        by_digest: dict[bytes, Path] = {}
        for source_root in split_roots:
            for folder in class_folders(source_root, label):
                for image in folder.iterdir():
                    if image.suffix.lower() not in IMAGE_EXTENSIONS:
                        continue
                    digest = hashlib.sha256(image.read_bytes()).digest()
                    by_digest.setdefault(digest, image)
        unique = sorted(by_digest.items(), key=lambda pair: pair[0])
        if len(unique) < 3:
            raise ValueError(f"Too few unique supplemental images for {label}.")
        test_count = max(1, round(len(unique) * test_fraction))
        test_items = unique[:test_count]
        train_items = unique[test_count:]
        for root, items in ((train_root, train_items), (test_root, test_items)):
            destination = root / label
            destination.mkdir(parents=True, exist_ok=True)
            for index, (_, image) in enumerate(items):
                shutil.copyfile(image, destination / f"{label}_{index:05d}{image.suffix.lower()}")
        counts["train"][label] = len(train_items)
        counts["test"][label] = len(test_items)
    audit = audit_exact_split(train_root, test_root)
    return train_root, test_root, {"counts": counts, "exact_duplicate_audit": audit}


def make_dataset(
    directory: Path,
    batch_size: int,
    shuffle: bool,
    subset: str | None = None,
) -> tf.data.Dataset:
    return tf.keras.utils.image_dataset_from_directory(
        directory,
        class_names=CLASSES,
        label_mode="int",
        validation_split=0.15 if subset is not None else None,
        subset=subset,
        image_size=(IMAGE_SIZE, IMAGE_SIZE),
        batch_size=batch_size,
        shuffle=shuffle if subset != "validation" else False,
        seed=SEED if shuffle else None,
    ).prefetch(tf.data.AUTOTUNE)


def build_model(backbone_name: str = "MobileNetV3Small") -> tf.keras.Model:
    augmentation = tf.keras.Sequential(
        [
            tf.keras.layers.RandomFlip("horizontal"),
            # Produce orientation in user photos is arbitrary. Train over the
            # full circle so the model cannot rely on the upright pose used by
            # many Fruits-360 images.
            tf.keras.layers.RandomRotation(0.5, fill_mode="reflect"),
            tf.keras.layers.RandomZoom(0.10),
            tf.keras.layers.RandomContrast(0.12),
        ],
        name="augmentation",
    )
    backbone_factory = {
        "MobileNetV3Small": tf.keras.applications.MobileNetV3Small,
        "MobileNetV3Large": tf.keras.applications.MobileNetV3Large,
        "EfficientNetB0": tf.keras.applications.EfficientNetB0,
    }.get(backbone_name)
    if backbone_factory is None:
        raise ValueError(f"Unsupported classifier backbone: {backbone_name}")
    backbone_args = {
        "input_shape": (IMAGE_SIZE, IMAGE_SIZE, 3),
        "include_top": False,
        "weights": "imagenet",
    }
    if backbone_name.startswith("MobileNetV3"):
        backbone_args["include_preprocessing"] = True
    backbone = backbone_factory(**backbone_args)
    backbone.trainable = False
    inputs = tf.keras.Input((IMAGE_SIZE, IMAGE_SIZE, 3), name="image")
    features = backbone(augmentation(inputs), training=False)
    features = tf.keras.layers.GlobalAveragePooling2D()(features)
    features = tf.keras.layers.Dropout(0.2)(features)
    outputs = tf.keras.layers.Dense(len(CLASSES), activation="softmax", name="food")(features)
    model = tf.keras.Model(inputs, outputs, name="fridgefriend_mobilenetv3_small")
    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=1e-3),
        loss=tf.keras.losses.SparseCategoricalCrossentropy(),
        metrics=["accuracy"],
    )
    return model


def evaluate_per_class(model: tf.keras.Model, test_data: tf.data.Dataset) -> dict[str, object]:
    confusion = np.zeros((len(CLASSES), len(CLASSES)), dtype=np.int64)
    for images, labels in test_data:
        predicted = np.argmax(model.predict(images, verbose=0), axis=1)
        for actual, guess in zip(labels.numpy(), predicted):
            confusion[int(actual), int(guess)] += 1
    per_class = {}
    for index, label in enumerate(CLASSES):
        support = int(confusion[index].sum())
        per_class[label] = {
            "accuracy": float(confusion[index, index] / support) if support else 0.0,
            "support": support,
        }
    class_accuracy = [
        per_class[label]["accuracy"] for label in CLASSES if per_class[label]["support"]
    ]
    return {
        "classes": CLASSES,
        "confusion_matrix": confusion.tolist(),
        "per_class": per_class,
        "test_accuracy": float(np.trace(confusion) / confusion.sum()),
        "macro_test_accuracy": float(np.mean(class_accuracy)),
        "test_samples": int(confusion.sum()),
    }


def evaluate_tflite_rotation_robustness(
    interpreter: tf.lite.Interpreter, test_data: tf.data.Dataset
) -> dict[str, object]:
    """Measure the exported artifact, including quarter-turn test transforms."""
    input_tensor = interpreter.get_input_details()[0]
    output_tensor = interpreter.get_output_details()[0]
    turns = [0, 1, 2, 3]
    # Batch four views together to keep the exact TFLite test fast enough to
    # run for every candidate architecture.
    inference_batch = 8
    input_shape = list(input_tensor["shape"])
    input_shape[0] = inference_batch * len(turns)
    interpreter.resize_tensor_input(input_tensor["index"], input_shape, strict=False)
    interpreter.allocate_tensors()
    input_tensor = interpreter.get_input_details()[0]
    output_tensor = interpreter.get_output_details()[0]
    per_turn_correct = np.zeros(len(turns), dtype=np.int64)
    ensemble_correct = 0
    accepted_correct = 0
    accepted_samples = 0
    stable_predictions = 0
    samples = 0
    class_correct = np.zeros(len(CLASSES), dtype=np.int64)
    class_accepted = np.zeros(len(CLASSES), dtype=np.int64)
    class_accepted_correct = np.zeros(len(CLASSES), dtype=np.int64)
    class_support = np.zeros(len(CLASSES), dtype=np.int64)

    for images, labels in test_data:
        images_np = images.numpy()
        labels_np = labels.numpy()
        for start in range(0, len(labels_np), inference_batch):
            image_chunk = images_np[start : start + inference_batch]
            label_chunk = labels_np[start : start + inference_batch]
            valid_count = len(label_chunk)
            rotated_views = [
                np.ascontiguousarray(np.rot90(image_chunk, k=turn, axes=(1, 2)))
                for turn in turns
            ]
            if valid_count < inference_batch:
                padded = []
                for view in rotated_views:
                    pad_shape = (inference_batch - valid_count, *view.shape[1:])
                    padded.append(np.concatenate([view, np.zeros(pad_shape, dtype=view.dtype)]))
                rotated_views = padded
            batch_input = np.concatenate(rotated_views, axis=0)
            batch_input = np.clip(np.rint(batch_input), 0, 255)
            batch_input = batch_input.astype(input_tensor["dtype"], copy=False)
            interpreter.set_tensor(input_tensor["index"], batch_input)
            interpreter.invoke()
            scores = interpreter.get_tensor(output_tensor["index"]).reshape(
                len(turns), inference_batch, len(CLASSES)
            )[:, :valid_count, :]
            for offset, label in enumerate(label_chunk):
                turn_scores = scores[:, offset, :]
                target = int(label)
                for index, turn_prediction in enumerate(turn_scores):
                    per_turn_correct[index] += int(np.argmax(turn_prediction) == target)
                predictions = np.argmax(turn_scores, axis=1)
                stable_predictions += int(len(set(predictions.tolist())) == 1)
                mean_scores = np.mean(turn_scores, axis=0)
                predicted = int(np.argmax(mean_scores))
                ensemble_correct += int(predicted == target)
                class_support[target] += 1
                class_correct[target] += int(predicted == target)
                if float(np.max(mean_scores)) >= MINIMUM_CONFIDENCE:
                    accepted_samples += 1
                    accepted_correct += int(predicted == target)
                    class_accepted[target] += 1
                    class_accepted_correct[target] += int(predicted == target)
                samples += 1

    return {
        "samples": samples,
        "accuracy_by_clockwise_quarter_turn": {
            f"{turn * 90}_degrees": float(per_turn_correct[index] / samples)
            for index, turn in enumerate(turns)
        },
        "four_rotation_probability_average_accuracy": float(ensemble_correct / samples),
        "same_top1_for_all_four_rotations": float(stable_predictions / samples),
        "confidence_threshold": MINIMUM_CONFIDENCE,
        "accepted_coverage": float(accepted_samples / samples),
        "accepted_accuracy": (
            float(accepted_correct / accepted_samples) if accepted_samples else 0.0
        ),
        "per_class_four_rotation_accuracy": {
            label: float(class_correct[index] / class_support[index])
            if class_support[index]
            else 0.0
            for index, label in enumerate(CLASSES)
        },
        "per_class_accepted_coverage": {
            label: float(class_accepted[index] / class_support[index])
            if class_support[index]
            else 0.0
            for index, label in enumerate(CLASSES)
        },
        "per_class_accepted_accuracy": {
            label: float(class_accepted_correct[index] / class_accepted[index])
            if class_accepted[index]
            else 0.0
            for index, label in enumerate(CLASSES)
        },
    }


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--output-dir", type=Path, default=Path("app/src/main/assets"))
    parser.add_argument(
        "--report-path", type=Path, default=Path("docs/research/food-model-report.json")
    )
    parser.add_argument("--dataset", type=Path, help="Existing KaggleHub cache path")
    parser.add_argument(
        "--supplemental-dataset",
        type=Path,
        help="Optional real-world photo dataset root with train/validation/test folders",
    )
    parser.add_argument("--batch-size", type=int, default=32)
    parser.add_argument(
        "--backbone",
        choices=("MobileNetV3Small", "MobileNetV3Large", "EfficientNetB0"),
        default="MobileNetV3Small",
    )
    args = parser.parse_args()

    tf.keras.utils.set_random_seed(SEED)
    dataset_root = args.dataset or Path(kagglehub.dataset_download("moltean/fruits"))
    train_source, test_source = source_splits(dataset_root)
    split_audit = audit_exact_split(train_source, test_source)
    print("Exact-duplicate split audit:", split_audit, flush=True)
    args.output_dir.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(prefix="fridgefriend-food-") as tmp:
        tmp_root = Path(tmp)
        train_dir = tmp_root / "training"
        test_dir = tmp_root / "test"
        train_counts = copy_split(train_source, train_dir, TRAIN_LIMIT_PER_CLASS, SEED)
        test_counts = copy_split(test_source, test_dir, None, SEED + 1)
        supplemental_test_data = None
        supplemental_audit = None
        if args.supplemental_dataset:
            real_train = find_named_split(args.supplemental_dataset, {"train", "training"})
            real_validation = find_named_split(
                args.supplemental_dataset, {"validation", "valid", "val"}
            )
            real_test = find_named_split(args.supplemental_dataset, {"test", "testing"})
            real_train_dir, real_test_dir, supplemental_audit = deduplicated_image_holdout(
                [real_train, real_validation, real_test], tmp_root / "natural_photos"
            )
            real_train_counts = {
                label: len([p for p in class_folders(real_train_dir, label) for p in p.iterdir()])
                for label in CLASSES
            }
            real_test_counts = {
                label: len([p for p in class_folders(real_test_dir, label) for p in p.iterdir()])
                for label in CLASSES
            }
            copy_split(real_train_dir, train_dir, None, SEED + 2)
            train_counts = {
                label: train_counts[label] + real_train_counts[label] for label in CLASSES
            }
            supplemental_test_data = make_dataset(real_test_dir, args.batch_size, False)
            natural_test_hashes = exact_image_hashes(real_test_dir)
            fruits360_train_hashes = exact_image_hashes(train_source)
            fruits360_test_hashes = exact_image_hashes(test_source)
            supplemental_audit["natural_test_vs_fruits360"] = {
                "overlaps_fruits360_training": len(
                    natural_test_hashes & fruits360_train_hashes
                ),
                "overlaps_fruits360_test": len(
                    natural_test_hashes & fruits360_test_hashes
                ),
            }
            if (
                supplemental_audit["natural_test_vs_fruits360"][
                    "overlaps_fruits360_training"
                ]
                or supplemental_audit["natural_test_vs_fruits360"][
                    "overlaps_fruits360_test"
                ]
            ):
                raise ValueError("Natural-photo holdout overlaps a Fruits-360 split.")
        print("Training images by class:", train_counts, flush=True)
        print("Held-out test images by class:", test_counts, flush=True)

        train_data = make_dataset(train_dir, args.batch_size, True, subset="training")
        validation_data = make_dataset(
            train_dir, args.batch_size, False, subset="validation"
        )
        test_data = make_dataset(test_dir, args.batch_size, False)
        model = build_model(args.backbone)
        total_training = sum(train_counts.values())
        class_weight = {
            index: total_training / (len(CLASSES) * train_counts[label])
            for index, label in enumerate(CLASSES)
        }
        callbacks = [
            tf.keras.callbacks.EarlyStopping(
                monitor="val_accuracy", patience=3, restore_best_weights=True
            ),
            tf.keras.callbacks.ReduceLROnPlateau(
                monitor="val_loss", factor=0.3, patience=2, min_lr=1e-5
            ),
        ]
        history = model.fit(
            train_data,
            validation_data=validation_data,
            epochs=10,
            callbacks=callbacks,
            class_weight=class_weight,
            verbose=2,
        )

        report = evaluate_per_class(model, test_data)
        if supplemental_test_data is not None:
            report["natural_photo_test"] = evaluate_per_class(model, supplemental_test_data)
            report["natural_photo_test_images_by_class"] = real_test_counts
            report["natural_photo_training_images_by_class"] = real_train_counts
            report["natural_photo_exact_duplicate_audit"] = supplemental_audit
        report["training_images_by_class"] = train_counts
        report["test_images_by_class"] = test_counts
        report["exact_duplicate_audit"] = split_audit
        report["architecture"] = args.backbone
        report["input_size"] = IMAGE_SIZE
        report["training_configuration"] = {
            "seed": SEED,
            "batch_size": args.batch_size,
            "epochs_completed": len(history.epoch),
            "train_limit_per_class": TRAIN_LIMIT_PER_CLASS,
            "class_weighting": "inverse class frequency",
            "validation_fraction_from_training": 0.15,
            "quantization": "dynamic-range int8 weights; float32 input and activations",
        }

        converter = tf.lite.TFLiteConverter.from_keras_model(model)
        # Full integer activation quantization caused a large validation drop
        # in the actual exported model. Keep float input/activations and
        # quantize weights only; this still keeps the artifact mobile-sized.
        converter.optimizations = [tf.lite.Optimize.DEFAULT]
        tflite = converter.convert()

        # The shipped model is quantized, so evaluate that exact artifact too.
        # Keras-only test accuracy can hide conversion regressions.
        with tempfile.NamedTemporaryFile(suffix=".tflite") as exported_file:
            exported_file.write(tflite)
            exported_file.flush()
            exported = tf.lite.Interpreter(
                model_path=exported_file.name, num_threads=1
            )
            exported.allocate_tensors()
            report["exported_tflite_rotation_test"] = evaluate_tflite_rotation_robustness(
                exported, test_data
            )
            if supplemental_test_data is not None:
                report["exported_tflite_natural_photo_test"] = evaluate_tflite_rotation_robustness(
                    exported, supplemental_test_data
                )
        exported_accuracy = report["exported_tflite_rotation_test"][
            "accuracy_by_clockwise_quarter_turn"
        ]["0_degrees"]
        if exported_accuracy < report["test_accuracy"] - 0.05:
            raise RuntimeError(
                "Exported TFLite test accuracy fell more than five percentage points "
                "below the source model; refusing to replace the app asset."
            )

        model_suffix = {
            "MobileNetV3Small": "small",
            "MobileNetV3Large": "large",
            "EfficientNetB0": "efficientnet",
        }[args.backbone]
        model_path = args.output_dir / f"fridgefriend_food_model_{model_suffix}.tflite"
        labels_path = args.output_dir / "food_labels.txt"
        config_path = args.output_dir / "food_model_config.txt"
        args.report_path.parent.mkdir(parents=True, exist_ok=True)
        model_path.write_bytes(tflite)
        labels_path.write_text("\n".join(CLASSES) + "\n", encoding="utf-8")
        config_path.write_text(
            f"minimum_confidence={MINIMUM_CONFIDENCE:.2f}\n", encoding="utf-8"
        )
        report["model_size_bytes"] = len(tflite)
        report["minimum_confidence"] = MINIMUM_CONFIDENCE
        args.report_path.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print(json.dumps(report, indent=2), flush=True)
        print(f"Exported {model_path} ({len(tflite):,} bytes)", flush=True)


if __name__ == "__main__":
    main()
