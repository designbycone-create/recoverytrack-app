package org.recoverytrack.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.recoverytrack.app.BuildConfig
import org.recoverytrack.app.LauncherStyle
import org.recoverytrack.app.data.ApiClient
import org.recoverytrack.app.data.AppData
import org.recoverytrack.app.data.CheckIn
import org.recoverytrack.app.data.Contact
import org.recoverytrack.app.data.Episode
import org.recoverytrack.app.data.JournalEntry
import org.recoverytrack.app.data.LocalMeeting
import org.recoverytrack.app.data.LocalPrefs
import org.recoverytrack.app.data.MeetingLog
import org.recoverytrack.app.data.PinStore
import org.recoverytrack.app.data.PrayerNote
import org.recoverytrack.app.data.RecoveryRepository
import org.recoverytrack.app.data.RelapsePlan
import org.recoverytrack.app.data.SafetyPlan
import org.recoverytrack.app.data.Settings
import org.recoverytrack.app.data.TriggerNote
import org.recoverytrack.app.logic.AppReleaseInfo
import org.recoverytrack.app.logic.EmailLogic
import org.recoverytrack.app.logic.MeetingLogic
import org.recoverytrack.app.logic.MeetingSearchParsed
import org.recoverytrack.app.logic.TimeFormat
import org.recoverytrack.app.logic.UpdateLogic
import org.recoverytrack.app.reminder.ReminderScheduler

