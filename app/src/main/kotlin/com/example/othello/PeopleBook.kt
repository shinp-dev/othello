package com.example.othello

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

internal val PeopleBookPaper = Color(0xFFF7F3EA)
internal val PeopleBookLeaf = Color(0xFFFFFCF5)
internal val PeopleBookInk = Color(0xFF231E19)
internal val PeopleBookCaption = Color(0xFF61564A)
internal val PeopleBookRule = Color(0xFFB3A99B)
internal val PeopleBookAccent = Color(0xFF355345)
internal val PeopleBookTint = Color(0xFFE8EEE2)

@Composable
internal fun PeopleBookSystemBars() {
    val view = LocalView.current
    if (view.isInEditMode || Build.VERSION.SDK_INT < 35) return
    val window = view.context.peopleBookActivity()?.window ?: return
    DisposableEffect(window, view) {
        val controller = WindowCompat.getInsetsController(window, view)
        val oldStatus = controller.isAppearanceLightStatusBars
        val oldNavigation = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
        onDispose {
            controller.isAppearanceLightStatusBars = oldStatus
            controller.isAppearanceLightNavigationBars = oldNavigation
        }
    }
}

private tailrec fun Context.peopleBookActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.peopleBookActivity()
    else -> null
}

@Composable
internal fun PeopleBookHeader(
    title: String,
    onBack: () -> Unit,
    titleModifier: Modifier = Modifier,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, PeopleBookRule),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PeopleBookInk),
        ) {
            Text("‹  ${appString(R.string.back)}")
        }
        Text(
            text = title,
            modifier = titleModifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            color = PeopleBookInk,
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(PeopleBookRule))
    }
}
