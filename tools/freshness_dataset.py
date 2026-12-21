#!/usr/bin/env python3
"""Auditable public-data manifest and source-held-out split helpers.

The tool deliberately preserves each dataset's original condition label. It
does not infer food condition from image pixels or silently harmonize labels.
"""

from __future__ import annotations

import argparse
import csv
import hashlib
import json
import random
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Any, Iterable


IMAGE_EXTENSIONS = {".jpg", ".jpeg", ".png", ".webp", ".bmp"}
CONDITION_LABELS = ("fresh", "rotten")
MANIFEST_FIELDS = [
    "image_path",
    "source_id",
    "source_version",
    "license",
    "source_url",
    "raw_label",
    "food_class",
    "condition_label",
    "sha256",
    "physical_item_id",
]


@dataclass(frozen=True)
class ImageRecord:
    image_path: Path
    source_id: str
    source_version: str
    license: str
    raw_label: str
    food_class: str
    condition_label: str
    sha256: str
    physical_item_id: str = ""
    source_url: str = ""


def map_public_label(
    raw_label: str, label_map: dict[str, dict[str, str]]
) -> tuple[str, str]:
    """Require a reviewed, exact raw-label mapping; never guess from names."""
    try:
        mapping = label_map[raw_label]
    except KeyError as exc:
        raise ValueError(f"Raw label {raw_label!r} is not explicitly mapped.") from exc
    food_class = mapping.get("food_class", "").strip()
    condition_label = mapping.get("condition_label", "").strip()
    if not food_class or not condition_label:
        raise ValueError(f"Mapping for {raw_label!r} needs food_class and condition_label.")
    return food_class, condition_label


def joint_label_index(food_class: str, condition_label: str, food_classes: list[str]) -> int:
    """Stable output index for a joint food × condition classifier."""
    try:
        food_index = food_classes.index(food_class)
    except ValueError as exc:
        raise ValueError(f"Unsupported food class {food_class!r}.") from exc
    try:
        condition_index = CONDITION_LABELS.index(condition_label)
    except ValueError as exc:
        raise ValueError(
            f"Unsupported condition {condition_label!r}; expected {CONDITION_LABELS}."
        ) from exc
    return food_index * len(CONDITION_LABELS) + condition_index


def source_holdout(
    records: Iterable[ImageRecord], held_out_source: str
) -> tuple[list[ImageRecord], list[ImageRecord]]:
    """Hold out one complete archive/source; never image-random split public data."""
    all_records = list(records)
    sources = {record.source_id for record in all_records}
    if held_out_source not in sources:
        raise ValueError(f"Held-out source {held_out_source!r} is not present.")
    train = [record for record in all_records if record.source_id != held_out_source]
    test = [record for record in all_records if record.source_id == held_out_source]
    if not train:
        raise ValueError("Source holdout needs at least one separate training source.")
    validate_no_leakage(train, test)
    return train, test


def require_source_disjoint(
    train: list[ImageRecord], validation: list[ImageRecord], test: list[ImageRecord]
) -> None:
    """Require each public archive/source to belong to one partition only."""
    partitions = (("train", train), ("validation", validation), ("test", test))
    for index, (left_name, left_records) in enumerate(partitions):
        left_sources = {record.source_id for record in left_records}
        for right_name, right_records in partitions[index + 1 :]:
            overlap = left_sources & {record.source_id for record in right_records}
            if overlap:
                raise ValueError(
                    f"Source leakage between {left_name} and {right_name}: "
                    f"{sorted(overlap)}. Hold out complete public archives/sources."
                )


