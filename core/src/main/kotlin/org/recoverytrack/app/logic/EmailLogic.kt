package org.recoverytrack.app.logic

import org.json.JSONObject

object EmailLogic {
    private val localPart = Regex("^[a-z0-9._%+-]+$")
    private val domainPart = Regex("^[a-z0-9.-]+$")

    fun normalize(raw: String): String = raw.trim().lowercase()

    fun isValid(raw: String): Boolean {
        val email = normalize(raw)
        if (email.length !in 6..254) return false
        val at = email.indexOf('@')
        if (at <= 0 || at != email.lastIndexOf('@')) return false
        val local = email.substring(0, at)
        val domain = email.substring(at + 1)
        if (local.isEmpty() || domain.isEmpty()) return false
        if (local.startsWith('.') || local.endsWith('.') || ".." in local) return false
        if (domain.startsWith('.') || domain.endsWith('.') || domain.startsWith('-') || ".." in domain) return false
        val dot = domain.lastIndexOf('.')
        if (dot <= 0 || dot == domain.lastIndex) return false
        if (domain.substring(dot + 1).length < 2) return false
        return localPart.matches(local) && domainPart.matches(domain)
    }

    fun subscribePayload(
        email: String,
        appUserId: String,
        newsletter: Boolean,
        source: String,
        appVersion: String = AppReleaseInfo.VERSION_NAME,
    ): String {
        val normalized = normalize(email)
        require(isValid(normalized)) { "email" }
        require(appUserId.isNotBlank()) { "app_user_id" }
        require(source == "onboarding" || source == "settings") { "source" }
        val body = JSONObject()
        body.put("email", normalized)
        body.put("app_user_id", appUserId)
        body.put("app_version", appVersion)
        body.put("update_alerts", true)
        body.put("newsletter", newsletter)
        body.put("source", source)
        return body.toString()
    }
}
