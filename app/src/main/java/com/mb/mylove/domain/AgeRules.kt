package com.mb.mylove.domain

import java.time.LocalDate
import java.time.Period

/** The only age information that will ever leave the phone, once sign-in exists. */
enum class AgeBand { UNDER_13, AGE_13_TO_15, AGE_16_TO_17, ADULT }

object AgeRules {
    const val MINIMUM_AGE = 13
    const val PUBLIC_FEATURES_AGE = 16

    fun ageOn(dateOfBirth: LocalDate, today: LocalDate): Int = Period.between(dateOfBirth, today).years

    fun band(dateOfBirth: LocalDate, today: LocalDate): AgeBand {
        val age = ageOn(dateOfBirth, today)
        return when {
            age < MINIMUM_AGE -> AgeBand.UNDER_13
            age < PUBLIC_FEATURES_AGE -> AgeBand.AGE_13_TO_15
            age < 18 -> AgeBand.AGE_16_TO_17
            else -> AgeBand.ADULT
        }
    }

    fun canUseApp(dateOfBirth: LocalDate, today: LocalDate): Boolean =
        !dateOfBirth.isAfter(today) && band(dateOfBirth, today) != AgeBand.UNDER_13

    /** Stories and appearing on the Couple Goals Board are for users aged 16 and over. */
    fun canUsePublicFeatures(dateOfBirth: LocalDate?, today: LocalDate): Boolean =
        dateOfBirth != null && ageOn(dateOfBirth, today) >= PUBLIC_FEATURES_AGE
}
