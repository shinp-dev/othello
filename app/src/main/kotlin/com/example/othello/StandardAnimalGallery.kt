package com.example.othello

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

private val AnimalPaper = Color(0xFFF1E9D6)
private val AnimalInk = Color(0xFF222922)
private val AnimalCaption = Color(0xFF555C4D)

@DrawableRes
internal fun animalDrawable(context: Context, kind: String, playerId: String, slot: Int? = null): Int {
    if (playerId !in LegacyAnimalPlayerIds) return 0
    val suffix = slot?.let { "_$it" }.orEmpty()
    return context.resources.getIdentifier("animal_${kind}_${playerId.replace('-', '_')}$suffix", "drawable", context.packageName)
}

@Composable
internal fun StandardAnimalGallery(
    installedPack: InstalledOpponentPack,
    progress: StandardAiProgress,
    selectedPlayer: Player,
    onPlayerSelected: (Player) -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
    loadRemotePhotos: Boolean,
) {
    val pack = installedPack.definition
    val context = LocalContext.current
    val animalIndex = pack.players.indexOfFirst { it.id == selectedPlayer.id }.coerceAtLeast(0)
    val current = pack.players[animalIndex]
    val previous = pack.players.getOrNull(animalIndex - 1)
    val next = pack.players.getOrNull(animalIndex + 1)
    val unlocked = progress.isUnlocked(current)
    val remotePhotos by produceState(emptyMap<String, List<String>>(), loadRemotePhotos) {
        if (loadRemotePhotos) value = OpponentPhotobookMedia.animalIndex()
    }
    val localPhotos = remember(context, current.id) {
        (1..3).map { animalDrawable(context, "gallery", current.id, it) }
    }
    val fallback = remember(current) { listOf(current.portrait, current.winImage, current.loseImage).distinct() }
    val remote = if (unlocked) remotePhotos[current.id].orEmpty() else emptyList()
    val availableLocalCount = localPhotos.indexOfLast { it != 0 } + 1
    val count = if (unlocked) maxOf(remote.size, availableLocalCount, fallback.size) else 1
    var requestedPhoto by rememberSaveable(current.id) { mutableIntStateOf(0) }
    val photo = requestedPhoto.coerceIn(0, count - 1)
    val photoUrl = remote.getOrNull(photo)
    val remoteFrame by produceState<Pair<String, Bitmap>?>(null, photoUrl) {
        if (photoUrl != null) value = OpponentPhotobookMedia.cover(photoUrl)?.let { photoUrl to it }
    }
    val remoteBitmap = remoteFrame?.takeIf { it.first == photoUrl }?.second
    val changeAnimal by rememberUpdatedState(onPlayerSelected)

    BoxWithConstraints(
        Modifier.fillMaxSize().background(AnimalPaper).statusBarsPadding().navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val availableHeight = maxHeight
        val photoHeight = (availableHeight * 0.43f).coerceIn(190.dp, 392.dp)
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("standard-ai-selection-back"),
                    colors = ButtonDefaults.textButtonColors(contentColor = AnimalInk),
                ) { Text(appString(R.string.back)) }
                Text(
                    appString(R.string.standard_ai_animal_pack_name),
                    modifier = Modifier.weight(1f).testTag("standard-ai-selection-title").semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center,
                    color = AnimalInk,
                )
                Spacer(Modifier.width(56.dp))
            }
            Text(appString(R.string.standard_ai_animal_choose_one),
                modifier = Modifier.testTag("standard-ai-selection-subtitle"),
                color = AnimalCaption, style = MaterialTheme.typography.labelMedium)
            Box(
                Modifier.fillMaxWidth().height(photoHeight).testTag("standard-ai-opponent-carousel")
                    .clip(RoundedCornerShape(4.dp)).background(AnimalInk)
                    .pointerInput(current.id, previous?.id, next?.id) {
                        var drag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { drag = 0f },
                            onHorizontalDrag = { event, delta -> event.consume(); drag += delta },
                            onDragEnd = {
                                when {
                                    drag <= -40.dp.toPx() -> next?.let(changeAnimal)
                                    drag >= 40.dp.toPx() -> previous?.let(changeAnimal)
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                val portraitLabel = if (unlocked) {
                    appString(R.string.standard_ai_opponent_named_description, opponentText(current.name), animalIndex + 1)
                } else appString(R.string.standard_ai_locked_opponent_description, animalIndex + 1)
                Box(Modifier.fillMaxSize().testTag("standard-ai-player-${pack.id}-${current.id}")) {
                    val bitmap = remoteBitmap
                    val local = if (unlocked) localPhotos.getOrNull(photo)?.takeIf { it != 0 } else null
                    val loadedTag = "standard-ai-player-portrait-${current.id}-success"
                    when {
                        bitmap != null -> Image(remember(bitmap) { bitmap.asImageBitmap() }, portraitLabel,
                            Modifier.fillMaxSize().testTag(loadedTag), contentScale = ContentScale.Crop)
                        local != null -> Image(painterResource(local), portraitLabel,
                            // Keep the stable player test tag on the outer node.
                            Modifier.fillMaxSize().testTag(loadedTag), contentScale = ContentScale.Crop)
                        else -> {
                            var loaded by remember(current.id, photo) { mutableStateOf(false) }
                            AsyncImage(
                                model = installedPack.image(fallback[photo % fallback.size]),
                                contentDescription = portraitLabel,
                                modifier = Modifier.fillMaxSize().padding(14.dp)
                                    .then(if (loaded) Modifier.testTag(loadedTag) else Modifier),
                                contentScale = ContentScale.Fit,
                                colorFilter = if (unlocked) null else ColorFilter.tint(Color(0xFF101814)),
                                onSuccess = { loaded = true },
                            )
                        }
                    }
                }
                if (!unlocked) {
                    Text(appString(R.string.standard_ai_opponent_status_locked),
                        modifier = Modifier.testTag("standard-ai-state-${pack.id}-${current.id}"),
                        color = AnimalPaper, style = MaterialTheme.typography.titleMedium)
                }
            }
            if (count > 1) {
                Row(Modifier.fillMaxWidth().testTag("standard-ai-animal-photo-controls"),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = { requestedPhoto = photo - 1 }, enabled = photo > 0,
                        modifier = Modifier.testTag("animal-photo-previous"),
                        colors = ButtonDefaults.textButtonColors(contentColor = AnimalInk)) {
                        Text(appString(R.string.standard_ai_animal_photo_previous))
                    }
                    Text(appString(R.string.standard_ai_animal_photo_number, photo + 1, count),
                        color = AnimalCaption, style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { requestedPhoto = photo + 1 }, enabled = photo + 1 < count,
                        modifier = Modifier.testTag("animal-photo-next"),
                        colors = ButtonDefaults.textButtonColors(contentColor = AnimalInk)) {
                        Text(appString(R.string.standard_ai_animal_photo_next))
                    }
                }
            }
            if (unlocked) {
                Text(opponentText(current.name), color = AnimalInk,
                    fontFamily = FontFamily.Serif, style = MaterialTheme.typography.headlineMedium)
            } else {
                val requirement = current.requires.firstOrNull()?.let(pack::player)
                if (requirement != null) Text(
                    appString(R.string.standard_ai_unlock_condition, opponentText(requirement.name)),
                    modifier = Modifier.testTag("standard-ai-unlock-condition-${current.id}"),
                    style = MaterialTheme.typography.bodyMedium, color = AnimalCaption,
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                if (pack.players.size > 1) TextButton(onClick = { previous?.let(onPlayerSelected) },
                    enabled = previous != null, modifier = Modifier.testTag("animal-previous"),
                    colors = ButtonDefaults.textButtonColors(contentColor = AnimalInk)) {
                    Text(appString(R.string.standard_ai_animal_previous))
                }
                Text("${animalIndex + 1} / ${pack.players.size}",
                    modifier = Modifier.testTag("standard-ai-selection-position"),
                    color = AnimalCaption, style = MaterialTheme.typography.labelMedium)
                if (pack.players.size > 1) TextButton(onClick = { next?.let(onPlayerSelected) },
                    enabled = next != null, modifier = Modifier.testTag("animal-next"),
                    colors = ButtonDefaults.textButtonColors(contentColor = AnimalInk)) {
                    Text(appString(R.string.standard_ai_animal_next))
                }
            }
            Button(onClick = onStart, enabled = unlocked,
                modifier = Modifier.fillMaxWidth().testTag("standard-ai-start"),
                colors = ButtonDefaults.buttonColors(containerColor = AnimalInk, contentColor = AnimalPaper)) {
                Text(appString(R.string.standard_ai_animal_start))
            }
        }
    }
}
