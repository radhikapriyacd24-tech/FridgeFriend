#!/usr/bin/env bash
set -euo pipefail

DATASET_DIR="${1:-/tmp/fridgefriend-fruits360}"
REPOSITORY="https://github.com/fruits-360/fruits-360-100x100.git"
DATASET_COMMIT="4a3e02797b3c954df5e694d521017fb6d0191152"

if [[ ! -d "$DATASET_DIR/.git" ]]; then
    git clone --depth 1 --filter=blob:none --sparse "$REPOSITORY" "$DATASET_DIR"
fi

git -C "$DATASET_DIR" fetch --depth 1 origin "$DATASET_COMMIT"
git -C "$DATASET_DIR" checkout --detach "$DATASET_COMMIT"
cd "$DATASET_DIR"
git sparse-checkout set --no-cone \
    '/Training/Apple*/' '/Training/Banana*/' '/Training/Carrot*/' \
    '/Training/Cucumber*/' '/Training/Grape*/' '/Training/Onion*/' \
    '/Training/Orange*/' '/Training/Potato*/' '/Training/Tomato*/' \
    '/Test/Apple*/' '/Test/Banana*/' '/Test/Carrot*/' \
    '/Test/Cucumber*/' '/Test/Grape*/' '/Test/Onion*/' \
    '/Test/Orange*/' '/Test/Potato*/' '/Test/Tomato*/' \
    '/README.md' '/LICENSE'

printf 'Fruits-360 nine-class dataset ready at %s\n' "$DATASET_DIR"