def stratified_group_split(
    records: list[ImageRecord],
    group_ids: dict[str, str],
    *,
    validation_fraction: float = 0.15,
    test_fraction: float = 0.20,
    seed: int = 42,
) -> tuple[list[ImageRecord], list[ImageRecord], list[ImageRecord], list[ImageRecord]]:
    """Stratify by food/state while keeping every visual-duplicate group together.

    Groups containing conflicting food/condition labels are quarantined in full.
    Group IDs may come from physical specimen metadata or a reviewed perceptual-
    duplicate cluster; callers must record which type was used.
    """
    if not 0 < validation_fraction < 1 or not 0 < test_fraction < 1:
        raise ValueError("validation_fraction and test_fraction must be between 0 and 1.")
    if validation_fraction + test_fraction >= 1:
        raise ValueError("validation_fraction + test_fraction must be less than 1.")

    grouped: dict[str, list[ImageRecord]] = {}
    for record in records:
        group_id = group_ids.get(str(record.image_path))
        if not group_id:
            raise ValueError(f"Missing group ID for {record.image_path}.")
        grouped.setdefault(group_id, []).append(record)

    train: list[ImageRecord] = []
    validation: list[ImageRecord] = []
    test: list[ImageRecord] = []
    quarantined: list[ImageRecord] = []
    strata: dict[tuple[str, str], list[tuple[str, list[ImageRecord]]]] = {}
    for group_id, group_records in grouped.items():
        labels = {(record.food_class, record.condition_label) for record in group_records}
        if len(labels) != 1:
            quarantined.extend(group_records)
            continue
        label = next(iter(labels))
        strata.setdefault(label, []).append((group_id, group_records))

    rng = random.Random(seed)
    for label, groups in sorted(strata.items()):
        if len(groups) < 3:
            raise ValueError(
                f"Need at least three independent groups for {label}; found {len(groups)}."
            )
        rng.shuffle(groups)
        test_count = max(1, round(len(groups) * test_fraction))
        validation_count = max(1, round(len(groups) * validation_fraction))
        while test_count + validation_count >= len(groups):
            if validation_count >= test_count and validation_count > 1:
                validation_count -= 1
            elif test_count > 1:
                test_count -= 1
            else:
                raise ValueError(f"Not enough groups to split {label} into three partitions.")
        for _, group_records in groups[:test_count]:
            test.extend(group_records)
        for _, group_records in groups[test_count : test_count + validation_count]:
            validation.extend(group_records)
        for _, group_records in groups[test_count + validation_count :]:
            train.extend(group_records)
    return train, validation, test, quarantined


def validate_no_leakage(
    train: Iterable[ImageRecord], test: Iterable[ImageRecord]
) -> dict[str, int]:
    """Reject exact-file or known physical-item overlap across partitions."""
    train_records, test_records = list(train), list(test)
    train_hash_list = [record.sha256 for record in train_records if record.sha256]
    test_hash_list = [record.sha256 for record in test_records if record.sha256]
    train_hashes, test_hashes = set(train_hash_list), set(test_hash_list)
    duplicate_within = (len(train_hash_list) - len(train_hashes)) + (
        len(test_hash_list) - len(test_hashes)
    )
    if duplicate_within:
        raise ValueError(
            f"Found {duplicate_within} duplicate image content hash(es) within a split."
        )
    duplicate_hashes = train_hashes & test_hashes
    if duplicate_hashes:
        raise ValueError(
            f"Found {len(duplicate_hashes)} duplicate image content hash(es) across splits."
        )

    train_items = {
        (record.source_id, record.physical_item_id)
        for record in train_records
        if record.physical_item_id
    }
    test_items = {
        (record.source_id, record.physical_item_id)
        for record in test_records
        if record.physical_item_id
    }
    item_overlap = train_items & test_items
    if item_overlap:
        raise ValueError(f"Found {len(item_overlap)} physical item(s) across splits.")
    return {
        "train_images": len(train_records),
        "test_images": len(test_records),
        "duplicate_hashes_across_splits": 0,
        "known_physical_items_across_splits": 0,
        "physical_item_ids_missing": sum(
            not record.physical_item_id for record in train_records + test_records
        ),
    }


def _raw_label_for(image_path: Path, root: Path, label_map: dict[str, Any]) -> str:
    """Select the longest explicitly mapped directory prefix for an image."""
    relative_parent = image_path.parent.relative_to(root).as_posix()
    candidates = [
        label
        for label in label_map
        if relative_parent == label or relative_parent.startswith(label.rstrip("/") + "/")
    ]
    if not candidates:
        return ""
    return max(candidates, key=len)


