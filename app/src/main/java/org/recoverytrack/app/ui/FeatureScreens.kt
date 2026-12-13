package org.recoverytrack.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.recoverytrack.app.data.Contact
import org.recoverytrack.app.data.JournalEntry
import org.recoverytrack.app.data.LocalMeeting
import org.recoverytrack.app.data.MeetingLog
import org.recoverytrack.app.data.PrayerNote
import org.recoverytrack.app.data.RelapsePlan
import org.recoverytrack.app.data.SafetyPlan
import org.recoverytrack.app.data.TriggerNote
import org.recoverytrack.app.logic.SobrietyLogic
import org.recoverytrack.app.logic.TimeFormat
import java.util.Calendar

@Composable
fun SettingsScreen(vm: AppViewModel, ui: UiState, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val settings = ui.data.settings
    var nickname by remember(settings.nickname) { mutableStateOf(settings.nickname) }
    var hour by remember(settings.dailyReminderHour) { mutableStateOf(settings.dailyReminderHour.toString()) }
    var minute by remember(settings.dailyReminderMinute) { mutableStateOf(settings.dailyReminderMinute.toString()) }
    var email by remember(ui.savedEmail) { mutableStateOf(ui.savedEmail) }
    var newsletter by remember(ui.newsletter) { mutableStateOf(ui.newsletter) }
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    ScreenColumn {
        Title("Settings")
        SoftCard {
            Text("Email updates & newsletter", fontWeight = FontWeight.SemiBold, color = Ink)
            if (ui.savedEmail.isBlank()) {
                Body("Add an email later if you skipped it. Update alerts only. The newsletter stays off unless you check it.")
            } else {
                Body("Saved on this phone: ${ui.savedEmail}")
                MutedText("Update alerts are on for this address.")
            }
            Field("Email", email, { email = it })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = newsletter, onCheckedChange = { newsletter = it })
                Text("Also send me the Still Rising recovery newsletter")
            }
            ui.emailError?.let { Text(it, color = Help) }
            PrimaryButton(if (ui.emailBusy) "Sending…" else "Save email preferences", enabled = !ui.emailBusy) {
                vm.submitEmail(email, newsletter, "settings")
            }
            if (ui.savedEmail.isNotBlank()) {
                QuietButton("Remove from this phone") { vm.forgetEmailOnDevice() }
                MutedText("This clears the address on this phone. It does not delete a message already sent.")
            }
        }
        SoftCard {
            Field("What should we call you?", nickname, { nickname = it })
            MutedText("Optional. It stays on this phone.")
            Text("Text size", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("standard" to "Standard", "large" to "Large", "extra" to "Larger").forEach { (id, label) ->
                    FilterChip(selected = settings.textScale == id, onClick = { vm.saveSettings(settings.copy(textScale = id, nickname = nickname.trim())) }, label = { Text(label) })
                }
            }
            ToggleRow("Faith notes", settings.faithContent) { vm.saveSettings(settings.copy(faithContent = it, nickname = nickname.trim())) }
            ToggleRow("Daily reminder", settings.dailyReminder) { on ->
                if (on && Build.VERSION.SDK_INT >= 33) notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                vm.saveSettings(settings.copy(dailyReminder = on, nickname = nickname.trim(), dailyReminderHour = hour.toIntOrNull() ?: 20, dailyReminderMinute = minute.toIntOrNull() ?: 0))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { Field("Hour", hour, { hour = it }) }
                Column(Modifier.weight(1f)) { Field("Minute", minute, { minute = it }) }
            }
            ToggleRow("Discreet launcher name", settings.discreet) {
                vm.saveSettings(settings.copy(discreet = it, nickname = nickname.trim()))
            }
            MutedText("When this is on, the home screen icon says Sunrise.")
            PrimaryButton("Save name and reminder time") {
                vm.saveSettings(
                    settings.copy(
                        nickname = nickname.trim(),
                        dailyReminderHour = hour.toIntOrNull()?.coerceIn(0, 23) ?: 20,
                        dailyReminderMinute = minute.toIntOrNull()?.coerceIn(0, 59) ?: 0,
                    ),
                )
            }
        }
        LinkRow("App lock") { onOpen("lock") }
        LinkRow("About, terms, and licenses") { onOpen("about") }
        MutedText("Still Rising ${versionLabel()} · recoverytrack.org")
        QuietButton("Open recoverytrack.org") { openExternal(context, "https://recoverytrack.org/") }
    }
}

