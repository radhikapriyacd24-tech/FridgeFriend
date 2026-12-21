# Freshness research phase 1 report

**Date:** 21 December 2026  
**Outcome:** label and pilot design ready for expert review; physical data collection not started

## Decision

Proceed with a first feature for **visible condition of one identified item**. Keep maturity/ripeness and defects as separate outputs. A normal phone photo can only describe what is visible in the captured view. It cannot establish internal condition, food safety, or days remaining.

Recommended display states:

- “No obvious surface deterioration in this photo.”
- “Visible deterioration in this photo.”
- “This photo is unclear—try another angle.”

Use class-specific confidence thresholds and allow abstention. A one-view result must not imply that hidden sides are clear.

## Work completed

1. **Per-food visual label guide:** drafted separate deterioration, maturity, defect, and assessability fields for Apple, Banana, Carrot, Cucumber, Grape, Onion, Orange, Potato, and Tomato. It distinguishes normal ripening or cosmetic variation from visible decay and records uncertainty. See [label rubrics](freshness-label-rubrics.md).
2. **Tracked-specimen pilot:** designed a 216-item feasibility cohort (24 independent specimens per class, across three lots and two recorded storage arms), with repeated views, storage logs, two independent raters, adjudication, a relational data schema, and leakage-safe grouping. This is a workflow and labelability pilot, not enough evidence for deployment accuracy. See [pilot protocol](freshness-pilot-protocol.md).
3. **Public data intake:** checked current Mendeley records and prioritized two CC BY 4.0 candidates. One includes Apple/Banana/Grape/Orange originals plus augmented descendants; the other includes Banana/Orange/Tomato and varied capture conditions. Neither supplies verified specimen IDs. Onion sources use incompatible age, health, and grading labels. See [dataset intake checklist](freshness-dataset-intake-checklist.md).
4. **Architecture and evaluation:** retained identity and condition as distinct outputs, with EXIF normalization, assessability checks, optional produce localization, class-specific condition heads, calibration, and abstention. Proposed evaluation groups every view and timepoint by specimen and keeps a later phone-photo set locked. See [system plan](freshness-system-plan.md) and [mobile architecture report](mobile-freshness-architecture.md).

## What the evidence does and does not support

- Public data can help initialize a model or expose obvious errors, but current records do not establish a consistent, specimen-independent, nine-class phone-photo benchmark.
- Color is not a universal freshness signal. Banana and tomato maturity, potato greening/sprouting, onion sprouting, bruises, water loss, and visible rot need different labels.
- A high score on a random image split would not show robustness to new specimens, shops, phones, or kitchens.
- A days-remaining result needs a different longitudinal target: storage conditions and a class-specific endpoint followed on the same items. It is out of scope for this pilot’s first model claim.

## Collection status and next action

No physical specimens or photos were collected. The user has confirmed they cannot take photos, so the next data phase is now **public-dataset-only**. Public record pages were inspected; an anonymous Mendeley API request for an archive manifest returned HTTP 403, so direct file retrieval needs a working repository download route. The records currently show the licenses and descriptions summarized in the intake checklist.

The 216-item specimen protocol is retained only as a future study design; it is no longer the active plan. Existing public images cannot honestly be reported as tracked-specimen data. Instead, continue by acquiring public datasets whose records and rights allow it, preserving their source labels, auditing duplicates and provenance, and creating source-held-out exploratory splits. This can test whether cues are learnable in the available corpora, but it cannot establish performance on new household photos or exact remaining life. Do not claim item-disjoint validation where specimen IDs are missing.

## Go/no-go before public-data modeling

Start exploratory training only after:

1. Dataset rights and source descriptions are recorded for each archive.
2. Original labels remain intact and any mapping to the draft rubric is explicit.
3. Exact and near duplicates are audited, with descendants grouped together.
4. Splits are held out by source/archive when possible; where specimen IDs are missing, the report says so and makes no specimen-independent claim.
5. Per-class gaps and incompatible labels are reported rather than filled with invented labels.

Until those steps pass, any trained result should be called exploratory rather than SOTA or deployment-ready. A deployment claim still requires new household-phone evidence, which public corpora alone cannot provide.
