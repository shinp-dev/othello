package com.example.othello.ui

import android.content.Context
import com.example.othello.R

/**
 * Domain modules intentionally do not depend on the Android app resources. This
 * adapter keeps their existing state contracts while preventing known Japanese
 * status/error messages from leaking into the English UI.
 */
internal fun localizeUserMessage(context: Context, message: String?): String? {
    if (message == null) return null
    return when {
        message == "AI move failed" || message == "Edax AI move is unavailable" -> context.getString(R.string.ai_match_unavailable)
        message.contains("評価データ") -> context.getString(R.string.analysis_data_not_set)
        message.contains("オープニングブック") -> context.getString(R.string.opening_book)
        message.any(::isJapaneseUserMessage) -> context.getString(R.string.error)
        else -> message
    }
}

private fun isJapaneseUserMessage(character: Char): Boolean =
    character in '\u3040'..'\u30ff' || character in '\u3400'..'\u9fff'
