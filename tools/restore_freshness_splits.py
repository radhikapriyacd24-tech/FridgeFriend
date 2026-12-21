#!/usr/bin/env python3
"""Restore the recorded exploratory splits from Freshness44 v1 and verify file hashes."""

import argparse
import csv
import gzip
import hashlib
from pathlib import Path

from freshness_dataset import ImageRecord, load_label_map, map_public_label, write_manifest


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, required=True, help="Extracted Freshness44 directory")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    research = Path(__file__).resolve().parents[1] / "docs/research"
    mapping = load_label_map(research / "freshness44-label-map.json")
    splits: dict[str, list[ImageRecord]] = {name: [] for name in ("train", "validation", "test")}
    root = args.root.resolve()
    with gzip.open(research / "freshness44-exploratory-splits.csv.gz", "rt", newline="") as stream:
        for row in csv.DictReader(stream):
            path = (root / row["relative_path"]).resolve()
            if not path.is_relative_to(root):
                raise ValueError(f"Path outside dataset root: {path}")
            digest = hashlib.sha256(path.read_bytes()).hexdigest()
            if digest != row["sha256"]:
                raise ValueError(f"Hash mismatch: {path}")
            raw = Path(row["relative_path"]).parts[0]
            food, condition = map_public_label(raw, mapping)
            splits[row["split"]].append(ImageRecord(
                image_path=path, source_id="kaggle:siavash93/freshness44", source_version="1",
                license="CC BY-SA 4.0", source_url="https://www.kaggle.com/datasets/siavash93/freshness44",
                raw_label=raw, food_class=food, condition_label=condition, sha256=digest,
            ))
    for name, records in splits.items():
        write_manifest(args.output / f"freshness_{name}.csv", records)
        print(f"{name}: {len(records)} images")


if __name__ == "__main__":
    main()
