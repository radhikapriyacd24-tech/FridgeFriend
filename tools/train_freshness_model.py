#!/usr/bin/env python3
"""Train an exploratory compact joint food-condition model from audited manifests.

Training, validation, and test manifests must come from disjoint public sources.
The command refuses image-level random splits because the source corpora lack
reliable physical-item IDs. It does not include any user photos or app assets.
"""

from __future__ import annotations

import argparse
import csv
import json
import random
from collections import Counter, defaultdict
from pathlib import Path

import numpy as np
import tensorflow as tf
from PIL import Image

from freshness_dataset import (
    CONDITION_LABELS,
    ImageRecord,
    joint_label_index,
    read_manifest,
    require_source_disjoint,
    stratified_group_split,
    validate_no_leakage,
    write_manifest,
)


IMAGE_SIZE = 192
SEED = 42


def validate_files(records: list[ImageRecord], partition: str) -> None:
    missing = [str(record.image_path) for record in records if not record.image_path.is_file()]
    if missing:
        raise FileNotFoundError(
            f"{partition} manifest has {len(missing)} missing image(s), including {missing[:3]}"
        )


def audit_decodeability(
    records: list[ImageRecord],
) -> tuple[list[ImageRecord], list[tuple[ImageRecord, str]]]:
    """Filter actual TensorFlow decode failures and unsupported image encodings."""
    paths = [str(record.image_path) for record in records]
    dataset = tf.data.Dataset.from_tensor_slices((list(range(len(paths))), paths))

    def decode(index: tf.Tensor, path: tf.Tensor) -> tf.Tensor:
        image = tf.io.decode_image(
            tf.io.read_file(path), channels=3, expand_animations=False
        )
        return index + tf.cast(tf.reduce_sum(tf.cast(image, tf.int64)) * 0, index.dtype)

    dataset = dataset.map(decode, num_parallel_calls=4)
    dataset = dataset.ignore_errors().batch(1024)
    valid_indices = {
        int(index)
        for batch in dataset
        for index in batch.numpy().tolist()
    }
    valid = [record for index, record in enumerate(records) if index in valid_indices]
    rejected = [
        (record, "TensorFlow decode_image rejected the file bytes or image encoding.")
        for index, record in enumerate(records)
        if index not in valid_indices
    ]
    return valid, rejected


