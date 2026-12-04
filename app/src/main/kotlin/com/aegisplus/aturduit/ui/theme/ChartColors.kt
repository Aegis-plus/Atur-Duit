package com.aegisplus.aturduit.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.aegisplus.aturduit.data.BudgetGroup

/**
 * Warna data. Tiap kelompok memakai warna yang sama di semua grafik, dan ketiganya
 * sudah diuji tetap bisa dibedakan oleh pengguna buta warna pada latar kartu terang
 * maupun gelap. Warna status selalu ditemani ikon dan label, tidak pernah berdiri sendiri.
 */
@Immutable
data class ChartColors(
    val needs: Color,
    val wants: Color,
    val savings: Color,
    val good: Color,
    val warning: Color,
    val critical: Color,
    /** Teks nominal positif (pemasukan). */
    val positiveText: Color,
    /** Teks di dalam isian berwarna. */
    val onFill: Color = Color.White,
) {
    fun of(group: BudgetGroup): Color = when (group) {
        BudgetGroup.NEEDS -> needs
        BudgetGroup.WANTS -> wants
        BudgetGroup.SAVINGS -> savings
    }
}

internal val LightChartColors = ChartColors(
    needs = Color(0xFF257DE0),
    wants = Color(0xFFF47230),
    savings = Color(0xFF00B894),
    good = Color(0xFF0AAC23),
    warning = Color(0xFFFBB315),
    critical = Color(0xFFDC3C3D),
    positiveText = Color(0xFF006C10),
)

internal val DarkChartColors = ChartColors(
    needs = Color(0xFF338CED),
    wants = Color(0xFFE76624),
    savings = Color(0xFF00A888),
    good = Color(0xFF0AAC23),
    warning = Color(0xFFFBB315),
    critical = Color(0xFFDC3C3D),
    positiveText = Color(0xFF53C556),
)

val LocalChartColors = staticCompositionLocalOf { LightChartColors }