@Composable
fun LockSetupScreen(vm: AppViewModel, ui: UiState) {
    val settings = ui.data.settings
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    ScreenColumn {
        Title("App lock")
        Body("A PIN or fingerprint hides the notebook on this phone. Helplines stay reachable on the lock screen. The PIN is stored only as a salted hash in the device keystore.")
        ToggleRow("Ask to unlock", settings.lockEnabled) { vm.saveSettings(settings.copy(lockEnabled = it)) }
        ToggleRow("Allow fingerprint or device unlock", settings.biometricEnabled) { vm.saveSettings(settings.copy(biometricEnabled = it)) }
        Field("New PIN (4 or more digits)", pin, { pin = it.filter { ch -> ch.isDigit() }.take(8) })
        PrimaryButton("Save PIN") {
            if (pin.length < 4) message = "Use at least 4 digits."
            else {
                vm.setPin(pin)
                pin = ""
                message = "PIN saved on this phone."
                if (!settings.lockEnabled) vm.saveSettings(settings.copy(lockEnabled = true))
            }
        }
        if (ui.hasPin) QuietButton("Remove PIN") { vm.clearPin(); message = "PIN removed from this phone." }
        if (message.isNotBlank()) MutedText(message)
    }
}

@Composable
fun ContactsScreen(vm: AppViewModel, ui: UiState) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var textOk by remember { mutableStateOf(true) }
    var late by remember { mutableStateOf(false) }
    val contacts = if (ui.data.contacts.isEmpty()) org.recoverytrack.app.data.builtinContacts else ui.data.contacts
    ScreenColumn {
        Title("People you can call")
        Body("988 and SAMHSA are already here. Add someone who said you can call.")
        contacts.forEach { contact ->
            SoftCard {
                Text(contact.name, fontWeight = FontWeight.SemiBold)
                MutedText(contact.relationship)
                if (contact.phone.isNotBlank()) QuietButton(if (contact.textOk) "Text or call" else "Call") {
                    if (contact.textOk) openExternal(context, "sms:${contact.phone}") else openExternal(context, "tel:${contact.phone}")
                }
                if (!contact.builtin || ui.data.contacts.any { it.id == contact.id }) {
                    TextButtonLabel("Remove") { vm.deleteContact(contact.id) }
                }
            }
        }
        SoftCard {
            Text("Add someone", fontWeight = FontWeight.SemiBold)
            Field("Name", name, { name = it })
            Field("How you know them", relation, { relation = it })
            Field("Phone", phone, { phone = it })
            ToggleRow("Texting is okay", textOk) { textOk = it }
            ToggleRow("Late night is okay", late) { late = it }
            PrimaryButton("Save contact") {
                if (name.isBlank()) return@PrimaryButton
                vm.saveContact(Contact(vm.newId(), name.trim(), relation.trim(), phone.trim(), textOk, late, "personal", false))
                name = ""; relation = ""; phone = ""
            }
        }
    }
}

@Composable
fun SafetyEditor(vm: AppViewModel, ui: UiState) {
    val plan = ui.data.safety
    var warning by remember(plan) { mutableStateOf(plan.warningSigns) }
    var coping by remember(plan) { mutableStateOf(plan.copingAlone) }
    var people by remember(plan) { mutableStateOf(plan.peoplePlaces) }
    var space by remember(plan) { mutableStateOf(plan.spaceSafer) }
    var reasons by remember(plan) { mutableStateOf(plan.reasons) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Title("Safety plan")
        MutedText("This stays on your phone. In a crisis, use the helplines above the form.")
        Field("Warning signs", warning, { warning = it }, false)
        Field("What I can do on my own", coping, { coping = it }, false)
        Field("People and places that help", people, { people = it }, false)
        Field("How to make the space safer", space, { space = it }, false)
        Field("Reasons to keep going", reasons, { reasons = it }, false)
        PrimaryButton("Save plan") {
            vm.saveSafety(SafetyPlan(warning, coping, people, space, reasons))
        }
    }
}

