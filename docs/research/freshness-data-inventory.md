# FridgeFriend Freshness Data Inventory

**Checked:** 20 December 2026  
**App classes:** Apple, Banana, Carrot, Cucumber, Grape, Onion, Orange, Potato, Tomato  
**Purpose:** identify existing public data for an image-based visible-condition baseline and record what still needs to be collected.

## Current collection result

The source search found public or reported freshness/quality data for all nine foods, but none is a ready-to-train, consistently labeled nine-food set. The strongest broad sources cover seven or eight foods and mix label rules, capture setups, and specimen provenance. Onion has small controlled RGB sources and a larger health-status collection, but those labels do not cleanly match consumer-visible freshness. The public records below have not been downloaded or archive-audited; this is a source and metadata collection pass, not a validated training corpus.

## Candidate sources

| Source | Reported contents | App-class coverage | Label / collection concerns | Decision |
|---|---|---|---|---|
| [Fruit and Vegetables dataset, Kaggle](https://www.kaggle.com/datasets/muhriddinmuxiddinov/fruits-and-vegetables-dataset) | About 12,000 RGB images; 10 foods; fresh/rotten folders; roughly 600 images per food-state class | Apple, banana, carrot, cucumber, orange, potato, tomato (7/9) | Paper says source images were mixed from web search, Kaggle, Fruit360, and mobile photos. Kaggle license needs confirmation from the current dataset page. Physical-item IDs and split independence are not established in the paper. | Candidate for baseline after license and duplicate audit. |
| [Fresh and Rotten Fruits, Mendeley](https://data.mendeley.com/datasets/bdd69gyhv8/1) | 3,200 original images; 200 per each fresh/rotten class for 8 fruit types; 12,335 augmented copies also supplied; CC BY 4.0 | Apple, banana, grape, orange (4/9) | Expert-assisted labels; source says shop and field collection. Use originals only for independent evaluation; augmented copies must stay with their source image. | Useful supplement, especially grape; don't count augmented copies as new specimens. |
| [Freshness44, paper + constituent data](https://www.mdpi.com/1424-8220/25/19/5955) | 53,616 merged images, 22 produce names, binary fresh/rotten after excluding mild/mixed images | Apple, banana, carrot, cucumber, grape, orange, potato, tomato (8/9; `Grape` and `Grapes` appear as separate rows) | Merges five sources, including YouTube frame extraction and web/image sources. Authors report random 60/20/20 partitions, not specimen/source-group partitions. The very high reported test score is therefore not enough to establish performance on unseen food items. Label sources differ. | Don't use reported score as deployment evidence. Audit and group by original source/item before training. |
| [FruitVeg Freshness, 2022 paper](https://www.techscience.com/cmc/v71n3/46502/html) | 60,059 images; 11 foods; three visual categories (pure-fresh, medium-fresh, rotten) | Apple, banana, cucumber, orange, potato, tomato (6/9) | Handheld camera plus internet sources; mixed backgrounds and lighting; paper describes manual annotation. Labels do not map directly to the other binary datasets. | Candidate for pretraining/robustness experiments after class and source audit. |
| [FruitLife, Zenodo](https://doi.org/10.5281/zenodo.24983314) | 1,780 timestamped photos of 48 physical specimens across 8 species, photographed three times daily under three storage conditions | Apple, banana, grape, tomato (4/9) | Longitudinal and item-linked, but very few specimens per species and conditions. Newly deposited; verify record, label protocol, files, and license. | Small exploratory sequence baseline only. |
| [Onion shelf-life RGB, Hugging Face dataset card](https://huggingface.co/datasets/jf-floresriera/agrocomputation_227) | 788 RGB images; classes represent 2, 6, 10, and 14 days after harvest; controlled post-harvest acquisition | Onion | Days after harvest are not equivalent to remaining shelf life. The dataset card reports 3.65 GB for 788 rows, which needs file/metadata inspection before any download. Listed license is Artistic-2.0; check source attribution and intended use. | Possible exploratory stage data, not a user-facing freshness label. |
| [Red/white onion bulb and leaf images, Zenodo](https://zenodo.org/records/20254934) | 16,300 images collected in Pune markets; red/white varieties; bulbs/leaves; healthy/unhealthy labels; CC BY 4.0 | Onion | Health status, image arrangement, and leaf condition may not mean bulb freshness. At 1.6 GB, inspect metadata and class definitions before acquisition. | Candidate only for bulb-health/visible-defect pretraining after review. |
| [Onion freshness grading study](https://www.espublisher.com/uploads/article_pdf/faf2504.pdf) | Paper reports 1,200 onion images in Good/Average/Poor/Rotten grades (300 each) | Onion | Paper reports only 50 test images per grade; linked public image archive was not confirmed during this pass. | Don't assume data is downloadable until source and rights are confirmed. |
| [AgriFreshNET, Mendeley](https://data.mendeley.com/datasets/42m5tb7yv9/1) | Dataset page reports 14,500 images, 24 labels, three stages and approximate post-harvest shelf-life ranges | Banana, cucumber, orange, tomato (4/9 in the [processed release class list](https://www.ijirtm.com/UploadContaint/finalPaper/IJIRTM-10-06-6001202617.pdf#page=4)) | Dataset card advertises eight foods, which does not match the app. A 2026 audit of a processed release found augmented files and cross-label duplicate conflicts; 5,183 images remained after exclusions. | Not a clean starting corpus until the exact release and source groups are audited. |

## Class coverage matrix

`●` = source reports a class with a freshness/quality label. `◐` = only a stage/time/health proxy or a small longitudinal source. A mark does not mean the source is validated.

| App food | 12k Fresh/Rotten | Freshness44 | FruitVeg Freshness | FruitLife | Onion-specific sources |
|---|:---:|:---:|:---:|:---:|:---:|
| Apple | ● | ● | ● | ◐ | — |
| Banana | ● | ● | ● | ◐ | — |
| Carrot | ● | ● | — | — | — |
| Cucumber | ● | ● | ● | — | — |
| Grape | — | ● | — | ◐ | — |
| Onion | — | — | — | — | ◐ |
| Orange | ● | ● | ● | — | — |
| Potato | ● | ● | — | — | — |
| Tomato | ● | ● | ● | ◐ | — |

The dedicated 2022 grape data also has 200 original images per fresh/rotten class and CC BY 4.0. It is listed separately in the candidate-source table above.

## Data requirements for a FridgeFriend collection

### First target: visible condition

Use fruit-specific label definitions, but a shared user-facing shape such as:

- `NO_VISIBLE_DECAY`: no obvious external decay in the photographed views.
- `VISIBLE_DECAY`: visible mold, wet breakdown, active rot, or similarly defined deterioration for that food.
- `UNCERTAIN`: poor view, occlusion, ambiguous discoloration, or disagreement between raters.

Don't train `UNRIPE` as equivalent to `ROTTEN`. Ripeness and decay should be separate annotations when both apply. For onion, distinguish dry outer skin, sprouting, bruising, and soft/wet rot; for potato, distinguish sprouting/greening from rot; for grape, define whether labels refer to a berry or a bunch.

### Capture and labeling record

For each physical item, create a stable specimen ID and record:

| Field | Why it is needed |
|---|---|
| `specimen_id`, `food_class`, variety if known | Keep photos of one physical item together and record food-specific variation. |
| source/store/lot, acquisition date, estimated harvest date if known | Track where samples came from and the uncertainty in age. |
| timestamp, storage type and temperature history, time outside storage | Needed for interpreting condition and any later shelf-life target. |
| phone/camera, lighting/view, image file hash | Test capture variability and identify exact duplicates. |
| per-view photos (multiple sides; whole item and close-up for visible defects) | Reduce missed defects hidden on the other side. |
| independent raters and adjudicated condition label | Make subjective visual labels auditable. |
| optional firmness/weight/soluble-solids or lab result where food-appropriate | Ground truth for quality claims that RGB appearance cannot directly measure. |

Split train/validation/test by specimen and preferably acquisition lot/store, never by individual image. Keep repeated photos, crops, augmented descendants, and video frames from one item/source in a single partition. Preserve a locked phone-photo test set captured after the training protocol is fixed.

### Days remaining is a second dataset

To estimate days remaining, follow every item from acquisition to a written endpoint. Record daily/multi-day images and storage history, and define the endpoint separately for each produce class (for example, a food-science-approved visual/firmness threshold). A one-time web image with a `fresh` label cannot supply a days-left target. Report error in days and intervals by food class on specimen-disjoint data.

## Next action

Do not merge source archives yet. The next safe collection step is to select and acquire only sources whose license and raw-vs-augmented structure are clear, then run a source inventory (counts, duplicate/near-duplicate hashes, label consistency, and specimen grouping). In parallel, collect new tracked items for onion and ordinary phone images for all nine classes. No image archive was downloaded as part of this inventory pass.
