package org.recoverytrack.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class RecoveryRepository(context: Context) {
    private val lock = Any()
    private val databaseFile: File
    private val db: SQLiteDatabase

    init {
        val dir = File(context.applicationContext.filesDir, "SQLite")
        if (!dir.exists()) dir.mkdirs()
        databaseFile = File(dir, "recoverytrack.db")
        db = SQLiteDatabase.openOrCreateDatabase(databaseFile, null)
        synchronized(lock) {
            SCHEMA.forEach { statement -> db.execSQL(statement) }
        }
    }

    fun load(): AppData = synchronized(lock) {
        AppData(
            settings = readSettings(),
            episodes = readEpisodes(),
            checkIns = readCheckIns(),
            meetings = readMeetings(),
            contacts = readContacts(),
            safety = readSafety(),
            relapse = readRelapse(),
            triggers = readTriggers(),
            journals = readJournals(),
            meetingLogs = readLogs(),
            prayers = readPrayers(),
        )
    }

    fun saveSettings(settings: Settings) = synchronized(lock) {
        val json = readSettingsJson()
        json.put("onboarded", settings.onboarded)
        json.put("nickname", settings.nickname)
        json.put("faithContent", settings.faithContent)
        json.put("textScale", settings.textScale)
        json.put("dailyReminder", settings.dailyReminder)
        json.put("dailyReminderHour", settings.dailyReminderHour)
        json.put("dailyReminderMinute", settings.dailyReminderMinute)
        json.put("lockEnabled", settings.lockEnabled)
        json.put("biometricEnabled", settings.biometricEnabled)
        json.put("discreet", settings.discreet)
        json.put("discreetLabel", settings.discreetLabel.ifBlank { "sunrise" })
        json.put("seenMilestones", JSONArray(settings.seenMilestones.toList()))
        writeJsonRow("settings", json)
    }

    fun seedBuiltinContactsIfEmpty() = synchronized(lock) {
        if (readContacts().isNotEmpty()) return
        builtinContacts.forEach { insertContact(it) }
    }

    fun saveEpisodes(episodes: List<Episode>) = synchronized(lock) {
        db.beginTransaction()
        try {
            db.delete("episodes", null, null)
            episodes.forEach { episode ->
                val values = ContentValues()
                values.put("id", episode.id)
                values.put("start_at", episode.startAt)
                if (episode.endAt == null) values.putNull("end_at") else values.put("end_at", episode.endAt)
                values.put("reset_note", episode.resetNote)
                db.insert("episodes", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun saveCheckIn(checkIn: CheckIn) = synchronized(lock) {
        val values = ContentValues()
        values.put("local_date", checkIn.localDate)
        values.put("mood", checkIn.mood)
        values.put("craving", checkIn.craving)
        if (checkIn.cravingLevel == null) values.putNull("craving_level") else values.put("craving_level", checkIn.cravingLevel)
        values.put("triggers", JSONArray(checkIn.triggers).toString())
        values.put("hungry", if (checkIn.hungry) 1 else 0)
        values.put("angry", if (checkIn.angry) 1 else 0)
        values.put("lonely", if (checkIn.lonely) 1 else 0)
        values.put("tired", if (checkIn.tired) 1 else 0)
        values.put("note", checkIn.note)
        db.insertWithOnConflict("checkins", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveMeeting(meeting: LocalMeeting) = synchronized(lock) {
        val values = ContentValues()
        values.put("id", meeting.id)
        values.put("name", meeting.name)
        values.put("meeting_type", meeting.meetingType)
        if (meeting.day == null) values.putNull("day") else values.put("day", meeting.day)
        values.put("time", meeting.time)
        values.put("timezone", meeting.timezone)
        values.put("place", meeting.place)
        values.put("url", meeting.url)
        values.put("notes", meeting.notes)
        values.put("remind", if (meeting.remind) 1 else 0)
        db.insertWithOnConflict("meetings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteMeeting(id: String) = synchronized(lock) {
        db.delete("meetings", "id = ?", arrayOf(id))
    }

    fun saveContact(contact: Contact) = synchronized(lock) { insertContact(contact) }

    fun deleteContact(id: String) = synchronized(lock) {
        db.delete("contacts", "id = ?", arrayOf(id))
    }

    fun saveSafety(plan: SafetyPlan) = synchronized(lock) {
        writeJsonRow(
            "safety",
            JSONObject()
                .put("warningSigns", plan.warningSigns)
                .put("copingAlone", plan.copingAlone)
                .put("peoplePlaces", plan.peoplePlaces)
                .put("spaceSafer", plan.spaceSafer)
                .put("reasons", plan.reasons)
                .put("updatedAt", plan.updatedAt),
        )
    }

    fun saveRelapse(plan: RelapsePlan) = synchronized(lock) {
        val extras = readExtras()
        extras.put(
            "relapse",
            JSONObject()
                .put("triggers", plan.triggers)
                .put("warningSigns", plan.warningSigns)
                .put("highRisk", plan.highRisk)
                .put("instead", plan.instead)
                .put("routine", plan.routine)
                .put("ifSlip", plan.ifSlip)
                .put("updatedAt", plan.updatedAt),
        )
        writeJsonRow("extras", extras)
    }

    fun saveTrigger(note: TriggerNote) = synchronized(lock) {
        upsertExtraObject("triggers", note.id) { obj ->
            obj.put("id", note.id)
            obj.put("at", note.at)
            obj.put("what", note.what)
            obj.put("where", note.where)
            obj.put("feeling", note.feeling)
            obj.put("strength", note.strength)
            obj.put("did", note.did)
        }
    }

    fun deleteTrigger(id: String) = synchronized(lock) { deleteExtraObject("triggers", id) }

    fun saveJournal(entry: JournalEntry) = synchronized(lock) {
        upsertExtraObject("journals", entry.id) { obj ->
            obj.put("id", entry.id)
            obj.put("date", entry.date)
            obj.put("gratitudes", JSONArray(entry.gratitudes))
            obj.put("helped", entry.helped)
            obj.put("win", entry.win)
            obj.put("hard", entry.hard)
            obj.put("future", entry.future)
        }
    }

    fun deleteJournal(id: String) = synchronized(lock) { deleteExtraObject("journals", id) }

    fun saveLog(log: MeetingLog) = synchronized(lock) {
        upsertExtraObject("meetingLogs", log.id) { obj ->
            obj.put("id", log.id)
            obj.put("date", log.date)
            obj.put("name", log.name)
            obj.put("fellowship", log.fellowship)
            obj.put("format", log.format)
            obj.put("takeaway", log.takeaway)
            obj.put("initials", log.initials)
        }
    }

    fun deleteLog(id: String) = synchronized(lock) { deleteExtraObject("meetingLogs", id) }

    fun savePrayer(note: PrayerNote) = synchronized(lock) {
        upsertExtraObject("prayers", note.id) { obj ->
            obj.put("id", note.id)
            obj.put("date", note.date)
            obj.put("handOver", note.handOver)
            obj.put("thanks", note.thanks)
            obj.put("words", note.words)
        }
    }

    fun deletePrayer(id: String) = synchronized(lock) { deleteExtraObject("prayers", id) }

    fun newId(): String = UUID.randomUUID().toString()

    private fun insertContact(contact: Contact) {
        db.execSQL(
            """
            INSERT OR REPLACE INTO contacts
            (id, name, relationship, phone, text_ok, late_night, kind, builtin)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            arrayOf(
                contact.id,
                contact.name,
                contact.relationship,
                contact.phone,
                if (contact.textOk) 1 else 0,
                if (contact.lateNight) 1 else 0,
                contact.kind,
                if (contact.builtin) 1 else 0,
            ),
        )
    }

    private fun readSettings(): Settings {
        val json = readSettingsJson()
        val seen = mutableSetOf<String>()
        val array = json.optJSONArray("seenMilestones")
        if (array != null) {
            for (i in 0 until array.length()) {
                val id = array.optString(i)
                if (id.isNotBlank()) seen += id
            }
        }
        return Settings(
            onboarded = json.optBoolean("onboarded", false),
            nickname = json.optString("nickname"),
            faithContent = json.optBoolean("faithContent", false),
            textScale = json.optString("textScale", "standard").ifBlank { "standard" },
            dailyReminder = json.optBoolean("dailyReminder", false),
            dailyReminderHour = json.optInt("dailyReminderHour", 20),
            dailyReminderMinute = json.optInt("dailyReminderMinute", 0),
            lockEnabled = json.optBoolean("lockEnabled", false),
            biometricEnabled = json.optBoolean("biometricEnabled", false),
            discreet = json.optBoolean("discreet", false),
            discreetLabel = json.optString("discreetLabel", "sunrise").ifBlank { "sunrise" },
            seenMilestones = seen,
        )
    }

    private fun readEpisodes(): List<Episode> {
        return query("SELECT id, start_at, end_at, reset_note FROM episodes ORDER BY start_at") { cursor ->
            Episode(
                id = cursor.getString(0),
                startAt = cursor.getString(1).orEmpty(),
                endAt = if (cursor.isNull(2)) null else cursor.getString(2),
                resetNote = cursor.getString(3).orEmpty(),
            )
        }
    }

    private fun readCheckIns(): List<CheckIn> {
        return query("SELECT * FROM checkins") { cursor ->
            CheckIn(
                localDate = text(cursor, "local_date"),
                mood = int(cursor, "mood"),
                craving = text(cursor, "craving"),
                cravingLevel = if (cursor.isNull(cursor.getColumnIndexOrThrow("craving_level"))) {
                    null
                } else {
                    int(cursor, "craving_level")
                },
                triggers = parseStringList(text(cursor, "triggers")),
                hungry = int(cursor, "hungry") == 1,
                angry = int(cursor, "angry") == 1,
                lonely = int(cursor, "lonely") == 1,
                tired = int(cursor, "tired") == 1,
                note = text(cursor, "note"),
            )
        }
    }

    private fun readMeetings(): List<LocalMeeting> {
        return query("SELECT * FROM meetings") { cursor ->
            LocalMeeting(
                id = text(cursor, "id"),
                name = text(cursor, "name"),
                meetingType = text(cursor, "meeting_type"),
                day = if (cursor.isNull(cursor.getColumnIndexOrThrow("day"))) null else int(cursor, "day"),
                time = text(cursor, "time"),
                timezone = text(cursor, "timezone"),
                place = text(cursor, "place"),
                url = text(cursor, "url"),
                notes = text(cursor, "notes"),
                remind = int(cursor, "remind") == 1,
            )
        }
    }

    private fun readContacts(): List<Contact> {
        return query("SELECT * FROM contacts") { cursor ->
            Contact(
                id = text(cursor, "id"),
                name = text(cursor, "name"),
                relationship = text(cursor, "relationship"),
                phone = text(cursor, "phone"),
                textOk = int(cursor, "text_ok") == 1,
                lateNight = int(cursor, "late_night") == 1,
                kind = text(cursor, "kind"),
                builtin = int(cursor, "builtin") == 1,
            )
        }
    }

    private fun readSafety(): SafetyPlan {
        val json = readJsonObject("safety")
        return SafetyPlan(
            warningSigns = json.optString("warningSigns"),
            copingAlone = json.optString("copingAlone"),
            peoplePlaces = json.optString("peoplePlaces"),
            spaceSafer = json.optString("spaceSafer"),
            reasons = json.optString("reasons"),
            updatedAt = json.optString("updatedAt").ifBlank { null },
        )
    }

    private fun readRelapse(): RelapsePlan {
        val json = readExtras().optJSONObject("relapse") ?: JSONObject()
        return RelapsePlan(
            triggers = json.optString("triggers"),
            warningSigns = json.optString("warningSigns"),
            highRisk = json.optString("highRisk"),
            instead = json.optString("instead"),
            routine = json.optString("routine"),
            ifSlip = json.optString("ifSlip"),
            updatedAt = json.optString("updatedAt").ifBlank { null },
        )
    }

    private fun readTriggers(): List<TriggerNote> = readExtraArray("triggers") { obj ->
        TriggerNote(
            id = obj.optString("id"),
            at = obj.optString("at"),
            what = obj.optString("what"),
            where = obj.optString("where"),
            feeling = obj.optString("feeling"),
            strength = obj.optInt("strength", 0),
            did = obj.optString("did"),
        )
    }.filter { it.id.isNotBlank() }

    private fun readJournals(): List<JournalEntry> = readExtraArray("journals") { obj ->
        val gratitudes = mutableListOf<String>()
        val array = obj.optJSONArray("gratitudes")
        if (array != null) {
            for (i in 0 until array.length()) gratitudes += array.optString(i)
        }
        JournalEntry(
            id = obj.optString("id"),
            date = obj.optString("date"),
            gratitudes = gratitudes,
            helped = obj.optString("helped"),
            win = obj.optString("win"),
            hard = obj.optString("hard"),
            future = obj.optString("future"),
        )
    }.filter { it.id.isNotBlank() }

    private fun readLogs(): List<MeetingLog> = readExtraArray("meetingLogs") { obj ->
        MeetingLog(
            id = obj.optString("id"),
            date = obj.optString("date"),
            name = obj.optString("name"),
            fellowship = obj.optString("fellowship"),
            format = obj.optString("format").ifBlank { "inperson" },
            takeaway = obj.optString("takeaway"),
            initials = obj.optString("initials"),
        )
    }.filter { it.id.isNotBlank() }

    private fun readPrayers(): List<PrayerNote> = readExtraArray("prayers") { obj ->
        PrayerNote(
            id = obj.optString("id"),
            date = obj.optString("date"),
            handOver = obj.optString("handOver"),
            thanks = obj.optString("thanks"),
            words = obj.optString("words"),
        )
    }.filter { it.id.isNotBlank() }

    private fun upsertExtraObject(key: String, id: String, fill: (JSONObject) -> Unit) {
        val extras = readExtras()
        val array = extras.optJSONArray(key) ?: JSONArray()
        val next = JSONArray()
        var found = false
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optString("id") == id) {
                fill(obj)
                found = true
            }
            next.put(obj)
        }
        if (!found) {
            val obj = JSONObject()
            fill(obj)
            next.put(obj)
        }
        extras.put(key, next)
        writeJsonRow("extras", extras)
    }

    private fun deleteExtraObject(key: String, id: String) {
        val extras = readExtras()
        val array = extras.optJSONArray(key) ?: return
        val next = JSONArray()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optString("id") != id) next.put(obj)
        }
        extras.put(key, next)
        writeJsonRow("extras", extras)
    }

    private fun <T> readExtraArray(key: String, map: (JSONObject) -> T): List<T> {
        val array = readExtras().optJSONArray(key) ?: return emptyList()
        val items = mutableListOf<T>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            items += map(obj)
        }
        return items
    }

    private fun readSettingsJson(): JSONObject = readJsonObject("settings")

    private fun readExtras(): JSONObject = readJsonObject("extras")

    private fun readJsonObject(table: String): JSONObject {
        val rows = query("SELECT json FROM $table WHERE id = 1") { it.getString(0) }
        val raw = rows.firstOrNull().orEmpty()
        if (raw.isBlank()) return JSONObject()
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun writeJsonRow(table: String, json: JSONObject) {
        db.execSQL("INSERT OR REPLACE INTO $table (id, json) VALUES (1, ?)", arrayOf(json.toString()))
    }

    private fun <T> query(sql: String, map: (Cursor) -> T): List<T> {
        val cursor = db.rawQuery(sql, null)
        cursor.use {
            val items = mutableListOf<T>()
            while (it.moveToNext()) items += map(it)
            return items
        }
    }

    private fun text(cursor: Cursor, column: String): String {
        val index = cursor.getColumnIndexOrThrow(column)
        return if (cursor.isNull(index)) "" else cursor.getString(index).orEmpty()
    }

    private fun int(cursor: Cursor, column: String): Int {
        return cursor.getInt(cursor.getColumnIndexOrThrow(column))
    }

    private fun parseStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }
        } catch (_: Exception) {
            raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        }
    }

    companion object {
        private val SCHEMA = listOf(
            """
            CREATE TABLE IF NOT EXISTS settings (
              id INTEGER PRIMARY KEY CHECK (id = 1),
              json TEXT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS episodes (
              id TEXT PRIMARY KEY,
              start_at TEXT NOT NULL,
              end_at TEXT,
              reset_note TEXT
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS checkins (
              local_date TEXT PRIMARY KEY,
              mood INTEGER NOT NULL,
              craving TEXT NOT NULL,
              craving_level INTEGER,
              triggers TEXT NOT NULL,
              hungry INTEGER NOT NULL,
              angry INTEGER NOT NULL,
              lonely INTEGER NOT NULL,
              tired INTEGER NOT NULL,
              note TEXT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS meetings (
              id TEXT PRIMARY KEY,
              name TEXT NOT NULL,
              meeting_type TEXT NOT NULL,
              day INTEGER,
              time TEXT NOT NULL,
              timezone TEXT NOT NULL,
              place TEXT NOT NULL,
              url TEXT NOT NULL,
              notes TEXT NOT NULL,
              remind INTEGER NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS contacts (
              id TEXT PRIMARY KEY,
              name TEXT NOT NULL,
              relationship TEXT NOT NULL,
              phone TEXT NOT NULL,
              text_ok INTEGER NOT NULL,
              late_night INTEGER NOT NULL,
              kind TEXT NOT NULL,
              builtin INTEGER NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS safety (
              id INTEGER PRIMARY KEY CHECK (id = 1),
              json TEXT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS extras (
              id INTEGER PRIMARY KEY CHECK (id = 1),
              json TEXT NOT NULL
            )
            """.trimIndent(),
        )
    }
}