def write_decode_quarantine(path: Path, rejected: list[tuple[ImageRecord, str]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(("image_path", "sha256", "reason"))
        for record, reason in rejected:
            writer.writerow((str(record.image_path), record.sha256, reason))


def perceptual_hashes(records: list[ImageRecord], batch_size: int = 128) -> list[int]:
    """Compute canonical DCT hashes one image at a time to bound memory use."""
    from scipy.fft import dctn
    from PIL import ImageOps

    result: list[int] = []
    for index, record in enumerate(records):
        with Image.open(record.image_path) as image:
            image.draft("L", (64, 64))
            gray = ImageOps.pad(image.convert("L"), (32, 32), method=Image.Resampling.LANCZOS)
            pixels = np.asarray(gray, dtype=np.float32)
        hashes = []
        for oriented in (pixels, np.fliplr(pixels)):
            for turns in range(4):
                low = dctn(np.rot90(oriented, turns), type=2, norm="ortho")[:8, :8].ravel()[1:]
                hashes.append(sum(int(bit) << bit_index for bit_index, bit in enumerate(low > np.median(low))))
        result.append(min(hashes))
        if (index + 1) % 5000 == 0:
            print(f"Hashed {index + 1:,}/{len(records):,} images", flush=True)
    return result


def perceptual_group_ids(hashes: list[int], maximum_distance: int = 10) -> list[str]:
    """Cluster near-identical images with a BK-tree and Hamming distance."""
    parent = list(range(len(hashes)))

    def find(index: int) -> int:
        while parent[index] != index:
            parent[index] = parent[parent[index]]
            index = parent[index]
        return index

    def union(left: int, right: int) -> None:
        left_root, right_root = find(left), find(right)
        if left_root != right_root:
            parent[right_root] = left_root

    tree: dict[int, dict[int, object]] = {}
    hash_to_indices: dict[int, list[int]] = {}

    def distance(left: int, right: int) -> int:
        return (left ^ right).bit_count()

    def find_neighbors(value: int) -> list[int]:
        if not tree:
            return []
        neighbors: list[int] = []
        stack = [next(iter(tree))]
        while stack:
            current = stack.pop()
            current_distance = distance(value, current)
            if current_distance <= maximum_distance:
                neighbors.append(current)
            child_map = tree[current]
            low = current_distance - maximum_distance
            high = current_distance + maximum_distance
            stack.extend(
                child
                for edge_distance, child in child_map.items()
                if low <= edge_distance <= high
            )
        return neighbors

    def insert(value: int) -> None:
        if not tree:
            tree[value] = {}
            return
        current = next(iter(tree))
        while True:
            edge_distance = distance(value, current)
            child_map = tree[current]
            child = child_map.get(edge_distance)
            if child is None:
                child_map[edge_distance] = value
                tree[value] = {}
                return
            current = child  # type: ignore[assignment]

    for index, value in enumerate(hashes):
        neighbors = find_neighbors(value)
        for neighbor in neighbors:
            for other_index in hash_to_indices[neighbor]:
                union(index, other_index)
        hash_to_indices.setdefault(value, []).append(index)
        if value not in tree:
            insert(value)

    roots = {find(index): f"ahash-{find(index):08d}" for index in range(len(hashes))}
    return [roots[find(index)] for index in range(len(hashes))]


def remove_exact_duplicates(
    records: list[ImageRecord],
) -> tuple[list[ImageRecord], int, int]:
    """Keep one copy of exact repeats; quarantine hashes with conflicting labels."""
    by_hash: dict[str, list[ImageRecord]] = defaultdict(list)
    for record in records:
        by_hash[record.sha256].append(record)
    kept: list[ImageRecord] = []
    duplicates_removed = 0
    conflicting_records = 0
    for duplicates in by_hash.values():
        labels = {(record.food_class, record.condition_label) for record in duplicates}
        if len(labels) > 1:
            conflicting_records += len(duplicates)
            continue
        kept.append(duplicates[0])
        duplicates_removed += len(duplicates) - 1
    return kept, duplicates_removed, conflicting_records


def validate_records(records: list[ImageRecord], partition: str) -> None:
    invalid = [
        (record.image_path, record.food_class, record.condition_label)
        for record in records
        if record.condition_label not in CONDITION_LABELS
    ]
    if invalid:
        raise ValueError(
            f"{partition} has conditions outside {CONDITION_LABELS}; "
            f"preserve/exclude source labels instead of silently remapping: {invalid[:3]}"
        )


def count_labels(records: list[ImageRecord], food_classes: list[str]) -> dict[str, int]:
    counts: Counter[str] = Counter()
    for record in records:
        label = joint_label_index(record.food_class, record.condition_label, food_classes)
        counts[f"{record.food_class}_{record.condition_label}"] += 1
    return dict(sorted(counts.items()))


def majority_condition_baseline(
    train_records: list[ImageRecord], test_records: list[ImageRecord], food_classes: list[str]
) -> dict[str, object]:
    """Oracle-food, per-food-majority condition baseline for freshness signal."""
    counts: dict[str, Counter[str]] = {food: Counter() for food in food_classes}
    for record in train_records:
        counts[record.food_class][record.condition_label] += 1
    predicted = {
        food: max(CONDITION_LABELS, key=lambda state: (counts[food][state], state == "fresh"))
        for food in food_classes
    }
    supports: Counter[str] = Counter()
    correct: Counter[str] = Counter()
    for record in test_records:
        supports[record.food_class] += 1
        correct[record.food_class] += int(record.condition_label == predicted[record.food_class])
    total_correct = sum(correct.values())
    return {
        "description": "Uses the true food class, then predicts the training-set majority freshness state for that food.",
        "accuracy_given_true_food": total_correct / len(test_records),
        "predicted_condition_by_food": predicted,
        "test_support_by_food": dict(supports),
    }


def make_tf_dataset(
    records: list[ImageRecord],
    food_classes: list[str],
    batch_size: int,
    *,
    training: bool,
) -> tf.data.Dataset:
    paths = [str(record.image_path) for record in records]
    labels = [
        joint_label_index(record.food_class, record.condition_label, food_classes)
        for record in records
    ]
    dataset = tf.data.Dataset.from_tensor_slices((paths, labels))
    if training:
        dataset = dataset.shuffle(len(paths), seed=SEED, reshuffle_each_iteration=True)

    def decode(path: tf.Tensor, label: tf.Tensor) -> tuple[tf.Tensor, tf.Tensor]:
        contents = tf.io.read_file(path)
        image = tf.io.decode_image(contents, channels=3, expand_animations=False)
        image.set_shape([None, None, 3])
        image = tf.image.resize_with_pad(image, IMAGE_SIZE, IMAGE_SIZE)
        return tf.cast(image, tf.float32), label

    options = tf.data.Options()
    options.threading.private_threadpool_size = 4
    options.threading.max_intra_op_parallelism = 1
    return dataset.with_options(options).map(decode, num_parallel_calls=4).batch(
        batch_size, drop_remainder=False
    ).prefetch(2)


def build_model(food_classes: list[str], backbone_name: str) -> tf.keras.Model:
    augment = tf.keras.Sequential(
        [
            tf.keras.layers.RandomFlip("horizontal"),
            tf.keras.layers.RandomRotation(0.5, fill_mode="reflect"),
            tf.keras.layers.RandomZoom(0.12),
            tf.keras.layers.RandomContrast(0.12),
        ],
        name="capture_augmentation",
    )
    backbones = {
        "MobileNetV3Small": tf.keras.applications.MobileNetV3Small,
        "MobileNetV3Large": tf.keras.applications.MobileNetV3Large,
    }
    if backbone_name not in backbones:
        raise ValueError(f"Unsupported backbone: {backbone_name}")
    backbone = backbones[backbone_name](
        input_shape=(IMAGE_SIZE, IMAGE_SIZE, 3),
        include_top=False,
        weights="imagenet",
        include_preprocessing=True,
    )
    backbone.trainable = False
    inputs = tf.keras.Input((IMAGE_SIZE, IMAGE_SIZE, 3), name="image")
    features = backbone(augment(inputs), training=False)
    features = tf.keras.layers.GlobalAveragePooling2D()(features)
    features = tf.keras.layers.Dropout(0.25)(features)
    # Output order is [food0_fresh, food0_rotten, food1_fresh, food1_rotten, ...].
    outputs = tf.keras.layers.Dense(
        len(food_classes) * len(CONDITION_LABELS), activation="softmax", name="food_condition"
    )(features)
    model = tf.keras.Model(inputs, outputs, name=f"fridgefriend_{backbone_name.lower()}_condition")
    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=1e-3),
        loss=tf.keras.losses.SparseCategoricalCrossentropy(),
        metrics=["accuracy"],
    )
    return model


