package com.aegisplus.aturduit.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.aegisplus.aturduit.SampleData
import com.aegisplus.aturduit.domain.Allocation
import com.aegisplus.aturduit.domain.BudgetCalculator
import com.aegisplus.aturduit.ui.budget.BudgetContent
import com.aegisplus.aturduit.ui.budget.BudgetUiState
import com.aegisplus.aturduit.ui.home.HomeContent
import com.aegisplus.aturduit.ui.home.HomeUiState
import com.aegisplus.aturduit.ui.theme.AturDuitTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Dialog hidup di jendela sendiri, jadi direkam dari layar, bukan dari satu composable. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE)
class DialogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun categoryDialog() {
        setBudget()
        compose.onNodeWithText("Makan & Minum").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/category_dialog.png")
    }

    private fun setBudget() {
        compose.setContent {
            AturDuitTheme(dynamicColor = false) {
                AppShell(current = TopLevelDestination.BUDGET, onSelect = {}) { modifier ->
                    Box(modifier) {
                        BudgetContent(
                            state = BudgetUiState(
                                Allocation(),
                                SampleData.categories,
                                SampleData.month,
                                SampleData.income,
                            ),
                            onSaveAllocation = {},
                            onSaveCategory = {},
                            onDeleteCategory = {},
                        )
                    }
                }
            }
        }
    }

    /** Nominal yang membuat rincian Keinginan melebihi jatahnya: muncul peringatan. */
    @Test
    fun categoryDialogOverBudget() {
        setBudget()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Belanja"))
        compose.onNodeWithText("Belanja").performClick()
        compose.onNode(hasText("Nominal") and hasAnyAncestor(isDialog())).performClick()
        compose.onNode(hasText("Nominal per bulan") and hasAnyAncestor(isDialog())).performTextReplacement("2500000")
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/category_dialog_over.png")
    }

    @Test
    @Config(qualifiers = TALL)
    fun homeDetails() {
        val summary = BudgetCalculator.summarize(
            SampleData.month,
            SampleData.monthTransactions,
            Allocation(),
            SampleData.categories,
            SampleData.carryOver,
        )
        compose.setContent {
            AturDuitTheme(dynamicColor = false) {
                AppShell(current = TopLevelDestination.HOME, onSelect = {}) { modifier ->
                    Box(modifier) {
                        HomeContent(
                            state = HomeUiState(SampleData.month, summary, SampleData.monthTransactions.take(5)),
                            onMonthChange = {},
                            onAddTransaction = {},
                            onEditTransaction = {},
                            onSeeAllTransactions = {},
                        )
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Rincian Kebutuhan").performClick()
        compose.onNodeWithContentDescription("Rincian Keinginan").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/home_details.png")
    }
}
