package org.recoverytrack.app.logic

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailLogicTest {
    @Test
    fun normalizesTrimAndLowercase() {
        assertEquals("ada@example.com", EmailLogic.normalize("  Ada@Example.com  "))
    }

    @Test
    fun acceptsOrdinaryAddresses() {
        assertTrue(EmailLogic.isValid("ada@example.com"))
        assertTrue(EmailLogic.isValid("  ADA+news@still-rising.org "))
    }

    @Test
    fun rejectsMalformedAddresses() {
        listOf("", "   ", "ada", "ada@", "@example.com", "ada@example", "ada@@example.com", "a b@example.com", "ada@example.c").forEach {
            assertFalse(it, EmailLogic.isValid(it))
        }
    }

    @Test
    fun payloadMatchesSubscribeContract() {
        val raw = EmailLogic.subscribePayload(
            email = "  Ada@Example.com ",
            appUserId = "11111111-1111-4111-8111-111111111111",
            newsletter = false,
            source = "onboarding",
        )
        val json = JSONObject(raw)
        assertEquals("ada@example.com", json.getString("email"))
        assertEquals("11111111-1111-4111-8111-111111111111", json.getString("app_user_id"))
        assertEquals("1.0.1", json.getString("app_version"))
        assertTrue(json.getBoolean("update_alerts"))
        assertFalse(json.getBoolean("newsletter"))
        assertEquals("onboarding", json.getString("source"))
        assertEquals(6, json.length())
    }

    @Test
    fun settingsSourceCanOptIntoNewsletter() {
        val json = JSONObject(
            EmailLogic.subscribePayload(
                email = "ada@example.com",
                appUserId = "anon",
                newsletter = true,
                source = "settings",
            ),
        )
        assertTrue(json.getBoolean("newsletter"))
        assertEquals("settings", json.getString("source"))
        assertTrue(json.getBoolean("update_alerts"))
    }
}
