# FridgeFriend Freshness Dataset Intake Checklist

**Checked:** 21 December 2026  
**Scope:** current public records that may support the nine FridgeFriend foods.  
**Work performed:** online record and paper review only. No image archives were downloaded and no app code was changed.

## Decision summary

Start with the two Mendeley records below because the dataset pages state a reuse license and separate original images from augmented copies (for one of them). They give useful, limited coverage for Apple, Banana, Grape, Orange, Tomato. Treat them as training/analysis candidates after a manifest and duplicate audit, not as a clean benchmark. In parallel, collect original phone images for all nine foods with tracked physical specimens; onion needs special attention.

Do not acquire the large onion archives or merged Freshness44 archive yet. First inspect record metadata, exact licenses, provenance, class semantics, and grouping fields. The image archive of Red and White Onion Bulbs and Leaves is 1.6 GB; the Hugging Face onion RGB item reports 3.65 GB. Metadata-only review is cheap and should precede archive acquisition. The current record shows that the 788 onion images are labeled by days after harvest in a controlled experiment, not by consumer-visible fresh/rotten condition.

No public source located here is a clean, consistent, nine-class, specimen-disjoint household-phone dataset. Public `fresh/rotten`, `fresh/stale`, `healthy/unhealthy`, and days-after-harvest labels must not be silently merged into one target.

## Intake priority

