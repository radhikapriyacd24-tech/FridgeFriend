package com.example.fridgefriend

/** Converts model scores into a safe, label-only food match. */
object FoodPredictionSelector {
    data class Match(val foodName: String, val confidence: Float)

    /** Resolve an ensemble disagreement only with strong joint and independent identity evidence. */
    fun resolveWithJointEvidence(
        identityLabels: List<String>,
        identityModels: List<FloatArray>,
        jointFoods: List<String>,
        jointScores: FloatArray
    ): Match? {
        fun valid(scores: FloatArray, size: Int) = scores.size == size &&
            scores.all { it.isFinite() && it in 0f..1f } &&
            kotlin.math.abs(scores.sum() - 1f) <= .05f
        if (identityLabels.isEmpty() || jointFoods.isEmpty() || identityModels.isEmpty() ||
            identityModels.any { !valid(it, identityLabels.size) } ||
            !valid(jointScores, jointFoods.size * 2)
        ) return null
        val foodScores = FloatArray(jointFoods.size) { jointScores[2 * it] + jointScores[2 * it + 1] }
        val best = foodScores.indices.maxByOrNull { foodScores[it] } ?: return null
        val runnerUp = foodScores.indices.filter { it != best }.maxOfOrNull { foodScores[it] } ?: 0f
        if (foodScores[best] < .85f || foodScores[best] - runnerUp < .30f) return null
        val identityIndex = identityLabels.indexOf(jointFoods[best])
        if (identityIndex < 0 || identityModels.none { it[identityIndex] >= .75f }) return null
        return Match(jointFoods[best], foodScores[best])
    }

    fun averageRotatedPredictions(predictions: List<FloatArray>): FloatArray? {
        if (predictions.isEmpty()) return null
        val size = predictions.first().size
        if (size == 0 || predictions.any { it.size != size }) return null
        return FloatArray(size) { index ->
            predictions.sumOf { it[index].toDouble() }.toFloat() / predictions.size
        }
    }

    fun select(
        labels: List<String>,
        scores: FloatArray,
        minimumConfidence: Float
    ): Match? {
        require(labels.isNotEmpty()) { "Food labels are empty." }
        require(labels.size == scores.size) {
            "The model returned ${scores.size} scores for ${labels.size} labels."
        }
        require(minimumConfidence in 0f..1f) { "Confidence threshold must be between 0 and 1." }
        require(scores.all { it.isFinite() && it in 0f..1f }) {
            "The model returned invalid confidence scores."
        }

        val bestIndex = scores.indices.maxByOrNull { scores[it] }
            ?: throw IllegalStateException("The model returned no scores.")
        val confidence = scores[bestIndex]
        return if (confidence >= minimumConfidence) {
            Match(labels[bestIndex], confidence)
        } else {
            null
        }
    }
}
