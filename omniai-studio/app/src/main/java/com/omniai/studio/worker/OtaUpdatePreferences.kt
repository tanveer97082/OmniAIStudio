package com.omniai.studio.worker

import android.content.Context

object OtaUpdatePreferences {
    private const val PREFERENCES_NAME = "github_ota_update_state"
    private const val KEY_LAST_NOTIFIED_TAG = "last_notified_release_tag"
    private const val LEGACY_KEY_LAST_NOTIFIED_TAG = "last_notified_tag"
    private const val KEY_SKIPPED_UPDATE_TAG = "skipped_update_tag"
    private const val KEY_LAST_SILENT_CHECK_MS = "last_silent_check_ms"
    private const val SILENT_CHECK_INTERVAL_MS = 2 * 60 * 60 * 1000L

    fun lastNotifiedTag(context: Context): String {
        val prefs = preferences(context)
        return prefs.getString(KEY_LAST_NOTIFIED_TAG, null)
            ?: prefs.getString(LEGACY_KEY_LAST_NOTIFIED_TAG, "").orEmpty()
    }

    fun skippedUpdateTag(context: Context): String =
        preferences(context).getString(KEY_SKIPPED_UPDATE_TAG, "").orEmpty()

    fun markNotified(context: Context, tag: String) {
        preferences(context).edit()
            .putString(KEY_LAST_NOTIFIED_TAG, tag)
            .remove(LEGACY_KEY_LAST_NOTIFIED_TAG)
            .apply()
    }

    fun skipUpdate(context: Context, tag: String) {
        preferences(context).edit().putString(KEY_SKIPPED_UPDATE_TAG, tag).apply()
    }

    fun shouldRunSilentCheck(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        val lastCheckMs = preferences(context).getLong(KEY_LAST_SILENT_CHECK_MS, 0L)
        return nowMs - lastCheckMs >= SILENT_CHECK_INTERVAL_MS
    }

    fun recordSilentCheck(context: Context, nowMs: Long = System.currentTimeMillis()) {
        preferences(context).edit().putLong(KEY_LAST_SILENT_CHECK_MS, nowMs).apply()
    }

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
}
