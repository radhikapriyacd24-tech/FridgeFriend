package com.example.fridgefriend

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class FoodPredictionSelectorTest {
    private val labels = listOf("Apple", "Banana", "Carrot")

    @Test
    fun jointModelCanResolveDisagreeingIdentityModels() {
        val match = FoodPredictionSelector.resolveWithJointEvidence(
            listOf("Apple", "Potato"),
            listOf(floatArrayOf(.02f, .98f), floatArrayOf(.97f, .03f)),
            listOf("Apple", "Potato"), floatArrayOf(.90f, .01f, .02f, .07f)
        )
        assertEquals("Apple", match?.foodName)
    }

    @Test
    fun jointModelCannotResolveWithoutStrongIndependentAgreement() {
        assertNull(FoodPredictionSelector.resolveWithJointEvidence(
            listOf("Apple", "Potato"),
            listOf(floatArrayOf(.55f, .45f), floatArrayOf(.40f, .60f)),
            listOf("Apple", "Potato"), floatArrayOf(.90f, .01f, .02f, .07f)
        ))
        assertNull(FoodPredictionSelector.resolveWithJointEvidence(
            listOf("Apple", "Potato"), listOf(floatArrayOf(.98f, .02f)),
            listOf("Apple", "Potato"), floatArrayOf(.48f, .02f, .48f, .02f)
        ))
    }

    @Test
    fun averagesRotatedPredictionsSoOneBadAngleDoesNotWinAlone() {
        val averaged = FoodPredictionSelector.averageRotatedPredictions(
            listOf(
                floatArrayOf(0.70f, 0.30f),
                floatArrayOf(0.20f, 0.80f),
                floatArrayOf(0.80f, 0.20f),
                floatArrayOf(0.70f, 0.30f)
            )
        )

        assertEquals(0.60f, averaged?.get(0) ?: 0f, 0.0001f)
        assertEquals(0.40f, averaged?.get(1) ?: 0f, 0.0001f)
        assertEquals("Apple", FoodPredictionSelector.select(
            listOf("Apple", "Onion"), averaged!!, 0.6f
        )?.foodName)
    }

    @Test
    fun rejectsInconsistentRotatedPredictionShapes() {
        assertNull(
            FoodPredictionSelector.averageRotatedPredictions(
                listOf(floatArrayOf(0.8f, 0.2f), floatArrayOf(0.4f))
            )
        )
    }

    @Test
    fun returnsTheExactFoodLabelWithoutPresentationText() {
        val match = FoodPredictionSelector.select(
            labels,
            floatArrayOf(0.91f, 0.06f, 0.03f),
            minimumConfidence = 0.5f
        )

        assertEquals("Apple", match?.foodName)
        assertEquals(0.91f, match?.confidence)
    }

    @Test
    fun rejectsLowConfidencePredictionsInsteadOfGuessing() {
        val match = FoodPredictionSelector.select(
            labels,
            floatArrayOf(0.41f, 0.35f, 0.24f),
            minimumConfidence = 0.5f
        )

        assertNull(match)
    }

    @Test
    fun rejectsMismatchedLabelsAndModelScores() {
        assertThrows(IllegalArgumentException::class.java) {
            FoodPredictionSelector.select(labels, floatArrayOf(0.8f, 0.2f), 0.5f)
        }
    }

    @Test
    fun rejectsNonFiniteModelScores() {
        assertThrows(IllegalArgumentException::class.java) {
            FoodPredictionSelector.select(labels, floatArrayOf(0.8f, Float.NaN, 0f), 0.5f)
        }
    }
}
