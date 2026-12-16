package dev.ronellsalunke.modellm.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import dev.ronellsalunke.modellm.ui.theme.AppPalette
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.ModelsDevShapes

private const val ShimmerDurationMillis = 1200
private const val ShimmerInitialOffsetMillis = 420
private const val ShimmerBandFraction = 0.55f
private const val MinShimmerBandPx = 120f
private const val ShimmerSlopeFactor = 0.25f
private const val DefaultShimmerRowCount = 12
private val LogoPlaceholderSize = 24.dp
private val TitlePlaceholderHeight = 14.dp
private val SubtitlePlaceholderHeight = 11.dp
private val TrailingPlaceholderWidth = 28.dp
private val TrailingPlaceholderHeight = 12.dp

private val TitleWidthFractions = floatArrayOf(0.46f, 0.60f, 0.38f, 0.54f, 0.48f, 0.64f)
private val SubtitleWidthFractions = floatArrayOf(0.68f, 0.52f, 0.72f, 0.58f, 0.64f, 0.50f)

/**
 * Provides a shared shimmer progress reader in `[0f, 1f]`. Call the returned lambda inside the
 * draw phase (such as `drawWithCache` / `onDrawBehind`) to avoid recomposing on animation ticks.
 */
@Composable
fun rememberShimmerProgress(): () -> Float {
    val transition = rememberInfiniteTransition(label = "catalogShimmer")
    val progress =
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation =
                        tween(durationMillis = ShimmerDurationMillis, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                    initialStartOffset =
                        StartOffset(
                            offsetMillis = ShimmerInitialOffsetMillis,
                            offsetType = StartOffsetType.FastForward,
                        ),
                ),
            label = "catalogShimmerProgress",
        )
    return remember(progress) { { progress.value } }
}

/**
 * Draws an animated shimmer placeholder directly in the Draw phase without per-frame allocations
 * or recompositions.
 */
fun Modifier.shimmerPlaceholder(
    progress: () -> Float,
    baseColor: Color,
    highlightColor: Color,
    shape: Shape = ModelsDevShapes.small,
): Modifier =
    clip(shape).drawWithCache {
        val shimmerWidth = (size.width * ShimmerBandFraction).coerceAtLeast(MinShimmerBandPx)
        val brush =
            Brush.linearGradient(
                colors = listOf(baseColor, highlightColor, baseColor),
                start = Offset.Zero,
                end = Offset(shimmerWidth, size.height * ShimmerSlopeFactor),
            )
        onDrawBehind {
            drawRect(baseColor)
            val travel = size.width + shimmerWidth
            val offsetX = progress() * travel - shimmerWidth
            translate(left = offsetX) {
                drawRect(brush = brush, size = Size(shimmerWidth, size.height))
            }
        }
    }

fun LazyGridScope.catalogListShimmerItems(
    progress: () -> Float,
    palette: AppPalette,
    showTrailingValue: Boolean = false,
    count: Int = DefaultShimmerRowCount,
) {
    items(
        count = count,
        key = { index -> "shimmer_row_$index" },
        contentType = { "shimmer_row" },
    ) { index ->
        CatalogRowShimmer(
            index = index,
            progress = progress,
            palette = palette,
            showTrailingValue = showTrailingValue,
            announceLoading = index == 0,
        )
    }
}

@Composable
private fun ShimmerBar(
    progress: () -> Float,
    palette: AppPalette,
    modifier: Modifier = Modifier,
    shape: Shape = ModelsDevShapes.small,
) {
    Box(
        modifier.shimmerPlaceholder(
            progress = progress,
            baseColor = palette.shimmerBase,
            highlightColor = palette.shimmerHighlight,
            shape = shape,
        ),
    )
}

@Composable
private fun CatalogRowShimmer(
    index: Int,
    progress: () -> Float,
    palette: AppPalette,
    showTrailingValue: Boolean,
    announceLoading: Boolean,
) {
    val titleFraction = TitleWidthFractions[index % TitleWidthFractions.size]
    val subtitleFraction = SubtitleWidthFractions[index % SubtitleWidthFractions.size]
    val semanticsModifier =
        if (announceLoading) {
            Modifier.clearAndSetSemantics { contentDescription = "Loading" }
        } else {
            Modifier.clearAndSetSemantics {}
        }
    Column(Modifier.fillMaxWidth().then(semanticsModifier)) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = CatalogRowMinHeight)
                .padding(horizontal = Dimens.lg, vertical = Dimens.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md),
        ) {
            ShimmerBar(
                progress = progress,
                palette = palette,
                modifier = Modifier.size(LogoPlaceholderSize),
                shape = ModelsDevShapes.extraSmall,
            )
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.sm),
            ) {
                ShimmerBar(
                    progress = progress,
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(titleFraction).height(TitlePlaceholderHeight),
                )
                ShimmerBar(
                    progress = progress,
                    palette = palette,
                    modifier =
                        Modifier.fillMaxWidth(subtitleFraction).height(SubtitlePlaceholderHeight),
                )
            }
            if (showTrailingValue) {
                ShimmerBar(
                    progress = progress,
                    palette = palette,
                    modifier =
                        Modifier.width(TrailingPlaceholderWidth).height(TrailingPlaceholderHeight),
                )
            }
        }
        CatalogDivider(color = palette.border)
    }
}
