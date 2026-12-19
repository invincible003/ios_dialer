package com.invincible.liquidphone.ui

import android.content.Context

object AppPrefs {
    private const val PREFS_NAME = "liquid_phone_prefs"
    private const val KEY_IS_OTA_DONE = "isOTAdone"
    private const val KEY_ROOT_MODE = "root_mode"

    @Volatile
    private var cachedIsOtaDone: Boolean? = null

    @Volatile
    private var cachedRootMode: Boolean? = null

    fun isOtaDone(context: Context): Boolean {
        cachedIsOtaDone?.let { return it }
        val value = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IS_OTA_DONE, false)
        cachedIsOtaDone = value
        return value
    }

    fun setOtaDone(context: Context, done: Boolean) {
        cachedIsOtaDone = done
        // commit() guarantees the flag is flushed before redirecting to DialerActivity
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_OTA_DONE, done)
            .commit()
    }

    fun isRootMode(context: Context): Boolean {
        cachedRootMode?.let { return it }
        val value = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ROOT_MODE, false)
        cachedRootMode = value
        return value
    }

    fun setRootMode(context: Context, enabled: Boolean) {
        cachedRootMode = enabled
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ROOT_MODE, enabled)
            .commit()
    }
}
