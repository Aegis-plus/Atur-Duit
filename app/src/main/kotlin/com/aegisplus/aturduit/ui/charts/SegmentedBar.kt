package com.aegisplus.aturduit.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

data class BarSegment(
    val value: Long,
    val color: Color,
    /** Dicetak di dalam blok jika muat (hanya batang tinggi). */
    val label: String? = null,
    val labelColor: Color = Color.White,
)

/**
 * Satu keseluruhan yang dibagi beberapa bagian. Antarbagian dipisah celah 2dp
 * berwarna latar, bukan garis tepi.
 *
 * @param tall batang 28dp dengan label di dalam blok; jika false, batang tipis 8dp tanpa teks
 */
@Composable
fun SegmentedBar(segments: List<BarSegment>, modifier: Modifier = Modifier, tall: Boolean = true) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium
    val shaped = if (tall) modifier else modifier.clip(CircleShape)
    Canvas(shaped.fillMaxWidth().height(if (tall) 28.dp else 8.dp)) {
        val visible = segments.filter { it.value > 0 }
        val total = visible.sumOf { it.value }
        if (total == 0L) return@Canvas
        val gap = 2.dp.toPx()
        val available = size.width - gap * (visible.size - 1)
        val corner = if (tall) CornerRadius(4.dp.toPx()) else CornerRadius.Zero
        val labelPadding = 8.dp.toPx()
        var x = 0f
        visible.forEach { segment ->
            val width = available * segment.value / total
            drawRoundRect(segment.color, Offset(x, 0f), Size(width, size.height), corner)
            if (tall && segment.label != null) {
                val layout = textMeasurer.measure(segment.label, labelStyle, maxLines = 1)
                if (layout.size.width + labelPadding * 2 <= width) {
                    drawText(
                        layout,
                        color = segment.labelColor,
                        topLeft = Offset(x + labelPadding, (size.height - layout.size.height) / 2f),
                    )
                }
            }
            x += width + gap
        }
    }
}