@Composable
fun RelapseScreen(vm: AppViewModel, ui: UiState) {
    val plan = ui.data.relapse
    var triggers by remember(plan) { mutableStateOf(plan.triggers) }
    var warning by remember(plan) { mutableStateOf(plan.warningSigns) }
    var high by remember(plan) { mutableStateOf(plan.highRisk) }
    var instead by remember(plan) { mutableStateOf(plan.instead) }
    var routine by remember(plan) { mutableStateOf(plan.routine) }
    var slip by remember(plan) { mutableStateOf(plan.ifSlip) }
    ScreenColumn {
        Title("If I slip")
        Body("A slip is not the end. Your history is still here. This page is a plan, not a grade.")
        Field("Triggers", triggers, { triggers = it }, false)
        Field("Warning signs", warning, { warning = it }, false)
        Field("High-risk situations", high, { high = it }, false)
        Field("What I will do instead", instead, { instead = it }, false)
        Field("A steady-day routine", routine, { routine = it }, false)
        Field("If I slip", slip, { slip = it }, false)
        PrimaryButton("Save plan") { vm.saveRelapse(RelapsePlan(triggers, warning, high, instead, routine, slip)) }
    }
}

@Composable
fun JournalScreen(vm: AppViewModel, ui: UiState) {
    val today = SobrietyLogic.localDateKey(System.currentTimeMillis())
    var g1 by remember { mutableStateOf("") }
    var g2 by remember { mutableStateOf("") }
    var g3 by remember { mutableStateOf("") }
    var helped by remember { mutableStateOf("") }
    var win by remember { mutableStateOf("") }
    var hard by remember { mutableStateOf("") }
    var future by remember { mutableStateOf("") }
    ScreenColumn {
        Title("Gratitude and reflection")
        MutedText("Three gratitudes, a win, a hard thing, and a note ahead.")
        Field("Grateful for", g1, { g1 = it })
        Field("Also grateful for", g2, { g2 = it })
        Field("And", g3, { g3 = it })
        Field("Someone or something that helped", helped, { helped = it }, false)
        Field("A win", win, { win = it }, false)
        Field("Something hard", hard, { hard = it }, false)
        Field("A note for tomorrow", future, { future = it }, false)
        PrimaryButton("Save page") {
            vm.saveJournal(JournalEntry(vm.newId(), today, listOf(g1, g2, g3), helped, win, hard, future))
            g1 = ""; g2 = ""; g3 = ""; helped = ""; win = ""; hard = ""; future = ""
        }
        ui.data.journals.sortedByDescending { it.date }.forEach { entry ->
            SoftCard {
                Text(entry.date, fontWeight = FontWeight.SemiBold)
                if (entry.win.isNotBlank()) Body(entry.win)
                if (entry.hard.isNotBlank()) MutedText(entry.hard)
                TextButtonLabel("Delete") { vm.deleteJournal(entry.id) }
            }
        }
    }
}

@Composable
fun TriggersScreen(vm: AppViewModel, ui: UiState) {
    var what by remember { mutableStateOf("") }
    var where by remember { mutableStateOf("") }
    var feeling by remember { mutableStateOf("") }
    var strength by remember { mutableStateOf("5") }
    var did by remember { mutableStateOf("") }
    ScreenColumn {
        Title("Trigger tracker")
        Field("What happened", what, { what = it }, false)
        Field("Where", where, { where = it })
        Field("What I felt", feeling, { feeling = it })
        Field("Strength, 1 to 10", strength, { strength = it.filter(Char::isDigit).take(2) })
        Field("What I did", did, { did = it }, false)
        PrimaryButton("Save note") {
            if (what.isBlank()) return@PrimaryButton
            vm.saveTrigger(TriggerNote(vm.newId(), TimeFormat.formatIso(System.currentTimeMillis()), what.trim(), where.trim(), feeling.trim(), strength.toIntOrNull() ?: 0, did.trim()))
            what = ""; where = ""; feeling = ""; did = ""
        }
        ui.data.triggers.forEach { note ->
            SoftCard {
                Text(note.what, fontWeight = FontWeight.SemiBold)
                MutedText("${note.where} · strength ${note.strength}")
                if (note.did.isNotBlank()) Body(note.did)
                TextButtonLabel("Delete") { vm.deleteTrigger(note.id) }
            }
        }
    }
}

