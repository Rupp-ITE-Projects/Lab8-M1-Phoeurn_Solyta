package com.example.hooligan

import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

fun formatExpenseForShare(expense: Expense): String {
    val amountWithCurrency = if (expense.currency.equals("KHR", ignoreCase = true)) {
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(expense.amount.roundToLong())
        "$formatted KHR"
    } else {
        val formatted = String.format(Locale.US, "%.2f", expense.amount)
        "$formatted ${expense.currency.uppercase(Locale.US)}"
    }

    val formattedDate = expense.date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))
    val parts = mutableListOf(amountWithCurrency, expense.category, formattedDate)
    expense.remark?.trim()?.takeIf { it.isNotEmpty() }?.let { parts.add(it) }
    return parts.joinToString(", ")
}
