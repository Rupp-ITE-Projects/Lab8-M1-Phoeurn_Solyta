package com.example.hooligan

import com.example.hooligan.data.ReceiptPhotoStorage
import com.example.hooligan.notifications.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

class Lab8LogicTest {

    @Test
    fun formatExpenseForShare_matchesExpectedKhrFormatWithRemark() {
        val expense = Expense(
            id = "exp-1",
            amount = 12_000.0,
            currency = "KHR",
            category = "Food",
            date = LocalDate.of(2026, 3, 5),
            remark = "lunch with friends"
        )

        assertEquals(
            "12,000 KHR, Food, 5 March, lunch with friends",
            formatExpenseForShare(expense)
        )
    }

    @Test
    fun formatExpenseForShare_omitsBlankRemarkAndFormatsUsd() {
        val expense = Expense(
            id = "exp-2",
            amount = 15.5,
            currency = "USD",
            category = "Drinks",
            date = LocalDate.of(2026, 4, 12),
            remark = "   "
        )

        assertEquals(
            "15.50 USD, Drinks, 12 April",
            formatExpenseForShare(expense)
        )
    }

    @Test
    fun isThisMonthOverBudget_countsAllCategoriesThisMonthOnly() {
        val month = YearMonth.of(2026, 5)
        val expenses = listOf(
            Expense("1", 40.0, "USD", "Food", LocalDate.of(2026, 5, 2), null),
            Expense("2", 80_000.0, "KHR", "Transport", LocalDate.of(2026, 5, 10), "Grab"), // 20 USD
            Expense("3", 500.0, "USD", "Shopping", LocalDate.of(2026, 4, 28), "Previous month")
        )

        assertFalse(isThisMonthOverBudget(expenses, monthlyBudgetUsd = 60.0, month = month))
        assertTrue(isThisMonthOverBudget(expenses, monthlyBudgetUsd = 59.99, month = month))
    }

    @Test
    fun buildBudgetWarningBody_includesCategoryAndRemarkWhenPresent() {
        val withRemark = Expense("1", 10.0, "USD", "Food", LocalDate.of(2026, 5, 1), "Dinner")
        val withoutRemark = Expense("2", 10.0, "USD", "Shopping", LocalDate.of(2026, 5, 1), null)

        assertEquals("Food: Dinner", NotificationHelper.buildBudgetWarningBody(withRemark))
        assertEquals("Shopping", NotificationHelper.buildBudgetWarningBody(withoutRemark))
    }

    @Test
    fun receiptFile_usesFilesDirAndExpenseIdAsFileName() {
        val fakeFilesDir = File("fake_files_dir")
        val file = ReceiptPhotoStorage.receiptFile(fakeFilesDir, "expense_42")

        assertEquals(fakeFilesDir, file.parentFile)
        assertEquals("expense_42", file.name)
    }
}
