package com.tecsup.petmin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedingScheduleValidatorTest {
    @Test
    fun parsesValidTimeAndAmount() {
        assertEquals(
            FeedingScheduleValidation.Valid(timeMinutes = 8 * 60 + 30, amountGrams = 45),
            FeedingScheduleValidator.validate("08:30", "45")
        )
    }

    @Test
    fun acceptsTimeAndAmountAtBoundaries() {
        assertEquals(
            FeedingScheduleValidation.Valid(timeMinutes = 0, amountGrams = 1),
            FeedingScheduleValidator.validate("00:00", "1")
        )
        assertEquals(
            FeedingScheduleValidation.Valid(timeMinutes = 1439, amountGrams = 5000),
            FeedingScheduleValidator.validate("23:59", "5000")
        )
    }

    @Test
    fun trimsValidInput() {
        assertEquals(
            FeedingScheduleValidation.Valid(timeMinutes = 8 * 60 + 30, amountGrams = 45),
            FeedingScheduleValidator.validate(" 08:30 ", " 45 ")
        )
    }

    @Test
    fun rejectsMalformedAndOutOfRangeTimes() {
        listOf("24:00", "8:30", "08:60", "08.30", "").forEach { time ->
            assertTrue("Expected invalid time $time", FeedingScheduleValidator.validate(time, "45") is FeedingScheduleValidation.Invalid)
        }
    }

    @Test
    fun rejectsMissingNonNumericAndOutOfRangeAmounts() {
        listOf("", "abc", "0", "5001", "-1").forEach { amount ->
            assertTrue("Expected invalid amount $amount", FeedingScheduleValidator.validate("08:30", amount) is FeedingScheduleValidation.Invalid)
        }
    }
}
