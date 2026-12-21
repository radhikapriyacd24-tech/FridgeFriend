package com.example.fridgefriend.domain.freshness

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FreshnessMessageMapperTest {

    @Test
    fun noObviousDeteriorationIsScopedToThePhoto() {
        val message = FreshnessMessageMapper.map(
            FreshnessAssessment.Evaluated(
                food = SupportedFood.APPLE,
                condition = VisibleCondition.NO_OBVIOUS_DETERIORATION,
                confidence = 0.91f
            )
        )

        assertEquals("Apple", message.title)
        assertEquals(
            "No obvious surface deterioration is visible in this photo.",
            message.body
        )
        assertEquals("Show another side if you want to check the whole item.", message.action)
    }

    @Test
    fun visibleDecayRequestsManualCheckWithoutMakingSafetyClaims() {
        val message = FreshnessMessageMapper.map(
            FreshnessAssessment.Evaluated(
                food = SupportedFood.ORANGE,
                condition = VisibleCondition.CLEAR_VISIBLE_DECAY,
                confidence = 0.88f,
                cues = setOf(VisibleCue.MOLD_LIKE_GROWTH)
            )
        )

        assertEquals("Orange", message.title)
        assertEquals(
            "Visible deterioration was detected in this photo. Check the item manually.",
            message.body
        )
        assertEquals("This is not a food-safety assessment.", message.action)
    }

    @Test
    fun uncertainPhotoGivesConcreteRetakeGuidance() {
        val message = FreshnessMessageMapper.map(
            FreshnessAssessment.NeedsRetake(RetakeReason.POOR_VISIBILITY)
        )

        assertEquals("Can’t assess this photo", message.title)
        assertEquals(
            "Move closer, use good light, and show one item clearly.",
            message.body
        )
        assertEquals("Try another photo", message.action)
    }

    @Test
    fun unsupportedFoodDoesNotPretendToAssessFreshness() {
        val message = FreshnessMessageMapper.map(FreshnessAssessment.UnsupportedFood)

        assertEquals("Freshness not supported", message.title)
        assertEquals(
            "I can identify this item, but can’t assess its visible condition yet.",
            message.body
        )
        assertEquals("Check it manually", message.action)
    }

    @Test
    fun minorAppearanceChangesAreNotCalledRotten() {
        val message = FreshnessMessageMapper.map(
            FreshnessAssessment.Evaluated(
                food = SupportedFood.BANANA,
                condition = VisibleCondition.MINOR_QUALITY_CHANGE,
                confidence = 0.76f,
                maturity = "yellow_spotted",
                cues = setOf(VisibleCue.SHRIVELING)
            )
        )

        assertEquals("Banana", message.title)
        assertEquals(
            "Some visible quality changes were detected. Ripeness is assessed separately from decay.",
            message.body
        )
        assertEquals("Check the visible cues", message.action)
    }

    @Test
    fun rejectsInvalidConfidenceAtTheModelBoundary() {
        assertThrows(IllegalArgumentException::class.java) {
            FreshnessAssessment.Evaluated(
                food = SupportedFood.APPLE,
                condition = VisibleCondition.NO_OBVIOUS_DETERIORATION,
                confidence = Float.NaN
            )
        }
    }
}