| Priority | Candidate and primary record | App-class coverage | Access/licensing and provenance seen on record | Intake decision |
|---|---|---|---|---|
| 1 | [Fresh and Rotten Fruits Dataset for Machine-Based Evaluation of Fruit Quality, Mendeley v1](https://data.mendeley.com/datasets/bdd69gyhv8/1), DOI `10.17632/bdd69gyhv8.1` | Apple, Banana, Grape, Orange | Record says 3,200 original images collected from fruit shops and real fields, eight types / 16 fresh-rotten folders, with 12,335 derived augmentations; an agricultural domain expert helped label; license shown as CC BY 4.0. | **Acquire first, originals only for primary training/evaluation.** Keep augmented derivatives out of test and map them back to source images if used for training. The record does not report physical-item IDs, so do not assume each original is a distinct specimen. [Record details](https://data.mendeley.com/datasets/bdd69gyhv8/1) |
| 2 | [Spoiled and fresh fruit inspection dataset, Mendeley v1](https://data.mendeley.com/datasets/6ps7gtp2wg/1), DOI `10.17632/6ps7gtp2wg.1` | Banana, Orange, Tomato | Record says 2,000 images per each of eight fruits, half fresh and half non-fresh/spoiled; acquisition varied background, rotation, distance and light; license shown CC BY 4.0. | **Acquire second after verifying archive layout.** Check if “samples” are independent physical items or repeated/posed views, keep grouped copies together, and review the meaning/quality of “non-fresh.” Useful variation, but not proven independent specimens. [Record details](https://data.mendeley.com/datasets/6ps7gtp2wg/1) |
| 3 | [FruitLife longitudinal dataset, Zenodo DOI `10.5281/zenodo.23589223`](https://doi.org/10.5281/zenodo.23589223); record indexed by [NLM Dataset Catalog](https://datasetcatalog.nlm.nih.gov/dataset?q=0003443146) | Apple, Banana, Grape, Tomato | Catalog entry says CC BY 4.0; 48 tracked physical items over eight species / three storage conditions, 1,780 time-stamped images. | **Acquire for exploratory longitudinal methods only.** Follow-up frames from an item must remain in one partition. Too few items to establish class-level deployment accuracy. The older project inventory linked DOI `24983314`; current indexed primary identifier found in this check is `23589223`, so verify the live Zenodo record before acquisition/citation. |
| 4 | [Fruits and Vegetables dataset, Kaggle](https://www.kaggle.com/datasets/muhriddinmuxiddinov/fruits-and-vegetables-dataset), DOI cited by the paper `10.34740/KAGGLE/DS/2648` | Apple, Banana, Carrot, Cucumber, Orange, Potato, Tomato | Published paper says about 12,000 images and that sources include Google/Bing image searches, Kaggle, and Fruit360. Current Kaggle page could not be read for license metadata in this pass. Source-level licensing and item provenance are not resolved by “publicly accessible.” | **Hold pending clear license and provenance.** Ask uploader for license/rights and archive/source manifest; do not assume downstream permission from a paper citation. If resolved, use for pretraining only after near-duplicate and source audit, not as an independent household test. [2022 source paper](https://www.mdpi.com/1424-8220/22/21/8192) |
| 5 | [Image Dataset of Red and White Onion Bulbs and Leaves, Zenodo record 20254934](https://zenodo.org/records/20254934) | Onion | Record search result describes 16,300 images: 12,260 bulb and 4,040 leaf, from Pune markets, one Motorola phone, variety and health-status labels, serial numbering and metadata; 1.6 GB archive plus 1.3 MB metadata. The visible record evidence in this check did not establish the exact file license. | **Metadata first; archive later only if exact rights are confirmed.** Inspect the spreadsheet, bulb-vs-leaf, arrangement, health rubric and serial/group meaning before downloading the 1.6 GB archive. Healthy/unhealthy is not automatically fresh/rotten, and leaf condition is not bulb freshness. [Zenodo record](https://zenodo.org/records/20254934) |
| 6 | [Agrocomputation 227 onion shelf-life RGB, Hugging Face dataset card](https://huggingface.co/datasets/jf-floresriera/agrocomputation_227) | Onion | Card lists Artistic-2.0, 788 rows, four classes for 2/6/10/14 days after harvest, controlled postharvest setup, and 3.65 GB total files. | **Do not download yet.** First confirm original repository/record and permissions, inspect available file metadata and item identifiers. Days-after-harvest is a storage-stage proxy, not remaining days and not a consumer-grade visible-condition label. Data is large for 788 rows. [Dataset card](https://huggingface.co/datasets/jf-floresriera/agrocomputation_227) |
| 7 | [AgriFreshNET Freshness and Shelf-Life Image Dataset, Mendeley v1](https://data.mendeley.com/datasets/42m5tb7yv9/1), DOI `10.17632/42m5tb7yv9.1` | Record’s broad 24-class description includes banana, cucumber, orange, tomato; an associated processed release lists eight foods, including bitter melon, eggplant, papaya and pineapple | Record says 14,500 images, three stages, approximate post-harvest shelf-life annotations, raw and processed zip options, CC BY 4.0. Its wording says images were collected from public datasets. A 2026 paper’s processed eight-food variant reports duplicate groups crossing splits and duplicates with conflicting labels. | **Defer; audit the raw archive and lineage before use.** If taken later, use raw, not pre-split processed labels; preserve source IDs, verify rights to component images and label meanings. Exclude duplicated/conflicting groups until adjudicated. Do not treat the approximate day ranges as remaining-life ground truth. [Dataset record](https://data.mendeley.com/datasets/42m5tb7yv9/1), [processed-release integrity report](https://www.ijirtm.com/UploadContaint/finalPaper/IJIRTM-10-06-6001202617.pdf#page=4) |
| 8 | [Freshness44, Kaggle mirror](https://www.kaggle.com/datasets/siavash93/freshness44); construction paper [MDPI 2025](https://www.mdpi.com/1424-8220/25/19/5955) | Apple, Banana, Carrot, Cucumber, Grape/Grapes, Orange, Potato, Tomato | Paper merges five separately sourced datasets (53,616 images), removing “mild” and mixed-quality items to make a binary task. Current Kaggle license metadata was not readable; component datasets and source-level permissions remain relevant. Paper’s image-level 60/20/20 split is not documented as physical-specimen-disjoint. | **Do not use as the first archive or evaluation benchmark.** It may be a useful candidate for later source-specific training after checking licenses and tracing source partitions. Deduplicate `Grape` and `Grapes` class labels, recover originals/source IDs, and rebuild grouped splits. The high paper score is not evidence of household generalization. |

### Coverage snapshot

`●` means a record reports a relevant visual label; it does not mean the archive has been independently validated. `◐` means the available label is a proxy or limited longitudinal signal.

| Class | Mendeley Fresh/Rotten | Mendeley Spoiled/Fresh | Kaggle mixed 12k | Freshness44 | Onion records |
|---|:---:|:---:|:---:|:---:|:---:|
| Apple | ● | — | ● | ● | — |
| Banana | ● | ● | ● | ● | — |
| Carrot | — | — | ● | ● | — |
| Cucumber | — | — | ● | ● | — |
| Grape | ● | — | — | ● | — |
| Onion | — | — | — | — | ◐ |
| Orange | ● | ● | ● | ● | — |
| Potato | — | — | ● | ● | — |
| Tomato | — | ● | ● | ● | — |

The FruitLife item adds a small longitudinal source for Apple, Banana, Grape, and Tomato. It does not fill the other classes.

## Required checks before accepting any archive

### A. Record, rights, and chain of custody

- [ ] Save the exact record URL, DOI, version, access date, contributor names, archive filename/size, and shown license.
- [ ] Read license text and any record-specific terms; retain required attribution and citations with the data manifest.
- [ ] For scraped or merged images, confirm the dataset uploader had rights to grant the stated reuse. A paper or mirror being accessible is not enough to establish image rights.
- [ ] Preserve the original archive unmodified and its SHA-256; record each extracted file’s hash and archive path.
- [ ] Keep raw and processed archives distinct. Never overwrite source files with crops, resized files or augmentations.

### B. Provenance and grouping

- [ ] Inventory every image by class/label, dimensions, file type, archive path, EXIF, and source metadata.
- [ ] Identify physical specimen, view/side, time, video/source URL, store/lot, and device whenever present. Mark missing fields as missing; do not manufacture specimen IDs from file order.
- [ ] Compute exact and perceptual hashes; inspect near-duplicate clusters and conflicting labels manually.
- [ ] Map each transformed/augmented file to its original. Put all views, frames, crops and augment descendants of one item/source in one split.
- [ ] Mark capture domain: controlled studio, market, internet scrape, video frame, or household phone. Keep domain labels for evaluation.
- [ ] Do not use public image search retrieval to fill holes unless the original image’s source and license can be verified.

### C. Labels and target compatibility

- [ ] Store the dataset’s exact original label string; never map to `fresh` / `rotten` by folder name alone.
- [ ] Write the label definition and evidence source (expert, visual-only, days-after-harvest, health state, or unspecified).
- [ ] Keep ripeness/maturity, visible decay, internal quality, general plant health, and remaining-life targets separate.
- [ ] Quarantine `mixed`, `mild`, `semi-fresh`, unknown, and ambiguous images until an explicit mapping rubric is adjudicated.
- [ ] Audit class synonyms (`grape`/`grapes`) and same images under different names before model training.
- [ ] Never use a public dataset’s original random split as final evidence unless grouping can be proven; reconstruct splits from the provenance graph.

## Suggested acquisition sequence

1. **Download Mendeley dataset `bdd69gyhv8` first.** Keep the 3,200 originals as the primary candidate and treat augmented files as derivatives. It covers four app classes and has clear record-level CC BY 4.0 terms.
2. **Download Mendeley dataset `6ps7gtp2wg` second.** It adds Tomato and more variation for Banana/Orange. Audit rotations/background changes and specimen duplication before splitting.
3. **Request/download metadata for Onion record `20254934` before any 1.6 GB archive.** Confirm record rights; inspect bulb-only fields and specimen groups. Decide whether the health labels are useful for pretraining or only attribute recognition.
4. **Acquire FruitLife after verifying its live Zenodo DOI/version.** Keep it isolated as a longitudinal method set, group all time points by physical specimen, and do not rely on its small population for release claims.
5. **Resolve the Kaggle dataset license before any acquisition.** If allowed, audit its scraped-source lineage and use only groups whose rights and labels are adequate.
6. **Hold AgriFreshNET, Hugging Face Onion, and Freshness44 until metadata/rights/source audits are complete.** The large compressed archives and merged/processed variants have high audit cost and weaker ground-truth alignment.
7. **Start a new tracked, phone-captured collection for every class in parallel.** Public sources do not cover Onion with the right target and do not provide a shared label protocol across all nine.

This sequence maximizes clean reusable data early while avoiding wasted GPU training on unknown rights, augmented leakage, duplicate labels, or targets that do not answer the app’s question.

## Key source checks and implications

- The two Mendeley records explicitly state CC BY 4.0 on their record pages. One distinguishes its 3,200 originals from 12,335 augmentations; the other says its images were acquired with varied background, rotation, distance and lighting. These are the best clear-rights starters, though specimen independence still needs a file audit. [Fresh and Rotten Fruits](https://data.mendeley.com/datasets/bdd69gyhv8/1), [Spoiled and fresh fruit inspection](https://data.mendeley.com/datasets/6ps7gtp2wg/1)
- The Freshness44 paper says the merged set comes from five datasets, removes mixed and mild examples to force binary freshness, and uses random 60/20/20 partitions because the constituent datasets were not pre-partitioned. The study also notes limitations around intermediate quality, object localization, and edge latency. Its data size and reported accuracy do not resolve the intake/provenance issues for FridgeFriend. [Paper methods and limitations](https://www.mdpi.com/1424-8220/25/19/5955)
- AgriFreshNET’s own record declares CC BY 4.0, 14,500 images and raw/processed archives. The associated integrity-check publication says its processed eight-food variant has duplicate groups across splits and duplicate images with different labels; use only after record-level and file-level review. [Mendeley record](https://data.mendeley.com/datasets/42m5tb7yv9/1), [integrity check](https://www.ijirtm.com/UploadContaint/finalPaper/IJIRTM-10-06-6001202617.pdf#page=4)
- Zenodo states that reuse depends on the license shown in the individual record; do not assume every Zenodo item is CC BY. [Zenodo permissions guidance](https://support.zenodo.org/help/en-gb/2-content/21-can-i-get-permission-to-use-a-specific-record)

## Stop/go rule

An archive is **GO for exploratory training** only after record license, file integrity, target semantics, class mapping and duplicate/source lineage are documented. It is **not GO for validation** until independent specimen/source grouping is supported. If provenance cannot be recovered, it may be useful for pretraining or error discovery but must not be represented as an independent benchmark or as evidence of home-use performance.
