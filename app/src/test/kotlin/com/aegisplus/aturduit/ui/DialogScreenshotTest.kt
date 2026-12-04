package com.aegisplus.aturduit.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aegisplus.aturduit.SampleData
import com.aegisplus.aturduit.domain.Allocation
import com.aegisplus.aturduit.ui.budget.BudgetContent
import com.aegisplus.aturduit.ui.budget.BudgetUiState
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
        compose.setContent {
            AturDuitTheme(dynamicColor = false) {
                AppShell(current = TopLevelDestination.BUDGET, onSelect = {}) { modifier ->
                    Box(modifier) {
                        BudgetContent(
                            state = BudgetUiState(Allocation(), SampleData.categories),
                            onSaveAllocation = {},
                            onSaveCategory = {},
                            onDeleteCategory = {},
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Makan & Minum").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/category_dialog.png")
    }
}
