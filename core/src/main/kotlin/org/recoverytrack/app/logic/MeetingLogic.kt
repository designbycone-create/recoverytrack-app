package org.recoverytrack.app.logic

import org.json.JSONObject
import java.net.URLEncoder

data class DirectoryMeeting(
    val name: String,
    val fellowship: String,
    val whenLabel: String,
    val place: String,
    val pageUrl: String,
)

data class PlaceMatch(
    val name: String,
    val detail: String,
    val pageUrl: String,
)

data class MeetingSearchParsed(
    val meetings: List<DirectoryMeeting>,
    val matches: List<PlaceMatch>,
    val title: String,
    val pageUrl: String,
    val attribution: String,
)

object MeetingLogic {
    fun searchUrl(query: String, fellowship: String, day: Int? = null): String {
        val q = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
        val group = URLEncoder.encode(fellowship.trim().ifEmpty { "all" }, Charsets.UTF_8.name())
        val base = "${AppReleaseInfo.MEETINGS_SEARCH_URL}?q=$q&fellowship=$group"
        return if (day == null) base else "$base&day=$day"
    }

    fun parseMeetingSearch(json: String): MeetingSearchParsed {
        val root = JSONObject(json)
        if (!root.optBoolean("ok", false)) {
            throw IllegalArgumentException("The meeting list did not load.")
        }
        val meetings = mutableListOf<DirectoryMeeting>()
        val meetingArray = root.optJSONArray("meetings")
        if (meetingArray != null) {
            for (i in 0 until meetingArray.length()) {
                val item = meetingArray.optJSONObject(i) ?: continue
                val name = item.optString("name").trim()
                if (name.isEmpty()) continue
                val fellowship = item.optString("fellowship_label").ifBlank { item.optString("fellowship") }
                val dayName = item.optString("day_name")
                val timeDisplay = item.optString("time_display").ifBlank { item.optString("time") }
                val whenLabel = listOf(dayName, timeDisplay).filter { it.isNotBlank() }.joinToString(" · ")
                val venue = item.optString("venue")
                val address = item.optString("address")
                val city = item.optString("city")
                val state = item.optString("state")
                val place = listOf(venue, address, listOf(city, state).filter { it.isNotBlank() }.joinToString(", "))
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                meetings += DirectoryMeeting(
                    name = name,
                    fellowship = fellowship,
                    whenLabel = whenLabel,
                    place = place,
                    pageUrl = item.optString("page_url"),
                )
            }
        }
        val matches = mutableListOf<PlaceMatch>()
        val matchArray = root.optJSONArray("matches")
        if (matchArray != null) {
            for (i in 0 until matchArray.length()) {
                val item = matchArray.optJSONObject(i) ?: continue
                val name = item.optString("name").trim()
                val page = item.optString("page_url").trim()
                if (name.isEmpty() || page.isEmpty()) continue
                val detail = listOf(item.optString("state_name"), item.optString("state"))
                    .firstOrNull { it.isNotBlank() }
                    .orEmpty()
                matches += PlaceMatch(name = name, detail = detail, pageUrl = page)
            }
        }
        val location = root.optJSONObject("location")
        val title = location?.optString("title").orEmpty().ifBlank { location?.optString("name").orEmpty() }
        val pageUrl = location?.optString("page_url").orEmpty().ifBlank { root.optString("page_url") }
        val attribution = root.optString("attribution").ifBlank { location?.optString("attribution").orEmpty() }
        return MeetingSearchParsed(
            meetings = meetings,
            matches = matches,
            title = title,
            pageUrl = pageUrl,
            attribution = attribution,
        )
    }

    fun isRecoveryTrackHttps(url: String): Boolean {
        return url.startsWith(AppReleaseInfo.DOWNLOAD_PREFIX_SITE) && !url.any { it.isWhitespace() }
    }
}
