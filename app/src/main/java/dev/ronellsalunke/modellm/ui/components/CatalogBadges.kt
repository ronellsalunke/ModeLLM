package dev.ronellsalunke.modellm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.ronellsalunke.modellm.data.model.Capability
import dev.ronellsalunke.modellm.data.model.Modality
import dev.ronellsalunke.modellm.ui.theme.AppPalette
import dev.ronellsalunke.modellm.ui.theme.BadgeLabelStyle
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.theme.ModelsDevShapes
import dev.ronellsalunke.modellm.ui.theme.MonoLabelStyle
import dev.ronellsalunke.modellm.ui.util.capabilityLabel
import dev.ronellsalunke.modellm.ui.util.modalityLabel

private const val StatusBgAlpha = 0.12f
private const val StatusBorderAlpha = 0.25f

@Composable
fun ProviderLogo(
    providerId: String,
    name: String,
    size: Dp = 24.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    colorFilter: ColorFilter = remember(tint) { ColorFilter.tint(tint) },
) {
    CatalogLogo("https://models.dev/logos/$providerId.svg", name, size, tint, colorFilter)
}

@Composable
fun LabLogo(
    labId: String,
    name: String,
    size: Dp = 24.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    colorFilter: ColorFilter = remember(tint) { ColorFilter.tint(tint) },
) {
    CatalogLogo("https://models.dev/logos/labs/$labId.svg", name, size, tint, colorFilter)
}

@Composable
private fun CatalogLogo(
    url: String,
    name: String,
    size: Dp,
    tint: Color,
    colorFilter: ColorFilter,
) {
    var loaded by remember(url) { mutableStateOf(false) }
    Box(
        Modifier.size(size).semantics(mergeDescendants = true) {
            contentDescription = "$name logo"
        },
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded) {
            Text(
                name.take(2).uppercase(),
                style = MonoLabelStyle,
                color = tint,
            )
        }
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            colorFilter = colorFilter,
            onLoading = { loaded = false },
            onError = { loaded = false },
            onSuccess = { loaded = true },
        )
    }
}

@Composable
private fun LabelTile(label: String, modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    Text(
        label.uppercase(),
        style = BadgeLabelStyle,
        color = palette.textSecondary,
        modifier =
            modifier
                .border(Dimens.hairline, palette.border, ModelsDevShapes.small)
                .background(palette.surface, ModelsDevShapes.small)
                .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

@Composable
fun CapabilityBadge(capability: Capability) = LabelTile(capabilityLabel(capability))

@Composable
fun StatusChip(
    status: String,
    palette: AppPalette = LocalAppPalette.current,
    errorColor: Color = MaterialTheme.colorScheme.onErrorContainer,
    errorContainerColor: Color = MaterialTheme.colorScheme.errorContainer,
) {
    val deprecated = status.equals("deprecated", ignoreCase = true)
    val color = if (deprecated) errorColor else palette.brandText
    val background =
        if (deprecated) errorContainerColor
        else palette.brand.copy(alpha = StatusBgAlpha)
    Text(
        status.replaceFirstChar { it.uppercase() },
        style = BadgeLabelStyle,
        color = color,
        modifier =
            Modifier.background(background, ModelsDevShapes.small)
                .border(
                    Dimens.hairline,
                    color.copy(alpha = StatusBorderAlpha),
                    ModelsDevShapes.small,
                )
                .padding(horizontal = Dimens.xs, vertical = Dimens.hairline),
    )
}

@Composable
fun ModalityTile(modality: Modality) = LabelTile(modalityLabel(modality))
