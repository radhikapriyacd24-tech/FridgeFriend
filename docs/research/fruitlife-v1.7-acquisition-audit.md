# FruitLife v1.7 acquisition and label audit

**Audit date:** 2026-12-21  
**Version DOI:** [10.5281/zenodo.24983314](https://doi.org/10.5281/zenodo.24983314)  
**Concept DOI:** [10.5281/zenodo.22773330](https://doi.org/10.5281/zenodo.22773330)  
**Primary record:** [Zenodo record 24983314](https://zenodo.org/records/24983314)  
**License:** Creative Commons Attribution 4.0 International (CC BY 4.0), as stated in the Zenodo API record.

## Acquisition result

The v1.7 Zenodo record is public and its small CSV/README files were downloadable without credentials. The main images archive is listed as 2,965,994,476 bytes (about 2.76 GiB), so it exceeds the requested 1 GB limit and was not downloaded. The pilot image archive is also over the limit at 1,262,845,925 bytes. No archive extraction or model training was performed.

The primary record lists the main archive as `fruitlife_main_images_v1.0.tar.gz`; the README says the image files were unchanged in v1.7. The record supplies this archive MD5: `75836bf39e524fbfecd021187d00a3b8`. It does not provide a SHA-256 for that archive. Since the archive was not downloaded, its SHA-256 cannot be independently calculated or verified.

The following small files were retrieved into `/tmp/fruitlife_audit` for inspection and then hashed locally. All supplied Zenodo MD5 values matched the downloaded bytes.

| File | Size (bytes) | Zenodo MD5 | Local SHA-256 |
|---|---:|---|---|
| `README.md` | 16,700 | `ff72ddbc910b3a4013ec24f76083167a` | `7ea1545e76407f0492e4aa852866961b00248662620f116ef819a3a1106ec885` |
| `manifest_v2.csv` | 202,601 | `a14eb4f64f2c7b08bb5e3a6290f2d22a` | `f4005a4ba98c5ce3720c1ef3cb37ffb7cd270808609f23d9080e818eb3c7bbb4` |
| `specimens.csv` | 7,128 | `060f0ae1825b3916757d19dc3791f2db` | `685c48fabe71efc884448305f56d18e7e0b8a0315834fdfed3e403b20a799cb1` |
| `stage_ratings.csv` | 314,422 | `4e8438327211348680783a0cc21cc911` | `90a73b453e998ec46bf443d2e5a10b3d10205f8409dde2828eaeaa9432053f39` |
| `calibration_v3.csv` | 746,982 | `a086a0ddb22863ff800ac32acc185b2e` | `caac9503e05c8717bd9c26dc8cbe7d80031e0fa94954d5e15f5acbffcbcdf553` |
| `CHECKSUMS.sha256` | 3,086 | `9eb2343bc18ca698dbfde6cf82686872` | `a0436d120210879cfe89b754278f7b31ca83f4fe2219bb6fe615afa5da339a6b` |

## Dataset and label coverage

- Main collection: 1,780 labelled images of 48 physical specimens, six per species, across sun, shade, and room storage.
- Species: apple (360 images), black plum (270), fig (252), nectarine (252), apricot (162), banana (162), grapes (162), and tomato (160). Onion is absent.
- Released stage counts: stage 0: 229; 1: 136; 2: 208; 3: 820; 4: 387.
- `manifest_v2.csv` joins each frame to `specimen_id`, class, storage, timestamp, capture order, elapsed time, and released stage. `specimens.csv` contains one row per physical specimen and stage frame counts.
- Dataset README defines stage 0 as “fresh” and stage 4 as “severe deterioration.” It describes intermediate stages only as ordinal stages; the precise written criteria were drafted after collection.
- Images include a hand-painted colour card and ruler. Collection is controlled and longitudinal; the main images are 4000×1800 JPEGs.

## Suitability for FridgeFriend evaluation

Do not map FruitLife stages directly to FridgeFriend's `none_obvious`, `minor_quality_change`, and `clear_visible_decay` labels. FruitLife's released stages are an ordinal spoilage progression, while the app rubric is about visible evidence in the captured view. FruitLife states that the original collector examined the fruit, including handling and smell, and knew earlier stages, elapsed time, and storage. Thus, even stage 0 is not a guaranteed image-only absence-of-decay label, and stage 4 does not specify which visible cues appear. The source does not define a crosswalk to the app rubric.

The source reports blind ratings and strong agreement (quadratic-weighted κ 0.87–0.89 among three independent raters in its stratified study), but those ratings concern reproduction of the source's ordinal stages. They do not establish image-only visible-condition labels. Its stage label is useful for a separately declared ordinal deterioration benchmark after image-level re-annotation or a justified source-specific target is chosen; it is not ground truth for the app's current visible-condition rubric.

## Attribution

The Zenodo record credits Zobeir Raisi and Mohamed Sediq Azarkhordad. If files or derivatives are reused, retain attribution, the CC BY 4.0 license link, and identify changes. This audit did not include or distribute the image archive.
