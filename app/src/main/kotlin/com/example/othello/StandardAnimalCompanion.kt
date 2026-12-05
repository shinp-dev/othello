package com.example.othello

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import kotlin.random.Random
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay

/** A decorative lane outside the playable board. It reads no move, turn or score data. */
@Composable
internal fun StandardAnimalCompanion(
    pack: InstalledOpponentPack,
    player: Player,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val drawable = remember(context, player.id) { animalDrawable(context, "companion", player.id) }
    val tuckedAway = remember(player.id) { Animatable(0f) }
    LaunchedEffect(player.id, active, lifecycle) {
        tuckedAway.snapTo(0f)
        if (!active) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            tuckedAway.snapTo(0f)
            // Composition supplies the system animator duration scale.
            val motionScale = currentCoroutineContext()[MotionDurationScale]
            while (true) {
                delay(Random.nextLong(14_000L, 34_001L))
                // Check again each time, including if the setting changed mid-match.
                if (motionScale?.scaleFactor == 0f) continue
                tuckedAway.animateTo(1f, tween(250))
                delay(Random.nextLong(700L, 1_601L))
                tuckedAway.animateTo(0.58f, tween(210))
                delay(Random.nextLong(300L, 801L))
                tuckedAway.animateTo(0f, tween(260))
            }
        }
    }

    Box(
        modifier.size(width = 57.dp, height = 48.dp).clipToBounds().testTag("standard-animal-companion"),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Anchor translation to the dedicated lane; neither this image nor its hit region can
        // extend onto the score panel, the grid or a button.
        val artwork = Modifier.fillMaxSize().graphicsLayer { translationY = size.height * tuckedAway.value }
        if (drawable != 0) {
            Image(painterResource(drawable), contentDescription = null, modifier = artwork,
                alignment = Alignment.BottomCenter, contentScale = ContentScale.Fit)
        } else {
            AsyncImage(model = pack.image(player.portrait), contentDescription = null, modifier = artwork,
                alignment = Alignment.BottomCenter, contentScale = ContentScale.Fit)
        }
    }
}
