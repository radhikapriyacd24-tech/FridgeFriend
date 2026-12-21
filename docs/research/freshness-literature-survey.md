# Image-Based Produce Freshness: Literature Survey

**Survey date:** 20 December 2026  
**Scope:** Image-based maturity/ripeness, visible freshness/spoilage, and remaining shelf life for FridgeFriend's current classes: Apple, Banana, Carrot, Cucumber, Grape, Onion, Orange, Potato, Tomato.

## Executive summary

Research supports image-based ripeness and visible-condition classification for constrained produce categories. Smartphone RGB inference has been demonstrated. Public data descriptions now exist for all nine app classes, but the onion sources are small, controlled, or use labels that do not directly match consumer-visible freshness. No single audited dataset cleanly covers all nine app classes with consistent labels and independent specimens.

The high accuracy numbers in papers are benchmark results and are not evidence of reliable consumer advice across stores, phone cameras, varieties, storage histories, and food items. Most broad datasets use visual labels (often binary fresh/rotten), mix scraped images with captured photos, or augment images. A public dataset with many images is not necessarily a large dataset of independent physical specimens.

Estimating **days remaining** is a different, harder target from detecting visible decay. It requires a defined endpoint and observations over time. Existing avocado work shows this can be modeled for one cultivar under specified storage groups, but the study authors explicitly call for data from more sources and storage conditions before generalization.

**Practical implication:** public data can seed a baseline across the nine classes, but collect new, specimen-tracked data across all nine and prioritize onion, where existing labels are least comparable. Keep days-remaining estimates out of the user-facing product until an independent, item-level evaluation supports them.

**Data-source follow-up:** the collection inventory found reported data for onion too, though it does not resolve the need for a consistent, audited nine-class corpus. See [freshness-data-inventory.md](freshness-data-inventory.md) for class-by-class sources, label caveats, and the proposed capture schema.

## Tasks the app should keep distinct

| Task | Possible output | What labels/data it needs |
|---|---|---|
| Produce identity | Apple, carrot, etc. | Food-type labels; this is what the current app model does. |
| Ripeness/maturity | Unripe / ripe / overripe (where meaningful) | Fruit-specific maturity stages; the categories differ by produce. |
| Visible condition | Looks okay / visible deterioration / uncertain | A consistent visual rubric, ideally with expert adjudication. This does not establish internal condition or food safety. |
| Remaining shelf life | Estimated interval or days to a stated endpoint | Longitudinal item identity, images, a defined endpoint, and storage context. |

