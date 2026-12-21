# Proposed Visual-Condition Label Rubrics for FridgeFriend

**Research date:** 21 December 2026  
**Classes:** Apple, Banana, Carrot, Cucumber, Grape, Onion, Orange, Potato, Tomato.

## Purpose and scope

This is a proposed annotation protocol for visible image labels. It is not a food-safety standard. The aim is to stop “freshness” from collapsing distinct phenomena into one vague class. Produce standards and postharvest sources distinguish maturity/ripeness, market quality, physiological disorders, handling defects and pathological decay. Those distinctions should be reflected in both labels and app language.

The photo can support labels about **what is visible in the captured view**. It cannot verify firmness, smell, taste, internal condition, microbial load, or safety. FDA notes pathogens can occur on produce, and FSIS notes mold can extend below visible surfaces; appearance alone cannot certify safety. [FDA produce safety overview](https://www.fda.gov/consumers/consumer-updates/are-you-storing-food-safely), [USDA FSIS mold guidance](https://ask.fsis.usda.gov/article/What-if-I-find-moldy-fruit-in-a-container-with-other-fruit)

## Recommended output design

Use independent attributes rather than one overall “freshness score.” Keep maturity and deterioration separate. For each scan record:

1. **Visibility / assessability:** `assessable`, `uncertain` (blur, poor light, occlusion, packaging, too small, hidden sides), or `not_supported` (cut/cooked/processed item if that is outside scope).
2. **Visible deterioration:** `none_obvious`, `minor_quality_change`, `clear_visible_decay`, or `uncertain`. This describes visible evidence only.
3. **Food-specific attributes:** maturity stage where meaningful, plus defect flags such as shriveling, bruising, sprouting, greening, visible mold, cracking, or discoloration.
4. **Coverage:** view count/sides seen, if multiple photos are used. One side with no visible lesion is not proof the whole item is clear.

The user-facing phrases should stay observational: **“No obvious surface deterioration in this photo,” “Visible deterioration in this photo,” “This photo is unclear—try another angle.”** Do not say “safe,” “good to eat,” “fresh for X days,” or “not spoiled” from RGB alone.

`minor_quality_change` should mean visible appearance change or damage without clear decay (for example bruising, mild shrivel, senescent spotting, or yellowing). It must not silently mean “still safe” or “still edible.” `clear_visible_decay` should require specific decay-like evidence such as visible fungal growth, wet/translucent breakdown, leaking tissue, or a clearly collapsed soft rot. These are image annotations, not pathogen diagnoses.

## Class-specific rubric proposals

### Apple

**Keep ripeness and defects separate.** Apple color varies by variety; for Honeycrisp, UC Davis says ground-color change is a maturity index while firmness may not change markedly during maturation and is a poor maturity index. Commercial quality includes firmness/crispness and freedom from decay, bruising, brown discoloration and other defects. [UC Davis Honeycrisp facts](https://postharvest.ucdavis.edu/produce-facts-sheets/apple)

- `visible_condition=none_obvious`: no visible rot or major surface breakdown in views captured. Normal cultivar color, lenticels, russeting, healed marks and small cosmetic blemishes are not decay by themselves.
- `minor_quality_change`: visible bruise, abrasion, healed scab/blemish, localized brown surface discoloration or shrivel, without visible soft/wet rot or mold. Preserve a separate multi-label defect code.
- `clear_visible_decay`: visible fuzzy mold, wet/soft-looking collapse, spreading dark lesion with breakdown or leakage.
- `maturity`: avoid universal ripe/unripe labels from color alone unless variety is known and a variety-specific reference chart exists. Otherwise `not_assessed`.

**Ambiguity:** bruising can be internal and absent from the visible side; dark pigment or russet can be normal. The model should abstain when the photo cannot distinguish a superficial mark from breakdown.

### Banana

**Make ripeness an ordinal scale separate from decay.** UC Davis describes bananas as harvested mature-green and ripened later; quality also considers physical damage, scars and decay. A seven-stage color chart can provide a local visual reference, but stage numbers represent peel color/ripening, not safety. [UC Davis banana facts](https://postharvest.ucdavis.edu/produce-facts-sheets/banana), [banana color stages](https://postharvest.org/wp-content/uploads/2023/12/PEF-2021-3rdEd_Training_of_Postharvest_Trainers_Manual.pdf#page=72)

Suggested ripeness field: `green`, `green_yellow`, `yellow`, `yellow_spotted`, `mostly_brown` (or use the source seven-stage chart with region/variety-specific photos). Suggested condition field:

- `none_obvious`: no visible mold, leakage or tissue collapse; peel spots/brown speckles alone can be a later ripening stage.
- `minor_quality_change`: extensive darkening, deep bruise, split peel, or visible shriveling, but no definite rot evidence.
- `clear_visible_decay`: visible mold, wet/oozing breakdown, or collapsed black/brown flesh visible through split peel.

**Ambiguity:** brown spotting is part of normal ripening, not a universal spoilage cue. Do not label ripe/overripe fruit rotten from peel darkness alone.

### Carrot

UC Davis describes good roots as firm, bright orange, with no green shoulders/core; quality defects include lack of firmness, poor color, cracks, green core and sunburn. Desiccation can cause wilting, shriveling and rubberiness. White blush on fresh-cut/abraded carrots can be dehydration, not decay. [UC Davis carrot facts](https://postharvest.ucdavis.edu/produce-facts-sheets/carrot), [USDA fresh-cut inspection guidance on white blush](https://www.ams.usda.gov/sites/default/files/media/FreshCutProduceInstructions.pdf#page=24)

- `none_obvious`: intact, usual cultivar color and shape; no clear mold or wet/soft-looking decay. Minor lateral-root hairiness or soil should not alone imply deterioration.
- `minor_quality_change`: visible limp/shriveled/rubber-like appearance, dry/white blush, superficial cracks, green shoulder, sunburn or discoloration. Since firmness is tactile, annotators should say `visible dehydration cue`, not claim measured softness.
- `clear_visible_decay`: obvious fungal growth, wet breakdown, extensive dark/soft-looking rot or leakage.
- **Do not use “white = mold”**: white blush is a known dehydration appearance, especially on cut/abraded surfaces. For whole carrots, white growth vs white dry surface may be uncertain; request another view or abstain.

### Cucumber

Cucumbers are harvested immature; yellowing can reflect advanced maturity, ethylene exposure or storage, and shriveling is a moisture-loss cue. UC Davis research links standardized RGB surface texture/color to gravimetric relative water content (RWC), but its numerical RWC thresholds are specific to that study and cannot be read from an ordinary photo. [Horticulture Australia cucumber guide](https://www.horticulture.com.au/globalassets/hort-innovation/resource-assets/vg13083-postharvest-guide-to-cucumber.pdf), [cucumber RWC study](https://www.mdpi.com/2311-7524/12/3/357)

- `none_obvious`: typical cultivar skin with no visible decay; green color is not a “ripeness” category for this immaturely harvested fruit.
- `minor_quality_change`: visible yellowing, pitting, wrinkling/shrivel, scuffs or bruising. Yellowing alone should be `yellowing/maturity_or_storage`, not rotten.
- `clear_visible_decay`: visible fuzzy mold, wet/soft collapse, spreading lesion or leakage.

**Ambiguity:** waxed, wrapped and thin-skinned varieties differ in gloss and texture. Do not infer RWC percentages or firmness from phone images unless independently validated for the same acquisition setup and cultivar.

### Grape

Postharvest grape quality cues include berry firmness, decay, cracked berries, stem browning, shriveling, sunburn/dried berries and insect injury. Stored berries can lose water/firmness and show desiccation, decay, berry drop and stem discoloration. [UC Davis grape facts](https://postharvest.ucdavis.edu/ar/produce-facts-sheets/grape), [image/storage study](https://link.springer.com/article/10.1007/s00217-023-04441-4)

- Annotate **berry-level defects** where possible: `mold/decay`, `cracked`, `shrivel/dried`, `stem_browning`, `sunburn/blemish`, `unknown_mark`.
- `none_obvious`: captured berries appear intact and plump without clear decay; note coverage because occluded berries can be missed.
- `minor_quality_change`: some visibly shriveled/dried berries, browned stems or cracks without mold/wet breakdown.
- `clear_visible_decay`: visible mold or wet breakdown on one or more berries.
- Cluster-level result should be `visible_decay_present` if any berry has a clear decay cue, while preserving per-berry count/area where feasible.

**Ambiguity:** natural bloom (waxy coating), cultivar color, stems drying, and detached berries can be mistaken for decay. The exterior image cannot verify berry firmness or the inside of an occluded bunch.

### Onion (dry bulb)

UC Davis dry-onion quality indices include mature, dry neck/scales, firmness, and absence of decay, greening, sprouting, bruising and other defects. Black mold appears as black discoloration/shriveling at neck or outer scales; Botrytis neck rot may start as watery decay near the neck with gray growth. A dry, papery outer skin is expected after curing. [UC Davis dry onion facts](https://postharvest.ucdavis.edu/ar/produce-facts-sheets/onions-dry), [Utah State Botrytis neck rot](https://extension.usu.edu/planthealth/research/botrytis-neck-rot)

- `none_obvious`: dry, intact outer scales and neck; no visible mold, wet decay or major breakdown.
- Separate binary/ordinal flags: `sprout_visible`, `green_scale`, `neck_wet_or_dark`, `outer_scale_damage`, `black_mold_suspected`, `soft_rot_suspected` (last two should be “suspected by appearance,” not pathogen identification).
- `minor_quality_change`: sprouting, greening, bruised or loose scales, dry superficial blemishes, without clear rot. Sprouting is not equivalent to decay.
- `clear_visible_decay`: watery/translucent, collapsed, leaking scales/tissue; visible fungal growth, dusty gray growth at neck, or characteristic black mold on outer scales.

**Ambiguity:** wet neck alone is not proof of decay; USDA inspection instructions note decay can require opening/cutting to confirm. Latent Botrytis neck rot may not show symptoms until after storage. [USDA onion-set inspection instructions](https://www.ams.usda.gov/sites/default/files/media/Onion_Sets_Inspection_Instructions.pdf#page=17)

### Orange

Maturity/market color is not decay: UC Davis lists color intensity/uniformity alongside firmness, freedom from decay and defects; harvest maturity also uses internal soluble-solids/acid ratio. Early fungal citrus decay may have no noticeable surface symptoms; a primary study found standard RGB/DC images could not reveal early decay, while structured-illumination images could. [UC Davis orange facts](https://postharvest.ucdavis.edu/produce-facts-sheets/orange), [early-decay SIRI study](https://www.frontiersin.org/journals/plant-science/articles/10.3389/fpls.2022.952942/full)

- `none_obvious`: no obvious surface breakdown or mold on captured views; wording must remain “no obvious surface decay in this photo.”
- `minor_quality_change`: bruising, abrasion, rind blemish, discoloration or shriveling without clear rot.
- `clear_visible_decay`: fuzzy growth or a distinct sunken/wet/soft-looking breakdown lesion.
- Keep orange/green color stage outside visible-condition label; greenish rind is not sufficient evidence of spoilage.

**Ambiguity:** sub-surface fungal decay may be invisible to RGB. Never infer internal soundness from a normal rind image.

### Potato

Potato “quality” spans multiple independent defects: sprouting, greening, bruising, scuffing/skinning, cracks, decay and internal disorders. Greening indicates light-exposed chlorophyll and is associated with glycoalkaloids; internal brown spot/hollow heart cannot be judged reliably from an intact exterior. [UC Davis potato facts](https://postharvest.ucdavis.edu/produce-facts-sheets/potato), [NDSU potato handling and greening note](https://www.ndsu.edu/agriculture/extension/publications/potatoes-garden-table)

- Record separate flags: `green_area`, `sprout`, `bruise/dark_spot`, `cut/crack`, `shriveled`, `visible_mold_or_rot`, `soil/occlusion`.
- `none_obvious`: no clear visible decay or substantial surface defect in viewed sides. This does not imply suitability/safety.
- `minor_quality_change`: greening, sprouting, superficial scuff/bruise or shriveling without visible rot.
- `clear_visible_decay`: visible mold, wet/slimy collapse, or extensive dark breakdown.

**Ambiguity and boundary:** greening is a quality/safety-relevant cue but not rot. Do not call a green or sprouted potato “spoiled” based on the image; do not give trimming/eating advice as a classifier output. Sprouts and green parts may be hidden, and internal defects are invisible.

### Tomato

Use the USDA six color stages only as a **maturity/ripeness** label for red-fleshed varieties: green (0% changed), breakers (≤10%), turning (>10–30%), pink (>30–60%), light red (>60–90%), red (>90%). Tomato quality/defect assessment is separate: UC Davis lists shape, uniformity, bruising, growth cracks, sunscald, injury, firmness and decay; firmness is tactile and internal maturity is not fully visible. [USDA color definitions](https://www.law.cornell.edu/cfr/text/7/51.1860), [USDA visual guide](https://www.ams.usda.gov/sites/default/files/media/Tomato_Visual_Aids%5B1%5D.pdf#page=16), [UC Davis tomato facts](https://postharvest.ucdavis.edu/produce-facts-sheets/tomato)

- `ripeness_stage`: map visible surface percentage to the six USDA stages only when fruit is a red-fleshed type and color is visible; otherwise `other_variety_or_unknown`.
- `none_obvious`: no obvious rot/visible mold in the view. Green mature-stage fruit can still be normal and not spoiled.
- `minor_quality_change`: cracks, bruises, sunscald, shrivel, puffiness or localized blemish without clear rot.
- `clear_visible_decay`: visible mold, wet breakdown, leakage or a clearly collapsed lesion.

**Ambiguity:** yellow, orange, purple and green varieties will violate red-tomato thresholds. Chilling injury, scars and bruises can resemble lesions; one view can miss blossom-end decay. Require variety-aware annotations or mark ripeness `not_assessed`.

## Annotation procedure

1. **Capture two or more sides when feasible**, with one image showing the whole item and closer views of suspected defects. Store one item ID across all its images.
2. **Blind annotators to date/storage group** during the visual pass to reduce label leakage from time/order. If the collection includes storage times, retain them as separate metadata.
3. **Annotate visible evidence first**, then apply the rubric. Do not ask annotators “is it fresh?” without definitions.
4. **Use two independent annotators** for at least a representative sample and adjudicate disagreements. Keep `uncertain`; do not force a class for unseen surfaces, blurred captures or ambiguous marks.
5. **Record defect type and area/extent** where possible, rather than just class. For clusters (grapes), annotate individual berries or a count/visible-area ratio.
6. **Keep maturity and visible decay as independent fields.** Examples: ripe + no visible decay; unripe + no visible decay; yellow cucumber + no visible decay; sprouted potato + no visible decay; visibly rotten apple.
7. **Split by physical specimen and source/lot**, never by individual images, for model evaluation. Keep a separate external set from other shops/devices/storage scenarios.
8. **Do not use the visual label as a safety label.** If later work wants eating-quality or safety claims, define them with qualified domain experts and appropriate non-image evidence.

## Minimum label ontology

```text
food_class: one of the 9 supported classes
assessability: assessable | uncertain | unsupported
visible_condition: none_obvious | minor_quality_change | clear_visible_decay | uncertain
maturity: food_specific value | not_assessed
visible_defects: multi-label set, possibly empty
view_coverage: one_side | multiple_sides | cluster_partial | unknown
annotator_id, adjudicated, specimen_id, source/lot, timestamp, device, storage_context
```

This ontology is intentionally about visible appearance. `none_obvious` means “no clear cue was seen in captured views,” not “fresh,” “safe,” or “has N days remaining.”

## Label-boundary summary

| Cue | Label as | Do not infer |
|---|---|---|
| Normal cultivar color / ordinary ripening spots | maturity attribute or normal appearance | Spoilage by default |
| Bruising, crack, scuff, sunscald, mild shrivel | minor quality change + defect flag | Rot or food safety status by itself |
| Visible mold, wet/translucent collapse, leakage, clear tissue breakdown | clear visible decay | Exact pathogen or unseen internal extent |
| Potato greening/sprout; onion sprout/green scale | separate defect/state flag | Rottenness by default |
| Normal exterior with unseen side/internal tissue | uncertain/limited coverage as appropriate | No decay anywhere; safety; days remaining |

## Sources

Primary or public-institution sources used above are linked in each class section: UC Davis Postharvest Research and Extension Center commodity sheets, USDA AMS/FSIS, and university extension/postharvest studies. The boundaries here are a proposed operational ontology derived from those sources and require review by a produce/postharvest specialist before collecting labels at scale.