def scan_source(
    root: Path,
    *,
    source_id: str,
    source_version: str,
    license_name: str,
    source_url: str,
    label_map: dict[str, dict[str, str]],
    skip_unmapped: bool = False,
) -> list[ImageRecord]:
    """Build records from explicit source-relative label directories."""
    if not root.is_dir():
        raise FileNotFoundError(f"Dataset root is not a directory: {root}")
    if not source_id.strip() or not source_version.strip() or not license_name.strip():
        raise ValueError("source_id, source_version, and license are required.")

    records: list[ImageRecord] = []
    unmapped: list[str] = []
    for image_path in sorted(root.rglob("*")):
        if not image_path.is_file() or image_path.suffix.lower() not in IMAGE_EXTENSIONS:
            continue
        raw_label = _raw_label_for(image_path, root, label_map)
        if not raw_label:
            if not skip_unmapped:
                unmapped.append(image_path.relative_to(root).as_posix())
            continue
        food_class, condition_label = map_public_label(raw_label, label_map)
        records.append(
            ImageRecord(
                image_path=image_path.resolve(),
                source_id=source_id,
                source_version=source_version,
                license=license_name,
                source_url=source_url,
                raw_label=raw_label,
                food_class=food_class,
                condition_label=condition_label,
                sha256=hashlib.sha256(image_path.read_bytes()).hexdigest(),
            )
        )
    if unmapped:
        preview = ", ".join(unmapped[:5])
        raise ValueError(
            f"Found {len(unmapped)} images outside explicit label mappings "
            f"(examples: {preview}). Extend/review the mapping before intake."
        )
    if not records:
        raise ValueError(f"No supported image files found under {root}.")
    return records


def read_manifest(path: Path) -> list[ImageRecord]:
    with path.open("r", encoding="utf-8", newline="") as stream:
        reader = csv.DictReader(stream)
        missing = set(MANIFEST_FIELDS) - set(reader.fieldnames or [])
        if missing:
            raise ValueError(f"Manifest is missing fields: {sorted(missing)}")
        return [
            ImageRecord(
                image_path=Path(row["image_path"]),
                source_id=row["source_id"],
                source_version=row["source_version"],
                license=row["license"],
                source_url=row["source_url"],
                raw_label=row["raw_label"],
                food_class=row["food_class"],
                condition_label=row["condition_label"],
                sha256=row["sha256"],
                physical_item_id=row["physical_item_id"],
            )
            for row in reader
        ]


def write_manifest(path: Path, records: Iterable[ImageRecord]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=MANIFEST_FIELDS)
        writer.writeheader()
        for record in records:
            row = asdict(record)
            row["image_path"] = str(record.image_path)
            writer.writerow(row)


def load_label_map(path: Path) -> dict[str, dict[str, str]]:
    value = json.loads(path.read_text(encoding="utf-8"))
    if not isinstance(value, dict) or not all(isinstance(row, dict) for row in value.values()):
        raise ValueError("Label map must be a JSON object of raw labels to mappings.")
    return value


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    subparsers = parser.add_subparsers(dest="command", required=True)

    scan = subparsers.add_parser("scan", help="Build a manifest with an explicit label map.")
    scan.add_argument("--root", type=Path, required=True)
    scan.add_argument("--source-id", required=True)
    scan.add_argument("--version", required=True)
    scan.add_argument("--license", required=True)
    scan.add_argument("--source-url", required=True)
    scan.add_argument("--label-map", type=Path, required=True)
    scan.add_argument("--output", type=Path, required=True)
    scan.add_argument("--skip-unmapped", action="store_true", help="Explicitly exclude directories outside the label map.")

    split = subparsers.add_parser("source-holdout", help="Hold out one complete source archive.")
    split.add_argument("--manifest", type=Path, required=True)
    split.add_argument("--held-out-source", required=True)
    split.add_argument("--train-output", type=Path, required=True)
    split.add_argument("--test-output", type=Path, required=True)

    args = parser.parse_args()
    if args.command == "scan":
        records = scan_source(
            args.root,
            source_id=args.source_id,
            source_version=args.version,
            license_name=args.license,
            source_url=args.source_url,
            label_map=load_label_map(args.label_map),
            skip_unmapped=args.skip_unmapped,
        )
        write_manifest(args.output, records)
        print(json.dumps({"images": len(records), "manifest": str(args.output)}, indent=2))
        return

    records = read_manifest(args.manifest)
    train, test = source_holdout(records, args.held_out_source)
    write_manifest(args.train_output, train)
    write_manifest(args.test_output, test)
    print(json.dumps(validate_no_leakage(train, test), indent=2))


if __name__ == "__main__":
    main()
