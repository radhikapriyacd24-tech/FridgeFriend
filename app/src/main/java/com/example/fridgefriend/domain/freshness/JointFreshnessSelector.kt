package com.example.fridgefriend.domain.freshness

/** Interprets joint food/condition scores only when both models agree. */
object JointFreshnessSelector {
    fun select(
        identifiedFood: SupportedFood,
        modelFoods: List<SupportedFood>,
        scores: FloatArray
    ): FreshnessAssessment {
        val foodIndex = modelFoods.indexOf(identifiedFood)
        if (foodIndex < 0) return FreshnessAssessment.UnsupportedFood
        val uncertain = FreshnessAssessment.NeedsRetake(RetakeReason.UNCERTAIN_CONDITION)
        if (scores.size != modelFoods.size * 2 ||
            scores.any { !it.isFinite() || it !in 0f..1f } ||
            kotlin.math.abs(scores.sum() - 1f) > .05f
        ) return uncertain

        val best = scores.indices.maxByOrNull { scores[it] } ?: return uncertain
        if (best / 2 != foodIndex || scores[best] < .60f) return uncertain
        val pairTotal = scores[foodIndex * 2] + scores[foodIndex * 2 + 1]
        if (pairTotal <= 0f) return uncertain
        val conditional = scores[best] / pairTotal
        if (conditional < .80f) return uncertain
        return FreshnessAssessment.Evaluated(
            identifiedFood,
            if (best % 2 == 0) VisibleCondition.NO_OBVIOUS_DETERIORATION
            else VisibleCondition.CLEAR_VISIBLE_DECAY,
            conditional
        )
    }
}
