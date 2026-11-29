package com.mb.mylove.domain

import java.time.LocalDate

object QuestionPicker {
    /**
     * Everyone gets the same question on the same day, chosen only from the date, so it works
     * offline and two partners on different phones always see the same one.
     */
    fun indexFor(date: LocalDate, bankSize: Int): Int {
        require(bankSize > 0) { "The question bank is empty" }
        return Math.floorMod(date.toEpochDay(), bankSize.toLong()).toInt()
    }
}
