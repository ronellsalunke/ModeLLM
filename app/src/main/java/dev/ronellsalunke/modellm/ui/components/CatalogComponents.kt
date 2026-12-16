package dev.ronellsalunke.modellm.ui.components

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette

/** Material text-field height, which leaves room around the trailing icon's state layer. */
private val SearchFieldHeight = 56.dp

@Composable
fun CatalogDivider(color: Color = LocalAppPalette.current.border) =
    HorizontalDivider(thickness = Dimens.hairline, color = color)

/** Minimum height shared by the catalog list rows so every tab's rows line up. */
val CatalogRowMinHeight = 64.dp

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
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val palette = LocalAppPalette.current
    val baseTextStyle = MaterialTheme.typography.bodyMedium
    val onSurface = MaterialTheme.colorScheme.onSurface
    val inputTextStyle =
        remember(baseTextStyle, onSurface) { baseTextStyle.copy(color = onSurface) }
    val cursorBrush = remember(palette.brand) { SolidColor(palette.brand) }
    val dismissFocus = dismissCatalogFocus()
    Row(
        modifier
            .heightIn(min = SearchFieldHeight)
            .border(1.dp, palette.border, MaterialTheme.shapes.small)
            .background(palette.surface, MaterialTheme.shapes.small)
            .padding(start = Dimens.md, end = Dimens.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = palette.textTertiary,
            modifier = Modifier.size(20.dp),
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = inputTextStyle,
            cursorBrush = cursorBrush,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { dismissFocus() }),
            modifier =
                Modifier.weight(1f)
                    .focusRequester(focusRequester)
                    .dismissSearchOnEscape(dismissFocus)
                    .heightIn(min = SearchFieldHeight)
                    .padding(horizontal = Dimens.sm)
                    .semantics { contentDescription = label },
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            label,
                            color = palette.textTertiary,
                            style = baseTextStyle,
                        )
                    }
                    field()
                }
            },
        )
        if (query.isNotEmpty()) {
            SearchClearButton(
                onClick = {
                    onQueryChange("")
                    dismissFocus()
                }
            )
        }
    }
}

@Composable
private fun SearchClearButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
    ) {
        Icon(
            Icons.Default.Close,
            contentDescription = "Clear search",
            modifier = Modifier.size(18.dp),
        )
    }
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
