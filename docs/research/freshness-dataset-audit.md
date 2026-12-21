# Freshness dataset audit and collection protocol

**Checked:** 21 December 2026  
**Target classes:** Apple, Banana, Carrot, Cucumber, Grape, Onion, Orange, Potato, Tomato  
**Scope:** public image datasets and a proposed acquisition protocol for a phone-photo freshness feature. No dataset archive was downloaded or inspected in this pass.

## Decision in brief

There is no verified, specimen-disjoint, consumer-phone dataset covering all nine foods with a common, defensible freshness target. Public corpora are useful for warm-starting a visual condition model, but their image totals are not counts of independent pieces of produce and their labels mean different things: fresh/rotten, pure-fresh/medium/rotten, days after harvest, or healthy/defective. None supports a trustworthy estimate of “days left” from one image.

Build the product around a modest claim first: **visible condition of one identified item**, with a class-specific condition assessment and an explicit “uncertain / retake” outcome. Collect item-linked, multi-view phone images and labels grounded in a written rubric. Keep days-to-unusable as a separate longitudinal target requiring follow-up of each specimen under recorded storage conditions.

## Public dataset audit

| Source | Reported label taxonomy and counts | Relevant coverage | Provenance, capture, rights | What it can and cannot establish |
|---|---|---|---|---|
| [Freshness44 paper and Kaggle release](https://www.mdpi.com/1424-8220/25/19/5955) / [release cited by paper](https://www.kaggle.com/datasets/siavash93/freshness44) | Paper merges five datasets into 53,616 images; labels are binary fresh/rotten. Per-class counts (fresh/rotten): apple 3,468/4,263; banana 3,513/3,605; carrot 605/507; cucumber 833/692; grape 227/288 plus “Grapes” 200/200; orange 3,164/3,443; potato 602/562; tomato 1,905/2,504. Onion is absent. | 8/9. Merge `Grape` and `Grapes` only after checking source provenance. | Mixed resolution 144×122 to 8000×6000 and five source datasets; source image conditions vary. The paper says MD5 duplicates were removed, but its evaluation uses random image splits, not specimen, seller, source, or acquisition-batch splits. The release is on Kaggle; verify its current license and file-level provenance before reuse. | Largest breadth candidate. The 99.6% reported freshness accuracy is an in-distribution random-split result and not evidence of phone deployment performance. Paper authors explicitly identify intermediate-quality cases and mixed fresh/rotten scenes as limitations. Use as exploratory training material only after source-level audit; do not treat file count as independent sample size. |
| [Fresh and Rotten Fruits, Mendeley Data](https://data.mendeley.com/datasets/bdd69gyhv8/1), [paper](https://pmc.ncbi.nlm.nih.gov/articles/PMC9469664/) | 3,200 original images; 16 labels: fresh and rotten for apple, banana, orange, grape, guava, jujube, pomegranate, strawberry. 200 originals per binary class. Authors additionally provide 12,335 augmented images (rotation, flip, zoom, shear). | Apple, banana, grape, orange (4/9). | Authors say original images were collected at fruit shops and real fields in March 2022; labels were made with an agricultural domain specialist. Paper is CC BY 4.0. | Good source diversity supplement and explicit grape support. It does not give physical specimen IDs in the record; all augmented descendants must remain tied to their original and out of validation/test. Label semantics/rater protocol need confirmation before combining with another corpus. |
| [Fruits and Vegetables dataset (Kaggle)](https://www.kaggle.com/datasets/muhriddinmuxiddinov/fruits-and-vegetables-dataset) and the [Freshness44 paper’s dataset description](https://www.mdpi.com/1424-8220/25/19/5955) | Reported 12,000 images, 10 foods, folder labels fresh/rotten, approximately 500–600 per food-state pair. The app foods represented are apple, banana, carrot, cucumber, orange, potato, tomato; the other foods are bell pepper, mango, strawberry. | 7/9. | The related paper describes a mix of web searches, Kaggle/Fruit360 material, and mobile images. Kaggle page must be checked directly for current license and original-source details. Per-item IDs and independent capture groups are not established in the published description. | Candidate for visual pretraining or baseline comparison after license, duplicate, and source review. Folder names alone do not make labels comparable or prove independent specimens. |
| [FruitVeg Freshness paper](https://www.techscience.com/cmc/v71n3/46502/html) | About 60,000 images of 11 foods; `pure-fresh`, `medium-fresh`, `rotten`. Paper describes recognition followed by freshness categorization, handheld cameras, and public release. | Reported overlap: apple, banana, cucumber, orange, potato, tomato (6/9). | Handheld camera and internet images; varied background/lighting. Public article does not establish specimen-level IDs or a split grouped by physical item/source. Confirm dataset URL, license, exact counts/class names, and file provenance before obtaining. | Useful for exploring an intermediate visual state. Its `medium-fresh` category is not automatically a calibrated ripeness, safety, or remaining-life label. The published architecture/results do not establish robustness on unseen household phone captures. |
| [FruitLife record](https://doi.org/10.5281/zenodo.23859086), [NLM catalog metadata](https://datasetcatalog.nlm.nih.gov/dataset?q=0003467593) | 1,780 timestamped images tracking 48 physical specimens across eight species; images three times per day through advanced spoilage. Paper/release includes time and stage progression. | Apple, banana, grape(s), tomato (4/9). | Longitudinal photos under sun, shade, and indoor-room storage; catalog lists CC BY 4.0. This is explicitly item-linked, unlike most large web corpora. | Best methodological example for repeated-item modeling, but only 48 total items, few per food, and controlled conditions do not represent consumer phone capture. Useful for pipeline experiments, not a standalone deployment benchmark. Verify record version and stage annotation before reuse. |
| [Onion shelf-life RGB dataset card](https://huggingface.co/datasets/jf-floresriera/agrocomputation_227) | 788 rows; four classes map to 2, 6, 10, and 14 days after harvest (`DDC`). | Onion only. | Dataset card says controlled postharvest RGB image experiment; card lists Artistic-2.0. | Useful for checking whether storage-age stages are visually learnable under that setup. Days after harvest are not remaining shelf life, and no household capture evidence is given. It must not be converted into “days left.” |
| Onion Grading Dataset (Kaggle, [described by a 2026 study](https://www.espublisher.com/journals/articledetails/2504)) | Study reports 1,200 onion images, 300 each: `Good`, `Average`, `Poor`, `Rotten`. | Onion only. | The previously cited Kaggle URL no longer resolves; license and archive access are unverified. | Keep out of training until a working primary record and license are found. |
| [Fresh and defective vegetables dataset, Figshare v4](https://doi.org/10.6084/m9.figshare.30596084.v4), [Scientific Data paper](https://www.nature.com/articles/s41597-026-08167-2) | Paper reports 2,032 raw images / 4,736 annotated instances for 7 vegetables, two categories per food (`fresh`, `defective`): tomato, potato, bitter gourd, pointed gourd, onion, brinjal, capsicum. | Onion, potato, tomato (3/9). | Authors report local-market collection, natural lighting/color/background variation, manual review, removal of blur, extreme exposure, partial objects, duplicates, and corrupt files. Metadata records class, resolution, and device. | Promising recent real-market complement, particularly onion. It is primarily a detection/defect dataset; “defective” may mean visible damage rather than spoilage/freshness. The paper describes an image-level 80/20 split; verify specimen independence and license in the Figshare record. |
| [Bad Onion dataset, Harvard Dataverse](https://doi.org/10.7910/DVN/HAUXLC) | Open image dataset of bad onions for visual machine grading; exact count/taxonomy should be read from the repository before use. | Onion only. | Dataset record is the authoritative source for files and rights. | Candidate for onion defects only once its annotation terms and specimen grouping have been examined. “Bad” is not a sufficient operational label definition by itself. |

### Class coverage summary

| Food | Public evidence found | Most useful role |
|---|---|---|
| Apple | Freshness44; Mendeley fresh/rotten; FruitVeg; FruitLife | Broad baseline plus small longitudinal sequence source |
| Banana | Freshness44; Mendeley; FruitVeg; FruitLife | Broad baseline plus small longitudinal sequence source |
| Carrot | Freshness44; mixed web/mobile folder corpus | No strong item-linked public longitudinal source found |
| Cucumber | Freshness44; FruitVeg | Public visual-stage/condition pretraining |
| Grape | Freshness44 (`Grape` and `Grapes` rows); Mendeley; FruitLife | Merge taxonomy carefully; small longitudinal source |
| Onion | Onion shelf-life RGB; Onion Grading; onion defect/market sources | Multiple proxies exist, but their label definitions differ; collect app-specific images |
| Orange | Freshness44; Mendeley; FruitVeg | Public visual-condition pretraining |
| Potato | Freshness44; mixed web/mobile folder corpus; vegetable defect source | Separate greening/sprouting/physical defect from decay in labels |
| Tomato | Freshness44; FruitVeg; FruitLife; vegetable defect source | Broad baseline plus small longitudinal source |

## What the target should mean

“Freshness” must be made operational before model selection. A one-photo model can estimate **visible condition**. It cannot infer unseen surfaces, smell, internal tissue state, microbial safety, storage history, or exact remaining life. `Unripe`, `ripe`, and `overripe` are ripeness/quality states, not synonyms for `fresh` and `rotten`.

Recommended first user output:

- food identity plus confidence / `not sure which food`;
- visible condition: `looks okay`, `visible deterioration`, or `uncertain—retake/check manually`;
- class-specific observed cues and calibrated confidence, with no food-safety guarantee;
- request more views or manual inspection when the item is occluded, mixed, too small, blurry, or ambiguous.

Internally use a shared outcome vocabulary, but annotate food-specific evidence. Do not force all foods through the same hand-crafted cues or one shared threshold. Candidate annotation facets include:

| Food | Record as separate visual attributes (examples to ratify with a produce/food-quality expert) |
|---|---|
| Apple | bruising, puncture, shriveling, soft/wet rot, mold; distinguish natural lenticels and cultivar color |
| Banana | green/yellow/brown ripeness, bruising, stem condition, wet/soft breakdown, mold; browning alone is not rot |
| Carrot | wilting/shriveling, cracks, discoloration, wet/soft rot, mold; dirt and cut tops are capture confounders |
| Cucumber | shriveling/wilting, yellowing, soft/wet patches, mold; wax, cultivar, and surface moisture matter |
| Grape | annotate bunch and berries, berry shrivel, stem browning/drying, leaking, mold; specify whether output is bunch-level and how mixed berries are summarized |
| Onion | dry skin vs wet/soft rot, mold, sprout, bruising, neck/root state; sprouting is not itself rot |
| Orange | mold, soft/wet breakdown, shriveling, rind damage; rind color is cultivar/ripeness-dependent |
| Potato | green skin, sprouts, shrivel, bruises, wet/dry rot, mold; greening/sprouting are distinct from visible spoilage |
| Tomato | ripeness/color, bruising, cracking, shrivel, soft/wet rot, mold; green/yellow is not necessarily stale |

These are candidate facets, not a final biological grading standard. Have a qualified produce/food-quality reviewer ratify thresholds and whether a cue changes the user-facing visible-condition class.

## Collection plan: reliable visible-condition model

### 1. Freeze the label protocol first

Create a rubric per food with photo examples and operational thresholds. Have at least two trained annotators independently rate each item/view for: food class, visible condition (three outcomes above), each relevant attribute, confidence/visibility, and whether the photographed surfaces are sufficient. Capture disagreements and adjudicate them; preserve individual ratings rather than overwriting them. Avoid using seller folder labels as ground truth without review.

A photo is not an item. Assign each physical specimen an immutable `specimen_id`; assign lot/purchase/store identifiers and link all views, repeats, crops, burst frames, and augmentations to that specimen. Store condition annotations at both specimen and view level because a defect may only be visible from one side.

### 2. Sampling design

Collect every class across multiple cultivars/sizes where available, vendors/markets, harvest or purchase lots, and dates. Include ordinary examples and borderline examples; deliberately oversample confusing natural variation (color, dirt, wax, labels, bruising, sprouting, mixed states). For grapes define berry-vs-bunch as the unit before counting. Record acquisition and image counts separately. Do not manufacture an apparently large dataset from many frames of a few pieces.

Set sample size from a pilot and a desired confidence interval for per-class recall/false-negative rate; do not claim an arbitrary image count makes the model strong. A useful first milestone is a balanced pilot of independent specimens in every food × condition cell, followed by expansion based on observed uncertainty and class-wise errors.

### 3. Item-linked imaging protocol

For each specimen, collect:

- an in-app user-style overview (whole item, variable household background, normal room lighting, ordinary phone distance);
- 4–6 side views around the object plus top/stem/root ends where applicable;
- a close-up of any suspected defect, linked to the same specimen;
- at least two different phone models and several rooms/lighting situations;
- orientation metadata and an explicit record of whether camera orientation was normalized; preserve original and normalized files;
- time, device, flash/zoom, distance or approximate scale, storage type/temperature if known, time outside storage, food variety/source/lot, and image hash.

Do not stage only centered objects on a clean background. Also retain realistic negatives: empty scenes, hands, packages, multiple foods, cut produce, severe blur, and occlusion for abstention/localization testing. The product may ask the user to reframe a single item if the intended label is per item.

### 4. Longitudinal shelf-life arm (only if days remaining is a goal)

Acquire independent specimens by lot and record storage condition continuously or at scheduled intervals. Photograph the same labeled specimen at regular intervals from purchase through a **predefined, food-specific endpoint**. Define that endpoint with food-quality expertise and a documented combination of visual state and suitable reference measurements; record the observation interval so the target is interval-censored rather than pretending exact failure time is known. For relevant foods, reference measures may include firmness, mass loss, soluble solids/acidity, or other food-specific tests. Record storage temperature/humidity and interruptions.

Store both ordinal state and time-to-endpoint labels. A shelf-life predictor must be evaluated under the same stated storage scenario and report class-specific absolute error/calibration/uncertainty. It cannot promise household-specific days remaining when future storage is unknown. Images with only `fresh`/`rotten` labels cannot provide a time-to-event target.

### 5. Leakage-proof splits and benchmark

Before training, group exact and near duplicates, video frames, crops, augmentation descendants, repeated views, and same-specimen visits. Partition by physical specimen, then hold out acquisition lot/vendor/date and phone/household as challenge domains. Never randomly split images of one specimen across train and test. Keep a locked prospective phone-photo set collected after rubric and model choices are fixed.

Report per-food confusion matrices, macro-F1, balanced accuracy, class-wise sensitivity for visible deterioration, calibration (e.g. Brier/ECE), abstention/coverage, and uncertainty intervals bootstrapped by specimen. Show results separately for source datasets and phone domains. Compare against (a) a class-conditional simple cue baseline, (b) a single shared classifier, and (c) a class-conditioned/multi-task model. Include orientation/lighting/occlusion tests by specimen, not by augmented image. An aggregate accuracy number is not a deployment gate.

## Integration recommendation

Treat food identity and condition as related but separately scored decisions. A practical lightweight design to benchmark is one mobile visual encoder with: (1) food-class head, (2) shared visible-condition head, and (3) per-food attribute heads or class-conditioned output heads. Add an explicit quality/abstention gate for insufficient views or out-of-distribution inputs. A cascade can first locate/confirm one produce item, then evaluate its crop; compare it with the shared multi-head design on the same specimen-disjoint phone benchmark. Do not assume a transformer or any named architecture is best until it wins the target benchmark at the app's latency/size limits.

Orientation robustness needs both correct image decoding (including EXIF rotation) and training/evaluation on real arbitrary views. Rotate augmentation can help image-plane rotations, but it cannot reveal the hidden side of an apple or a grape bunch. Multi-view capture and a clear uncertainty response address that missing information directly.

## Source notes

- Freshness44 construction, counts, random split methodology, limitations, and reported scores are from the [paper](https://www.mdpi.com/1424-8220/25/19/5955), not independently reproduced here.
- Mendeley counts, labels, collection statement, expert assistance, and augmentation totals come from the [dataset record](https://data.mendeley.com/datasets/bdd69gyhv8/1) and its linked [Data in Brief paper](https://pmc.ncbi.nlm.nih.gov/articles/PMC9469664/).
- Public-source availability is not equivalent to permission for redistribution or commercial use. Check each current repository license and underlying source restrictions before training or shipping derived weights.
