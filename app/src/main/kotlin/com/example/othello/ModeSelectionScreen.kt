package com.example.othello

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.othello.designsystem.OthelloTheme

private val ChapterPaper = Color(0xFFF7F3EA)
private val ChapterInk = Color(0xFF231E19)
private val ChapterRule = Color(0xFFB3A99B)

@Composable
internal fun ModeSelectionScreen(
    onSelect: (AppMode) -> Unit,
    onPeopleAndEnjoy: () -> Unit,
) {
    ChapterSystemBarContrast()
    BoxWithConstraints(
        Modifier.fillMaxSize().background(ChapterPaper).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Share the page between three equal photographs. Leave room for the masthead,
        // captions and rules; small windows and large system fonts can scroll instead
        // of shrinking the touch targets or clipping a chapter.
        val photoHeight = ((maxHeight - 280.dp) / 3f).coerceIn(90.dp, 174.dp)
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 18.dp, top = 14.dp, end = 18.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = appString(R.string.app_name),
                modifier = Modifier.padding(vertical = 5.dp).semantics { heading() },
                color = ChapterInk,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
            )
            HorizontalDivider(color = ChapterRule)
            ChapterEntry(
                image = R.drawable.home_chapter_casual,
                title = appString(R.string.enjoy_casually),
                accessibilityLabel = appString(R.string.enjoy_casually_accessibility),
                photoHeight = photoHeight,
                tag = "home-chapter-casual",
                onClick = { onSelect(AppMode.STANDARD) },
            )
            ChapterEntry(
                image = R.drawable.home_chapter_people,
                title = appString(R.string.enjoy_together),
                accessibilityLabel = appString(R.string.enjoy_together_accessibility),
                photoHeight = photoHeight,
                tag = "home-chapter-people",
                onClick = onPeopleAndEnjoy,
            )
            ChapterEntry(
                image = R.drawable.home_chapter_deep,
                title = appString(R.string.enjoy_deeply),
                accessibilityLabel = appString(R.string.enjoy_deeply_accessibility),
                photoHeight = photoHeight,
                tag = "home-chapter-deep",
                onClick = { onSelect(AppMode.ADVANCED) },
            )
        }
    }
}

@Composable
private fun ChapterSystemBarContrast() {
    val view = LocalView.current
    if (view.isInEditMode || Build.VERSION.SDK_INT < 35) return
    // Android 15+ draws the status and gesture bars over the page. The rest of
    // the app uses a dark background, so restore the previous contrast on exit.
    val window = view.context.findChapterActivity()?.window ?: return
    DisposableEffect(window, view) {
        val controller = WindowCompat.getInsetsController(window, view)
        val statusWasLight = controller.isAppearanceLightStatusBars
        val navigationWasLight = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
        onDispose {
            controller.isAppearanceLightStatusBars = statusWasLight
            controller.isAppearanceLightNavigationBars = navigationWasLight
        }
    }
}

private tailrec fun Context.findChapterActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findChapterActivity()
    else -> null
}

@Composable
private fun ChapterEntry(
    @DrawableRes image: Int,
    title: String,
    accessibilityLabel: String,
    photoHeight: Dp,
    tag: String,
    onClick: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().testTag(tag)
            .semantics(mergeDescendants = true) { contentDescription = accessibilityLabel }
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick),
    ) {
        Image(
            painter = painterResource(image),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(photoHeight).clipToBounds().testTag("${tag}-photo"),
            contentScale = ContentScale.Crop,
        )
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 4.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                color = ChapterInk,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
            )
            // The entry label already describes the action; the small arrow is decorative.
            Image(
                painter = painterResource(R.drawable.home_chapter_chevron),
                contentDescription = null,
            )
        }
        HorizontalDivider(color = ChapterRule)
    }
}

@Preview(name = "360dp", widthDp = 360, heightDp = 760)
@Composable
private fun ModeSelectionPreview360() {
    OthelloTheme { ModeSelectionScreen({}, {}) }
}

@Preview(name = "390dp", widthDp = 390, heightDp = 844)
@Composable
private fun ModeSelectionPreview390() {
    OthelloTheme { ModeSelectionScreen({}, {}) }
}
