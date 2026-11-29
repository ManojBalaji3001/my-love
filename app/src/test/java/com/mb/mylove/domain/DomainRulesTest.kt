package com.mb.mylove.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgeRulesTest {
    private val today = LocalDate.of(2026, 11, 29)

    @Test fun `a user who turns 13 today can use the app`() {
        assertTrue(AgeRules.canUseApp(LocalDate.of(2013, 11, 29), today))
    }

    @Test fun `a user one day short of 13 cannot use the app`() {
        assertFalse(AgeRules.canUseApp(LocalDate.of(2013, 11, 30), today))
    }

    @Test fun `a date of birth in the future is rejected`() {
        assertFalse(AgeRules.canUseApp(today.plusDays(1), today))
    }

    @Test fun `public features open on the 16th birthday and not before`() {
        assertTrue(AgeRules.canUsePublicFeatures(LocalDate.of(2010, 11, 29), today))
        assertFalse(AgeRules.canUsePublicFeatures(LocalDate.of(2010, 11, 30), today))
        assertFalse(AgeRules.canUsePublicFeatures(null, today))
    }

    @Test fun `age bands`() {
        assertEquals(AgeBand.UNDER_13, AgeRules.band(LocalDate.of(2014, 1, 1), today))
        assertEquals(AgeBand.AGE_13_TO_15, AgeRules.band(LocalDate.of(2012, 1, 1), today))
        assertEquals(AgeBand.AGE_16_TO_17, AgeRules.band(LocalDate.of(2009, 1, 1), today))
        assertEquals(AgeBand.ADULT, AgeRules.band(LocalDate.of(2000, 1, 1), today))
    }
}

class DateMathTest {
    private val today = LocalDate.of(2026, 11, 29)

    @Test fun `the first day together is day 1`() {
        assertEquals(1L, DateMath.daysTogether(today, today))
        assertEquals(366L, DateMath.daysTogether(LocalDate.of(2025, 11, 29), today))
    }

    @Test fun `a start date in the future has no day count`() {
        assertNull(DateMath.daysTogether(today.plusDays(1), today))
    }

    @Test fun `a yearly date today is zero days away`() {
        assertEquals(0L, DateMath.daysUntil(LocalDate.of(1999, 11, 29), true, today))
    }

    @Test fun `a yearly date that has passed this year rolls to next year`() {
        assertEquals(LocalDate.of(2027, 2, 14), DateMath.nextOccurrence(LocalDate.of(2020, 2, 14), true, today))
    }

    @Test fun `a one-off date in the past never comes up again`() {
        assertNull(DateMath.nextOccurrence(LocalDate.of(2020, 2, 14), false, today))
    }

    @Test fun `29 February is observed on the 28th outside leap years`() {
        assertEquals(LocalDate.of(2027, 2, 28), DateMath.nextOccurrence(LocalDate.of(2024, 2, 29), true, today))
        val in2028 = LocalDate.of(2028, 1, 1)
        assertEquals(LocalDate.of(2028, 2, 29), DateMath.nextOccurrence(LocalDate.of(2024, 2, 29), true, in2028))
    }

    @Test fun `years completed on the next occurrence`() {
        assertEquals(7, DateMath.yearsOnNextOccurrence(LocalDate.of(2020, 2, 14), today))
        assertEquals(0, DateMath.yearsOnNextOccurrence(LocalDate.of(2026, 12, 25), today))
    }
}

class QuestionPickerTest {
    @Test fun `the same date always gives the same question`() {
        val date = LocalDate.of(2026, 11, 29)
        assertEquals(QuestionPicker.indexFor(date, 60), QuestionPicker.indexFor(date, 60))
    }

    @Test fun `consecutive days give different questions and stay in range`() {
        val start = LocalDate.of(2026, 1, 1)
        val indexes = (0L until 60L).map { QuestionPicker.indexFor(start.plusDays(it), 60) }
        assertEquals(60, indexes.toSet().size)
        assertTrue(indexes.all { it in 0 until 60 })
    }

    @Test fun `dates before 1970 still give a valid index`() {
        assertTrue(QuestionPicker.indexFor(LocalDate.of(1960, 5, 5), 60) in 0 until 60)
    }
}

class PinHasherTest {
    @Test fun `a pin matches its own hash and no other`() {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash("4821", salt)
        assertTrue(PinHasher.matches("4821", salt, hash))
        assertFalse(PinHasher.matches("4822", salt, hash))
    }