@Composable
fun MyMeetingsScreen(vm: AppViewModel, ui: UiState) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("AA") }
    var day by remember { mutableStateOf(0) }
    var time by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var remind by remember { mutableStateOf(false) }
    ScreenColumn {
        Title("My meetings")
        MutedText("Only what you type. This is not the live directory.")
        ui.data.meetings.forEach { meeting ->
            SoftCard {
                Text(meeting.name, fontWeight = FontWeight.SemiBold)
                MutedText(listOf(meeting.meetingType, Copy.days.getOrNull(meeting.day ?: -1), meeting.time, meeting.place).filter { !it.isNullOrBlank() }.joinToString(" · "))
                if (meeting.notes.isNotBlank()) Body(meeting.notes)
                TextButtonLabel("Delete") { vm.deleteMeeting(meeting.id) }
            }
        }
        SoftCard {
            Field("Name", name, { name = it })
            Field("Type", type, { type = it })
            Text("Day")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Copy.days.forEachIndexed { index, label ->
                    FilterChip(selected = day == index, onClick = { day = index }, label = { Text(label.take(3)) })
                }
            }
            Field("Start time, 24-hour like 19:00", time, { time = it })
            Field("Place", place, { place = it })
            Field("Notes", notes, { notes = it }, false)
            ToggleRow("Remind me weekly", remind) { remind = it }
            PrimaryButton("Save meeting") {
                if (name.isBlank()) return@PrimaryButton
                vm.saveMeeting(LocalMeeting(vm.newId(), name.trim(), type.trim(), day, time.trim(), "", place.trim(), "", notes.trim(), remind && time.isNotBlank()))
                name = ""; time = ""; place = ""; notes = ""
            }
        }
    }
}

@Composable
fun MeetingLogScreen(vm: AppViewModel, ui: UiState) {
    val today = SobrietyLogic.localDateKey(System.currentTimeMillis())
    var name by remember { mutableStateOf("") }
    var fellowship by remember { mutableStateOf("AA") }
    var format by remember { mutableStateOf("inperson") }
    var takeaway by remember { mutableStateOf("") }
    var initials by remember { mutableStateOf("") }
    ScreenColumn {
        Title("Meeting log")
        MutedText("Optional initials are for your own memory. This log is not an official attendance record.")
        Field("Group", name, { name = it })
        Field("Fellowship", fellowship, { fellowship = it })
        RowButtons("In person", { format = "inperson" }, "Online", { format = "online" })
        Field("One thing I took away", takeaway, { takeaway = it }, false)
        Field("Initials (optional)", initials, { initials = it.take(8) })
        PrimaryButton("Save log") {
            vm.saveLog(MeetingLog(vm.newId(), today, name.trim(), fellowship.trim(), format, takeaway.trim(), initials.trim()))
            name = ""; takeaway = ""; initials = ""
        }
        ui.data.meetingLogs.forEach { log ->
            SoftCard {
                Text("${log.date} · ${log.name.ifBlank { "Meeting" }}", fontWeight = FontWeight.SemiBold)
                MutedText("${log.fellowship} · ${if (log.format == "online") "Online" else "In person"}")
                if (log.takeaway.isNotBlank()) Body(log.takeaway)
                TextButtonLabel("Delete") { vm.deleteLog(log.id) }
            }
        }
    }
}

@Composable
fun PrayerScreen(vm: AppViewModel, ui: UiState, onSettings: () -> Unit) {
    if (!ui.data.settings.faithContent) {
        ScreenColumn {
            Title("Prayer is off")
            Body("Scripture and prayer stay hidden until you turn faith notes on.")
            PrimaryButton("Open settings") { onSettings() }
        }
        return
    }
    val today = SobrietyLogic.localDateKey(System.currentTimeMillis())
    val verse = Copy.verses[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % Copy.verses.size]
    var hand by remember { mutableStateOf("") }
    var thanks by remember { mutableStateOf("") }
    var words by remember { mutableStateOf("") }
    ScreenColumn {
        Title("A quiet reflection")
        SoftCard {
            Text(verse.ref, fontWeight = FontWeight.SemiBold, color = Teal)
            Body(verse.text)
            MutedText("World English Bible, public domain.")
        }
        Field("What I need to hand over", hand, { hand = it }, false)
        Field("What I am thankful for", thanks, { thanks = it }, false)
        Field("A prayer in my own words", words, { words = it }, false)
        PrimaryButton("Save reflection") {
            vm.savePrayer(PrayerNote(vm.newId(), today, hand.trim(), thanks.trim(), words.trim()))
            hand = ""; thanks = ""; words = ""
        }
        ui.data.prayers.forEach { note ->
            SoftCard {
                Text(note.date, fontWeight = FontWeight.SemiBold)
                if (note.words.isNotBlank()) Body(note.words)
                TextButtonLabel("Delete") { vm.deletePrayer(note.id) }
            }
        }
    }
}

