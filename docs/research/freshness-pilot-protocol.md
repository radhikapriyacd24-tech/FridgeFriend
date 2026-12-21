# FridgeFriend tracked-specimen freshness pilot

**Prepared:** 21 December 2026  
**Foods:** apple, banana, carrot, cucumber, grape, onion, orange, potato, tomato  
**Purpose:** validate labels, capture workflow, measurements, and data plumbing for a class-aware visible-condition model. This pilot is not sized to certify deployment accuracy or food safety.

## Recommendation

Run a **216-specimen feasibility pilot**: 24 independent items per food, sampled across three purchase lots and two recorded storage conditions (four items in each food × lot × condition cell). Follow each item with repeated, multi-view phone capture until it reaches a prewritten visual endpoint or the pilot censor date. The physical item—not each image—is the independent unit.

This number is deliberately a workflow pilot. With 24 independent test items in a food class, a class-wise proportion near 80% has a rough 95% margin of error of about ±16 percentage points (normal approximation; exact intervals should be used for final reporting). Views and time points do not increase the independent sample size. Do not call an accuracy estimate from this pilot “SOTA” or use it as a launch claim. Once the rubric and protocol are stable, collect a much larger, prospective test set sized around the required per-class error bounds. For scale, observing zero misses among 30 independent positive specimens still permits an approximate upper 95% error bound near 10% (rule-of-three); a stricter product target needs substantially more examples.

A produce-quality specialist should approve the storage choices, endpoint definitions, and any destructive measurements before collection. The operational label is **visible condition**, not food safety and not exact days remaining.

## Study design

### Cohort and strata

- 9 foods × 24 specimens = **216 unique physical specimens**.
- Three independent purchase lots per food, ideally separate vendor/date batches. Each lot contributes 8 items per food.
- Within each lot, allocate 4 items to each of two storage arms. Storage-arm names must be chosen with an expert and documented by actual conditions; do not assume one storage rule fits every food. A practical pilot can compare a declared room/ambient condition with a declared chilled condition while recognizing that this is an experimental contrast, not personalized household advice.
- Choose and log variety/cultivar, size band, visible starting state, source/vendor, purchase date, and any known harvest/pack date. Seek naturally varied starting maturity and visible conditions, but do not hand-pick all items from a single attractive display.
- Every individual gets a specimen ID before the first image. Repeated items in one bunch (e.g. grapes) require a fixed unit definition: either individual berries or one bunch. For a consumer bunch-level output, use the bunch as the specimen and separately record berry-level observations on a fixed small sample; do not mix those units.

Twenty-four per class is chosen to exercise the nine parallel protocols and collect more than one condition/time per item, not to cover cultivar or market diversity. Three lots are enough to expose gross lot effects but too few for robust lot-generalization estimates. Treat the pilot as feasibility and protocol development.

### Storage controls and logging

Record storage condition with a calibrated temperature logger per location/arm (at least one reading every 15 minutes); record relative humidity if available. Log location, container/bag, washing/cutting, handling, time outside storage, power interruptions, and deviations. Store classes according to the declared experimental arm and separate specimens so they do not touch or cross-contaminate. Weigh each intact item at baseline and each imaging session using the same scale. Weight loss is context/reference data, not a universal visual-freshness label.

This two-arm pilot is not a model of every household. For a later user study, recruit households and have users photograph their own items under their usual storage conditions, while retaining consent and recording only minimal context needed for analysis.

## Schedule and image capture

| Time | Action |
|---|---|
| Day 0 / intake | Assign specimen ID; record source, lot, class, variety if known, mass, size, storage arm, time; capture baseline images and independent labels. |
| Days 1–14 | Daily quick visual check for transition/end-point monitoring. Full image session every 2 days (days 2, 4, 6, 8, 10, 12, 14); log actual time. |
| Days 15–28 | Quick visual check daily; full session every 3 days (17, 20, 23, 26, 28). Continue after day 28 only if a pre-registered food-specific maximum permits and the specimen remains within the protocol. |
| Endpoint | Capture a final full session immediately when the prewritten endpoint is first observed. Record the previous session as “not reached” and this session as “reached”; endpoint time is interval-censored between observations, not an exact event time. |
| Closeout | Record reason for stopping, terminal mass and any planned reference measurements. Preserve the final specimen/measurement record even if images are unusable. |

