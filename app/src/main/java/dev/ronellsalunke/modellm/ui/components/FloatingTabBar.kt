package dev.ronellsalunke.modellm.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.fastMap
import androidx.compose.ui.util.lerp
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.theme.ModelsDevShapes
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/** Bottom space the lists must leave so their last row can scroll above the floating bar. */
val FloatingTabBarClearance =
    FloatingToolbarDefaults.ContainerSize + FloatingToolbarDefaults.ScreenOffset + Dimens.sm

private val TabIndicatorCornerRadius = 6.dp
private const val IconInitialScale = 0.8f
private const val PressedTabScale = 0.96f
private const val RestoreInterruptThresholdPx = 0.5f

data class FloatingTabItem(val label: String, @param:DrawableRes val iconRes: Int)

/**
 * Creates a bottom-exiting [FloatingToolbarScrollBehavior] for [FloatingTabBar] that resets when
 * the bar becomes [visible] again and animates back into view whenever [restoreKey] changes.
 */
@Composable
fun rememberFloatingTabBarScrollBehavior(
    visible: Boolean,
    restoreKey: Long = 0L,
): FloatingToolbarScrollBehavior {
    val scrollBehavior =
        FloatingToolbarDefaults.exitAlwaysScrollBehavior(
            exitDirection = FloatingToolbarExitDirection.Bottom,
        )
    val latestVisible by rememberUpdatedState(visible)
    val restoreSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    if (visible) {
        SideEffect(scrollBehavior) {
            scrollBehavior.state.offset = 0f
        }
    }
    LaunchedEffect(scrollBehavior, restoreKey) {
        val initialOffset = scrollBehavior.state.offset
        if (latestVisible && initialOffset < 0f) {
            var expected = initialOffset
            AnimationState(initialValue = initialOffset).animateTo(
                targetValue = 0f,
                animationSpec = restoreSpec,
            ) {
                if (abs(scrollBehavior.state.offset - expected) > RestoreInterruptThresholdPx) {
                    cancelAnimation()
                } else {
                    scrollBehavior.state.offset = value
                    expected = scrollBehavior.state.offset
                }
            }
        }
    }
    return scrollBehavior
}

/**
 * Floating pill navigation bar built on Material 3's [HorizontalFloatingToolbar]. A sliding
 * indicator tracks [pagePosition] (or animates to [selectedIndex] when omitted) while the active
 * tab smoothly reveals its icon.
 */
