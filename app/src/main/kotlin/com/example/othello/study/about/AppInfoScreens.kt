package com.example.othello.study.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaColors
import com.example.othello.designsystem.ChanrivaNavigationRow
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.ui.PageHeader
import com.example.othello.ui.appString
import com.example.othello.ui.rememberExternalLink

@Composable
internal fun AboutScreen(
    onBack: () -> Unit,
    onPrivacy: () -> Unit,
    onLicenses: () -> Unit,
) {
    val openLink = rememberExternalLink()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.compact),
    ) {
        PageHeader(appString(R.string.about_app), onBack)
        Column(
            Modifier
                .fillMaxWidth()
                .background(ChanrivaColors.background)
                .padding(vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(appString(R.string.about_tagline), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(4.dp))
            Text(appString(R.string.about_copy), style = MaterialTheme.typography.bodyLarge, color = ChanrivaColors.textPrimary)
        }
        ChanrivaNavigationRow(appString(R.string.official_site), onClick = { openLink(CHANRIVA_SITE_URL) }, trailingLabel = "Web")
        ChanrivaNavigationRow(appString(R.string.source_code), onClick = { openLink(CHANRIVA_SOURCE_URL) }, trailingLabel = "Web")
        ChanrivaNavigationRow(appString(R.string.privacy_policy), onPrivacy, trailingLabel = "Web")
        ChanrivaNavigationRow(appString(R.string.edax_about), onClick = { openLink(EDAX_GUIDE_URL) }, trailingLabel = "Web")
        Text(
            appString(R.string.edax_disclaimer),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = ChanrivaColors.textSecondary,
        )
        ChanrivaNavigationRow(appString(R.string.oss_licenses), onLicenses)
        BuildIdentityText()
    }
}

@Composable
internal fun OpenSourceLicensesScreen(
    onBack: () -> Unit,
    onEdax: () -> Unit,
    onOtherOss: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageHeader(appString(R.string.oss_licenses), onBack)
        Text(appString(R.string.app_name), style = MaterialTheme.typography.titleMedium)
        Text("GNU GPLv3")
        Text("Edax 4.6", style = MaterialTheme.typography.titleMedium)
        Text("GNU GPLv3")
        ChanrivaNavigationRow("Edax 4.6 details", onEdax)
        ChanrivaNavigationRow(appString(R.string.other_oss_licenses), onOtherOss)
    }
}

@Composable
internal fun EdaxLicenseScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageHeader("Edax 4.6 details", onBack)
        Text(appString(R.string.copyright_edax))
        Text(appString(R.string.license))
        Text(appString(R.string.upstream_source))
        Text(appString(R.string.chanriva_source))
        Text(appString(R.string.upstream_commit))
        Text(appString(R.string.gpl_location))
        Text(appString(R.string.edax_not_official), color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun OtherOssLicensesScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageHeader(appString(R.string.other_oss_licenses), onBack)
        Text(appString(R.string.android_licenses))
        Text(appString(R.string.kotlin_licenses))
        Text(appString(R.string.other_dependencies))
        Text(appString(R.string.commons_compress_license))
        Text(appString(R.string.xz_license))
        Text(appString(R.string.notice_location))
    }
}

private const val EDAX_GUIDE_URL = "https://chanriva.shinp-studio.com/edax"
private const val CHANRIVA_SITE_URL = "https://chanriva.shinp-studio.com/"
private const val CHANRIVA_SOURCE_URL = "https://github.com/shinp-dev/othello"
