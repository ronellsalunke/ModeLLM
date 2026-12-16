package dev.ronellsalunke.modellm.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import dev.ronellsalunke.modellm.data.model.Provider
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.theme.MonoStyle
import dev.ronellsalunke.modellm.ui.util.groupedNumber

private val FactGridCompactBreakpoint = 480.dp
private val FactGridExpandedBreakpoint = 600.dp
private const val FactGridMediumColumns = 2
private const val FactGridExpandedColumns = 3

private class FactGridGeometry {
    var rowCounts: IntArray = IntArray(0)
    var rowHeights: IntArray = IntArray(0)
    var totalWidth: Int = 0
    var dividerPx: Int = 0
}

data class Fact(
    val label: String,
    val value: String?,
    val mono: Boolean = false,
    val fullWidth: Boolean = false,
    val newRow: Boolean = false,
)

@Composable
fun FactCell(
    label: String,
    value: String?,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    labelColor: Color = LocalAppPalette.current.textTertiary,
    labelStyle: TextStyle = MaterialTheme.typography.labelSmall,
    valueStyle: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    Column(modifier.padding(Dimens.md), verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
        Text(
            label.uppercase(),
            style = labelStyle,
            color = labelColor,
        )
        Text(value ?: "–", style = if (mono) MonoStyle else valueStyle)
    }
}

@Composable
fun FactGrid(facts: List<Fact>, compactColumns: Int = 1) {
    if (facts.isEmpty()) return
    val palette = LocalAppPalette.current
    val borderColor = palette.border
    val labelColor = palette.textTertiary
    val typography = MaterialTheme.typography
    val labelStyle = typography.labelSmall
    val valueStyle = typography.bodyMedium
    val geometry = remember { FactGridGeometry() }

    Layout(
        content = {
            facts.fastForEach { fact ->
                FactCell(
                    label = fact.label,
                    value = fact.value,
                    mono = fact.mono,
                    labelColor = labelColor,
                    labelStyle = labelStyle,
                    valueStyle = valueStyle,
                )
            }
        },
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = Dimens.lg)
                .border(Dimens.hairline, borderColor, MaterialTheme.shapes.small)
                .drawBehind { drawFactGridDividers(geometry, borderColor) },
    ) { measurables, constraints ->
        measureFactGrid(facts, compactColumns, geometry, measurables, constraints)
    }
}

private fun MeasureScope.measureFactGrid(
    facts: List<Fact>,
    compactColumns: Int,
    geometry: FactGridGeometry,
    measurables: List<Measurable>,
    constraints: Constraints,
): MeasureResult {
    val totalWidth = constraints.maxWidth
    val columns =
        when {
            totalWidth < FactGridCompactBreakpoint.roundToPx() -> compactColumns.coerceAtLeast(1)
            totalWidth >= FactGridExpandedBreakpoint.roundToPx() -> FactGridExpandedColumns
            else -> FactGridMediumColumns
        }
    val rowCounts = factGridRowCounts(facts, columns)
    val dividerPx = Dimens.hairline.roundToPx()
    val rowHeights = IntArray(rowCounts.size)
    val placeables = ArrayList<Placeable>(measurables.size)
    var itemIndex = 0
    var totalHeight = 0
    for (row in rowCounts.indices) {
        if (row > 0) totalHeight += dividerPx
        val count = rowCounts[row]
        val availableWidth = (totalWidth - dividerPx * (count - 1)).coerceAtLeast(0)
        val baseWidth = availableWidth / count
        val remainder = availableWidth % count
        var rowHeight = 0
        for (col in 0 until count) {
            val cellWidth = baseWidth + if (col < remainder) 1 else 0
            val placeable = measurables[itemIndex++].measure(Constraints.fixedWidth(cellWidth))
            placeables.add(placeable)
            if (placeable.height > rowHeight) rowHeight = placeable.height
        }
        rowHeights[row] = rowHeight
        totalHeight += rowHeight
    }
    geometry.rowCounts = rowCounts
    geometry.rowHeights = rowHeights
    geometry.totalWidth = totalWidth
    geometry.dividerPx = dividerPx
    return layout(totalWidth, totalHeight) {
        var y = 0
        var placeIndex = 0
        for (row in rowCounts.indices) {
            if (row > 0) y += dividerPx
            var x = 0
            repeat(rowCounts[row]) {
                val placeable = placeables[placeIndex++]
                placeable.placeRelative(x, y)
                x += placeable.width + dividerPx
            }
            y += rowHeights[row]
        }
    }
}

