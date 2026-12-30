package com.example.othello.events

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.ui.PaperPageInk
import com.example.othello.ui.PaperPageLeaf
import com.example.othello.ui.PaperPageRule
import com.example.othello.ui.appString
import com.example.othello.ui.rememberExternalLink

internal data class OfficialOthelloBlock(
    @param:StringRes val nameRes: Int,
    val url: String,
)

internal val OFFICIAL_OTHELLO_BLOCKS = listOf(
    OfficialOthelloBlock(R.string.real_event_block_hokkaido, "https://www.othello.gr.jp/hokkaido"),
    OfficialOthelloBlock(R.string.real_event_block_tohoku, "https://www.othello.gr.jp/tohoku"),
    OfficialOthelloBlock(R.string.real_event_block_kita_kantou, "https://www.othello.gr.jp/kita_kantou"),
    OfficialOthelloBlock(R.string.real_event_block_higashi_kantou, "https://www.othello.gr.jp/higashi_kantou"),
    OfficialOthelloBlock(R.string.real_event_block_ibaraki, "https://www.othello.gr.jp/ibaraki"),
    OfficialOthelloBlock(R.string.real_event_block_tokyo, "https://www.othello.gr.jp/tokyo"),
    OfficialOthelloBlock(R.string.real_event_block_kanagawa, "https://www.othello.gr.jp/kanagawa"),
    OfficialOthelloBlock(R.string.real_event_block_niigata, "https://www.othello.gr.jp/niigata"),
    OfficialOthelloBlock(R.string.real_event_block_tokai, "https://www.othello.gr.jp/tokai"),
    OfficialOthelloBlock(R.string.real_event_block_chubu, "https://www.othello.gr.jp/chubu"),
    OfficialOthelloBlock(R.string.real_event_block_hokuriku, "https://www.othello.gr.jp/hokuriku"),
    OfficialOthelloBlock(R.string.real_event_block_kinki, "https://www.othello.gr.jp/hokuriku_kinki"),
    OfficialOthelloBlock(R.string.real_event_block_hyogo, "https://www.othello.gr.jp/hyogo"),
    OfficialOthelloBlock(R.string.real_event_block_chushikoku, "https://www.othello.gr.jp/chushikoku"),
    OfficialOthelloBlock(R.string.real_event_block_kyushu, "https://www.othello.gr.jp/kyushu"),
)

@Composable
internal fun OfficialOthelloBlockLinks() {
    val openLink = rememberExternalLink()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.control),
    ) {
        RealEventSectionHeader(
            title = appString(R.string.real_event_official_title),
            supporting = appString(R.string.real_event_official_supporting),
        )

        OFFICIAL_OTHELLO_BLOCKS.chunked(3).forEach { blocks ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ChanrivaSpacing.control),
            ) {
                blocks.forEach { block ->
                    OutlinedButton(
                        onClick = { openLink(block.url) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, PaperPageRule),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PaperPageLeaf,
                            contentColor = PaperPageInk,
                        ),
                    ) {
                        Text(
                            text = appString(block.nameRes),
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                repeat(3 - blocks.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
