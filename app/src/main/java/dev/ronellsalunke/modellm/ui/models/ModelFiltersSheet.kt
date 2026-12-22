package dev.ronellsalunke.modellm.ui.models

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.ronellsalunke.modellm.data.model.Capability
import dev.ronellsalunke.modellm.data.model.Modality
import dev.ronellsalunke.modellm.data.model.ModelFilters
import dev.ronellsalunke.modellm.ui.components.CatalogDivider
import dev.ronellsalunke.modellm.ui.components.LocalCatalogShortcuts
import dev.ronellsalunke.modellm.ui.components.LocalWideLayout
import dev.ronellsalunke.modellm.ui.components.ModalSideSheet
import dev.ronellsalunke.modellm.ui.components.SectionHeader
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.util.capabilityLabel
import dev.ronellsalunke.modellm.ui.util.modalityLabel
import kotlinx.coroutines.launch

private val SheetCornerRadius = 16.dp
private val BorderStrokeWidth = 1.dp
private val CutoffYears = listOf("2024", "2025", "2026")

private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value

/**
 * Filter sheet. Bottom sheet on compact windows; side sheet on medium and larger windows, where
 * a bottom sheet would leave the catalog hidden behind a stretched surface.
 */
@Composable
fun ModelFiltersSheet(
    filters: ModelFilters,
    onDismiss: () -> Unit,
    onUpdateFilters: ((ModelFilters) -> ModelFilters) -> Unit,
    onReset: () -> Unit,
) {
    // Shortcuts must not act on the catalog behind the sheet.
    CompositionLocalProvider(LocalCatalogShortcuts provides null) {
        if (LocalWideLayout.current) {
            ModalSideSheet(onDismiss = onDismiss) {
                FilterSheetContent(
                    filters = filters,
                    onHide = onDismiss,
                    onUpdateFilters = onUpdateFilters,
                    onReset = onReset,
                    fillHeight = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            FilterBottomSheet(onDismiss = onDismiss) { onHide ->
                FilterSheetContent(
                    filters = filters,
                    onHide = onHide,
                    onUpdateFilters = onUpdateFilters,
                    onReset = onReset,
                    fillHeight = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable (onHide: () -> Unit) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val hideSheet: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LocalAppPalette.current.background,
        shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
    ) {
        content(hideSheet)
    }
}

@Composable
private fun FilterSheetContent(
    filters: ModelFilters,
    onHide: () -> Unit,
    onUpdateFilters: ((ModelFilters) -> ModelFilters) -> Unit,
    onReset: () -> Unit,
    fillHeight: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            "Filters",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = Dimens.lg, vertical = Dimens.sm),
        )
        Column(
            Modifier.weight(1f, fill = fillHeight)
                .verticalScroll(rememberScrollState())
                .padding(bottom = Dimens.lg),
        ) {
            FilterOptionsSection(filters, onUpdateFilters)
            KnowledgeCutoffSection(filters.knowledgeAfter) { cutoff ->
                onUpdateFilters {
                    it.copy(knowledgeAfter = if (it.knowledgeAfter == cutoff) null else cutoff)
                }
            }
        }
        CatalogDivider()
        FilterActionButtons(
            onReset = onReset,
            onDone = onHide,
        )
    }
}

@Composable
private fun FilterOptionsSection(
    filters: ModelFilters,
    onUpdateFilters: ((ModelFilters) -> ModelFilters) -> Unit,
) {
    SectionHeader("Input modalities")
    FlowRow(
        Modifier.padding(horizontal = Dimens.lg),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        Modality.entries.forEach { modality ->
            FilterChip(
                selected = modality in filters.inputModalities,
                shape = MaterialTheme.shapes.small,
                onClick = {
                    onUpdateFilters {
                        it.copy(inputModalities = it.inputModalities.toggle(modality))
                    }
                },
                label = { Text(modalityLabel(modality)) },
            )
        }
    }
    SectionHeader("Capabilities")
    FlowRow(
        Modifier.padding(horizontal = Dimens.lg),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        Capability.entries.forEach { capability ->
            FilterChip(
                selected = capability in filters.capabilities,
                shape = MaterialTheme.shapes.small,
                onClick = {
                    onUpdateFilters {
                        it.copy(capabilities = it.capabilities.toggle(capability))
                    }
                },
                label = { Text(capabilityLabel(capability)) },
            )
        }
    }
    SectionHeader("Model")
    FlowRow(
        Modifier.padding(horizontal = Dimens.lg),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        FilterChip(
            selected = filters.openWeights == true,
            shape = MaterialTheme.shapes.small,
            onClick = {
                onUpdateFilters {
                    it.copy(openWeights = if (it.openWeights == true) null else true)
                }
            },
            label = { Text("Open weights") },
        )
        FilterChip(
            selected = filters.decisionOnly,
            shape = MaterialTheme.shapes.small,
            onClick = { onUpdateFilters { it.copy(decisionOnly = !it.decisionOnly) } },
            label = { Text("Decision models") },
        )
    }
}

@Composable
private fun KnowledgeCutoffSection(
    selectedCutoff: String?,
    onSelectCutoff: (String) -> Unit,
) {
    SectionHeader("Knowledge cutoff")
    FlowRow(
        Modifier.padding(horizontal = Dimens.lg),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        CutoffYears.forEach { year ->
            val cutoff = "$year-01"
            FilterChip(
                selected = selectedCutoff == cutoff,
                shape = MaterialTheme.shapes.small,
                onClick = { onSelectCutoff(cutoff) },
                label = { Text("$year+") },
            )
        }
    }
}

@Composable
private fun FilterActionButtons(
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(Dimens.lg),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        OutlinedButton(
            onClick = onReset,
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = LocalAppPalette.current.brandText,
            ),
            border = BorderStroke(BorderStrokeWidth, LocalAppPalette.current.border),
        ) {
            Text("Reset")
        }
        Button(
            onClick = onDone,
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.small,
        ) {
            Text("Done")
        }
    }
}
