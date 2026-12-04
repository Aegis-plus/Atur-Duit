package com.aegisplus.aturduit.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.domain.BudgetStatus
import com.aegisplus.aturduit.domain.GroupBudget
import com.aegisplus.aturduit.domain.InsightTone
import com.aegisplus.aturduit.ui.components.GroupSwatch
import com.aegisplus.aturduit.ui.components.StatusLabel
import com.aegisplus.aturduit.ui.theme.LocalChartColors
import com.aegisplus.aturduit.util.formatRupiah
import kotlin.math.max

/** Satu rasio terhadap batasnya. Lintasannya versi lebih muda dari warna isian. */
@Composable
fun Meter(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(color.copy(alpha = 0.2f), cornerRadius = radius)
        val filled = size.width * fraction.coerceIn(0f, 1f)
        if (filled > 0f) {
            drawRoundRect(color, size = Size(max(filled, size.height), size.height), cornerRadius = radius)
        }
    }
}

/** Jatah satu kelompok: nama, sisa, meter, dan rincian terpakai. */
@Composable
fun GroupMeterRow(budget: GroupBudget, modifier: Modifier = Modifier) {
    val chart = LocalChartColors.current
    val status = budget.status
    val isSavings = budget.group == BudgetGroup.SAVINGS

    val headline = when (status) {
        BudgetStatus.NO_INCOME -> formatRupiah(budget.used)
        BudgetStatus.SAFE, BudgetStatus.NEAR_LIMIT -> "Sisa ${formatRupiah(budget.remaining)}"
        BudgetStatus.EXCEEDED -> "Lebih ${formatRupiah(-budget.remaining)}"
        BudgetStatus.TARGET_PENDING -> "Kurang ${formatRupiah(budget.remaining)}"
        BudgetStatus.TARGET_REACHED -> "Terkumpul ${formatRupiah(budget.used)}"
    }
    val detail = when {
        status == BudgetStatus.NO_INCOME -> "Belum ada pemasukan bulan ini"
        isSavings -> "${formatRupiah(budget.used)} dari target ${formatRupiah(budget.allocated)}"
        else -> "${formatRupiah(budget.used)} dari jatah ${formatRupiah(budget.allocated)}"
    }
    val statusLabel = when (status) {
        BudgetStatus.NEAR_LIMIT -> InsightTone.WARNING to "Hampir habis"
        BudgetStatus.EXCEEDED -> InsightTone.CRITICAL to "Melebihi jatah"
        BudgetStatus.TARGET_REACHED -> InsightTone.GOOD to "Target tercapai"
        else -> null
    }
    val meterColor = if (status == BudgetStatus.EXCEEDED) chart.critical else chart.of(budget.group)

    Column(
        modifier.clearAndSetSemantics {
            contentDescription = listOfNotNull(
                "${budget.group.label} ${budget.percent}%",
                headline,
                detail,
                statusLabel?.second,
            ).joinToString(", ")
        },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GroupSwatch(budget.group)
            Spacer(Modifier.width(8.dp))
            Text(budget.group.label, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.width(6.dp))
            Text(
                "${budget.percent}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(headline, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        Meter(fraction = budget.ratio, color = meterColor)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (statusLabel != null) {
                Spacer(Modifier.width(8.dp))
                StatusLabel(statusLabel.first, statusLabel.second)
            }
        }
    }
}
