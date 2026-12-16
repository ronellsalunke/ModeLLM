package dev.ronellsalunke.modellm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.ronellsalunke.modellm.data.repository.SyncError
import dev.ronellsalunke.modellm.data.repository.SyncState
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.theme.ModeLLMTheme
import dev.ronellsalunke.modellm.ui.util.relativeTime
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private const val RelativeTimeTickMillis = 60_000L
private val ActionIconSize = 18.dp
private const val PreviewSyncedOffsetMillis = 8 * 60 * 1000L
private const val PreviewHttpNotFound = 404

data class SearchEmptyConfig(
    val title: String,
    val actionLabel: String,
    val onClear: () -> Unit,
)

@Composable
fun rememberRelativeTime(timestamp: Long?): String {
    if (timestamp == null) return "Never"
    val now by
        produceState(System.currentTimeMillis(), timestamp) {
            while (true) {
                delay(RelativeTimeTickMillis.milliseconds)
                value = System.currentTimeMillis()
            }
        }
    return relativeTime(timestamp, now)
}

/**
 * Displays freshness and non-blocking refresh status when a local catalog snapshot exists.
 *
 * Offline-first rule: when cached data is present, missing network connectivity does not surface
 * an error banner.
 */
@Composable
fun SyncBanner(lastSyncedAt: Long?, state: SyncState, onRetry: () -> Unit) {
    if (lastSyncedAt == null) return
    val time = rememberRelativeTime(lastSyncedAt)
    val apiError = (state as? SyncState.Failed)?.error as? SyncError.Api
    Column(
        Modifier.fillMaxWidth()
            .background(LocalAppPalette.current.surface)
            .padding(horizontal = Dimens.lg),
    ) {
        Text(
            "Updated $time",
            style = MaterialTheme.typography.bodySmall,
            color = LocalAppPalette.current.textSecondary,
            modifier = Modifier.padding(vertical = Dimens.sm),
        )
        if (state is SyncState.Running) {
            Text(
                "Refreshing catalog…",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = Dimens.sm),
            )
        }
        if (apiError != null) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = Dimens.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Couldn't refresh. Showing saved catalog.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalAppPalette.current.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onRetry,
                    colors =
                        ButtonDefaults.textButtonColors(
                            contentColor = LocalAppPalette.current.brandText,
                        ),
                ) {
                    Text("Retry")
                }
            }
        }
    }
    CatalogDivider()
}

@Composable
fun EmptyState(
    title: String = "No data",
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onAction: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    ScreenFeedbackState(
        title = title,
        actionLabel = actionLabel,
        actionIcon = actionIcon,
        onAction = onAction,
        modifier = modifier,
    )
}

@Composable
fun NoDataState(
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = "No data",
        actionLabel = "Refresh",
        actionIcon = Icons.Default.Refresh,
        onAction = onRefresh,
        modifier = modifier,
    )
}

@Composable
fun SearchEmptyState(
    title: String,
    actionLabel: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenFeedbackState(
        title = title,
        actionLabel = actionLabel,
        onAction = onClear,
        modifier = modifier,
    )
}

@Composable
fun ErrorState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenFeedbackState(
        title = "Something went wrong",
        actionLabel = "Refresh",
        actionIcon = Icons.Default.Refresh,
        onAction = onRetry,
        modifier = modifier,
    )
}

@Composable
fun NoNetworkState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenFeedbackState(
        title = "No internet connection",
        actionLabel = "Refresh",
        actionIcon = Icons.Default.Refresh,
        onAction = onRetry,
        modifier = modifier,
    )
}

@Composable
private fun ScreenFeedbackState(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Dimens.xl),
        verticalArrangement = Arrangement.spacedBy(Dimens.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        actionLabel?.let { label ->
            Button(
                onClick = onAction,
                shape = MaterialTheme.shapes.small,
            ) {
                if (actionIcon != null) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        modifier = Modifier.size(ActionIconSize),
                    )
                    Spacer(Modifier.width(Dimens.sm))
                }
                Text(label)
            }
        }
    }
}

