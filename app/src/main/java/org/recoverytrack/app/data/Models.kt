package org.recoverytrack.app.data

data class Settings(
    val onboarded: Boolean = false,
    val nickname: String = "",
    val faithContent: Boolean = false,
    val textScale: String = "standard",
    val dailyReminder: Boolean = false,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 0,
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val discreet: Boolean = false,
    val discreetLabel: String = "sunrise",
    val seenMilestones: Set<String> = emptySet(),
)

data class Episode(
    val id: String,
    val startAt: String,
    val endAt: String?,
    val resetNote: String,
)

data class CheckIn(
    val localDate: String,
    val mood: Int,
    val craving: String,
    val cravingLevel: Int?,
    val triggers: List<String>,
    val hungry: Boolean,
    val angry: Boolean,
    val lonely: Boolean,
    val tired: Boolean,
    val note: String,
)

data class LocalMeeting(
    val id: String,
    val name: String,
    val meetingType: String,
    val day: Int?,
    val time: String,
    val timezone: String,
    val place: String,
    val url: String,
    val notes: String,
    val remind: Boolean,
)

data class Contact(
    val id: String,
    val name: String,
    val relationship: String,
    val phone: String,
    val textOk: Boolean,
    val lateNight: Boolean,
    val kind: String,
    val builtin: Boolean,
)

data class SafetyPlan(
    val warningSigns: String = "",
    val copingAlone: String = "",
    val peoplePlaces: String = "",
    val spaceSafer: String = "",
    val reasons: String = "",
    val updatedAt: String? = null,
)

data class RelapsePlan(
    val triggers: String = "",
    val warningSigns: String = "",
    val highRisk: String = "",
    val instead: String = "",
    val routine: String = "",
    val ifSlip: String = "",
    val updatedAt: String? = null,
)

data class TriggerNote(
    val id: String,
    val at: String,
    val what: String,
    val where: String,
    val feeling: String,
    val strength: Int,
    val did: String,
)

data class JournalEntry(
    val id: String,
    val date: String,
    val gratitudes: List<String>,
    val helped: String,
    val win: String,
    val hard: String,
    val future: String,
)

data class MeetingLog(
    val id: String,
    val date: String,
    val name: String,
    val fellowship: String,
    val format: String,
    val takeaway: String,
    val initials: String,
)

data class PrayerNote(
    val id: String,
    val date: String,
    val handOver: String,
    val thanks: String,
    val words: String,
)

data class AppData(
    val settings: Settings = Settings(),
    val episodes: List<Episode> = emptyList(),
    val checkIns: List<CheckIn> = emptyList(),
    val meetings: List<LocalMeeting> = emptyList(),
    val contacts: List<Contact> = emptyList(),
    val safety: SafetyPlan = SafetyPlan(),
    val relapse: RelapsePlan = RelapsePlan(),
    val triggers: List<TriggerNote> = emptyList(),
    val journals: List<JournalEntry> = emptyList(),
    val meetingLogs: List<MeetingLog> = emptyList(),
    val prayers: List<PrayerNote> = emptyList(),
)

val builtinContacts = listOf(
    Contact(
        id = "builtin-988",
        name = "988 Suicide & Crisis Lifeline",
        relationship = "Crisis line, U.S.",
        phone = "988",
        textOk = true,
        lateNight = true,
        kind = "professional",
        builtin = true,
    ),
    Contact(
        id = "builtin-samhsa",
        name = "SAMHSA National Helpline",
        relationship = "Treatment referral, 1-800-662-4357",
        phone = "18006624357",
        textOk = false,
        lateNight = true,
        kind = "professional",
        builtin = true,
    ),
)
