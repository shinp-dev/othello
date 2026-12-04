package com.example.othello

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


private data class PeopleSocialSlot(
    val time: String,
    val people: Int,
)

private val peopleSocialPreviewSlots = listOf(
    PeopleSocialSlot("19:00 - 19:30", 2),
    PeopleSocialSlot("19:30 - 20:00", 4),
    PeopleSocialSlot("20:00 - 20:30", 7),
    PeopleSocialSlot("20:30 - 21:00", 5),
    PeopleSocialSlot("21:00 - 21:30", 3),
    PeopleSocialSlot("21:30 - 22:00", 1),
)

@Composable
internal fun PeopleSocialScreen(
    onBack: () -> Unit,
) {
    var selectedSlots by remember { mutableStateOf(setOf<Int>()) }

    PeopleBookSystemBars()
    Box(modifier = Modifier.fillMaxSize().background(PeopleBookPaper)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PeopleBookHeader(appString(R.string.people_social_title), onBack)

            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = appString(R.string.people_social_prompt),
                    color = PeopleBookInk,
                    fontSize = 25.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = appString(R.string.people_social_relaxed_note),
                    color = PeopleBookCaption,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SocialNotificationNote()

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = PeopleBookLeaf),
                border = BorderStroke(1.dp, PeopleBookRule),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = appString(R.string.people_social_today),
                            color = PeopleBookInk,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = appString(R.string.people_social_tap_hint),
                            color = PeopleBookAccent,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    peopleSocialPreviewSlots.forEachIndexed { index, slot ->
                        val selected = index in selectedSlots
                        SocialTimeSlot(
                            slot = slot,
                            selected = selected,
                            onClick = {
                                selectedSlots = if (selected) {
                                    selectedSlots - index
                                } else {
                                    selectedSlots + index
                                }
                            },
                        )
                    }
                }
            }

            Text(
                text = appString(R.string.people_social_footer_note),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                color = PeopleBookCaption,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SocialNotificationNote() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, PeopleBookAccent.copy(alpha = 0.50f), RoundedCornerShape(8.dp))
            .background(PeopleBookTint, RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(PeopleBookLeaf, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_people_social_bell),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                colorFilter = ColorFilter.tint(PeopleBookAccent),
            )
        }
        Text(
            text = appString(R.string.people_social_notification_note),
            modifier = Modifier.weight(1f),
            color = PeopleBookInk,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun SocialTimeSlot(
    slot: PeopleSocialSlot,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    val borderColor = if (selected) PeopleBookAccent else PeopleBookRule
    val container = if (selected) PeopleBookTint else PeopleBookLeaf


    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(container, shape)
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = borderColor,
                shape = shape,
            )
            .selectable(selected = selected, role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = slot.time,
            modifier = Modifier.weight(1f),
            color = PeopleBookInk,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )

        Row(
            modifier = Modifier.padding(start = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_people_social_group),
                contentDescription = null,
                modifier = Modifier.size(21.dp),
                colorFilter = ColorFilter.tint(PeopleBookAccent),
            )
            Text(
                text = appString(
                    R.string.people_social_people_count,
                    slot.people + if (selected) 1 else 0,
                ),
                color = PeopleBookAccent,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.size(12.dp))

        Box(
            modifier = Modifier
                .size(32.dp)
                .background(
                    if (selected) PeopleBookAccent else Color.Transparent,
                    CircleShape,
                )
                .border(
                    1.5.dp,
                    if (selected) PeopleBookAccent else PeopleBookRule,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Image(
                    painter = painterResource(R.drawable.ic_people_social_check),
                    contentDescription = appString(R.string.people_social_selected),
                    modifier = Modifier.size(19.dp),
                    colorFilter = ColorFilter.tint(PeopleBookLeaf),
                )
            }
        }
    }
}