data class UiState(
    val ready: Boolean = false,
    val data: AppData = AppData(),
    val emailSeen: Boolean = false,
    val savedEmail: String = "",
    val newsletter: Boolean = false,
    val emailError: String? = null,
    val emailBusy: Boolean = false,
    val updateLabel: String? = null,
    val updateUrl: String? = null,
    val updateCode: Int = 0,
    val meetingResult: MeetingSearchParsed? = null,
    val meetingError: String? = null,
    val meetingBusy: Boolean = false,
    val unlocked: Boolean = false,
    val hasPin: Boolean = false,
    val declinedAge: Boolean = false,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = RecoveryRepository(app)
    private val prefs = LocalPrefs(app)
    private val pins = PinStore(app)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var cachedRemoteCode: Int = 0

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val data = repo.load()
            LauncherStyle.apply(app, data.settings.discreet && data.settings.onboarded)
            val banner = bannerFromCache()
            _state.value = UiState(
                ready = true,
                data = data,
                emailSeen = prefs.emailSeen(),
                savedEmail = prefs.savedEmail(),
                newsletter = prefs.newsletter(),
                updateLabel = banner.first,
                updateUrl = banner.second,
                updateCode = cachedRemoteCode,
                hasPin = pins.hasPin(),
                unlocked = !(data.settings.lockEnabled && (pins.hasPin() || data.settings.biometricEnabled)),
            )
            refreshUpdate(force = false)
        }
    }

    fun confirmAdult() {
        val settings = _state.value.data.settings.copy(onboarded = true)
        repo.saveSettings(settings)
        repo.seedBuiltinContactsIfEmpty()
        reload()
    }

    fun declineAdult() {
        _state.value = _state.value.copy(declinedAge = true)
    }

    fun skipEmail() {
        prefs.setEmailSeen()
        _state.value = _state.value.copy(emailSeen = true, emailError = null, emailBusy = false)
    }

    fun submitEmail(rawEmail: String, newsletter: Boolean, source: String) {
        if (!EmailLogic.isValid(rawEmail)) {
            _state.value = _state.value.copy(emailError = "Check the email address and try again.")
            return
        }
        _state.value = _state.value.copy(emailBusy = true, emailError = null)
        viewModelScope.launch {
            val payload = EmailLogic.subscribePayload(
                email = rawEmail,
                appUserId = prefs.appUserId(),
                newsletter = newsletter,
                source = source,
                appVersion = BuildConfig.VERSION_NAME,
            )
            val result = withContext(Dispatchers.IO) { ApiClient.postSubscribe(payload) }
            if (result.isSuccess) {
                val email = EmailLogic.normalize(rawEmail)
                prefs.saveSubscription(email, newsletter)
                _state.value = _state.value.copy(
                    emailBusy = false,
                    emailError = null,
                    emailSeen = true,
                    savedEmail = email,
                    newsletter = newsletter,
                )
            } else {
                _state.value = _state.value.copy(
                    emailBusy = false,
                    emailError = "We couldn't save that just now. You can skip and add it later in Settings.",
                )
            }
        }
    }

    fun forgetEmailOnDevice() {
        prefs.forgetEmailOnDevice()
        _state.value = _state.value.copy(savedEmail = "", newsletter = false, emailSeen = true, emailError = null)
    }

    fun dismissUpdate() {
        val code = _state.value.updateCode
        if (code > 0) prefs.dismissVersion(code)
        _state.value = _state.value.copy(updateLabel = null, updateUrl = null)
    }

    fun searchMeetings(query: String, fellowship: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _state.value = _state.value.copy(meetingError = "Type a city and state, then search.")
            return
        }
        _state.value = _state.value.copy(meetingBusy = true, meetingError = null)
        viewModelScope.launch {
            val url = MeetingLogic.searchUrl(trimmed, fellowship)
            val result = withContext(Dispatchers.IO) { ApiClient.getText(url) }
            result.fold(
                onSuccess = { body ->
                    try {
                        val parsed = MeetingLogic.parseMeetingSearch(body)
                        _state.value = _state.value.copy(meetingBusy = false, meetingResult = parsed, meetingError = null)
                    } catch (_: Exception) {
                        _state.value = _state.value.copy(
                            meetingBusy = false,
                            meetingError = "The meeting list did not load. Try again in a moment.",
                        )
                    }
                },
                onFailure = {
                    _state.value = _state.value.copy(
                        meetingBusy = false,
                        meetingError = "You appear to be offline. Check your connection and try again.",
                    )
                },
            )
        }
    }

    fun saveSettings(settings: Settings) {
        repo.saveSettings(settings)
        val app = getApplication<Application>()
        if (settings.dailyReminder) {
            ReminderScheduler.schedule(app, settings.dailyReminderHour, settings.dailyReminderMinute)
        } else {
            ReminderScheduler.cancel(app)
        }
        LauncherStyle.apply(app, settings.discreet && settings.onboarded)
        reload()
    }

    fun setCleanDate(millis: Long) {
        val data = _state.value.data
        val iso = TimeFormat.formatIso(millis)
        val existingOpen = data.episodes.find { it.endAt == null }
        val next = if (existingOpen == null) {
            data.episodes + Episode(id = repo.newId(), startAt = iso, endAt = null, resetNote = "")
        } else {
            data.episodes.map { episode ->
                if (episode.id == existingOpen.id) episode.copy(startAt = iso) else episode
            }
        }
        repo.saveEpisodes(next)
        reload()
    }

    fun recordSlip(note: String) {
        val now = TimeFormat.formatIso(System.currentTimeMillis())
        val data = _state.value.data
        val closed = data.episodes.map { episode ->
            if (episode.endAt == null) episode.copy(endAt = now, resetNote = note.trim()) else episode
        }
        val restarted = closed + Episode(id = repo.newId(), startAt = now, endAt = null, resetNote = "")
        repo.saveEpisodes(restarted)
        reload()
    }

    fun saveCheckIn(checkIn: CheckIn) {
        repo.saveCheckIn(checkIn)
        reload()
    }

    fun saveSafety(plan: SafetyPlan) {
        repo.saveSafety(plan.copy(updatedAt = TimeFormat.formatIso(System.currentTimeMillis())))
        reload()
    }

    fun saveRelapse(plan: RelapsePlan) {
        repo.saveRelapse(plan.copy(updatedAt = TimeFormat.formatIso(System.currentTimeMillis())))
        reload()
    }

    fun saveContact(contact: Contact) {
        repo.saveContact(contact)
        reload()
    }

    fun deleteContact(id: String) {
        repo.deleteContact(id)
        reload()
    }

    fun saveMeeting(meeting: LocalMeeting) {
        repo.saveMeeting(meeting)
        reload()
    }

    fun deleteMeeting(id: String) {
        repo.deleteMeeting(id)
        reload()
    }

    fun saveJournal(entry: JournalEntry) {
        repo.saveJournal(entry)
        reload()
    }

    fun deleteJournal(id: String) {
        repo.deleteJournal(id)
        reload()
    }

    fun saveTrigger(note: TriggerNote) {
        repo.saveTrigger(note)
        reload()
    }

    fun deleteTrigger(id: String) {
        repo.deleteTrigger(id)
        reload()
    }

    fun savePrayer(note: PrayerNote) {
        repo.savePrayer(note)
        reload()
    }

    fun deletePrayer(id: String) {
        repo.deletePrayer(id)
        reload()
    }

    fun saveLog(log: MeetingLog) {
        repo.saveLog(log)
        reload()
    }

    fun deleteLog(id: String) {
        repo.deleteLog(id)
        reload()
    }

    fun seeMilestone(id: String) {
        val settings = _state.value.data.settings
        saveSettings(settings.copy(seenMilestones = settings.seenMilestones + id))
    }

    fun newId(): String = repo.newId()

    fun matchesPin(pin: String): Boolean = pins.matches(pin)

    fun setPin(pin: String) {
        pins.setPin(pin)
        _state.value = _state.value.copy(hasPin = true)
    }

    fun clearPin() {
        pins.clear()
        _state.value = _state.value.copy(hasPin = false)
    }

    fun unlock() {
        _state.value = _state.value.copy(unlocked = true)
    }

    fun lockIfNeeded() {
        val settings = _state.value.data.settings
        if (settings.lockEnabled && (_state.value.hasPin || settings.biometricEnabled)) {
            _state.value = _state.value.copy(unlocked = false)
        }
    }

    fun exportJson(): String {
        val data = _state.value.data
        val root = JSONObject()
        root.put("app", "Still Rising")
        root.put("version", 2)
        root.put("exportedAt", TimeFormat.formatIso(System.currentTimeMillis()))
        root.put("note", "This file is your notebook. It does not include an email address.")
        root.put("episodes", JSONArray().apply {
            data.episodes.forEach { episode ->
                put(JSONObject().put("id", episode.id).put("startAt", episode.startAt).put("endAt", episode.endAt).put("resetNote", episode.resetNote))
            }
        })
        root.put("checkIns", JSONArray().apply {
            data.checkIns.forEach { item ->
                put(
                    JSONObject()
                        .put("localDate", item.localDate)
                        .put("mood", item.mood)
                        .put("craving", item.craving)
                        .put("note", item.note)
                        .put("hungry", item.hungry)
                        .put("angry", item.angry)
                        .put("lonely", item.lonely)
                        .put("tired", item.tired),
                )
            }
        })
        root.put("meetings", JSONArray().apply { data.meetings.forEach { put(JSONObject().put("name", it.name).put("place", it.place).put("time", it.time).put("notes", it.notes)) } })
        root.put("journals", JSONArray().apply { data.journals.forEach { put(JSONObject().put("date", it.date).put("win", it.win).put("hard", it.hard).put("future", it.future)) } })
        root.put("safety", JSONObject().put("warningSigns", data.safety.warningSigns).put("reasons", data.safety.reasons))
        root.put("relapse", JSONObject().put("triggers", data.relapse.triggers).put("ifSlip", data.relapse.ifSlip))
        return root.toString(2)
    }

    private fun reload() {
        val data = repo.load()
        _state.value = _state.value.copy(data = data, hasPin = pins.hasPin())
    }

    private fun bannerFromCache(): Pair<String?, String?> {
        val parsed = UpdateLogic.parseRemoteRelease(prefs.updateCacheJson()) ?: return null to null
        cachedRemoteCode = parsed.versionCode
        if (!UpdateLogic.shouldShowUpdateBanner(parsed.versionCode, BuildConfig.VERSION_CODE, prefs.dismissedVersionCode())) {
            return null to null
        }
        if (!UpdateLogic.isAllowedDownloadUrl(parsed.downloadUrl)) return null to null
        return UpdateLogic.bannerLabel(parsed.versionName) to parsed.downloadUrl
    }

    private suspend fun refreshUpdate(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && !UpdateLogic.shouldFetchLatest(prefs.updateCacheAt(), now)) return
        val result = withContext(Dispatchers.IO) { ApiClient.getLatest() }
        val body = result.getOrNull() ?: return
        val parsed = UpdateLogic.parseRemoteRelease(body) ?: return
        prefs.saveUpdateCache(body, now)
        cachedRemoteCode = parsed.versionCode
        val show = UpdateLogic.shouldShowUpdateBanner(
            parsed.versionCode,
            BuildConfig.VERSION_CODE,
            prefs.dismissedVersionCode(),
        ) && UpdateLogic.isAllowedDownloadUrl(parsed.downloadUrl)
        _state.value = _state.value.copy(
            updateLabel = if (show) UpdateLogic.bannerLabel(parsed.versionName) else null,
            updateUrl = if (show) parsed.downloadUrl else null,
            updateCode = parsed.versionCode,
        )
    }
}

fun versionLabel(): String = "v${AppReleaseInfo.VERSION_NAME}"
