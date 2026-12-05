package com.example.othello

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun PeopleEnjoyHomeScreen(
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onEvents: () -> Unit,
    onCommunity: () -> Unit,
) {
    PeopleBookSystemBars()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PeopleBookPaper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        PeopleBookHeader(appString(R.string.people_home_title), onBack)
        PeopleHomeCard(
            title = appString(R.string.people_play_title),
            subtitle = appString(R.string.people_play_supporting),
            imageRes = R.drawable.people_book_play,
            tag = "people_book_play",
            onClick = onPlay,
        )
        PeopleHomeCard(
            title = appString(R.string.people_events_title),
            subtitle = appString(R.string.people_events_supporting),
            imageRes = R.drawable.people_book_events,
            tag = "people_book_events",
            onClick = onEvents,
        )
        PeopleHomeCard(
            title = appString(R.string.people_social_title),
            subtitle = appString(R.string.people_social_supporting),
            imageRes = R.drawable.people_book_social,
            tag = "people_book_social",
            onClick = onCommunity,
        )
    }
}

@Composable
private fun PeopleHomeCard(
    title: String,
    subtitle: String,
    imageRes: Int,
    tag: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, PeopleBookRule),
        colors = CardDefaults.cardColors(containerColor = PeopleBookLeaf),
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(104.dp),
            contentScale = ContentScale.Crop,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    color = PeopleBookInk,
                )
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PeopleBookCaption)
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = PeopleBookAccent)
        }
    }
}

@Composable
internal fun PeopleComingSoonScreen(title: String, onBack: () -> Unit) {
    PeopleBookSystemBars()
    Box(Modifier.fillMaxSize().background(PeopleBookPaper)) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            PeopleBookHeader(title, onBack)
            Text(
                text = appString(R.string.feature_coming_soon),
                modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                style = MaterialTheme.typography.titleLarge,
                color = PeopleBookInk,
                textAlign = TextAlign.Center,
            )
        }
    }
}
