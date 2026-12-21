package com.example.fridgefriend.domain.freshness

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JointFreshnessSelectorTest {
    private val foods = listOf(SupportedFood.APPLE, SupportedFood.BANANA)

    @Test fun selectsConditionForMatchingFood() {
        val result = JointFreshnessSelector.select(
            SupportedFood.APPLE, foods, floatArrayOf(.90f, .05f, .03f, .02f)
        )
        assertTrue(result is FreshnessAssessment.Evaluated)
        assertEquals(VisibleCondition.NO_OBVIOUS_DETERIORATION,
            (result as FreshnessAssessment.Evaluated).condition)
    }

    @Test fun abstainsWhenModelsDisagreeOrFoodIsUnsupported() {
        assertTrue(JointFreshnessSelector.select(SupportedFood.APPLE, foods,
            floatArrayOf(.05f, .05f, .85f, .05f)) is FreshnessAssessment.NeedsRetake)
        assertEquals(FreshnessAssessment.UnsupportedFood, JointFreshnessSelector.select(
            SupportedFood.ONION, foods, floatArrayOf(.9f, .05f, .03f, .02f)))
    }

    @Test fun abstainsOnAmbiguousOrInvalidScores() {
        for (scores in listOf(floatArrayOf(.46f, .44f, .05f, .05f),
            floatArrayOf(Float.NaN, 0f, 0f, 1f), floatArrayOf(.9f))) {
            assertTrue(JointFreshnessSelector.select(SupportedFood.APPLE, foods, scores)
                is FreshnessAssessment.NeedsRetake)
        }
    }

    @Test fun selectsVisibleDecayForMatchingFood() {
        val result = JointFreshnessSelector.select(SupportedFood.BANANA, foods,
            floatArrayOf(.01f, .01f, .04f, .94f)) as FreshnessAssessment.Evaluated
        assertEquals(VisibleCondition.CLEAR_VISIBLE_DECAY, result.condition)
    }
}