@Composable
fun QuietScreen(ui: UiState) {
    var left by remember { mutableStateOf(60) }
    var running by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(running, left) {
        if (running && left > 0) {
            kotlinx.coroutines.delay(1000)
            left -= 1
        } else if (left == 0) running = false
    }
    ScreenColumn {
        Title("A quiet minute")
        Body(if (left == 0) "You can start the next hour without fixing the last one." else "If you want, the reasons on your safety plan are below. This minute works without them.")
        Text("$left", style = androidx.compose.material3.MaterialTheme.typography.displayMedium, color = Teal)
        PrimaryButton(if (running) "Pause" else "Start") { running = !running }
        QuietButton("Reset") { running = false; left = 60 }
        if (ui.data.safety.reasons.isNotBlank()) SoftCard { Body(ui.data.safety.reasons) }
    }
}

@Composable
fun RideScreen(ui: UiState) {
    val context = LocalContext.current
    ScreenColumn {
        Title("Ask for a ride")
        Body("Rest is part of getting well. So is asking for a ride.")
        val people = (if (ui.data.contacts.isEmpty()) org.recoverytrack.app.data.builtinContacts else ui.data.contacts)
            .filter { it.phone.isNotBlank() }
        if (people.isEmpty()) MutedText("Add a phone number under People you can call.")
        people.forEach { contact ->
            SoftCard {
                Text(contact.name, fontWeight = FontWeight.SemiBold)
                MutedText(contact.relationship)
                QuietButton("Send a short ask") {
                    val body = UriEncode("Could you give me a ride to a meeting?")
                    if (contact.textOk) openExternal(context, "sms:${contact.phone}?body=$body") else openExternal(context, "tel:${contact.phone}")
                }
            }
        }
    }
}

private fun UriEncode(value: String): String = java.net.URLEncoder.encode(value, Charsets.UTF_8.name())

@Composable
fun MilestonesScreen(ui: UiState) {
    val open = ui.data.episodes.find { it.endAt == null }
    val start = open?.let { TimeFormat.parseIso(it.startAt) }
    ScreenColumn {
        Title("Sunrises")
        if (start == null) {
            Body("Set a clean date and the list will fill in.")
        } else {
            val now = System.currentTimeMillis()
            val schedule = SobrietyLogic.milestoneSchedule(start)
            MutedText("Quiet markers. Nothing here is a grade.")
            schedule.take(12).forEach { mark ->
                val reached = mark.atMillis <= now
                SoftCard {
                    Text(mark.label, fontWeight = FontWeight.SemiBold, color = if (reached) Teal else Muted)
                    Text(if (reached) "Reached" else "Ahead", color = Muted)
                    if (reached) Body(mark.card)
                }
            }
        }
    }
}

@Composable
fun CleanDateScreen(vm: AppViewModel, ui: UiState) {
    var date by remember { mutableStateOf(SobrietyLogic.localDateKey(System.currentTimeMillis())) }
    ScreenColumn {
        Title("Clean date")
        Body("This is the start of the current chapter. Earlier chapters stay in the list.")
        ui.data.episodes.filter { it.endAt != null }.forEach { episode ->
            MutedText("Kept: ${episode.startAt.take(10)} to ${episode.endAt?.take(10)}. ${episode.resetNote}")
        }
        Field("Date (YYYY-MM-DD)", date, { date = it })
        PrimaryButton("Use this date") {
            val millis = parseLocalDate(date) ?: return@PrimaryButton
            vm.setCleanDate(millis)
        }
        QuietButton("Start from this moment") { vm.setCleanDate(System.currentTimeMillis()) }
    }
}

@Composable
fun SlipScreen(vm: AppViewModel, ui: UiState) {
    var note by remember { mutableStateOf("") }
    ScreenColumn {
        Title("Record a slip")
        Body("A slip is not the end. Your history is still here. Recording this closes the current chapter and starts a new one. It does not delete the days you already have.")
        Field("A note, if you want one", note, { note = it }, false)
        PrimaryButton("Record and start again") { vm.recordSlip(note); note = "" }
        ui.data.episodes.filter { it.endAt != null }.forEach { episode ->
            MutedText("${episode.startAt.take(10)} – ${episode.endAt?.take(10)}. ${episode.resetNote}")
        }
    }
}

