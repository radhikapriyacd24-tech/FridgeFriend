import unittest
from pathlib import Path

from freshness_dataset import (
    ImageRecord,
    read_manifest,
    require_source_disjoint,
    scan_source,
    source_holdout,
    stratified_group_split,
    joint_label_index,
    validate_no_leakage,
    write_manifest,
)


class FreshnessDatasetTests(unittest.TestCase):
    def record(self, filename: str, source: str, digest: str, item: str = "") -> ImageRecord:
        return ImageRecord(
            image_path=Path(filename),
            source_id=source,
            source_version="v1",
            license="CC BY 4.0",
            raw_label="fresh apple",
            food_class="Apple",
            condition_label="fresh",
            sha256=digest,
            physical_item_id=item,
        )

    def test_holdout_keeps_entire_source_out_of_training(self) -> None:
        records = [
            self.record("a.jpg", "source_a", "a"),
            self.record("b.jpg", "source_b", "b"),
            self.record("c.jpg", "source_b", "c"),
        ]

        train, test = source_holdout(records, "source_b")

        self.assertEqual({record.source_id for record in train}, {"source_a"})
        self.assertEqual({record.source_id for record in test}, {"source_b"})
        validate_no_leakage(train, test)

    def test_holdout_rejects_unknown_source(self) -> None:
        records = [self.record("a.jpg", "source_a", "a")]
        with self.assertRaisesRegex(ValueError, "not present"):
            source_holdout(records, "missing")

    def test_validation_rejects_duplicate_content_across_splits(self) -> None:
        train = [self.record("train.jpg", "source_a", "same-bytes")]
        test = [self.record("test.jpg", "source_b", "same-bytes")]
        with self.assertRaisesRegex(ValueError, "duplicate image content"):
            validate_no_leakage(train, test)

    def test_validation_rejects_duplicate_content_within_a_split(self) -> None:
        train = [
            self.record("one.jpg", "source_a", "same-bytes"),
            self.record("copy.jpg", "source_a", "same-bytes"),
        ]
        with self.assertRaisesRegex(ValueError, "duplicate image content"):
            validate_no_leakage(train, [])

    def test_validation_rejects_physical_item_crossing_splits(self) -> None:
        train = [self.record("front.jpg", "source_a", "front", "item-7")]
        test = [self.record("back.jpg", "source_a", "back", "item-7")]
        with self.assertRaisesRegex(ValueError, "physical item"):
            validate_no_leakage(train, test)

    def test_public_label_mapping_is_explicit_and_fails_closed(self) -> None:
        from freshness_dataset import map_public_label

        mapping = {"fresh apple": {"food_class": "Apple", "condition_label": "fresh"}}
        self.assertEqual(map_public_label("fresh apple", mapping), ("Apple", "fresh"))
        with self.assertRaisesRegex(ValueError, "not explicitly mapped"):
            map_public_label("rotten apple", mapping)

    def test_joint_label_index_is_stable_per_food_and_condition(self) -> None:
        foods = ["Apple", "Banana"]
        self.assertEqual(joint_label_index("Apple", "fresh", foods), 0)
        self.assertEqual(joint_label_index("Apple", "rotten", foods), 1)
        self.assertEqual(joint_label_index("Banana", "fresh", foods), 2)
        self.assertEqual(joint_label_index("Banana", "rotten", foods), 3)
        with self.assertRaisesRegex(ValueError, "Unsupported condition"):
            joint_label_index("Apple", "mild", foods)

    def test_training_partitions_must_be_source_disjoint(self) -> None:
        train = [self.record("a.jpg", "same-source", "a")]
        validation = [self.record("b.jpg", "same-source", "b")]
        test = [self.record("c.jpg", "held-out", "c")]
        with self.assertRaisesRegex(ValueError, "Source leakage"):
            require_source_disjoint(train, validation, test)

    def test_near_duplicate_group_is_kept_in_one_split(self) -> None:
        records = [
            self.record("a.jpg", "archive", "hash-a"),
            self.record("b.jpg", "archive", "hash-b"),
            self.record("c.jpg", "archive", "hash-c"),
            self.record("d.jpg", "archive", "hash-d"),
            self.record("e.jpg", "archive", "hash-e"),
            self.record("f.jpg", "archive", "hash-f"),
        ]
        groups = {str(record.image_path): f"g{index // 2}" for index, record in enumerate(records)}

        train, validation, test, quarantined = stratified_group_split(
            records, groups, validation_fraction=1 / 3, test_fraction=1 / 3
        )

        self.assertFalse(quarantined)
        split_by_group = {}
        for split_name, split in (("train", train), ("validation", validation), ("test", test)):
            for record in split:
                group = groups[str(record.image_path)]
                split_by_group.setdefault(group, set()).add(split_name)
        self.assertTrue(all(len(names) == 1 for names in split_by_group.values()))
        self.assertEqual(set(split_by_group), {"g0", "g1", "g2"})

    def test_duplicate_group_with_conflicting_labels_is_quarantined(self) -> None:
        records = [
            self.record("a.jpg", "archive", "a"),
            self.record("b.jpg", "archive", "b"),
            self.record("c.jpg", "archive", "c"),
            self.record("d.jpg", "archive", "d"),
            self.record("e.jpg", "archive", "e"),
            self.record("f.jpg", "archive", "f"),
            self.record("g.jpg", "archive", "g"),
            self.record("h.jpg", "archive", "h"),
            self.record("i.jpg", "archive", "i"),
        ]
        records[1] = ImageRecord(**{**records[1].__dict__, "condition_label": "rotten"})
        groups = {str(record.image_path): f"g{index}" for index, record in enumerate(records)}
        groups[str(records[0].image_path)] = groups[str(records[1].image_path)] = "collision"

        train, validation, test, quarantined = stratified_group_split(records, groups)

        self.assertEqual({record.image_path for record in quarantined}, {records[0].image_path, records[1].image_path})
        kept = train + validation + test
        self.assertNotIn(records[0], kept)
        self.assertNotIn(records[1], kept)

    def test_scan_records_provenance_raw_label_and_content_hash(self) -> None:
        import hashlib
        import tempfile

        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary) / "raw"
            folder = root / "Fresh Apple"
            folder.mkdir(parents=True)
            image = folder / "one.jpg"
            image.write_bytes(b"public image bytes")

            records = scan_source(
                root,
                source_id="licensed-source",
                source_version="1",
                license_name="CC BY 4.0",
                source_url="https://example.test/source",
                label_map={
                    "Fresh Apple": {
                        "food_class": "Apple",
                        "condition_label": "fresh",
                    }
                },
            )

            self.assertEqual(len(records), 1)
            self.assertEqual(records[0].raw_label, "Fresh Apple")
            self.assertEqual(records[0].food_class, "Apple")
            self.assertEqual(records[0].condition_label, "fresh")
            self.assertEqual(records[0].sha256, hashlib.sha256(image.read_bytes()).hexdigest())

    def test_scan_fails_if_any_image_label_is_unmapped(self) -> None:
        import tempfile

        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary) / "raw"
            folder = root / "Fresh Apple"
            folder.mkdir(parents=True)
            (folder / "one.jpg").write_bytes(b"image")
            with self.assertRaisesRegex(ValueError, "outside explicit label mappings"):
                scan_source(
                    root,
                    source_id="source",
                    source_version="1",
                    license_name="CC BY 4.0",
                    source_url="https://example.test/source",
                    label_map={},
                )

    def test_manifest_round_trip_keeps_provenance(self) -> None:
        import tempfile

        record = self.record("/tmp/apple.jpg", "source_a", "digest")
        with tempfile.TemporaryDirectory() as temporary:
            manifest = Path(temporary) / "manifest.csv"
            write_manifest(manifest, [record])
            self.assertEqual(read_manifest(manifest), [record])


if __name__ == "__main__":
    unittest.main()
