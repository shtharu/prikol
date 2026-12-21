package com.lifequest.app.domain

data class VoiceTransactionDraft(
    val type: String,
    val amount: Long,
    val category: String,
    val title: String
)

/** Conservative offline parser: extracts a clearly spoken amount and suggests a category. */
object FinanceVoiceParser {
    fun parse(phrase: String): VoiceTransactionDraft? {
        val text = phrase.trim()
        if (text.isBlank()) return null
        val match = Regex("""(?<!\\d)(\\d[\\d\\s]*(?:[.,]\\d{1,2})?)""").find(text) ?: return null
        val amount = match.value.replace(" ", "").replace(",", ".").toDoubleOrNull()?.toLong() ?: return null
        if (amount <= 0L || amount > 100_000_000L) return null
        val lower = text.lowercase()
        val type = if (listOf("получ", "приш", "заработ", "зарплат", "доход", "преми").any { lower.contains(it) }) "INCOME" else "EXPENSE"
        val category = when {
            listOf("аренд", "квартир").any { lower.contains(it) } -> "Жильё"
            listOf("продукт", "магазин", "супермаркет", "еда").any { lower.contains(it) } -> "Продукты"
            listOf("кофе", "кафе", "ресторан", "обед", "ужин", "завтрак").any { lower.contains(it) } -> "Кафе и еда"
            listOf("такси", "автобус", "метро", "бензин", "транспорт").any { lower.contains(it) } -> "Транспорт"
            listOf("телефон", "связь", "интернет").any { lower.contains(it) } -> "Связь"
            listOf("врач", "аптек", "лекарств", "здоров").any { lower.contains(it) } -> "Здоровье"
            listOf("долг", "кредит", "займ", "коллектор").any { lower.contains(it) } -> "Долги"
            listOf("зарплат", "работ", "аванс", "преми").any { lower.contains(it) } -> "Зарплата"
            listOf("одежд", "обув").any { lower.contains(it) } -> "Одежда"
            listOf("подписк").any { lower.contains(it) } -> "Подписки"
            else -> if (type == "INCOME") "Другой доход" else "Другое"
        }
        return VoiceTransactionDraft(type, amount, category, text.take(90))
    }
}
