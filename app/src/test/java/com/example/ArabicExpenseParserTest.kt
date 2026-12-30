package com.example

import com.example.data.ExpenseCategory
import com.example.domain.ArabicExpenseParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicExpenseParserTest {

    @Test
    fun parsesWesternDigitsAndFoodCategory() {
        val result = ArabicExpenseParser.parse("دفعت 45 ريال غداء مطعم")
        assertEquals(45.0, result.amount ?: 0.0, 0.01)
        assertEquals(ExpenseCategory.FOOD, result.category)
        assertTrue(result.wasAutoCategorized)
        assertEquals("غداء مطعم", result.note)
    }

    @Test
    fun parsesArabicIndicDigitsAndBillsCategory() {
        val result = ArabicExpenseParser.parse("فاتورة كهرباء ١٥٠٫٥")
        assertEquals(150.5, result.amount ?: 0.0, 0.01)
        assertEquals(ExpenseCategory.BILLS, result.category)
        assertTrue(result.wasAutoCategorized)
    }

    @Test
    fun parsesSpokenArabicNumberAndCarCategory() {
        val result = ArabicExpenseParser.parse("بنزين مية وعشرين")
        assertEquals(120.0, result.amount ?: 0.0, 0.01)
        assertEquals(ExpenseCategory.CAR, result.category)
        assertEquals("بنزين", result.note)
    }

    @Test
    fun parsesShoppingAndHalfAmount() {
        val result = ArabicExpenseParser.parse("شريت ملابس بـ 99 ونص")
        assertEquals(99.5, result.amount ?: 0.0, 0.01)
        assertEquals(ExpenseCategory.SHOPPING, result.category)
    }

    @Test
    fun fallsBackToOtherWhenNoKeywordMatches() {
        val result = ArabicExpenseParser.parse("هدفت مبلغ 30")
        assertEquals(30.0, result.amount ?: 0.0, 0.01)
        assertEquals(ExpenseCategory.OTHER, result.category)
    }
}
