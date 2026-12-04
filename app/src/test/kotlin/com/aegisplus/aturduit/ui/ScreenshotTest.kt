package com.aegisplus.aturduit.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import com.aegisplus.aturduit.SampleData
import com.aegisplus.aturduit.data.TransactionType
import com.aegisplus.aturduit.domain.Allocation
import com.aegisplus.aturduit.domain.AnalysisCalculator
import com.aegisplus.aturduit.domain.BudgetCalculator
import com.aegisplus.aturduit.ui.analysis.AnalysisContent
import com.aegisplus.aturduit.ui.budget.BudgetContent
import com.aegisplus.aturduit.ui.budget.BudgetUiState
import com.aegisplus.aturduit.ui.home.HomeContent
import com.aegisplus.aturduit.ui.home.HomeUiState
import com.aegisplus.aturduit.ui.theme.AturDuitTheme
import com.aegisplus.aturduit.ui.transactions.DaySection
import com.aegisplus.aturduit.ui.transactions.EditorContent
import com.aegisplus.aturduit.ui.transactions.EditorUiState
import com.aegisplus.aturduit.ui.transactions.TransactionFilter
import com.aegisplus.aturduit.ui.transactions.TransactionsContent
import com.aegisplus.aturduit.ui.transactions.TransactionsUiState
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Merender tiap layar dengan data contoh ke `build/outputs/roborazzi/`.
 * Jalankan dengan `./gradlew recordRoborazziDebug`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE)
class ScreenshotTest {
    private val allocation = Allocation()
    private val summary = BudgetCalculator.summarize(
        SampleData.month,
        SampleData.monthTransactions,
        allocation,
        SampleData.categories,
        SampleData.carryOver,
    )
    private val analysis = AnalysisCalculator.analyze(
        SampleData.month,
        SampleData.transactions,
        allocation,
        SampleData.today,
        SampleData.categories,
        SampleData.carryOver,
    )

    @Test
    fun home() = capture("home", TopLevelDestination.HOME) { Home() }

    @Test
    @Config(qualifiers = "+night")
    fun homeDark() = capture("home_dark", TopLevelDestination.HOME) { Home() }

    @Test
    fun homeEmpty() = capture("home_empty", TopLevelDestination.HOME) {
        HomeContent(
            state = HomeUiState(
                SampleData.month,
                BudgetCalculator.summarize(SampleData.month, emptyList(), allocation),
                emptyList(),
            ),
            onMonthChange = {},
            onAddTransaction = {},
            onEditTransaction = {},
            onSeeAllTransactions = {},
        )
    }

    @Test
    fun transactions() = capture("transactions", TopLevelDestination.TRANSACTIONS) { Transactions() }

    /** Sampai ujung bawah daftar, tempat sisa bulan lalu. */
    @Test
    @Config(qualifiers = TALL)
    fun transactionsFull() = capture("transactions_full", TopLevelDestination.TRANSACTIONS) { Transactions() }

    @Test
    fun transactionsCarryOnly() = capture("transactions_carry_only", TopLevelDestination.TRANSACTIONS) {
        TransactionsContent(
            state = TransactionsUiState(
                month = SampleData.month.plusMonths(1),
                filter = TransactionFilter.ALL,
                sections = emptyList(),
                carryOver = -350_000,
            ),
            onMonthChange = {},
            onFilterChange = {},
            onAddTransaction = {},
            onEditTransaction = {},
        )
    }

    @Test
    fun analysis() = capture("analysis", TopLevelDestination.ANALYSIS) { Analysis() }

    @Test
    @Config(qualifiers = TALL)
    fun analysisFull() = capture("analysis_full", TopLevelDestination.ANALYSIS) { Analysis() }

    @Test
    @Config(qualifiers = TALL_NIGHT)
    fun analysisFullDark() = capture("analysis_full_dark", TopLevelDestination.ANALYSIS) { Analysis() }

    @Test
    fun budget() = capture("budget", TopLevelDestination.BUDGET) { Budget() }

    @Test
    @Config(qualifiers = TALL)
    fun budgetFull() = capture("budget_full", TopLevelDestination.BUDGET) { Budget() }

    @Test
    fun editor() = capture("editor", current = null) {
        val food = SampleData.categories.first { it.name == "Makan & Minum" }
        EditorContent(
            state = EditorUiState(
                isEdit = false,
                type = TransactionType.EXPENSE,
                amount = 135_000,
                categoryId = food.id,
                date = SampleData.today,
                note = "Makan siang",
                categories = SampleData.categories.filter { it.type == TransactionType.EXPENSE },
            ),
            amountField = TextFieldState("135000"),
            onClose = {},
            onTypeChange = {},
            onCategoryChange = {},
            onDateChange = {},
            onNoteChange = {},
            onSave = {},
            onDelete = {},
        )
    }

    @Composable
    private fun Home() = HomeContent(
        state = HomeUiState(SampleData.month, summary, SampleData.monthTransactions.take(5)),
        onMonthChange = {},
        onAddTransaction = {},
        onEditTransaction = {},
        onSeeAllTransactions = {},
    )

    @Composable
    private fun Transactions() = TransactionsContent(
        state = TransactionsUiState(
            month = SampleData.month,
            filter = TransactionFilter.ALL,
            sections = SampleData.monthTransactions
                .groupBy { it.transaction.date }
                .map { (date, items) -> DaySection(date, items) },
            carryOver = SampleData.carryOver,
        ),
        onMonthChange = {},
        onFilterChange = {},
        onAddTransaction = {},
        onEditTransaction = {},
    )

    @Composable
    private fun Analysis() = AnalysisContent(analysis, onMonthChange = {})

    @Composable
    private fun Budget() = BudgetContent(
        state = BudgetUiState(allocation, SampleData.categories, SampleData.month, SampleData.income),
        onSaveAllocation = {},
        onSaveCategory = {},
        onDeleteCategory = {},
    )

    /** Skema warna bawaan aplikasi (bukan dynamic color) supaya hasilnya sama di mana pun. */
    private fun capture(name: String, current: TopLevelDestination?, content: @Composable () -> Unit) {
        captureRoboImage("build/outputs/roborazzi/$name.png") {
            AturDuitTheme(dynamicColor = false) {
                AppShell(current = current, onSelect = {}) { modifier -> Box(modifier) { content() } }
            }
        }
    }
}

internal const val PHONE = "w411dp-h891dp-xhdpi"

/** Layar sangat tinggi, untuk melihat seluruh isi layar gulir dalam satu gambar. */
internal const val TALL = "w411dp-h2400dp-xhdpi"
private const val TALL_NIGHT = "w411dp-h2400dp-night-xhdpi"
