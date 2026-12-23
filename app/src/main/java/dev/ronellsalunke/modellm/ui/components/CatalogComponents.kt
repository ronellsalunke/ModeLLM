package dev.ronellsalunke.modellm.ui.components

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette

@Composable
fun CatalogDivider(color: Color = LocalAppPalette.current.border) =
    HorizontalDivider(thickness = Dimens.hairline, color = color)

/** Minimum height shared by the catalog list rows so every tab's rows line up. */
val CatalogRowMinHeight = 64.dp

suspend fun LazyGridState.scrollToTop() {
    val visibleCount = layoutInfo.visibleItemsInfo.size
    if (visibleCount > 0 && firstVisibleItemIndex > visibleCount) {
        scrollToItem(visibleCount)
    }
    animateScrollToItem(index = 0)
}

@Composable
internal fun RefreshScrollToTopEffect(
    isRefreshing: Boolean,
    hasLoadedItems: Boolean,
    gridState: LazyGridState,
) {
    var wasRefreshing by remember { mutableStateOf(false) }
    val currentHasLoadedItems by rememberUpdatedState(hasLoadedItems)
    LaunchedEffect(isRefreshing, gridState) {
        if (isRefreshing) {
            wasRefreshing = true
        } else if (wasRefreshing) {
            wasRefreshing = false
            if (currentHasLoadedItems) {
                gridState.scrollToTop()
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = LocalAppPalette.current.textTertiary,
        modifier =
            Modifier.fillMaxWidth().padding(
                start = Dimens.lg,
                top = Dimens.xl,
                end = Dimens.lg,
                bottom = Dimens.xs,
            ),
    )
}

@Composable
fun rememberExternalLinkOpener(): (String) -> Unit {
    val handler = LocalUriHandler.current
    val context = LocalContext.current
    return remember(handler, context) {
        { url ->
            try {
                val scheme = url.toUri().scheme
                require(scheme == "https" || scheme == "http") {
                    "Unsupported URL scheme: $scheme"
                }
                handler.openUri(url)
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, "Couldn't open this link", Toast.LENGTH_SHORT).show()
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
fun ExternalLink(label: String, url: String, modifier: Modifier = Modifier) {
    val openLink = rememberExternalLinkOpener()
    Button(
        onClick = { openLink(url) },
        modifier =
            modifier
                .height(ButtonDefaults.ExtraSmallContainerHeight)
                .pointerHoverIcon(PointerIcon.Hand),
        shape = MaterialTheme.shapes.extraSmall,
        contentPadding = ButtonDefaults.ExtraSmallContentPadding,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.ExtraSmallIconSize),
        )
        Spacer(Modifier.width(ButtonDefaults.ExtraSmallIconSpacing))
        Text(label)
    }
}