The schedule is a feasible pilot cadence, not a claim that these foods deteriorate on the same timeline. The protocol can be adjusted after a small feasibility run, but freeze the revised schedule before the model benchmark cohort begins.

At every full session, capture:

1. One overview matching the app: single whole item, ordinary room/household background, handheld phone, no forced studio backdrop.
2. Four side views approximately around the object; include top/stem/root ends where relevant. Keep camera distance approximately fixed (for example 25–40 cm where feasible) but let the participant-like app view remain natural.
3. One close-up if a possible defect exists. Never replace the overview with a close-up.
4. A small color/scale reference card in a separate protocol/reference frame if it can be included without teaching the model to rely on it. Retain paired user-like frames without the card for model input.

Use two phone models at minimum and rotate them across lots/conditions. Randomize image rotation/orientation; preserve the original file and a normalized display version, plus original EXIF/rotation metadata. Record flash, zoom, camera model, image dimensions, capture time, lighting (simple categories), blur/occlusion, and operator. Do not create extra independent records by taking bursts, crops, or rotated copies. For evaluation, all such descendants inherit the specimen split.

## Labels and measurements

### Common primary labels

For each view, two raters independently assign:

- `food_class`: one of the nine labels or `unknown/other`;
- `visible_condition`: `acceptable`, `deteriorating`, `visibly_spoiled`, or `unassessable`;
- `view_completeness`: `adequate`, `partial/occluded`, `blurred/too small`, `multiple items`, or `other`;
- `ripeness_stage`: class-specific ordered scale where meaningful, otherwise `not_applicable`;
- confidence on a 1–5 anchored scale;
- visible attribute flags from that food’s rubric (below).

`Unassessable` is a valid label and should train/test the abstention pathway. Do not turn it into “fresh.” `Acceptable` describes visible appearance only, not safety. `Visibly spoiled` means an explicit, expert-ratified threshold of external deterioration. For grape bunches, save both whole-bunch result and observed worst-berry share/estimate. The specimen-level condition should be assigned from all views after the view-level ratings are done; do not leak other views into single-photo ground truth without retaining that distinction.

Before collection, create a one-page rubric per class with example photographs, inclusions/exclusions, and adjudication examples. The proposed attributes below are starting points, not clinical or food-science thresholds:

| Food | Separate attributes to record; keep ripeness separate from decay |
|---|---|
| Apple | bruise, puncture/cut, shrivel, mold, wet/soft breakdown; cultivar color variation |
| Banana | green/yellow/brown ripeness, stem condition, bruise, shrivel, wet/soft breakdown, mold; peel browning alone does not imply spoilage |
| Carrot | wilting/shrivel, cracks, discoloration, wet/soft breakdown, mold, cut-top state, dirt/soil |
| Cucumber | shrivel/wilting, yellowing, soft/wet areas, mold, surface moisture/wax |
| Grape | bunch/berry unit, berry shrivel, stem browning/dryness, leaking, mold; proportion of visibly affected berries |
| Onion | dry outer skin, sprout, bruise, mold, soft/wet rot, neck/root state; sprout is separate from rot |
| Orange | mold, soft/wet breakdown, shrivel, rind damage, discoloration; cultivar/ripeness separately |
| Potato | sprout, greening, shrivel, bruise, wet/dry rot, mold; greening/sprouting separate from decay |
| Tomato | ripeness/color, bruise, crack, shrivel, wet/soft breakdown, mold; green/yellow separately from spoilage |

### Reference measures