def evaluate(model: tf.keras.Model, records: list[ImageRecord], food_classes: list[str], batch_size: int) -> dict[str, object]:
    dataset = make_tf_dataset(records, food_classes, batch_size, training=False)
    y_true: list[int] = []
    y_scores: list[np.ndarray] = []
    for images, labels in dataset:
        y_scores.extend(model(images, training=False).numpy())
        y_true.extend(int(value) for value in labels.numpy())
    return summarize_predictions(np.asarray(y_scores), y_true, food_classes)


def evaluate_tflite(
    model_bytes: bytes,
    records: list[ImageRecord],
    food_classes: list[str],
    batch_size: int,
) -> dict[str, object]:
    dataset = make_tf_dataset(records, food_classes, batch_size, training=False)
    interpreter = tf.lite.Interpreter(
        model_content=model_bytes, num_threads=2,
        experimental_op_resolver_type=tf.lite.experimental.OpResolverType.BUILTIN_WITHOUT_DEFAULT_DELEGATES,
    )
    input_detail = interpreter.get_input_details()[0]
    interpreter.resize_tensor_input(input_detail["index"], [batch_size, IMAGE_SIZE, IMAGE_SIZE, 3])
    interpreter.allocate_tensors()
    input_detail = interpreter.get_input_details()[0]
    output_detail = interpreter.get_output_details()[0]
    y_true: list[int] = []
    y_scores: list[np.ndarray] = []
    for images, labels in dataset:
        inputs = images.numpy().astype(input_detail["dtype"], copy=False)
        count = len(inputs)
        if count < batch_size:
            inputs = np.pad(inputs, ((0, batch_size - count), (0, 0), (0, 0), (0, 0)))
        interpreter.set_tensor(input_detail["index"], inputs)
        interpreter.invoke()
        y_scores.extend(interpreter.get_tensor(output_detail["index"])[:count])
        y_true.extend(int(value) for value in labels.numpy())
    return summarize_predictions(np.asarray(y_scores), y_true, food_classes)


