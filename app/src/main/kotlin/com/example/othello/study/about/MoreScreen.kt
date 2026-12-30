package com.example.othello.study.about

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaNavigationRow
import com.example.othello.designsystem.ChanrivaScreenHeader
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.study.settings.AppLanguage
import com.example.othello.study.settings.LanguageSelectionDialog
import com.example.othello.study.settings.applyAppLanguage
import com.example.othello.ui.appString

@Composable
internal fun MoreScreen(
    onBack: () -> Unit,
    onLegacyDeletion: () -> Unit,
    onAbout: () -> Unit,
) {
    var showLanguageDialog by remember { mutableStateOf(false) }
    val selectedLanguage = AppLanguage.fromTag(AppCompatDelegate.getApplicationLocales().toLanguageTags())
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.compact),
    ) {
        ChanrivaScreenHeader(appString(R.string.more), onBack, backLabel = appString(R.string.back))
        ChanrivaNavigationRow(appString(R.string.account_deletion), onLegacyDeletion)
        ChanrivaNavigationRow(
            title = appString(R.string.language_setting),
            supportingText = when (selectedLanguage) {
                AppLanguage.SYSTEM_DEFAULT -> appString(R.string.language_system_default)
                AppLanguage.JAPANESE -> appString(R.string.language_japanese)
                AppLanguage.ENGLISH -> appString(R.string.language_english)
            },
            onClick = { showLanguageDialog = true },
        )
        ChanrivaNavigationRow(appString(R.string.about_app), onAbout)
    }
    if (showLanguageDialog) {
        LanguageSelectionDialog(
            selectedLanguage = selectedLanguage,
            onSelect = { language ->
                applyAppLanguage(language)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }
}
