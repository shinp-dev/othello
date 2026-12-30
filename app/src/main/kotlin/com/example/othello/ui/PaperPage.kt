package com.example.othello.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.othello.R

internal val PageBackground = Color(0xFFF7F3EA)
internal val PaperPageLeaf = Color(0xFFFFFCF5)
internal val PaperPageInk = Color(0xFF231E19)
internal val PaperPageCaption = Color(0xFF61564A)
internal val PaperPageRule = Color(0xFFB3A99B)
internal val PaperPageAccent = Color(0xFF355345)
internal val PaperPageTint = Color(0xFFE8EEE2)

@Composable
internal fun PaperPageSystemBars(edgeToEdgeOnly: Boolean = true) {
    val view = LocalView.current
    if (view.isInEditMode || (edgeToEdgeOnly && Build.VERSION.SDK_INT < 35)) return
    val window = view.context.findActivity()?.window ?: return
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
internal fun PaperPageHeader(
    title: String,
    onBack: () -> Unit,
    titleModifier: Modifier = Modifier,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, PaperPageRule),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PaperPageInk),
        ) {
            Text("‹  ${appString(R.string.back)}")
        }
        Text(
            text = title,
            modifier = titleModifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            color = PaperPageInk,
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(PaperPageRule))
    }
}

@Composable
internal fun ContentUpdateRow(onUpdate: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(appString(R.string.content_update_needed), Modifier.weight(1f), color = PaperPageCaption)
        Button(
            onClick = onUpdate,
            colors = ButtonDefaults.buttonColors(containerColor = PaperPageAccent, contentColor = PaperPageLeaf),
        ) { Text(appString(R.string.content_update)) }
    }
}