“Freshness” is not a single universal label. For cucumber, a recent RGB study used relative water content (RWC) thresholds as its four-class target, giving a measurable reference rather than treating “fresh” as self-evident. The target was still cucumber-specific and used standardized imaging. [Cucumber study (2026)](https://www.mdpi.com/2311-7524/12/3/357)

## Relevant studies and datasets

### Broad multi-produce RGB datasets

- **FruitVeg Freshness (2022):** 60,059 images, 11 produce types, and three manually assigned categories (pure-fresh, medium-fresh, rotten). The types include apple, banana, cucumber, orange, potato, and tomato, but not carrot, grape, or onion. Images came from handheld cameras and internet sources, with mixed lighting/backgrounds; annotation was manual. The paper reports 82% VGG-16 and 84% YOLO accuracy, and an overall F1 of 85% for YOLO. It also describes banana confusion with cucumber/chili. This is useful as a broad baseline, but the paper does not establish a calibrated remaining-life target or an independent home-use test. [Paper and dataset details](https://www.techscience.com/cmc/v71n3/46502/html)
- **Freshness44 (2025 paper):** combines five public datasets into 53,616 images for 22 produce types and trains a fresh-versus-rotten model. The component datasets include carrot, cucumber, potato, tomato, apple, banana, orange, and grape. It excludes “mild” images from one source to force a binary target. The paper reports around 99.6% freshness accuracy on its random test partition, but lists key limits: no mixed fresh/rotten instances, no localization, edge latency, weak coverage of real-world occlusion/environment conditions, and no intermediate state. The result should not be read as 99.6% accuracy on unseen grocery items or household photos. Since source datasets include repeated daily photos/video frames, the data should be audited for physical-item or sequence leakage before reuse; the described random image split is not documented as specimen-disjoint. [Paper, constituent datasets, and limits](https://www.mdpi.com/1424-8220/25/19/5955); [public Freshness44 dataset](https://www.kaggle.com/datasets/siavash93/freshness44)
- **Fruit and Vegetables dataset:** the Freshness44 paper describes about 12,000 fresh/rotten images for apple, banana, orange, potato, cucumber, carrot, and tomato, sourced from Google Images, Bing, Kaggle, and Fruit360. It provides coverage for seven app classes but has no grape or onion. Scraped labels/provenance and sample independence require auditing. [Dataset page](https://www.kaggle.com/datasets/muhriddinmuxiddinov/fruits-and-vegetables-dataset)
- **FruitQ (2024):** 9,421 images, extracted from YouTube videos and manually labeled Fresh/Mild/Rotten. It covers banana, cucumber, grape, and tomato among 11 types. Video-derived adjacent frames can be highly similar, so a safe split should group by source video/specimen. [Paper DOI](https://doi.org/10.1007/s11042-023-17036-0) and [Freshness44 paper's summary](https://www.mdpi.com/1424-8220/25/19/5955)
- **FruitLife (2026):** see the longitudinal section below; it includes apple, banana, grape, and tomato.
- **Onion sources (2026):** public records include a 788-image controlled post-harvest RGB sequence with four labels at 2, 6, 10, and 14 days after harvest, plus a 16,300-image red/white onion bulb-and-leaf collection labeled healthy/unhealthy. The first is useful for exploratory storage-stage work, not direct consumer freshness labels; the second's health labels are not equivalent to ripeness or remaining shelf life. These records have not been independently audited or downloaded in this survey. [Onion shelf-life dataset card](https://huggingface.co/datasets/jf-floresriera/agrocomputation_227); [onion bulbs and leaves dataset](https://zenodo.org/records/20254934)
- **AgriFreshNET (2026):** the Mendeley description advertises 14,500 images, three conditions, and shelf-life annotations, but its reported eight produce types (banana, orange, pineapple, tomato, eggplant, cucumber, papaya, bitter melon) cover only four app classes. A later audit of a processed release found offline-augmented files and cross-label duplicate conflicts, leaving 5,183 eligible original images after exclusions. Treat the original release as requiring a provenance/duplicate audit before training. [Dataset record](https://data.mendeley.com/datasets/42m5tb7yv9/1); [2026 audit](https://pmc.ncbi.nlm.nih.gov/articles/PMC13858364/)

These sources collectively report data for all nine app classes, but their labels are not interchangeable. In particular, `medium-fresh`, `mild`, `stale`, `rotten`, `healthy/unhealthy`, and days-after-harvest are not a shared standard. The onion sources need special scrutiny, and no public source located in this pass provides a validated, consumer-ready onion days-left target.

### Longitudinal data and days remaining

- **Hass avocado ripening dataset and study (2024):** 14,710 images from 478 individually tracked Hass avocados, photographed daily on opposite sides under three storage groups. The five ripening stages have an explicit endpoint: stage 4 marks end of shelf life and stage 5 is beyond prime. Transfer-learned AlexNet/ResNet-18 achieved 88.8% ripening-stage accuracy; average model deviation for shelf-life estimates was 0.96 days. This is the strongest example found of a time-linked visual dataset for days remaining. The study's limitations matter: one cultivar/source/harvest cohort and controlled storage groups, heterogeneous ripening, and authors call for broader sourcing/storage data to make a scalable model. Avocado is outside the current app's classes. [Study](https://www.mdpi.com/2304-8158/13/8/1150); [dataset, CC BY 4.0](https://data.mendeley.com/datasets/3xd9n945v8/1)
- **FruitLife (2026):** a recent longitudinal dataset describes 48 physical specimens across apple, apricot, banana, black plum, fig, grape, nectarine, and tomato, photographed three times daily under sun, shade, and indoor storage, with 1,780 images through advanced spoilage. It covers four app classes and could support a small exploratory sequence baseline. Forty-eight specimens across all species/storage conditions is too small to establish robust generalization. Confirm the Zenodo record, file contents, label definitions, and license before use. [Zenodo record](https://doi.org/10.5281/zenodo.24983314)
- **Tomato multimodal shelf-life study (2025):** tracked tomatoes for 14 days, measuring RGB color, weight loss, VOC/e-nose signals, temperature, humidity, and mechanical damage. Its design illustrates why time and storage data matter: shelf-life-related prediction used fused measurements rather than a lone photo. [Study](https://www.mdpi.com/2227-9040/13/7/255)

### RGB versus extra sensors

RGB phone cameras are inexpensive and can capture surface color/texture/visible defects. Their limits are hidden/internal changes and sensitivity to lighting, angle, occlusion, background, and product-specific appearance. Spectral/NIR/hyperspectral and other sensing can add information about internal quality, but require different hardware and calibration. [Computer-vision and sensing review](https://www.mdpi.com/2304-8158/15/22/4064)

A 2025 mobile imaging study reports a smartphone avocado dataset with firmness measurements as ground truth and a freshness/rotten classifier, demonstrating a viable constrained phone-camera experiment. It remains avocado-specific and does not justify transferring its labels/model to FridgeFriend's produce set. [Study](https://www.sciencedirect.com/science/article/pii/S2665927125002278)

## Coverage of FridgeFriend classes in reviewed sources

| App class | Public freshness/stage data found | Main gap |
|---|---|---|
| Apple | FruitVeg Freshness; Freshness44; several fresh/rotten sets; FruitLife longitudinal | Need specimen-linked household photos and consistent endpoints. |
| Banana | FruitVeg Freshness; Freshness44; FruitQ; FruitLife | Same; ripeness and decay need separate definitions. |
| Carrot | Freshness44 component / public mixed-source set | Mostly binary web-image labels; no longitudinal source found in this survey. |
| Cucumber | FruitVeg Freshness; Freshness44; FruitQ; 2026 RWC study | Available studies use different definitions and controlled acquisition; collect app-specific variation. |
| Grape | Freshness44 component / expert-guided fresh-rotten set; FruitQ; FruitLife | Coverage exists, but longitudinal examples are few and “freshness” varies by dataset. |
| Onion | 788 controlled post-harvest RGB images at four days-after-harvest points; separate 16,300-image red/white bulb-and-leaf collection with healthy/unhealthy labels; a paper also reports a 1,200-image four-grade onion set | These are not interchangeable freshness ground truth; verify source files, item IDs, labels, splits, and rights, then collect household photos and item-follow-up data. |
| Orange | FruitVeg Freshness; Freshness44; several fresh-rotten sets | Stronger dataset coverage, but still weak support for days remaining. |
| Potato | FruitVeg Freshness; Freshness44; mixed-source fresh-rotten set | Freshness criteria need to distinguish visual decay from sprouting/greening and storage history. |
| Tomato | FruitVeg Freshness; Freshness44; FruitQ; FruitLife; multimodal shelf-life work | Some time-series work, but definitions and storage conditions differ. |

Coverage is based on the cited literature/dataset descriptions, not a forensic audit of downloaded archives. “Dataset found” means a paper or dataset card reports the class; it does not guarantee the images, labels, licensing, or splits are adequate for deployment. Publicly reported onion counts and grades are summarized in [the onion quality study](https://www.espublisher.com/uploads/article_pdf/faf2504.pdf); its reported onion test set is 50 images per grade, so results should not be treated as deployment validation.

## Implications for FridgeFriend data collection

1. **Choose the first product promise.** A cautious “visible condition” or food-specific maturity stage is a realistic first target. Days remaining is a separate research target.
2. **Define labels separately for each food.** Do not map all food to a generic fresh/medium/rotten rubric without written criteria. Include an `uncertain/not assessable` path.
3. **Track actual specimens, not just image counts.** Assign each physical item an ID; record class/variety, source/lot, purchase/acquisition date, storage conditions and transitions, timestamp, image side/view, and label. Capture multiple phone models and ordinary backgrounds.
4. **For days remaining, follow items over time.** Record the exact event that ends shelf life for each target. Separate images by specimen/lot into train/validation/test; never randomly split near-duplicate views or time frames from the same item across partitions.
5. **Audit before training.** Verify dataset archive/license/attribution, class counts, label meaning, source provenance, duplicates/near-duplicates, repeated specimens, and train-test grouping. Do not rely on benchmark accuracy alone.
6. **Keep the app's expiry-date feature distinct.** A user-entered date estimate must not be presented as image-estimated freshness.

## Bottom line

A first visible-condition prototype can use existing public data as a starting point for all nine classes, but onion data is especially weak and the labels across sources do not line up. A credible nine-class freshness feature needs carefully labeled, specimen-linked data that includes the states users will photograph. A credible days-left feature additionally needs longitudinal follow-up, defined quality endpoints, storage context, and item-disjoint external evaluation. On-device model execution is feasible; data quality, definitions, and generalization are the research work.