private fun factGridRowCounts(facts: List<Fact>, columns: Int): IntArray {
    val counts = IntArray(facts.size)
    var rowCount = 0
    var currentRowSize = 0
    facts.fastForEach { fact ->
        if ((fact.fullWidth || fact.newRow) && currentRowSize > 0) {
            counts[rowCount++] = currentRowSize
            currentRowSize = 0
        }
        if (fact.fullWidth) {
            counts[rowCount++] = 1
        } else {
            currentRowSize++
            if (currentRowSize == columns) {
                counts[rowCount++] = currentRowSize
                currentRowSize = 0
            }
        }
    }
    if (currentRowSize > 0) {
        counts[rowCount++] = currentRowSize
    }
    return if (rowCount == counts.size) counts else counts.copyOf(rowCount)
}

private fun DrawScope.drawFactGridDividers(geometry: FactGridGeometry, borderColor: Color) {
    val rowCounts = geometry.rowCounts
    val rowHeights = geometry.rowHeights
    val dividerPx = geometry.dividerPx
    if (rowCounts.isEmpty() || dividerPx <= 0) return
    val strokeWidth = dividerPx.toFloat()
    val halfStroke = strokeWidth / 2f
    var y = 0
    for (row in rowCounts.indices) {
        if (row > 0) {
            val lineY = y + halfStroke
            drawLine(
                color = borderColor,
                start = Offset(0f, lineY),
                end = Offset(size.width, lineY),
                strokeWidth = strokeWidth,
            )
            y += dividerPx
        }
        val count = rowCounts[row]
        val rowHeight = rowHeights[row]
        if (count > 1) {
            val availableWidth = (geometry.totalWidth - dividerPx * (count - 1)).coerceAtLeast(0)
            val baseWidth = availableWidth / count
            val remainder = availableWidth % count
            var x = 0
            for (col in 0 until count - 1) {
                x += baseWidth + if (col < remainder) 1 else 0
                val lineX =
                    if (layoutDirection == LayoutDirection.Rtl) {
                        size.width - x - halfStroke
                    } else {
                        x + halfStroke
                    }
                drawLine(
                    color = borderColor,
                    start = Offset(lineX, y.toFloat()),
                    end = Offset(lineX, (y + rowHeight).toFloat()),
                    strokeWidth = strokeWidth,
                )
                x += dividerPx
            }
        }
        y += rowHeight
    }
}

@Composable
fun ProviderFacts(provider: Provider, showIdentity: Boolean = true) {
    if (showIdentity) {
        Row(
            Modifier.padding(horizontal = Dimens.lg, vertical = Dimens.sm),
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProviderLogo(provider.id, provider.name)
            Text(provider.name, style = MaterialTheme.typography.titleMedium)
        }
    }
    FactGrid(
        listOf(
            Fact("Models", groupedNumber(provider.modelCount)),
            Fact("Provider ID", provider.id, mono = true),
            Fact("npm", provider.npm, mono = true, fullWidth = true),
            Fact("API", provider.api, mono = true, fullWidth = true),
        ),
        compactColumns = 2,
    )
    SectionHeader("Environment keys")
    Text(
        provider.env.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: "–",
        style = MonoStyle,
        modifier = Modifier.padding(horizontal = Dimens.lg),
    )
    FlowRow(
        Modifier.padding(start = Dimens.lg, top = Dimens.lg, end = Dimens.lg),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        provider.doc?.let { ExternalLink("Documentation", it) }
        provider.api?.let { ExternalLink("API", it) }
    }
}
