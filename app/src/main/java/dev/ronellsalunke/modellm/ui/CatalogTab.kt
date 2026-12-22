package dev.ronellsalunke.modellm.ui

import dev.ronellsalunke.modellm.R
import dev.ronellsalunke.modellm.ui.components.FloatingTabItem

internal enum class CatalogTab(
    val item: FloatingTabItem,
    val placeholder: String,
    val searchPlaceholder: String,
    val emptySearchMessage: String,
) {
    Models(
        item = FloatingTabItem("Models", R.drawable.ic_tab_models),
        placeholder = "Select a model",
        searchPlaceholder = "Search models, labs, providers",
        emptySearchMessage = "No models match",
    ),
    Providers(
        item = FloatingTabItem("Providers", R.drawable.ic_tab_providers),
        placeholder = "Select a provider",
        searchPlaceholder = "Search providers",
        emptySearchMessage = "No providers match",
    ),
    Labs(
        item = FloatingTabItem("Labs", R.drawable.ic_tab_labs),
        placeholder = "Select a lab",
        searchPlaceholder = "Search labs",
        emptySearchMessage = "No labs match",
    ),
}

internal val TabItems = CatalogTab.entries.map(CatalogTab::item)