def summarize_predictions(
    scores: np.ndarray, y_true: list[int], food_classes: list[str]
) -> dict[str, object]:
    guesses = np.argmax(scores, axis=1)
    supports: Counter[str] = Counter()
    joint_correct: Counter[str] = Counter()
    fresh_correct: Counter[str] = Counter()
    rotten_correct: Counter[str] = Counter()
    confusion = np.zeros((len(food_classes) * 2, len(food_classes) * 2), dtype=np.int64)
    for truth, guess in zip(y_true, guesses):
        food_index, _ = divmod(truth, 2)
        food = food_classes[food_index]
        supports[food] += 1
        joint_correct[food] += int(guess == truth)
        confusion[truth, int(guess)] += 1

    conditional_confusion = np.zeros((len(food_classes), 2, 2), dtype=np.int64)
    for row_index, (truth, guess) in enumerate(zip(y_true, guesses)):
        food_index, state_index = divmod(truth, 2)
        food = food_classes[food_index]
        pair_scores = scores[row_index, food_index * 2 : food_index * 2 + 2]
        conditional_state = int(np.argmax(pair_scores))
        conditional_confusion[food_index, state_index, conditional_state] += 1
        if state_index == 0:
            fresh_correct[food] += int(conditional_state == 0)
        else:
            rotten_correct[food] += int(conditional_state == 1)

    return {
        "joint_accuracy": float(np.mean(guesses == np.asarray(y_true))) if y_true else 0.0,
        "food_and_condition_confusion_matrix": confusion.tolist(),
        "condition_given_known_food_confusion_matrix": conditional_confusion.tolist(),
        "food_classes": food_classes,
        "condition_labels": list(CONDITION_LABELS),
        "per_food": {
            food: {
                "support": int(supports[food]),
                "joint_accuracy": float(joint_correct[food] / supports[food]) if supports[food] else None,
                "fresh_recall_given_food": float(fresh_correct[food] / int(conditional_confusion[index, 0].sum()))
                if conditional_confusion[index, 0].sum() else None,
                "rotten_recall_given_food": float(rotten_correct[food] / int(conditional_confusion[index, 1].sum()))
                if conditional_confusion[index, 1].sum() else None,
            }
            for index, food in enumerate(food_classes)
        },
        "sample_count": len(y_true),
    }


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--manifest", type=Path, help="One merged public manifest; requires exploratory split flag.")
    parser.add_argument("--train-manifest", type=Path)
    parser.add_argument("--validation-manifest", type=Path)
    parser.add_argument("--test-manifest", type=Path)
    parser.add_argument("--allow-prepared-exploratory-splits", action="store_true",
                        help="Use previously grouped image-level splits without source disjointness.")
    parser.add_argument(
        "--allow-image-level-exploratory-split",
        action="store_true",
        help="Allow one-source split after exact dedup and perceptual-near-duplicate grouping; not item-disjoint.",
    )
    parser.add_argument("--perceptual-hamming-radius", type=int, default=8)
    parser.add_argument("--model-output", type=Path, required=True)
    parser.add_argument("--report-output", type=Path, required=True)
    parser.add_argument("--backbone", choices=("MobileNetV3Small", "MobileNetV3Large"), default="MobileNetV3Small")
    parser.add_argument("--batch-size", type=int, default=64)
    parser.add_argument("--epochs", type=int, default=12)
    parser.add_argument("--resume-checkpoint", type=Path, help="Evaluate and export an already trained Keras checkpoint.")
    parser.add_argument("--quantization", choices=("float16", "dynamic", "none"), default="float16")
    args = parser.parse_args()

    for gpu in tf.config.list_physical_devices("GPU"):
        tf.config.experimental.set_memory_growth(gpu, True)
    tf.keras.utils.set_random_seed(SEED)
    split_audit: dict[str, object]
    if args.manifest is not None:
        if args.allow_prepared_exploratory_splits:
            parser.error("Prepared split mode requires three split manifests.")
        if any((args.train_manifest, args.validation_manifest, args.test_manifest)):
            parser.error("Use either --manifest or the three source-disjoint manifests, not both.")
        if not args.allow_image_level_exploratory_split:
            parser.error("A merged one-source manifest requires --allow-image-level-exploratory-split.")
        all_records = read_manifest(args.manifest)
        for record in all_records:
            validate_files([record], "merged")
        decodeable_records, decode_rejected = audit_decodeability(all_records)
        print(
            f"Decode audit: {len(decodeable_records):,} accepted, "
            f"{len(decode_rejected):,} quarantined.",
            flush=True,
        )
        quarantine_path = args.model_output.parent / f"{args.model_output.stem}_decode_quarantine.csv"
        write_decode_quarantine(quarantine_path, decode_rejected)
        deduped, exact_duplicates_removed, exact_conflicts = remove_exact_duplicates(decodeable_records)
        print(
            f"Exact dedup: {len(deduped):,} retained, {exact_duplicates_removed:,} duplicates removed, "
            f"{exact_conflicts:,} conflicting records quarantined. Computing canonical aHashes…",
            flush=True,
        )
        hashes = perceptual_hashes(deduped)
        print("Perceptual hashes complete; clustering near-duplicates…", flush=True)
        group_ids = perceptual_group_ids(hashes, args.perceptual_hamming_radius)
        mapping = {str(record.image_path): group_id for record, group_id in zip(deduped, group_ids)}
        train_records, validation_records, test_records, quarantined = stratified_group_split(
            deduped, mapping, seed=SEED
        )
        # Persist the exact exploratory partitions used in the run.
        args.model_output.parent.mkdir(parents=True, exist_ok=True)
        for split_name, split_records in (
            ("train", train_records),
            ("validation", validation_records),
            ("test", test_records),
        ):
            write_manifest(
                args.model_output.parent / f"{args.model_output.stem}_{split_name}.csv",
                split_records,
            )
        split_audit = {
            "split_method": "image-level exploratory, stratified by food/condition after duplicate grouping",
            "warning": "Not specimen-disjoint: Freshness44 source archive has no physical-item IDs or retained constituent-source IDs.",
            "perceptual_hash": "63-bit DCT perceptual hash, canonical across 4 rotations and horizontal reflection",
            "perceptual_hamming_radius": args.perceptual_hamming_radius,
            "exact_duplicates_removed": exact_duplicates_removed,
            "decodeability_audit": {
                "checked_records": len(all_records),
                "accepted_records": len(decodeable_records),
                "quarantined_records": len(decode_rejected),
                "quarantine_csv": str(quarantine_path),
                "reasons": dict(Counter(reason for _, reason in decode_rejected)),
            },
            "conflicting_exact_duplicate_records_quarantined": exact_conflicts,
            "near_duplicate_conflict_records_quarantined": len(quarantined),
            "perceptual_groups": len(set(group_ids)),
        }
    else:
        if args.allow_image_level_exploratory_split:
            parser.error("--allow-image-level-exploratory-split requires a single --manifest.")
        if not all((args.train_manifest, args.validation_manifest, args.test_manifest)):
            parser.error("Provide --manifest or all of --train-manifest, --validation-manifest, and --test-manifest.")
        train_records = read_manifest(args.train_manifest)
        validation_records = read_manifest(args.validation_manifest)
        test_records = read_manifest(args.test_manifest)
        if args.allow_prepared_exploratory_splits:
            checks = [validate_no_leakage(a, b) for a, b in (
                (train_records, validation_records), (train_records, test_records),
                (validation_records, test_records))]
            split_audit = {"split_method": "prepared exploratory image-level splits",
                           "pairwise_checks": checks,
                           "warning": "Specimen independence is unverified. Near-duplicate grouping must be performed when preparing these splits."}
        else:
            require_source_disjoint(train_records, validation_records, test_records)
            split_audit = {
                "split_method": "public-source-held-out",
                "warning": "Source-disjoint does not imply specimen-disjoint if source records contain shared items.",
            }
    for name, records in (("train", train_records), ("validation", validation_records), ("test", test_records)):
        if not records:
            raise ValueError(f"The {name} partition is empty.")
        validate_records(records, name)
        validate_files(records, name)
    food_classes = sorted({record.food_class for record in train_records})
    train_state_counts = Counter(
        joint_label_index(record.food_class, record.condition_label, food_classes)
        for record in train_records
    )
    missing_states = [
        f"{food}_{condition}"
        for food in food_classes
        for condition in CONDITION_LABELS
        if train_state_counts[joint_label_index(food, condition, food_classes)] == 0
    ]
    if missing_states:
        raise ValueError(f"Training data is missing required food-condition states: {missing_states}")
    for name, records in (("validation", validation_records), ("test", test_records)):
        unseen = {record.food_class for record in records} - set(food_classes)
        if unseen:
            raise ValueError(f"{name} contains food classes unseen during training: {sorted(unseen)}")
    train_data = make_tf_dataset(train_records, food_classes, args.batch_size, training=True)
    validation_data = make_tf_dataset(validation_records, food_classes, args.batch_size, training=False)
    model = (tf.keras.models.load_model(args.resume_checkpoint) if args.resume_checkpoint
             else build_model(food_classes, args.backbone))
    callbacks = [
        tf.keras.callbacks.EarlyStopping(monitor="val_loss", patience=3, restore_best_weights=True),
        tf.keras.callbacks.ReduceLROnPlateau(monitor="val_loss", patience=2, factor=0.3, min_lr=1e-5),
    ]
    total_training = len(train_records)
    class_weight = {
        index: total_training / (len(train_state_counts) * train_state_counts[index])
        for index in train_state_counts
    }
    history = None if args.resume_checkpoint else model.fit(
        train_data, validation_data=validation_data, epochs=args.epochs,
        callbacks=callbacks, class_weight=class_weight, verbose=2,
    )
    args.model_output.parent.mkdir(parents=True, exist_ok=True)
    if history is not None:
        model.save(args.model_output.with_suffix(".keras"))
    report = {
        "architecture": args.backbone,
        "input_size": IMAGE_SIZE,
        "seed": SEED,
        "epochs_completed": len(history.epoch) if history is not None else None,
        "checkpoint_resumed": bool(args.resume_checkpoint),
        "training_source_ids": sorted({record.source_id for record in train_records}),
        "validation_source_ids": sorted({record.source_id for record in validation_records}),
        "test_source_ids": sorted({record.source_id for record in test_records}),
        "split_audit": split_audit,
        "train_counts": count_labels(train_records, food_classes),
        "validation_counts": count_labels(validation_records, food_classes),
        "test_counts": count_labels(test_records, food_classes),
        "validation": evaluate(model, validation_records, food_classes, args.batch_size),
        "test": evaluate(model, test_records, food_classes, args.batch_size),
        "majority_condition_baseline": majority_condition_baseline(
            train_records, test_records, food_classes
        ),
        "physical_item_ids_missing": sum(
            not record.physical_item_id for record in train_records + validation_records + test_records
        ),
        "notice": "Public-data experiment with the split described in split_audit. Household-phone generalization is unverified.",
    }
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    if args.quantization != "none":
        converter.optimizations = [tf.lite.Optimize.DEFAULT]
    if args.quantization == "float16":
        converter.target_spec.supported_types = [tf.float16]
    tflite = converter.convert()
    report["quantization"] = args.quantization
    args.model_output.write_bytes(tflite)
    report["exported_tflite_test"] = evaluate_tflite(
        tflite, test_records, food_classes, args.batch_size
    )
    report["tflite_size_bytes"] = len(tflite)
    args.model_output.parent.mkdir(parents=True, exist_ok=True)
    args.report_output.parent.mkdir(parents=True, exist_ok=True)
    args.model_output.write_bytes(tflite)
    args.report_output.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    labels = [f"{food}_{condition}" for food in food_classes for condition in CONDITION_LABELS]
    args.model_output.with_suffix(".labels.txt").write_text("\n".join(labels) + "\n", encoding="utf-8")
    print(json.dumps(report, indent=2))
    print(f"Exported {args.model_output} ({len(tflite):,} bytes)")


if __name__ == "__main__":
    main()
