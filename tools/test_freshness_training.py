#!/usr/bin/env python3
"""Focused tests for data quality gates in the training pipeline."""

from pathlib import Path
import tempfile
import unittest

import tensorflow as tf

from freshness_dataset import ImageRecord
from train_freshness_model import audit_decodeability, perceptual_hashes, perceptual_group_ids


def record(path: Path) -> ImageRecord:
    return ImageRecord(
        image_path=path,
        source_id="fixture",
        source_version="1",
        license="CC0",
        raw_label="Apple_Fresh",
        food_class="Apple",
        condition_label="fresh",
        sha256="fixture",
    )


class DecodeabilityTests(unittest.TestCase):
    def test_accepts_tensorflow_supported_png(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "supported.png"
            path.write_bytes(tf.io.encode_png(tf.zeros((8, 8, 3), dtype=tf.uint8)).numpy())
            accepted, rejected = audit_decodeability([record(path)])
            self.assertEqual([item.image_path for item in accepted], [path])
            self.assertEqual(rejected, [])

    def test_quarantines_corrupt_file_and_keeps_reason(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "corrupt.jpg"
            path.write_bytes(b"not an image")
            accepted, rejected = audit_decodeability([record(path)])
            self.assertEqual(accepted, [])
            self.assertIn("TensorFlow decode_image rejected", rejected[0][1])

    def test_rotation_invariant_dct_hash_groups_rotated_image(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            base = tf.zeros((32, 32, 3), dtype=tf.uint8)
            base = tf.tensor_scatter_nd_update(
                base,
                [[4, 5, 0], [5, 6, 1], [12, 19, 2], [20, 8, 0]],
                [255, 255, 255, 255],
            )
            rotated = tf.image.rot90(base)
            paths = []
            for name, image in (("base", base), ("rotated", rotated)):
                path = Path(temp) / f"{name}.png"
                path.write_bytes(tf.io.encode_png(image).numpy())
                paths.append(path)
            hashes = perceptual_hashes([record(path) for path in paths])
            groups = perceptual_group_ids(hashes, maximum_distance=8)
            self.assertEqual(groups[0], groups[1])


if __name__ == "__main__":
    unittest.main()