    @Test fun `the same pin with a different salt gives a different hash`() {
        assertNotEquals(PinHasher.hash("4821", "aa"), PinHasher.hash("4821", "bb"))
    }

    @Test fun `pin format`() {
        assertTrue(PinHasher.isValidPin("1234"))
        assertTrue(PinHasher.isValidPin("12345678"))
        assertFalse(PinHasher.isValidPin("123"))
        assertFalse(PinHasher.isValidPin("123456789"))
        assertFalse(PinHasher.isValidPin("12a4"))
    }
}

class LanguagesTest {
    @Test fun `nine languages are offered`() = assertEquals(9, Languages.supported.size)

    @Test fun `support check ignores case and rejects others`() {
        assertTrue(Languages.isSupported("TA"))
        assertFalse(Languages.isSupported("ko"))
    }
}

class LoveIdTest {
    @org.junit.Test
    fun generatedIdsAreValidAndAvoidLookAlikes() {
        repeat(500) {
            val id = LoveId.generate(kotlin.random.Random(it))
            org.junit.Assert.assertTrue(id, LoveId.isValid(id))
            org.junit.Assert.assertTrue(id.none { c -> c in "01OI" })
        }
    }

    @org.junit.Test
    fun normalizeTidiesTypedAndScannedInput() {
        org.junit.Assert.assertEquals("ABC234", LoveId.normalize(" abc-234 "))
        org.junit.Assert.assertEquals("ABC234", LoveId.normalize("MYLOVE:ABC234"))
        org.junit.Assert.assertEquals("ABC234", LoveId.normalize("mylove:abc 234"))
    }

    @org.junit.Test
    fun rejectsWrongLengthAndLookAlikes() {
        org.junit.Assert.assertFalse(LoveId.isValid("ABC23"))
        org.junit.Assert.assertFalse(LoveId.isValid("ABC2345"))
        org.junit.Assert.assertFalse(LoveId.isValid("ABC0O1"))
        org.junit.Assert.assertFalse(LoveId.isValid("abc234"))
    }
}

class AdRulesTest {
    private fun appOpen(
        firstLaunch: Boolean = false,
        fromNotification: Boolean = false,
        intimate: Boolean = false,
        backgroundedFor: Long? = 60_000,
        lastShown: Long? = null,
        now: Long = 1_000_000,
    ) = AdRules.canShowAppOpen(now, firstLaunch, fromNotification, intimate, backgroundedFor, lastShown)

    @org.junit.Test
    fun interstitialsAreAtLeastSixtySecondsApart() {
        org.junit.Assert.assertTrue(AdRules.canShowInterstitial(now = 5_000, lastShown = null))
        org.junit.Assert.assertFalse(AdRules.canShowInterstitial(now = 100_000, lastShown = 40_001))
        org.junit.Assert.assertTrue(AdRules.canShowInterstitial(now = 100_000, lastShown = 40_000))
    }

    @org.junit.Test
    fun appOpenAdShowsOnAnOrdinaryReturn() {
        org.junit.Assert.assertTrue(appOpen())
        org.junit.Assert.assertTrue(appOpen(backgroundedFor = null))
    }

    @org.junit.Test
    fun appOpenAdIsHeldBackWhenTheScopeSaysSo() {
        org.junit.Assert.assertFalse(appOpen(firstLaunch = true))
        org.junit.Assert.assertFalse(appOpen(fromNotification = true))
        org.junit.Assert.assertFalse(appOpen(intimate = true))
        org.junit.Assert.assertFalse(appOpen(backgroundedFor = 3_000))
        org.junit.Assert.assertFalse(appOpen(lastShown = 1_000_000 - 30_000))
    }

    @org.junit.Test
    fun journalCheckinAndSignInScreensAreIntimate() {
        org.junit.Assert.assertTrue(AdRules.isIntimate("journal/{personId}"))
        org.junit.Assert.assertTrue(AdRules.isIntimate("journals"))
        org.junit.Assert.assertTrue(AdRules.isIntimate("checkin"))
        org.junit.Assert.assertFalse(AdRules.isIntimate("vibe"))
        org.junit.Assert.assertFalse(AdRules.isIntimate("calendar"))
        org.junit.Assert.assertFalse(AdRules.isIntimate(null))
    }
}
