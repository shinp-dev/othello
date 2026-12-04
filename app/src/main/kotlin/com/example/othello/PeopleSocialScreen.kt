package com.example.othello

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun PeopleSocialScreen(onBack: () -> Unit) {
    PeopleBookSystemBars()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PeopleBookPaper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PeopleBookHeader(appString(R.string.people_social_title), onBack)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = PeopleBookLeaf),
            border = BorderStroke(1.dp, PeopleBookRule),
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = appString(R.string.people_social_prompt),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = PeopleBookInk,
                )
                Text(
                    text = appString(R.string.people_social_supporting),
                    style = MaterialTheme.typography.labelLarge,
                    color = PeopleBookAccent,
                )
                Text(
                    text = appString(R.string.people_social_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PeopleBookCaption,
                )
            }
        }
    }
}
