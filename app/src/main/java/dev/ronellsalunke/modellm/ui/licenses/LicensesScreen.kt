package dev.ronellsalunke.modellm.ui.licenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.m3.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.m3.style.m3VariantColors
import com.mikepenz.aboutlibraries.ui.compose.style.LicenseHueResolver
import com.mikepenz.aboutlibraries.ui.compose.style.VariantColors
import com.mikepenz.aboutlibraries.ui.compose.variant.LibrariesDensity
import com.mikepenz.aboutlibraries.ui.compose.variant.LibrariesVariant
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryActionKind
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryActionMode
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryBadges
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryDetailMode
import dev.ronellsalunke.modellm.R
import dev.ronellsalunke.modellm.ui.components.CatalogDivider
import dev.ronellsalunke.modellm.ui.components.EmptyState
import dev.ronellsalunke.modellm.ui.components.SmallBackTopAppBar
import dev.ronellsalunke.modellm.ui.components.navigationAreaBottomPadding
import dev.ronellsalunke.modellm.ui.components.rememberExternalLinkOpener
import dev.ronellsalunke.modellm.ui.components.safeDrawingBottomPadding
import dev.ronellsalunke.modellm.ui.components.safeDrawingHorizontalPadding
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette

private val LicensesBadges =
    LibraryBadges(
        version = true,
        author = true,
        description = false,
        license = true,
        funding = false,
    )

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val libs by produceLibraries(R.raw.aboutlibraries)
    val loadedLibs = libs
    var dialogLibraryId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize()
            .background(LocalAppPalette.current.background)
            .safeDrawingHorizontalPadding(),
    ) {
        SmallBackTopAppBar("Licenses", onBack)
        CatalogDivider()
        when {
            loadedLibs == null -> Box(Modifier.weight(1f).fillMaxWidth())
            loadedLibs.libraries.isEmpty() ->
                EmptyState("No libraries listed", modifier = Modifier.weight(1f).fillMaxWidth())
            else ->
                LicensesList(
                    libs = loadedLibs,
                    dialogLibraryId = dialogLibraryId,
                    onDialogLibraryIdChange = { dialogLibraryId = it },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicensesList(
    libs: Libs,
    dialogLibraryId: String?,
    onDialogLibraryIdChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppPalette.current
    val openLink = rememberExternalLinkOpener()
    val dialogLibrary =
        remember(libs.libraries, dialogLibraryId) {
            dialogLibraryId?.let { id -> libs.libraries.firstOrNull { it.uniqueId == id } }
        }

    LibrariesContainer(
        libraries = libs,
        dialogLibrary = dialogLibrary,
        sheetLibrary = null,
        onDialogLibraryChange = { onDialogLibraryIdChange(it?.uniqueId) },
        onSheetLibraryChange = {},
        modifier = modifier,
        contentPadding =
            PaddingValues(
                bottom =
                    Dimens.xl + safeDrawingBottomPadding() + navigationAreaBottomPadding(),
            ),
        badges = LicensesBadges,
        colors =
            LibraryDefaults.libraryColors(
                libraryBackgroundColor = palette.background,
                dialogBackgroundColor = palette.background,
                dialogConfirmButtonColor = palette.brandText,
            ),
        variant = LibrariesVariant.Refined,
        density = LibrariesDensity.Cozy,
        detailMode = LibraryDetailMode.Inline,
        actionMode = LibraryActionMode.Links,
        variantColors = licensesVariantColors(),
        divider = { CatalogDivider() },
        licenseDialogBody = { library, mod ->
            PlainLicenseDialogBody(library = library, modifier = mod)
        },
        onActionClick = { library, kind ->
            handleLibraryAction(
                library = library,
                kind = kind,
                openLink = openLink,
                onShowLicenseDialog = { onDialogLibraryIdChange(it.uniqueId) },
            )
        },
    )
}

@Composable
private fun PlainLicenseDialogBody(library: Library, modifier: Modifier) {
    val content =
        remember(library) {
            library.licenses
                .mapNotNull { it.licenseContent?.trim()?.takeIf(String::isNotEmpty) }
                .joinToString("\n\n")
        }
    if (content.isNotEmpty()) {
        Text(
            text = content,
            modifier = modifier,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun licensesVariantColors(): VariantColors {
    val palette = LocalAppPalette.current
    val licenseColor = remember(palette.brandText) { LicenseHueResolver { palette.brandText } }
    return LibraryDefaults.m3VariantColors(
        rowBackground = palette.background,
        rowExpandedBackground = palette.surface,
        rowSubtleContent = palette.textSecondary,
        rowDivider = palette.border,
        actionLinkColor = palette.brandText,
        licenseHueResolver = licenseColor,
    )
}

private fun handleLibraryAction(
    library: Library,
    kind: LibraryActionKind,
    openLink: (String) -> Unit,
    onShowLicenseDialog: (Library) -> Unit,
): Boolean {
    when (kind) {
        LibraryActionKind.Source -> library.scm?.url?.let(openLink)
        LibraryActionKind.Website -> library.website?.let(openLink)
        LibraryActionKind.Sponsor -> library.funding.firstOrNull()?.url?.let(openLink)
        LibraryActionKind.License -> {
            val hasLicenseText = library.licenses.any { !it.licenseContent.isNullOrBlank() }
            if (hasLicenseText) {
                onShowLicenseDialog(library)
            } else {
                library.licenses.firstNotNullOfOrNull { it.url }?.let(openLink)
            }
        }
    }
    return true
}
