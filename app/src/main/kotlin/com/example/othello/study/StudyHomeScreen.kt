package com.example.othello.study

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaColors
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.ui.PageBackground
import com.example.othello.ui.PaperPageCaption
import com.example.othello.ui.PaperPageHeader
import com.example.othello.ui.PaperPageInk
import com.example.othello.ui.PaperPageLeaf
import com.example.othello.ui.PaperPageRule
import com.example.othello.ui.PaperPageSystemBars
import com.example.othello.ui.appString

@Composable
internal fun StudyHomeScreen(
    onBack: () -> Unit,
    failedLocalRecordSaveCount: Int,
    onRetryFailedLocalRecords: () -> Unit,
    onLocalHumanStart: () -> Unit,
    onPositionReview: () -> Unit,
    onTheoryExploration: () -> Unit,
    onGameRecords: () -> Unit,
    onMatchSettings: () -> Unit,
    onReviewSettings: () -> Unit,
    onCommonSettings: () -> Unit,
    onMore: () -> Unit,
) {
    PaperPageSystemBars()
    Box(
        Modifier.fillMaxSize().background(PageBackground).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PaperPageHeader(appString(R.string.study_home_title), onBack)

            if (failedLocalRecordSaveCount > 0) {
                Column {
                    Text(
                        appString(R.string.local_record_operation_failed, failedLocalRecordSaveCount),
                        color = PaperPageInk,
                    )
                    TextButton(onClick = onRetryFailedLocalRecords) {
                        Text(appString(R.string.retry_record_operation), color = ChanrivaColors.studyInk)
                    }
                }
            }

            StudyAction(
                appString(R.string.two_player_match), appString(R.string.study_two_player_hint),
                R.drawable.ic_deep_two_player, onLocalHumanStart,
            )
            StudyAction(
                appString(R.string.game_records), appString(R.string.study_records_hint),
                R.drawable.ic_deep_offline_record, onGameRecords,
            )
            StudyAction(
                appString(R.string.position_review), appString(R.string.study_position_hint),
                R.drawable.ic_deep_position, onPositionReview,
            )
            StudyAction(
                appString(R.string.theory_exploration), appString(R.string.study_theory_hint),
                R.drawable.ic_deep_theory, onTheoryExploration,
            )

            Column {
                StudyLink(appString(R.string.match_settings), onMatchSettings)
                StudyLink(appString(R.string.review_settings), onReviewSettings)
                StudyLink(appString(R.string.common_settings), onCommonSettings)
                StudyLink(appString(R.string.more), onMore, appString(R.string.study_more_hint))
            }
        }
    }
}

@Composable
private fun StudyAction(title: String, hint: String, @DrawableRes icon: Int, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = PaperPageLeaf),
        border = BorderStroke(1.dp, PaperPageRule),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(42.dp).background(ChanrivaColors.studyTint, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), null, Modifier.size(26.dp), ChanrivaColors.studyInk)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = PaperPageInk, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(hint, color = PaperPageCaption, style = MaterialTheme.typography.bodySmall)
            }
            StudyChevron()
        }
    }
}

@Composable
private fun StudyLink(title: String, onClick: () -> Unit, detail: String? = null) {
    HorizontalDivider(color = PaperPageRule.copy(alpha = 0.6f))
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 50.dp).padding(start = 4.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, if (detail == null) Modifier.weight(1f) else Modifier, color = PaperPageInk, style = MaterialTheme.typography.bodyLarge)
        if (detail != null) {
            Text(detail, Modifier.weight(1f), color = PaperPageCaption, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
        }
        StudyChevron()
    }
}

@Composable
private fun StudyChevron() {
    Icon(painterResource(R.drawable.ic_deep_chevron), null, Modifier.size(20.dp), ChanrivaColors.studyInk)
}
