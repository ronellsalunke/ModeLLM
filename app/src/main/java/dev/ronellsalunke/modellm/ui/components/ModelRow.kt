package dev.ronellsalunke.modellm.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schema
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ronellsalunke.modellm.data.model.Capability
import dev.ronellsalunke.modellm.data.model.Model
import dev.ronellsalunke.modellm.ui.theme.AppPalette
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.theme.ModelsDevShapes
import dev.ronellsalunke.modellm.ui.theme.MonoLabelStyle
import dev.ronellsalunke.modellm.ui.util.capabilityLabel
import dev.ronellsalunke.modellm.ui.util.compactPricePair
import dev.ronellsalunke.modellm.ui.util.tokenLimit

private val ProviderLogoSize = 20.dp
private val ProviderCardMinHeight = 96.dp
private val CapabilityBoxSize = 24.dp
private val CapabilityIconInset = 5.dp

fun Model.capabilities(): List<Capability> = buildList {
    if (reasoning) add(Capability.Reasoning)
    if (toolCall) add(Capability.ToolCall)
    if (structuredOutput) add(Capability.StructuredOutput)
    if (attachment) add(Capability.Attachment)
    if (temperature) add(Capability.Temperature)
}

@Composable
fun ProviderModelCard(
    model: Model,
    title: String = model.name,
    palette: AppPalette = LocalAppPalette.current,
    titleStyle: TextStyle = MaterialTheme.typography.titleSmall,
    onSurfaceColor: Color = MaterialTheme.colorScheme.onSurface,
    errorColor: Color = MaterialTheme.colorScheme.onErrorContainer,
    errorContainerColor: Color = MaterialTheme.colorScheme.errorContainer,
    logoColorFilter: ColorFilter = remember(onSurfaceColor) { ColorFilter.tint(onSurfaceColor) },
    onClick: () -> Unit,
) {
    val capabilities = remember(model) { model.capabilities() }
    val summary =
        remember(model.limits, model.cost) {
            val contextInfo = tokenLimit(model.limits.context)
            val outputInfo = tokenLimit(model.limits.output)
            val priceInfo = compactPricePair(model.cost.input, model.cost.output)
            "$contextInfo ctx · $outputInfo out · $priceInfo /1M"
        }
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth()
                .heightIn(min = ProviderCardMinHeight)
                .clickable(onClick = onClick)
                .padding(horizontal = Dimens.lg, vertical = Dimens.md),
            verticalArrangement = Arrangement.spacedBy(Dimens.xxs, Alignment.CenterVertically),
        ) {
            ProviderModelHeader(
                model = model,
                title = title,
                palette = palette,
                titleStyle = titleStyle,
                onSurfaceColor = onSurfaceColor,
                errorColor = errorColor,
                errorContainerColor = errorContainerColor,
                logoColorFilter = logoColorFilter,
            )
            Text(
                model.id,
                style = MonoLabelStyle,
                color = palette.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                summary,
                style = MonoLabelStyle,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ModelCapabilitiesRow(
                capabilities = capabilities,
                openWeights = model.openWeights,
                palette = palette,
            )
        }
        CatalogDivider(color = palette.border)
    }
}

@Composable
private fun ProviderModelHeader(
    model: Model,
    title: String,
    palette: AppPalette = LocalAppPalette.current,
    titleStyle: TextStyle = MaterialTheme.typography.titleSmall,
    onSurfaceColor: Color = MaterialTheme.colorScheme.onSurface,
    errorColor: Color = MaterialTheme.colorScheme.onErrorContainer,
    errorContainerColor: Color = MaterialTheme.colorScheme.errorContainer,
    logoColorFilter: ColorFilter = remember(onSurfaceColor) { ColorFilter.tint(onSurfaceColor) },
) {
    val isDeprecated = model.status.equals("deprecated", true)
    val titleColor = if (isDeprecated) palette.textSecondary else onSurfaceColor
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProviderLogo(
            providerId = model.providerId,
            name = model.providerName,
            size = ProviderLogoSize,
            tint = onSurfaceColor,
            colorFilter = logoColorFilter,
        )
        Text(
            title,
            style = titleStyle,
            color = titleColor,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        model.status?.let {
            StatusChip(
                status = it,
                palette = palette,
                errorColor = errorColor,
                errorContainerColor = errorContainerColor,
            )
        }
        if (model.experimental && !model.status.equals("experimental", true)) {
            StatusChip(
                status = "Experimental",
                palette = palette,
                errorColor = errorColor,
                errorContainerColor = errorContainerColor,
            )
        }
    }
}

@Composable
private fun ModelCapabilitiesRow(
    capabilities: List<Capability>,
    openWeights: Boolean,
    palette: AppPalette = LocalAppPalette.current,
) {
    if (capabilities.isNotEmpty() || openWeights) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.xs)) {
            capabilities.forEach { capability ->
                CapabilityIcon(
                    icon = capabilityIcon(capability),
                    label = capabilityLabel(capability),
                    borderColor = palette.border,
                    tint = palette.textSecondary,
                )
            }
            if (openWeights) {
                CapabilityIcon(
                    icon = Icons.Default.LockOpen,
                    label = "Open weights",
                    borderColor = palette.border,
                    tint = palette.textSecondary,
                )
            }
        }
    }
}

private fun capabilityIcon(capability: Capability): ImageVector =
    when (capability) {
        Capability.Reasoning -> Icons.Default.Psychology
        Capability.ToolCall -> Icons.Default.Build
        Capability.StructuredOutput -> Icons.Default.Schema
        Capability.Attachment -> Icons.Default.AttachFile
        Capability.Temperature -> Icons.Default.Thermostat
    }

@Composable
private fun CapabilityIcon(
    icon: ImageVector,
    label: String,
    borderColor: Color = LocalAppPalette.current.border,
    tint: Color = LocalAppPalette.current.textSecondary,
) {
    Icon(
        icon,
        contentDescription = label,
        modifier =
            Modifier.size(CapabilityBoxSize)
                .border(Dimens.hairline, borderColor, ModelsDevShapes.small)
                .padding(CapabilityIconInset),
        tint = tint,
    )
}
