package com.example.fridgefriend.domain.freshness

/** Supported food classes for the first visible-condition assessment contract. */
enum class SupportedFood(val displayName: String) {
    APPLE("Apple"),
    BANANA("Banana"),
    CARROT("Carrot"),
    CUCUMBER("Cucumber"),
    GRAPE("Grape"),
    ONION("Onion"),
    ORANGE("Orange"),
    POTATO("Potato"),
    TOMATO("Tomato")
}

/** Observable surface condition only; this is not a food-safety or days-remaining label. */
enum class VisibleCondition {
    NO_OBVIOUS_DETERIORATION,
    MINOR_QUALITY_CHANGE,
    CLEAR_VISIBLE_DECAY
}

/** Optional visual evidence attached to a condition result. */
enum class VisibleCue {
    MOLD_LIKE_GROWTH,
    WET_OR_SOFT_BREAKDOWN,
    SHRIVELING,
    BRUISING,
    CRACKING,
    SPROUTING,
    GREENING,
    DISCOLORATION,
    OTHER
}

/** A model result or an explicit abstention when the image cannot be assessed. */
sealed interface FreshnessAssessment {
    data class Evaluated(
        val food: SupportedFood,
        val condition: VisibleCondition,
        val confidence: Float,
        val maturity: String? = null,
        val cues: Set<VisibleCue> = emptySet()
    ) : FreshnessAssessment {
        init {
            require(confidence.isFinite() && confidence in 0f..1f) {
                "Freshness confidence must be finite and between zero and one."
            }
        }
    }

    data class NeedsRetake(val reason: RetakeReason) : FreshnessAssessment

    data object UnsupportedFood : FreshnessAssessment
}

enum class RetakeReason {
    POOR_VISIBILITY,
    ITEM_TOO_SMALL,
    MULTIPLE_ITEMS,
    UNCERTAIN_CONDITION
}

data class FreshnessMessage(
    val title: String,
    val body: String,
    val action: String
)

/** Maps domain outcomes to short, non-diagnostic messages suitable for a popup or result card. */
object FreshnessMessageMapper {
    fun map(assessment: FreshnessAssessment): FreshnessMessage = when (assessment) {
        is FreshnessAssessment.Evaluated -> when (assessment.condition) {
            VisibleCondition.NO_OBVIOUS_DETERIORATION -> FreshnessMessage(
                title = assessment.food.displayName,
                body = "No obvious surface deterioration is visible in this photo.",
                action = "Show another side if you want to check the whole item."
            )

            VisibleCondition.MINOR_QUALITY_CHANGE -> FreshnessMessage(
                title = assessment.food.displayName,
                body = "Some visible quality changes were detected. " +
                    "Ripeness is assessed separately from decay.",
                action = "Check the visible cues"
            )

            VisibleCondition.CLEAR_VISIBLE_DECAY -> FreshnessMessage(
                title = assessment.food.displayName,
                body = "Visible deterioration was detected in this photo. Check the item manually.",
                action = "This is not a food-safety assessment."
            )
        }

        is FreshnessAssessment.NeedsRetake -> when (assessment.reason) {
            RetakeReason.POOR_VISIBILITY -> FreshnessMessage(
                title = "Can’t assess this photo",
                body = "Move closer, use good light, and show one item clearly.",
                action = "Try another photo"
            )

            RetakeReason.ITEM_TOO_SMALL -> FreshnessMessage(
                title = "Can’t assess this photo",
                body = "Move closer so the food fills more of the photo.",
                action = "Try another photo"
            )

            RetakeReason.MULTIPLE_ITEMS -> FreshnessMessage(
                title = "Choose one item",
                body = "Show one food item at a time so I can assess it clearly.",
                action = "Try another photo"
            )

            RetakeReason.UNCERTAIN_CONDITION -> FreshnessMessage(
                title = "Can’t tell from this side",
                body = "Turn the item and show another side in good light.",
                action = "Try another photo"
            )
        }

        FreshnessAssessment.UnsupportedFood -> FreshnessMessage(
            title = "Freshness not supported",
            body = "I can identify this item, but can’t assess its visible condition yet.",
            action = "Check it manually"
        )
    }
}
