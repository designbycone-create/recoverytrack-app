package org.recoverytrack.app.data

import android.content.Context
import java.util.UUID

class LocalPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun emailSeen(): Boolean = prefs.getBoolean(KEY_SEEN, false)

    fun setEmailSeen() {
        prefs.edit().putBoolean(KEY_SEEN, true).apply()
    }

    fun savedEmail(): String = prefs.getString(KEY_EMAIL, "").orEmpty()

    fun newsletter(): Boolean = prefs.getBoolean(KEY_NEWSLETTER, false)

    fun saveSubscription(email: String, newsletter: Boolean) {
        prefs.edit()
            .putString(KEY_EMAIL, email)
            .putBoolean(KEY_NEWSLETTER, newsletter)
            .putBoolean(KEY_SEEN, true)
            .apply()
    }

    fun forgetEmailOnDevice() {
        prefs.edit()
            .remove(KEY_EMAIL)
            .putBoolean(KEY_NEWSLETTER, false)
            .putBoolean(KEY_SEEN, true)
            .apply()
    }

    fun appUserId(): String {
        val existing = prefs.getString(KEY_USER, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_USER, created).apply()
        return created
    }

    fun updateCacheJson(): String = prefs.getString(KEY_CACHE, "").orEmpty()

    fun updateCacheAt(): Long = prefs.getLong(KEY_CACHE_AT, 0L)

    fun saveUpdateCache(json: String, atMillis: Long) {
        prefs.edit().putString(KEY_CACHE, json).putLong(KEY_CACHE_AT, atMillis).apply()
    }

    fun dismissedVersionCode(): Int = prefs.getInt(KEY_DISMISSED, 0)

    fun dismissVersion(versionCode: Int) {
        prefs.edit().putInt(KEY_DISMISSED, versionCode).apply()
    }

    companion object {
        private const val FILE = "recoverytrack_local"
        const val KEY_SEEN = "onboarding_email_seen"
        private const val KEY_EMAIL = "subscribed_email"
        private const val KEY_NEWSLETTER = "newsletter_opt_in"
        private const val KEY_USER = "app_user_id"
        private const val KEY_CACHE = "update_cache_json"
        private const val KEY_CACHE_AT = "update_cache_at"
        private const val KEY_DISMISSED = "dismissed_update_version_code"
    }
}
