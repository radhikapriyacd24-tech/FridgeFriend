# FridgeFriend freshness system: research and execution plan

**Date:** 21 December 2026  
**Scope:** Apple, Banana, Carrot, Cucumber, Grape, Onion, Orange, Potato, Tomato  
**Status:** research and planning only; no freshness feature implementation in this phase

## Recommendation

Build the first freshness feature as **food-specific visible-condition assessment**, not as a universal freshness percentage or remaining-days predictor. The app may still feel simple: take one photo and show a short result. Internally, it should identify the item, inspect its visible condition using food-specific cues, and abstain when the view or model evidence is inadequate.

Suggested first user-facing outcomes:

- **No obvious visible deterioration** — limited to the surfaces shown in the photo.
- **Visible deterioration** — show the cue that triggered the result when the model can support it (for example, a visible mold patch or wet breakdown).
- **Can’t assess this photo** — ask for a closer, clearer, or different-side photo, or say the item is unsupported/ambiguous.

Keep ripeness/maturity as a separate attribute. An overripe banana can still be usable; a green tomato can be healthy; sprouting in onion or potato is a separate state from visible rot. The result must never claim that food is safe, unsafe, or free of hidden decay based on RGB appearance alone. The evidence for orange early-decay detection, for example, used structured illumination because standard RGB could not reveal early lesions ([study](https://www.frontiersin.org/journals/plant-science/articles/10.3389/fpls.2022.952942/full)).

If the required product promise is **“how many days are left?”**, treat that as a second research track. It needs item timelines, storage history, and a written endpoint for each food. Image-only remaining-life prediction is not well-defined from a single photo without those assumptions.

## What current evidence says

The existing [class-by-class literature survey](freshness-methods-survey.md) and [dataset inventory](freshness-data-inventory.md) show there are public RGB datasets for most of the nine classes, but they do not form a coherent, independently validated nine-food target:

- Freshness44 combines five datasets, has 53,616 images and 22 produce types, but excludes mild/mixed cases and does not establish specimen-disjoint partitions in its reported random split. Its high accuracy therefore is not evidence of unseen-item, kitchen-phone performance ([paper](https://www.mdpi.com/1424-8220/25/19/5955)).
- FruitVeg Freshness provides three manually defined visual grades for 11 foods, but includes mixed internet/handheld data and image-level splitting ([paper](https://www.techscience.com/cmc/v71n3/46502/html)).
- Newer class-specific evidence uses different targets. Cucumber work labels measured relative water content; banana work labels peel ripening stages; grape work separates storage treatments; potato sources often label defects; none of these is interchangeable with universal freshness.
- Longitudinal data are much more useful for change over time, but small cohorts are not enough to support broad consumer claims. FruitLife tracks 48 specimens across eight species and is useful as exploratory sequence data, not a complete nine-class deployment corpus. Its current catalog/release identifiers vary across records and versions, so the exact archive should be verified before use (see the [dataset audit](freshness-dataset-audit.md)).
- Robust mobile architecture and dataset size do not solve label quality or independent evaluation. We need new app-style images attached to known physical specimens and audited labels.

## Model design to evaluate

Do not let the identity model make a hard, irreversible decision before condition assessment. The current classifier is a useful identity baseline, not the freshness system. Compare these designs on the same grouped data:

1. **Shared lightweight visual encoder + two heads:** nine-food identity and food-specific condition/attribute prediction. This shares useful low-level features while keeping identity and condition outputs distinct.
2. **Shared encoder + class-conditioned specialists:** use the identity distribution to route features to per-food condition heads; retain multiple plausible classes when identity is uncertain instead of forcing the top class.
3. **Nine independent condition specialists:** a fallback if learning curves show cues and labels are too different for a shared head. This costs more memory and maintenance, so only keep it if evaluation demonstrates a meaningful gain.
4. **Teacher/student comparison:** evaluate a stronger pretrained representation (for example DINOv2 features) as an offline teacher or data-efficiency baseline, then distill to a compact Android model if it improves held-out specimen and domain performance. Do not ship a large model merely because its backbone is newer. MobileNetV4 is a reasonable lightweight candidate, but its paper’s ImageNet results do not establish freshness performance; benchmark candidate models on the actual task and device ([MobileNetV4 paper](https://arxiv.org/abs/2404.10518)).

The first model should predict explicit, reviewable visual states/attributes rather than a mysterious scalar. Train the output schema from per-class rubrics. A multi-label target is likely needed because visible conditions can co-exist (for example, sprouting plus rot, or ripe plus bruised). Food-specific heads/rubrics should determine which outputs are applicable to each class.

## Class-specific label plan

Use a common UI shape but class-specific annotation instructions. This is a starting rubric for expert review, not a claim that every cue is equally visible in ordinary RGB.

| Food | Separate attributes to annotate | Important distinction / limitation |
|---|---|---|
| Apple | visible mold/decay; bruising/lesions; shrivel; maturity/ripeness where applicable | A bruise, ripeness, and rot are different. One photographed side cannot clear the hidden side. |
| Banana | peel maturity stage; blackening/lesions; visible mold or wet breakdown | Brown spots can be normal maturity, not spoilage. Keep stage separate from deterioration. |
| Carrot | shrivel/wilting; discoloration; mold/soft or wet breakdown; physical damage | RGB alone does not establish crispness or internal firmness; collect whole-carrot longitudinal examples. |
| Cucumber | yellowing; shrivel/wrinkles; visible lesions/mold/wet breakdown | Water-content studies use measured RWC and controlled imaging; do not transfer their numeric thresholds blindly. |
| Grape | berry shrivel; visible mold/decay; stem/rachis condition; berry drop where bunch shown | Specify berry vs bunch as the image unit; mixed-quality bunches need multi-instance labels. |
| Onion | sprouting; dry outer-skin state; bruising; visible mold/soft wet rot | Sprouting is not rot, and a dry outer layer can be normal. |
| Orange | visible mold/lesions; bruising; shrivel/desiccation; maturity if useful | A normal RGB image cannot reliably rule out early internal/subsurface decay. |
| Potato | greening; sprouting; mechanical damage; visible rot/mold | Greening/sprouting are their own quality/safety-related cues, not synonyms for freshness. Do not give a safety verdict. |
| Tomato | maturity/color stage; wrinkles; lesions/mold; visible soft/wet breakdown | Green/unripe is not spoiled; maturity color is highly affected by variety and lighting. |

Annotators should label what is visible, not guess age or days remaining. For uncertain, occluded, mixed or borderline examples, retain the uncertainty/disagreement rather than forcing a binary label. Where useful, collect physical measurements (weight, firmness, soluble solids, RWC, or expert grading) as separate ground-truth fields, not as labels inferred from pixels.

## Orientation and capture robustness

Arbitrary phone orientation should be a first-class evaluation axis, not a last-minute augmentation. The app pipeline should:

1. Decode the selected/captured image and normalize EXIF rotation before resizing or cropping.
2. Find the produce region (or confirm a single produce item) and preserve the whole item plus useful surface detail. Use object localization/segmentation only if experiments show full-frame classification misses or background shortcuts; Google’s mobile guidance also recommends locating the relevant area before classification when that improves accuracy ([ML Kit custom models](https://developers.google.com/ml-kit/custom-models)).
3. Train with realistic rotation, scale, crop, exposure, white-balance, shadows, clutter and partial occlusion augmentations. Do not use transformations that erase or invent decay cues.
4. Test all four quarter-turn orientations, mirrored cases if the pipeline can encounter them, varied camera distances, low light, glare, busy backgrounds, hands/packaging, and multiple produce items. Evaluate performance by slice, not just aggregate.
5. Use orientation test-time augmentation only if it improves the locked test set enough to justify latency. Current food identity rotation averaging is a starting point but does not prove condition robustness.

For a single capture, a gentle prompt for another side may be required when the requested claim concerns the whole item. The app should not imply a single face represents all surfaces. Object count should be explicit: either analyze one selected item or produce per-item results, rather than collapsing a mixed pile into one answer.

## Data plan and anti-leakage rules

### Public data as bootstrap, not final truth

Audit each candidate archive before use: original source, license/attribution, class definition, raw vs augmented files, specimen/source IDs, and duplicate lineage. Preserve original source-level groups. Detect exact and near duplicates before splitting. Map source labels through a written ontology; exclude examples that cannot be mapped without inventing meaning. Public data can pretrain or broaden appearance, but should not dominate a test set meant to estimate phone use.

### App-style tracked collection

Create a pilot cohort of physical specimens for all nine classes, not just more random images. Record a stable `specimen_id`, class/variety if known, purchase source/lot/date, storage location and temperature notes, time outside storage, phone/device, timestamps, lighting/view, and original file hash. Capture whole item views from several sides plus close-ups of candidate defects. Follow a subset across time so changes are linked to the same object. Use at least two independent raters for condition labels and adjudicate disagreements. Keep consent and licensing records for contributed photos.

Begin with a pilot sized to expose annotation and capture problems (for example, dozens of specimens per class across multiple lots and common conditions); use pilot learning curves and a power/data review to choose the full cohort size. Do not pick a large image count as a substitute for specimen count. For days-left research, make a separate longitudinal cohort and continue each item to a food-specific endpoint with storage logs and, where appropriate, physical measurements.

### Split strategy

- Group every view, crop, repeat date, augmentation and video-frame descendant by physical specimen and source recording.
- Keep acquisition lot/store/source groups intact where provenance allows.
- Freeze a specimen/lot-disjoint test partition before model selection. Add an external phone/store/environment test where feasible.
- Keep a phone-photo challenge set captured after the rubric and training pipeline are fixed.
- Publish the exact grouping keys and counts; do not silently remove difficult examples from test.

This blocks the common failure where the model recognizes the same fruit, backdrop, or video source in both train and test. A large number of correlated frames is not a large number of independent items.

## Evaluation gates

The team should not call the result “SOTA” from a leaderboard score or a random image split. There is no agreed apples-to-apples public benchmark for this nine-class phone-photo target. State a narrower claim tied to the dataset, label rubric, held-out split, and device.

### Gate A — labels and data

- Food scientists/produce graders review the per-class rubric and edge cases.
- At least two-rater agreement and adjudication are measured by class and attribute.
- Archive audit is complete, and specimen/source groups can be reconstructed for the claimed data.
- The task is feasible from a photo; non-visible targets (e.g. hidden decay) are removed or clearly left out.

### Gate B — model quality

Compare lightweight backbones and head structures with identical train/validation/test groups and a frozen training recipe. Report per-class precision, recall, macro-F1, confusion matrices, balanced accuracy, and confidence intervals by specimen/lot. Report all difficult classes separately. Test rotation, lighting, background, distance, occlusion, phone and variety slices. Compare to simple color/texture baselines and an identity-conditioned human-readable rule baseline to show what learning adds.

### Gate C — useful uncertainty

Calibrate per-class probabilities on a validation set, then choose thresholds against the intended error cost. Measure selective risk vs coverage: how accurate are the predictions among cases the app is willing to answer, and how often does it say “can’t assess”? Use an abstaining outcome for out-of-scope food, weak identity, blurry/occluded item, mixed item, or uncertain condition. Calibrated selective classification is a well-studied way to combine prediction with principled abstention ([paper](https://arxiv.org/abs/2208.12084)).

### Gate D — Android deployment

Export and compare FP16/INT8 or other supported quantization options; verify outputs against the training model on a golden sample set and examine per-class regressions. Measure model size, peak memory, cold-start and warm p50/p95 end-to-end latency on the actual supported phones. Benchmark the whole pipeline, including image decode, EXIF, crop and any rotation passes. Hardware delegates need device measurements; LiteRT documentation recommends benchmarking because accelerator speedups are workload/device dependent ([delegate guidance](https://developers.google.com/edge/litert/performance/delegates), [benchmark tooling](https://developers.google.com/edge/litert/models/measurement)).

### Gate E — user validation

Run a scripted field study with users taking natural photos under kitchen/shop conditions. Record whether the model asked for a better view, whether the explanation matched the visible evidence, and whether users interpreted the label as a safety guarantee. Fix confusing output before release. Monitor failures separately from model confidence.

Acceptance thresholds should be agreed after the pilot reveals label reliability and risk. Set minimum per-class sensitivity for visible decay and maximum unsupported-answer rate; do not let strong classes hide weak classes in an aggregate score. A release can initially support only the classes that pass, with a transparent “can’t assess” route for the rest.

## Phased work plan

| Phase | Work | Exit artifact / decision |
|---|---|---|
| 0. Product and scientific definition | Decide whether v1 means visible deterioration, maturity, or a narrow quality grade. Review nine class rubrics with a produce expert. Define UI text and prohibited claims. | Signed label dictionary and scope statement. |
| 1. Data audit + pilot | Audit public archive licenses/duplicates/labels; collect the tracked nine-class phone pilot; test annotator agreement and capture protocol. | Dataset card, audit report, pilot quality and learning-curve report. |
| 2. Strong identity and image pipeline | Keep current classifier as a baseline; test detector/crop and preprocessing, orientation invariance, in/out-of-scope rejection. | Identity/capture benchmark with specimen-grouped splits. |
| 3. Condition modeling | Compare shared multi-task/conditioned heads, specialists, and distilled pretrained teacher; train class-specific visual-state tasks. | Locked nine-class benchmark and error analysis. |
| 4. Calibration and on-device conversion | Calibrate each output; tune abstention; quantize/export; compare device latency and accuracy. | Android model package and device validation report. |
| 5. User trial and limited launch | Conduct natural-photo user test; resolve confusing messages; launch only passing classes/outputs. | Release gate evidence and support matrix. |
| 6. Days-left research (separate) | For each food, define an endpoint, log storage, follow physical items, and study per-class survival/time-to-event or regression models. | Per-food, condition-specific remaining-life results, or evidence that this claim is not supportable. |

## Architecture sketch

```text
Camera / gallery image
        |
Decode + EXIF normalize + quality checks
        |
Produce localization / item-count handling (evaluated, not assumed)
        |
Identity distribution --------------------+
        |                                   |
Food-conditioned visual condition model   OOD/uncertainty checks
        |                                   |
Per-class calibrated attributes + selective abstention
        |
Simple result + visible cue + “take another side” guidance when needed
```

The user sees one simple result. The internal model preserves the separate evidence for identity, condition, uncertainty and capture quality.

## Definition of “state of the art” for this app

For FridgeFriend, “SOTA” should mean best demonstrated performance on an independently grouped, app-style, nine-food benchmark **subject to a fixed Android size/latency budget**, compared with strong current lightweight baselines and a stronger offline teacher. Report per-class quality and risk-coverage, not one accuracy number. Until a held-out, specimen-linked benchmark exists, the truthful status is “research baseline,” not SOTA.

## Immediate next step

Approve the v1 semantics internally as visible condition (with distinct maturity/defect attributes and abstention), then run a small collection/annotation pilot before choosing model architecture. The pilot will tell us which classes/cues are visually learnable, what disagreement looks like, and how many tracked specimens the full study needs. The user-facing flow can remain “take a photo → get a clear result”; the model and evidence work behind that needs to be class-specific.