@Composable
fun FloatingTabBar(
    items: List<FloatingTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    pagePosition: (() -> Float)? = null,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter =
            slideInVertically(
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                initialOffsetY = { it },
            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
        exit =
            slideOutVertically(
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                targetOffsetY = { it },
            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
    ) {
        FloatingTabBarContent(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            pagePosition = pagePosition,
            scrollBehavior = scrollBehavior,
        )
    }
}

@Composable
private fun rememberTabIndicatorPosition(
    selectedIndex: Int,
    pagePosition: (() -> Float)?,
): () -> Float {
    if (pagePosition != null) return pagePosition
    val animatedIndex =
        animateFloatAsState(
            targetValue = selectedIndex.toFloat(),
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "FloatingTabIndicatorPosition",
        )
    return { animatedIndex.value }
}

@Composable
private fun FloatingTabBarContent(
    items: List<FloatingTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    pagePosition: (() -> Float)?,
    scrollBehavior: FloatingToolbarScrollBehavior?,
) {
    val tabShape = ModelsDevShapes.medium
    val colors = ToggleButtonDefaults.colors()
    val resolvedPosition = rememberTabIndicatorPosition(selectedIndex, pagePosition)

    HorizontalFloatingToolbar(
        expanded = true,
        modifier =
            Modifier.padding(bottom = FloatingToolbarDefaults.ScreenOffset)
                .windowInsetsPadding(
                    // Ignore the keyboard so the bar stays behind it while you type.
                    WindowInsets.safeDrawing
                        .exclude(WindowInsets.ime)
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
                .selectableGroup(),
        scrollBehavior = scrollBehavior,
        shape = ModelsDevShapes.extraLarge,
    ) {
        FloatingTabRow(
            tabCount = items.size,
            indicatorColor = colors.checkedContainerColor,
            positionProvider = resolvedPosition,
        ) {
            items.forEachIndexed { index, item ->
                FloatingTab(
                    item = item,
                    selected = index == selectedIndex,
                    colors = colors,
                    shape = tabShape,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun FloatingTabRow(
    tabCount: Int,
    indicatorColor: Color,
    positionProvider: () -> Float,
    content: @Composable () -> Unit,
) {
    val tabBounds = remember(tabCount) { Array(tabCount) { Rect.Zero } }
    Layout(
        modifier =
            Modifier.drawBehind {
                drawSlidingTabIndicator(
                    tabBounds = tabBounds,
                    position = positionProvider(),
                    color = indicatorColor,
                    cornerRadiusPx = TabIndicatorCornerRadius.toPx(),
                )
            },
        content = content,
    ) { measurables, constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        var totalWidth = 0
        var maxHeight = 0
        val placeables =
            measurables.fastMap { measurable ->
                measurable.measure(looseConstraints).also { placeable ->
                    totalWidth += placeable.width
                    if (placeable.height > maxHeight) maxHeight = placeable.height
                }
            }
        val pillHeight = minOf(ToggleButtonDefaults.MinHeight.toPx(), maxHeight.toFloat())
        val pillTop = (maxHeight - pillHeight) / 2f
        val pillBottom = pillTop + pillHeight
        var x = 0
        placeables.fastForEachIndexed { index, placeable ->
            val visualLeft =
                if (layoutDirection == LayoutDirection.Rtl) totalWidth - x - placeable.width else x
            tabBounds[index] =
                Rect(
                    left = visualLeft.toFloat(),
                    top = pillTop,
                    right = (visualLeft + placeable.width).toFloat(),
                    bottom = pillBottom,
                )
            x += placeable.width
        }
        layout(totalWidth, maxHeight) {
            var placeX = 0
            placeables.fastForEach { placeable ->
                placeable.placeRelative(placeX, (maxHeight - placeable.height) / 2)
                placeX += placeable.width
            }
        }
    }
}

@Composable
private fun FloatingTab(
    item: FloatingTabItem,
    selected: Boolean,
    colors: ToggleButtonColors,
    shape: Shape,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val selectedTransition = updateTransition(targetState = selected, label = "FloatingTabSelected")
    val contentColor =
        selectedTransition.animateColor(
            transitionSpec = { MaterialTheme.motionScheme.fastEffectsSpec() },
            label = "FloatingTabContentColor",
        ) { isSelected ->
            if (isSelected) colors.checkedContentColor else colors.contentColor
        }
    val pressScale =
        animateFloatAsState(
            targetValue = if (pressed) PressedTabScale else 1f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "FloatingTabPressScale",
        )
    Box(
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = ToggleButtonDefaults.MinHeight)
                .clip(shape)
                .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = ripple(),
                    role = Role.Tab,
                    onClick = onClick,
                )
                .pointerHoverIcon(PointerIcon.Hand),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier =
                Modifier.graphicsLayer {
                        val scale = pressScale.value
                        scaleX = scale
                        scaleY = scale
                    }
                    .padding(horizontal = Dimens.lg, vertical = Dimens.sm),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FloatingTabIcon(
                iconRes = item.iconRes,
                selectedTransition = selectedTransition,
                tintProvider = { contentColor.value },
            )
            Text(
                text = item.label,
                color = { contentColor.value },
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FloatingTabIcon(
    @DrawableRes iconRes: Int,
    selectedTransition: Transition<Boolean>,
    tintProvider: () -> Color,
) {
    selectedTransition.AnimatedVisibility(
        visible = { it },
        enter =
            expandHorizontally(
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                expandFrom = Alignment.Start,
            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleIn(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    initialScale = IconInitialScale,
                ),
        exit =
            shrinkHorizontally(
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                shrinkTowards = Alignment.Start,
            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    targetScale = IconInitialScale,
                ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val painter = painterResource(iconRes)
            Box(
                Modifier.size(ToggleButtonDefaults.IconSize).drawBehind {
                    with(painter) { draw(size, colorFilter = ColorFilter.tint(tintProvider())) }
                },
            )
            Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
        }
    }
}

private fun DrawScope.drawSlidingTabIndicator(
    tabBounds: Array<Rect>,
    position: Float,
    color: Color,
    cornerRadiusPx: Float,
) {
    if (tabBounds.isEmpty()) return
    val clamped = position.coerceIn(0f, tabBounds.lastIndex.toFloat())
    val lower = floor(clamped).toInt()
    val upper = ceil(clamped).toInt()
    val lowerRect = tabBounds[lower]
    val upperRect = tabBounds[upper]
    if (lowerRect.isEmpty || upperRect.isEmpty) return
    val fraction = clamped - lower
    val left = lerp(lowerRect.left, upperRect.left, fraction)
    val right = lerp(lowerRect.right, upperRect.right, fraction)
    val top = lerp(lowerRect.top, upperRect.top, fraction)
    val bottom = lerp(lowerRect.bottom, upperRect.bottom, fraction)
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingTabRail(
    items: List<FloatingTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Start +
                            WindowInsetsSides.Top +
                            WindowInsetsSides.Bottom,
                    )
                )
                .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.padding(Dimens.sm),
            shape = ModelsDevShapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, LocalAppPalette.current.border),
        ) {
            Column(
                Modifier.selectableGroup().padding(Dimens.sm)
                    .verticalScroll(rememberScrollState()),
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Above,
                        ),
                        tooltip = { PlainTooltip { Text(item.label) } },
                        state = rememberTooltipState(),
                    ) {
                        IconToggleButton(
                            checked = selected,
                            onCheckedChange = { onSelect(index) },
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).semantics {
                                role = Role.Tab
                                this.selected = selected
                            },
                        ) {
                            Icon(painterResource(item.iconRes), contentDescription = item.label)
                        }
                    }
                }
            }
        }
    }
}
