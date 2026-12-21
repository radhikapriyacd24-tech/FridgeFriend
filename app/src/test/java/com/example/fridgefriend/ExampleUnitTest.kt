package com.example.fridgefriend

import com.example.fridgefriend.domain.expiry.ExpiryDateParser
import com.example.fridgefriend.domain.expiry.ExpiryStatus
import com.example.fridgefriend.domain.expiry.ExpiryStatusClassifier
import org.junit.Test

import org.junit.Assert.*

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun expiryDateParserRejectsImpossibleDatesAndTrailingText() {
        assertNotNull(ExpiryDateParser.parse("28/02/2027"))
        assertNull(ExpiryDateParser.parse("31/02/2027"))
        assertNull(ExpiryDateParser.parse("28/02/2027junk"))
        assertNull(ExpiryDateParser.parse("2027-02-28"))
        assertNull(ExpiryDateParser.parse("1/2/2027"))
        assertNotNull(ExpiryDateParser.parse("01/02/2027"))
    }

    @Test
    fun expiryAssessmentUsesTheSevenDayWindowWithoutClaimingFreshness() {
        val today = ExpiryDateParser.parse("20/02/2027")!!

        assertEquals(ExpiryStatus.EXPIRED,
            ExpiryStatusClassifier.classify("19/02/2027", today))
        assertEquals(ExpiryStatus.EXPIRING_SOON,
            ExpiryStatusClassifier.classify("20/02/2027", today))
        assertEquals(ExpiryStatus.EXPIRING_SOON,
            ExpiryStatusClassifier.classify("27/02/2027", today))
        assertEquals(ExpiryStatus.WITHIN_EXPIRY_DATE,
            ExpiryStatusClassifier.classify("28/02/2027", today))
        assertEquals(ExpiryStatus.INVALID_DATE,
            ExpiryStatusClassifier.classify("31/02/2027", today))
    }
}