At every visit, record mass, date/time, storage logger summary, and a standardized visible inspection. Reference measures should help audit image labels without pretending that a single universal metric defines freshness. Postharvest quality assessment uses multiple factors such as appearance, texture, and taste; common maturity/quality indices vary by crop, including firmness, color, size, sugars, acids, and juice content.[UC Davis postharvest quality measurement](https://horticulture.ucdavis.edu/information/basic-postharvest-training-horticulture), [UC ANR maturity indices](https://ucanr.edu/sites/Postharvest_Technology_Center_/files/231952.pdf#page=22)

For the pilot:

- Record mass at each session and use a color reference card in reference images.
- If equipment and expertise are available, measure firmness with a specified, calibrated instrument and fixed location/procedure on a **separate sacrificial subset** at scheduled endpoints. Repeated destructive punctures can alter the item and contaminate the visual trajectory.
- Measure soluble solids (°Brix) only for suitable juicy foods (e.g. grape, orange, tomato) using a refractometer and defined sample method; treat it as a separate maturity/quality variable, not a rotten label. Consider class-specific measurements for apple/banana only if the expert confirms a protocol. FAO describes soluble solids and acid ratios as crop-specific maturity/quality measures, not universal freshness units.[FAO measurement guidance](https://www.fao.org/docrep/013/i1645e/i1645e00.pdf#page=144)
- Do not use a destructive lab measure as the only reference for every image. Preserve which item was measured, when, how, and whether the measure itself changed subsequent appearance.
- Do not use taste or smell as image labels. If sensory assessment is included, have qualified staff conduct it under an approved food-quality protocol and store it as a separate modality.

### “Days remaining” labels

The endpoint must be a written, class-specific quality criterion approved before looking at model predictions. Define an observation interval (for example, first visible spoilage threshold, or a distinct expert-approved usable-quality threshold) and record last non-endpoint and first endpoint times. Do not label from purchase date alone or equate days after harvest with shelf life. If a specimen has not reached the endpoint by censor date, mark it right-censored. Any time-to-endpoint model must state the storage profile it assumes and report uncertainty; unknown future household storage prevents a guaranteed number of days from a photo.

## Annotation and reliability

1. Train raters on a pilot set that is excluded from model evaluation. Annotate images independently and blind to model output, storage duration, and the other rater’s score.
2. Double-rate all pilot views. A third produce-quality reviewer adjudicates primary-label disagreements and records the reason; retain both original ratings and adjudicated value.
3. Report raw agreement and confusion tables for nominal labels; use weighted Cohen’s kappa for the ordered condition/ripeness categories, with a stated weighting scheme, and confidence intervals clustered by specimen. Kappa choice depends on whether labels are nominal or ordinal; weighted kappa accounts for the distance between ordered-category disagreements.[Kappa selection overview](https://link.springer.com/article/10.1186/s12885-023-11325-z)
4. Review disagreement by food and attribute. If raters systematically confuse ripeness with decay, revise the rubric, retrain, and re-annotate affected pilot records before freezing the benchmark rubric.
5. Define the minimum acceptable agreement before training. A pragmatic pilot gate is weighted kappa ≥0.70 for the primary ordered label in each food and ≥90% exact agreement for the visible-spoilage binary decision, but these are workflow thresholds to be reviewed with the domain expert, not universal scientific cutoffs. Failure means the target is not consistently labelable yet; it is not fixed by choosing a larger model.

## Data schema

Use a relational set of UTF-8 CSV/Parquet tables plus immutable image files. Never put multiple views in one cell or use filenames as the only metadata.

### `specimens.csv` (one row per physical item)

| Field | Example / notes |
|---|---|
| `specimen_id` | Stable opaque ID, e.g. `ONI-L02-004`; never reused |
| `food_class`, `variety` | Controlled vocabulary; variety can be `unknown` |
| `unit_definition` | Whole item, bunch, etc. |
| `source_id`, `vendor_id`, `purchase_lot_id` | Pseudonymous source/group IDs |
| `purchase_time`, `harvest_time_known`, `harvest_time_value` | Preserve unknown separately; never infer harvest date |
| `size_mm`, `mass_g_baseline` | Measurement and units |
| `storage_arm`, `storage_container`, `protocol_version` | Declared condition |
| `consent_or_rights_record_id` | Required for household/participant images |

### `observations.csv` (one row per specimen × session)

`observation_id`, `specimen_id`, `scheduled_day`, `elapsed_hours`, `capture_timestamp`, `last_known_nonendpoint_time`, `endpoint_first_seen_time`, `censor_status`, `mass_g`, `temperature_min/mean/max`, `humidity_mean`, `storage_deviation_code`, `visible_condition_specimen`, `ripeness_stage`, `observer_notes`, `protocol_version`.

### `images.csv` (one row per image)

`image_id`, `observation_id`, `specimen_id`, `view_type`, `view_index`, `relative_path`, `sha256`, `width`, `height`, `exif_orientation`, `normalization_applied`, `phone_model`, `flash`, `zoom`, `distance_cm_estimate`, `lighting_code`, `blur_code`, `occlusion_code`, `capture_operator`, `source_dataset` (nullable), `parent_image_id` (nullable for derived crop/augmentation), `split_group_id`.

### `ratings.csv` (one row per rater × image/observation)

`rating_id`, `image_id` or `observation_id`, `rater_id`, `rubric_version`, `food_class_rating`, `visible_condition_rating`, `ripeness_rating`, `view_completeness`, `confidence_1_5`, `attribute_json`, `rated_at`, `blinded`.

Keep adjudicated labels in a separate table with reviewer, date, reason, and links to original ratings. Store storage logger samples separately or link a file with `specimen_id`, `timestamp`, temperature, and humidity. Use relative paths and a manifest so files can be moved without changing IDs.

## Leakage-safe partition and analysis

The 216-item pilot is for workflow and label reliability, so avoid presenting a test score as an unbiased product estimate. If a demonstration model is trained, use a grouped exploratory split only:

- Reserve one entire acquisition lot per food as a **pilot challenge lot**; all images/timepoints from that lot remain together.
- Use the other two lots for development and group all views/timepoints by specimen. With only two development lots, tune minimally and use grouped cross-validation by specimen; do not claim independent external validation.
- Keep a later prospective phone-photo collection, from new specimens, lots, and households/devices, locked until the rubric/model are frozen. This is the first credible deployment-style test.
- Group near duplicates, bursts, crops, rotations, and video frames by ancestor image and specimen before split. Any source archive’s train/test split must not be mixed blindly with another archive. Fit normalization/calibration and choose thresholds on development data only.

Report per-food confusion matrices, balanced accuracy, macro-F1, deterioration sensitivity and false-positive rate, abstention/coverage, calibration, and specimen-clustered confidence intervals. For a days-to-endpoint model, use time-to-event methods that preserve censoring and group evaluation by specimen/lot; report absolute error only among uncensored endpoints alongside censoring-aware metrics. A single pooled accuracy hides class failures and repeated-view dependence.

## Stop/go gates for the pilot

Proceed to benchmark collection only if all are true:

1. At least 95% of scheduled sessions are completed or have a documented reason; image files match manifest and have valid timestamps/specimen links.
2. The primary label has usable agreement under the predeclared rubric in every class, or disputed classes have been redefined and re-annotated.
3. Each class includes acceptable, deteriorating, visibly spoiled, and unassessable examples (if natural trajectories fail to cover a stage, do not manufacture an image label; plan targeted collection).
4. Storage and endpoint records are complete enough to tell what was measured and when.
5. The phone capture flow can tell a user to retake/rotate/reposition and abstain when one item is not assessable.

A pilot that fails these gates has still provided a useful result: it identifies which class rubric, capture prompt, or reference measurement must be fixed before model work.

## Limitations to state in any report

- 24 items per class is small; there will be weak representation of cultivars, vendors, seasons, and household conditions.
- Two storage arms and one geography do not represent all actual handling. Unknown upstream age and variable future storage remain major confounders.
- A tracked specimen gives many correlated images; metrics must cluster by item and cannot count repeated photos as independent examples.
- External appearance cannot reveal all internal deterioration or microbial hazards. A positive “looks okay” label is not a food-safety determination.
- Objective measures are food-specific and may be destructive; no single scalar is a universal ground truth for nine foods.
- A one-photo view may not show a defect on the hidden side. Multi-view capture can improve visible coverage, but cannot guarantee the entire item was inspected.
- The pilot is designed to choose a sound next study, not establish a state-of-the-art rank or launch-grade performance.
