# Public freshness data access and audit

**Checked:** 21 December 2026  
**Constraint:** no new photos; public datasets only  
**Archive status:** no archives downloaded in this pass

## Result

The dataset records are useful for selecting training candidates, but archive access is not yet available from this environment. Public Mendeley record pages are readable, while the direct public API call for an archive manifest returned HTTP 403. The Roboflow candidate is CC BY 4.0 but current export instructions require an API key. Do not copy credential snippets from another user's public page or invent an API key. No images were used or stored.

## Candidate audit

| Dataset | Public record facts | Classes overlapping FridgeFriend | Intake decision |
|---|---|---|---|
| [Fresh and Rotten Fruits, Mendeley v1](https://data.mendeley.com/datasets/bdd69gyhv8/1) | Page identifies CC BY 4.0; 3,200 originals from shops/fields; 12,335 rotated/flipped/zoomed/sheared derivatives; domain expert helped label fresh/rotten. | Apple, Banana, Grape, Orange | Good first candidate once a valid archive route is available. Originals only to begin; treat the supplied augmented files as descendants, not independent samples. Record has no specimen IDs. |
| [Spoiled and fresh fruit inspection, Mendeley v1](https://data.mendeley.com/datasets/6ps7gtp2wg/1) | Page identifies CC BY 4.0; 16,000 images across eight fruits, half fresh and half “non-fresh or spoiled”; authors varied background, rotation, distance and lighting. | Banana, Orange, Tomato | Candidate for broader capture variation after download and duplicate checks. “Non-fresh or spoiled” is not assumed equivalent to visible decay. No specimen IDs reported in the page description. |
| [freshie-full, Roboflow Universe](https://universe.roboflow.com/freshie/freshie-full) | Page lists CC BY 4.0, 13,753 images and 30 classes: Fresh, Rotten, Stale for ten produce types. Project has no description. | Apple, Banana, Carrot, Cucumber, Orange, Potato, Tomato | Potentially high-coverage source, but archive export requires an API key and the source does not give item/source grouping. Do not use for a benchmark until downloaded and audited. |
| [FruitVeg Freshness](https://www.techscience.com/cmc/v71n3/46502/html) | Paper describes 60,059 images across 11 foods, three manually assigned visual grades, mixed handheld and internet sources, single and multiple items. Paper says dataset is publicly available but the primary article does not expose specimen IDs or a clearly documented specimen-grouped split. | Apple, Banana, Cucumber, Orange, Potato, Tomato | Useful candidate for broad exploratory training after finding and verifying the official archive/license. Not a clean unseen-item test set. |
| [Freshness44, Kaggle](https://www.kaggle.com/datasets/siavash93/freshness44) | Kaggle public API metadata inspected by the parent agent: 7.38 GB; CC BY-SA 4.0. Paper describes a merged fresh/rotten corpus. | Apple, Banana, Carrot, Cucumber, Grape, Orange, Potato, Tomato | Useful candidate for exploration, but large and merged. CC BY-SA permits reuse/adaptation (including commercial use) subject to conditions: attribution, license link, modification notice, and ShareAlike if distributing adapted material. Keep license/source notices. Whether model weights trained on this dataset are an adaptation is not settled here; obtain a legal review before distributing such weights in the app. Do not include source images in the APK. |
| [Freshness44 2026 cleaned/split mirror](https://data.mendeley.com/datasets/ns74rx364w/1) | Record says redundant data were removed and train/test partitions created; record lists CC BY 4.0 and points to the original Kaggle Freshness44. | Apple, Banana, Carrot, Cucumber, Grape, Orange, Potato, Tomato | Better documented packaging is not evidence of physical-item-disjoint partitions; still needs file and provenance review. Mendeley archive access is currently blocked by HTTP 403. |

The source label strings must remain intact. Do not map `stale`, `medium-fresh`, `non-fresh`, `rotten`, `mature`, or `days after harvest` into one common class without an explicit expert-reviewed mapping. Onion remains uncovered by these broad candidates and its public sources use different proxies (healthy/unhealthy, grade, or days after harvest).

## Onion-specific dataset finding

No inspected source is both independently verified as downloadable here and strong enough to support the app's onion condition result. There are two promising small/medium public-label candidates, but both have access/metadata gaps:

| Candidate | Label relevance | License / access | Decision |
|---|---|---|---|
| [Onion_Spoilage_Detection, Roboflow](https://universe.roboflow.com/onionspoilagedetection/onion_spoilage_detection-chyfl) | Public project lists `healthy`, `mold`, `rotten`, `sprouted`; a page/result gives 772 images for version 6 (another project surface reports 454 current images). Healthy/rotten/mold are close to visible condition; sprouting must remain a distinct attribute. | Roboflow page lists CC BY 4.0. Export requires an API key; anonymous API test returned HTTP 401. Exact archive size and file content were not available without export. | Best label-name fit discovered. Candidate for acquisition with an authorized key, followed by full file/label audit. Not yet verified as data available to this workspace. |
| [Agrivision File 2, Roboflow](https://universe.roboflow.com/agri-vision/agrivision-file-2) | 18 detection labels include `onion-red-fresh`, `onion-red-moderate`, and `onion-red-rotten`, alongside other produce. This is the closest explicit 3-stage onion label. | Page lists CC BY 4.0 and 1,857 images total. No dataset description or onion-only counts. Roboflow API export with no key returned HTTP 401; archive size unavailable. | Strong semantic candidate if its source provenance and class counts can be checked after a permitted download. It is detection annotation, so image-level scan labels need a clear aggregation rule. |
| [K. Pooja & A. Reni, onion spoilage study (2026)](https://doi.org/10.54392/irjmt2666) | Reports 2,098 one-image-per-onion phone RGB specimens with `healthy`, `sprouted`, `spoiled`, `black mold`. Paper also says 2,400 in its abstract, so counts conflict. Its primary paper says data are available from the corresponding author on reasonable request; the published model also fuses RGB with temperature, humidity, gas, moisture and color sensors. | Paper text is CC BY 4.0, but the image archive itself is not stated as CC BY. Dataset is not posted as an open download; it is available on request. | Best scientific description of a target-adjacent collection, but not an immediately reusable RGB-only public archive. Published multimodal headline score is not RGB-only evidence. |
| [Image Dataset of Red and White Onion Bulbs and Leaves, Mendeley v2](https://data.mendeley.com/datasets/42bcyncfhy/2) | 16,300 raw images; bulb images split healthy/unhealthy, red/white, and single/multiple; leaf images included. It does not define “unhealthy” as visible rot or spoilage. | Mendeley page lists CC BY 4.0 and archive size about 1.5 GB. Anonymous Mendeley archive-manifest requests from this environment return HTTP 403. | Not a compatible gold label. Could help with onion appearance pretraining only after a file audit; avoid relabeling plant/health status as freshness. |
| [Bad Onion, Harvard Dataverse](https://doi.org/10.7910/DVN/HAUXLC) and [Good Onion, Harvard Dataverse](https://doi.org/10.7910/DVN/ZNPAC8) | Open image collections for `Bad` and `Good`; a peer-reviewed dataset survey reports 20 images each for Onion Good, Bad, and Imperfect. Cosmetic imperfection is explicitly a distinct category from “bad”; “bad” is not a written rot rubric. | NLM catalog records CC0 1.0; the individual Harvard dataset file pages were not reachable from this pass. | Too small and semantic definition too broad to ground a production freshness output. Possible examples for later rubric/error analysis, not a training base. |
| Onion Grading Dataset (Kaggle; earlier URL no longer resolves) | A 2026 paper cites 1,200 RGB images in Good/Average/Poor/Rotten grades and shows examples. | The cited Kaggle path was reported unavailable by the user and could not be verified. Its dataset license and archive access remain unknown. | Do not use unless a working primary record and license are found. |
| [Onion_Spoilage_Detection, Roboflow Universe](https://universe.roboflow.com/onionspoilagedetection/onion_spoilage_detection-chyfl) | Page lists `healthy`, `mold`, `rotten`, `sprouted`; 454 images on the project summary and 772 in v6. | CC BY 4.0 is listed. No project description/item provenance. Export requires an API key. | Current usable candidate if the user can export it; audit masks/boxes and map sprouting separately from decay. Not a household-photo benchmark. |
| [Agrocomputation 227 Onion Shelf-life RGB, Hugging Face](https://huggingface.co/datasets/jf-floresriera/agrocomputation_227) | 788 images labeled by days after harvest at 2/6/10/14 DDC, controlled postharvest. | Dataset card lists Artistic-2.0; card reports a 3.65 GB repository. | Not a freshness endpoint. Do not map DDC into `fresh/rotten` or days remaining. It exceeds the 500 MB onion download cap for this audit. |

**Conclusion:** `Onion_Spoilage_Detection` (Roboflow) and Agrivision File 2 are the nearest clearly licensed public candidates, but actual data retrieval and file-level verification require a Roboflow API key. No model should be trained on `healthy/unhealthy`, `Good/Bad/Imperfect`, or days-after-harvest proxies as if those directly mean “visible deterioration.”

## Access checks performed

- Opened both Mendeley v1 dataset record pages and verified their displayed descriptions and CC BY 4.0 labels.
- Tried the documented public files API endpoint with `version=1` for the first Mendeley dataset. The host returned HTTP 403; the same behavior was previously observed for another API route. The second Mendeley manifest has the same access issue. No archive bytes were downloaded.
- Opened the Roboflow record. It reports CC BY 4.0 and the class inventory. Current Roboflow API documentation says dataset export is an authenticated operation that uses an API key. No key is available in this workspace.

The 403 could be endpoint access policy, a repository/CDN challenge, or a request-shape issue; it is not proof that the public dataset is withdrawn or that its license changed. It means we cannot claim file-level inspection yet.

## Next data steps

1. Obtain a valid public download route or user-provided dataset credentials if appropriate; do not include credentials in source code or reports.
2. Download one archive at a time to a separate research-data location, save original archive SHA-256, version, license text, size and URL in a manifest.
3. Inventory file counts by original label and source directory, exact/near duplicates, image resolution, file integrity, and any identifiable item/source IDs.
4. Preserve source labels. Keep all known augmentations and duplicate lineages with their parent in a single split.
5. For public sources without specimen IDs, use source/archive-held-out exploratory comparisons and describe their limits. Never call an image-random split specimen-independent.
6. Keep photos and models from this work separate from app assets until data rights and evaluation support a deployable model.

## References

- [Mendeley public dataset API](https://data.mendeley.com/api/docs/) describes file and archive access routes.
- [Roboflow export API](https://docs.roboflow.com/reference/fr/platform/rest-api/platform-api-openapi) documents authenticated dataset export.
- [Dataset and label findings in the research plan](freshness-system-plan.md) and [current intake checklist](freshness-dataset-intake-checklist.md).
