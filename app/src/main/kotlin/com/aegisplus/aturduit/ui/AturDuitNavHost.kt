package com.aegisplus.aturduit.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aegisplus.aturduit.ui.analysis.AnalysisScreen
import com.aegisplus.aturduit.ui.budget.BudgetScreen
import com.aegisplus.aturduit.ui.home.HomeScreen
import com.aegisplus.aturduit.ui.transactions.EditorScreen
import com.aegisplus.aturduit.ui.transactions.EditorViewModel
import com.aegisplus.aturduit.ui.transactions.TransactionsScreen

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
) {
    HOME("home", "Beranda", Icons.Filled.Home, Icons.Outlined.Home),
    TRANSACTIONS(
        "transactions", "Transaksi",
        Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong,
    ),
    ANALYSIS("analysis", "Analisis", Icons.Filled.Insights, Icons.Outlined.Insights),
    BUDGET("budget", "Anggaran", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
}

private const val EDITOR_ROUTE = "editor"

@Composable
fun AturDuitNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = TopLevelDestination.entries.firstOrNull { it.route == backStackEntry?.destination?.route }
    val openEditor = { id: Long -> navController.navigate("$EDITOR_ROUTE?${EditorViewModel.ARG_ID}=$id") }

    AppShell(current = current, onSelect = navController::navigateTopLevel) { modifier ->
        NavHost(navController, startDestination = TopLevelDestination.HOME.route, modifier = modifier) {
            composable(TopLevelDestination.HOME.route) {
                HomeScreen(
                    onAddTransaction = { openEditor(EditorViewModel.NEW_ID) },
                    onEditTransaction = openEditor,
                    onSeeAllTransactions = { navController.navigateTopLevel(TopLevelDestination.TRANSACTIONS) },
                )
            }
            composable(TopLevelDestination.TRANSACTIONS.route) {
                TransactionsScreen(
                    onAddTransaction = { openEditor(EditorViewModel.NEW_ID) },
                    onEditTransaction = openEditor,
                )
            }
            composable(TopLevelDestination.ANALYSIS.route) { AnalysisScreen() }
            composable(TopLevelDestination.BUDGET.route) { BudgetScreen() }
            composable(
                route = "$EDITOR_ROUTE?${EditorViewModel.ARG_ID}={${EditorViewModel.ARG_ID}}",
                arguments = listOf(
                    navArgument(EditorViewModel.ARG_ID) {
                        type = NavType.LongType
                        defaultValue = EditorViewModel.NEW_ID
                    },
                ),
            ) {
                EditorScreen(onClose = { navController.popBackStack() })
            }
        }
    }
}

/**
 * Kerangka aplikasi: bilah navigasi bawah di tab utama, tanpa bilah di layar lain.
 *
 * @param current tab yang aktif, atau null jika layar sekarang bukan tab utama
 */
@Composable
fun AppShell(
    current: TopLevelDestination?,
    onSelect: (TopLevelDestination) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        bottomBar = {
            if (current != null) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        val selected = destination == current
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelect(destination) },
                            icon = {
                                Icon(
                                    if (selected) destination.selectedIcon else destination.icon,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
        // Tiap layar punya Scaffold sendiri yang mengurus inset; di sini cukup tinggi bilah bawah.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        content(Modifier.padding(padding).consumeWindowInsets(padding))
    }
}

private fun NavHostController.navigateTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
