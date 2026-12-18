package com.invincible.liquidphone.ui

import android.content.Context

enum class IncomingCallStyle(val key: String, val label: String) {
    SLIDE_TO_ANSWER("slide", "Slide"),
    SWIPE_UP_DOWN("swipe_ud", "Swipe ↑↓"),
    TWO_BUTTONS("buttons", "Buttons");

    companion object {
        fun fromKey(key: String?): IncomingCallStyle =
            entries.firstOrNull { it.key == key } ?: SLIDE_TO_ANSWER
    }
}

object IncomingCallPrefs {
    private const val PREFS_NAME = "liquid_phone_prefs"
    private const val KEY_INCOMING_STYLE = "incoming_call_style"

    fun getStyle(context: Context): IncomingCallStyle {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return IncomingCallStyle.fromKey(prefs.getString(KEY_INCOMING_STYLE, null))
    }

    fun setStyle(context: Context, style: IncomingCallStyle) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_INCOMING_STYLE, style.key)
            .apply()
    }
}
