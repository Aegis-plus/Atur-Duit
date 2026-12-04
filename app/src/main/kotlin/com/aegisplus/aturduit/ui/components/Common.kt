package com.aegisplus.aturduit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.TransactionWithCategory
import com.aegisplus.aturduit.domain.InsightTone
import com.aegisplus.aturduit.ui.theme.LocalChartColors
import com.aegisplus.aturduit.util.formatRupiah
import com.aegisplus.aturduit.util.mediumLabel
import com.aegisplus.aturduit.util.nameLabel
import com.aegisplus.aturduit.util.shortLabel
import java.time.YearMonth

@Composable
fun MonthSelector(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
        }
        Text(
            text = month.shortLabel(),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 68.dp),
        )
        IconButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
        }
    }
}

@Composable
fun AddTransactionFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        // Teks FAB tidak dibacakan pembaca layar; deskripsi ikonlah yang menjadi namanya.
        icon = { Icon(Icons.Rounded.Add, contentDescription = "Tambah transaksi") },
        text = { Text("Tambah") },
        modifier = modifier,
    )
}

/** Kartu bagian dengan judul; dipakai untuk semua blok isi di layar. */
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                action?.invoke()
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Kotak kecil berwarna penanda kelompok, pasangan warna di grafik. */
@Composable
fun GroupSwatch(group: BudgetGroup, modifier: Modifier = Modifier) {
    Swatch(LocalChartColors.current.of(group), modifier)
}

@Composable
fun Swatch(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
}

@Composable
fun CategoryAvatar(category: Category, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val chart = LocalChartColors.current
    val tint = category.group?.let(chart::of) ?: chart.good
    IconAvatar(CategoryIcons.of(category.iconKey), tint, modifier, size)
}

/** Ikon di atas lingkaran berwarna lembut; warnanya penanda, ikonnya tetap berwarna teks. */
@Composable
fun IconAvatar(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(tint.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

val InsightTone.icon: ImageVector
    get() = when (this) {
        InsightTone.CRITICAL -> Icons.Rounded.Error
        InsightTone.WARNING -> Icons.Rounded.Warning
        InsightTone.GOOD -> Icons.Rounded.CheckCircle
        InsightTone.INFO -> Icons.Rounded.Info
    }

@Composable
fun InsightTone.color(): Color {
    val chart = LocalChartColors.current
    return when (this) {
        InsightTone.CRITICAL -> chart.critical
        InsightTone.WARNING -> chart.warning
        InsightTone.GOOD -> chart.good
        InsightTone.INFO -> MaterialTheme.colorScheme.primary
    }
}

/** Status selalu ikon + label; warnanya hanya di ikon. */
@Composable
fun StatusLabel(tone: InsightTone, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(tone.icon, contentDescription = null, tint = tone.color(), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun AmountText(item: TransactionWithCategory, modifier: Modifier = Modifier) {
    val amount = formatRupiah(item.transaction.amount)
    Text(
        text = if (item.isIncome) "+$amount" else "-$amount",
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = if (item.isIncome) LocalChartColors.current.positiveText else MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

/** "+Rp1.534.000" atau "-Rp250.000"; nilai positif memakai warna teks positif. */
@Composable
fun SignedAmountText(amount: Long, modifier: Modifier = Modifier) {
    Text(
        text = if (amount > 0) "+${formatRupiah(amount)}" else formatRupiah(amount),
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = if (amount > 0) LocalChartColors.current.positiveText else MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

/** "Sisa dari November" atau "Kurang dari November" untuk sisa yang dibawa ke [month]. */
fun carryOverLabel(month: YearMonth, amount: Long): String {
    val from = month.minusMonths(1).nameLabel()
    return if (amount >= 0) "Sisa dari $from" else "Kurang dari $from"
}

/** Sisa bulan lalu di daftar transaksi. Bukan transaksi, jadi tidak bisa diketuk atau diubah. */
@Composable
fun CarryOverRow(month: YearMonth, amount: Long, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAvatar(Icons.Rounded.History, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(carryOverLabel(month, amount), style = MaterialTheme.typography.bodyLarge)
            Text(
                "Otomatis dari bulan lalu",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(16.dp))
        SignedAmountText(amount)
    }
}

@Composable
fun TransactionRow(
    item: TransactionWithCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
) {
    val note = item.transaction.note
    val supporting = listOfNotNull(
        item.transaction.date.mediumLabel().takeIf { showDate },
        note.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    ListItem(
        onClick = onClick,
        modifier = modifier,
        leadingContent = { CategoryAvatar(item.category) },
        trailingContent = { AmountText(item) },
        supportingContent = if (supporting.isEmpty()) {
            null
        } else {
            { Text(supporting, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) {
        Text(item.category.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun LegendItem(label: String, color: Color, modifier: Modifier = Modifier, isLine: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (isLine) {
            Box(Modifier.size(width = 14.dp, height = 2.dp).clip(CircleShape).background(color))
        } else {
            Swatch(color)
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
