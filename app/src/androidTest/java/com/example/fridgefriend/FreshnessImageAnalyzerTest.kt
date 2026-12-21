package com.example.fridgefriend

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fridgefriend.data.image.FreshnessImageAnalyzer
import com.example.fridgefriend.domain.freshness.FreshnessAssessment
import com.example.fridgefriend.domain.freshness.SupportedFood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FreshnessImageAnalyzerTest {
    @Test
    fun shippedModelLoadsAndRunsOnDevice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(240, 160, Bitmap.Config.ARGB_8888)
        try {
            FreshnessImageAnalyzer(context).use { analyzer ->
                assertNotEquals(FreshnessAssessment.UnsupportedFood, analyzer.assess(bitmap, SupportedFood.APPLE))
                assertEquals(FreshnessAssessment.UnsupportedFood, analyzer.assess(bitmap, SupportedFood.ONION))
            }
        } finally {
            bitmap.recycle()
        }
    }
}
