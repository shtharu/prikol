package com.lifequest.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceVoiceParserTest {
    @Test fun parsesExpenseAndCategory() {
        val result = FinanceVoiceParser.parse("Потратил 450 рублей на продукты")
        assertEquals("EXPENSE", result?.type)
        assertEquals(450L, result?.amount)
        assertEquals("Продукты", result?.category)
    }

    @Test fun parsesIncome() {
        val result = FinanceVoiceParser.parse("Получил зарплату 18000 рублей")
        assertEquals("INCOME", result?.type)
        assertEquals(18000L, result?.amount)
        assertEquals("Зарплата", result?.category)
    }

    @Test fun rejectsPhraseWithoutAmount() {
        assertNull(FinanceVoiceParser.parse("Купил продукты"))
    }
}