@Composable
fun <T> CatalogPullToRefreshGrid(
    screenState: CatalogScreenState<List<T>>,
    displayedItems: List<T>,
    isRefreshing: Boolean,
    searchEmpty: SearchEmptyConfig,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    showShimmerTrailingValue: Boolean = false,
    loadedItems: LazyGridScope.(List<T>) -> Unit,
) {
    val palette = LocalAppPalette.current
    val bottomPadding = navigationAreaBottomPadding() + navigationBarBottomPadding()
    val shimmerProgress =
        if (screenState is CatalogScreenState.Loading) rememberShimmerProgress() else null

    AppPullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
    ) {
        val centeredModifier =
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomPadding)
        when (screenState) {
            CatalogScreenState.Empty,
            CatalogScreenState.NotFound,
            -> NoDataState(onRefresh = onRefresh, modifier = centeredModifier)

            CatalogScreenState.Error ->
                ErrorState(onRetry = onRefresh, modifier = centeredModifier)

            CatalogScreenState.NoNetwork ->
                NoNetworkState(onRetry = onRefresh, modifier = centeredModifier)

            CatalogScreenState.Loading ->
                CatalogGrid(gridState = gridState, bottomPadding = bottomPadding) {
                    catalogListShimmerItems(
                        progress = shimmerProgress ?: { 0f },
                        palette = palette,
                        showTrailingValue = showShimmerTrailingValue,
                    )
                }

            is CatalogScreenState.Loaded ->
                if (displayedItems.isEmpty()) {
                    SearchEmptyState(
                        title = searchEmpty.title,
                        actionLabel = searchEmpty.actionLabel,
                        onClear = searchEmpty.onClear,
                        modifier = centeredModifier,
                    )
                } else {
                    CatalogGrid(gridState = gridState, bottomPadding = bottomPadding) {
                        loadedItems(displayedItems)
                    }
                }
        }
    }
}

@Composable
private fun CatalogGrid(
    gridState: LazyGridState,
    bottomPadding: Dp,
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(MinGridCellWidth),
        modifier = Modifier.fillMaxSize(),
        state = gridState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        content = content,
    )
}

@Composable
fun AppPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                color = LocalAppPalette.current.brand,
            )
        },
        content = content,
    )
}

@Preview(name = "Feedback States - Light", showBackground = true, widthDp = 360)
@Composable
internal fun FeedbackStatesLightPreview() {
    ModeLLMTheme(darkTheme = false, animateThemeChanges = false) {
        Column(Modifier.background(LocalAppPalette.current.background)) {
            EmptyState(
                title = "No data",
                actionLabel = "Refresh",
                actionIcon = Icons.Default.Refresh,
            )
            CatalogDivider()
            ErrorState(onRetry = {})
            CatalogDivider()
            NoNetworkState(onRetry = {})
            CatalogDivider()
            SearchEmptyState(
                title = "No models match",
                actionLabel = "Clear search and filters",
                onClear = {},
            )
        }
    }
}

@Preview(name = "Feedback States - Dark", showBackground = true, widthDp = 360)
@Composable
internal fun FeedbackStatesDarkPreview() {
    ModeLLMTheme(darkTheme = true, animateThemeChanges = false) {
        Surface(
            color = LocalAppPalette.current.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            Column {
                EmptyState(
                    title = "No data",
                    actionLabel = "Refresh",
                    actionIcon = Icons.Default.Refresh,
                )
                CatalogDivider()
                ErrorState(onRetry = {})
                CatalogDivider()
                NoNetworkState(onRetry = {})
                CatalogDivider()
                SearchEmptyState(
                    title = "No models match",
                    actionLabel = "Clear search and filters",
                    onClear = {},
                )
            }
        }
    }
}

@Preview(name = "Sync Banner States", showBackground = true, widthDp = 360)
@Composable
internal fun SyncBannerPreview() {
    val syncedAt = System.currentTimeMillis() - PreviewSyncedOffsetMillis
    ModeLLMTheme(darkTheme = false, animateThemeChanges = false) {
        Column(
            Modifier.background(LocalAppPalette.current.background),
            verticalArrangement = Arrangement.spacedBy(Dimens.md),
        ) {
            SyncBanner(
                lastSyncedAt = syncedAt,
                state = SyncState.Failed(SyncError.NoNetwork),
                onRetry = {},
            )
            SyncBanner(
                lastSyncedAt = syncedAt,
                state =
                    SyncState.Failed(
                        SyncError.Api(
                            PreviewHttpNotFound,
                            "The server returned an error (HTTP 404).",
                        ),
                    ),
                onRetry = {},
            )
        }
    }
}