@Composable
fun EncouragementScreen(ui: UiState) {
    val index = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % Copy.encouragements.size
    ScreenColumn {
        Title("Today")
        SoftCard { Body(Copy.encouragements[index]) }
        if (ui.data.settings.faithContent) {
            val verse = Copy.verses[index % Copy.verses.size]
            SoftCard {
                Text(verse.ref, fontWeight = FontWeight.SemiBold, color = Teal)
                Body(verse.text)
                MutedText("World English Bible, public domain.")
            }
        }
        Copy.encouragements.forEach { line -> MutedText(line) }
    }
}

@Composable
fun ArticlesScreen() {
    val context = LocalContext.current
    ScreenColumn {
        Title("Guides")
        MutedText("These open in the browser. This app does not copy the articles.")
        Copy.articles.forEach { article ->
            SoftCard {
                Text(article.title, fontWeight = FontWeight.SemiBold)
                MutedText(article.detail)
                QuietButton("Open") { openExternal(context, article.url) }
            }
        }
    }
}

@Composable
fun ResourcesScreen() {
    val context = LocalContext.current
    ScreenColumn {
        Title("More help")
        HelpList { openExternal(context, it) }
        QuietButton("Meeting Guide on aa.org") { openExternal(context, "https://www.aa.org/") }
        QuietButton("Celebrate Recovery finder") { openExternal(context, "https://celebraterecovery.com/find-help-2/") }
        QuietButton("Online meetings on recoverytrack.org") { openExternal(context, "https://recoverytrack.org/meetings/online") }
    }
}

@Composable
fun ExportScreen(vm: AppViewModel) {
    val context = LocalContext.current
    ScreenColumn {
        Title("Export")
        Body("This file is your notebook. It does not include an email address. Nothing is uploaded unless you choose a share target.")
        PrimaryButton("Share notebook") { shareText(context, vm.exportJson()) }
    }
}

@Composable
fun AboutScreen() {
    val context = LocalContext.current
    ScreenColumn {
        Title("Still Rising")
        Body("Every sober day is a sunrise you earned.")
        MutedText("RecoveryTrack · ${versionLabel()} · org.recoverytrack.app")
        MutedText("hello@recoverytrack.org")
        QuietButton("recoverytrack.org") { openExternal(context, "https://recoverytrack.org/") }
        Copy.legal.forEach { (heading, body) ->
            SoftCard {
                Text(heading, fontWeight = FontWeight.SemiBold)
                Body(body)
            }
        }
        Text("Licenses", fontWeight = FontWeight.SemiBold)
        MutedText("Names and short notes. This screen is not legal advice.")
        MutedText("AndroidX, Jetpack Compose, and Kotlin. Their own licenses.")
        MutedText("World English Bible. Public domain. Shown only if faith notes are on.")
        MutedText("This app does not include fellowship literature.")
    }
}

@Composable
fun MoreMenu(onOpen: (String) -> Unit, faith: Boolean) {
    ScreenColumn {
        Title("More")
        LinkRow("People you can call") { onOpen("contacts") }
        LinkRow("My meetings") { onOpen("mymeetings") }
        LinkRow("Meeting log") { onOpen("log") }
        LinkRow("Journal") { onOpen("journal") }
        LinkRow("Triggers") { onOpen("triggers") }
        LinkRow("If I slip") { onOpen("relapse") }
        LinkRow("Clean date") { onOpen("cleandate") }
        LinkRow("Record a slip") { onOpen("slip") }
        LinkRow("Sunrises") { onOpen("milestones") }
        LinkRow("Encouragement") { onOpen("encouragement") }
        if (faith) LinkRow("Prayer") { onOpen("prayer") }
        LinkRow("Quiet minute") { onOpen("quiet") }
        LinkRow("Ask for a ride") { onOpen("ride") }
        LinkRow("Guides") { onOpen("articles") }
        LinkRow("More help") { onOpen("resources") }
        LinkRow("Export") { onOpen("export") }
        LinkRow("Settings") { onOpen("settings") }
        LinkRow("About and terms") { onOpen("about") }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), color = Ink)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun TextButtonLabel(text: String, onClick: () -> Unit) {
    androidx.compose.material3.TextButton(onClick = onClick) { Text(text, color = Help) }
}

private fun parseLocalDate(value: String): Long? {
    val parts = value.trim().split("-")
    if (parts.size != 3) return null
    return try {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, parts[0].toInt())
        calendar.set(Calendar.MONTH, parts[1].toInt() - 1)
        calendar.set(Calendar.DAY_OF_MONTH, parts[2].toInt())
        calendar.set(Calendar.HOUR_OF_DAY, 12)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        calendar.timeInMillis
    } catch (_: Exception) {
        null
    }
}
