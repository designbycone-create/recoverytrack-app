package org.recoverytrack.app.ui

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import org.recoverytrack.app.data.CheckIn
import org.recoverytrack.app.logic.MeetingLogic
import org.recoverytrack.app.logic.SobrietyLogic
import org.recoverytrack.app.logic.TimeFormat
import java.util.Calendar

private val tabs = listOf(
    "home" to ("Home" to Icons.Filled.Home),
    "checkin" to ("Check-in" to Icons.Filled.Edit),
    "meetings" to ("Meetings" to Icons.Filled.Search),
    "safety" to ("Safety" to Icons.Filled.Favorite),
    "more" to ("More" to Icons.Filled.Menu),
)

@Composable
fun StillRisingApp(vm: AppViewModel = viewModel()) {
    val ui by vm.state.collectAsState()
    val context = LocalContext.current
    val scale = when (ui.data.settings.textScale) {
        "large" -> 1.15f
        "extra" -> 1.3f
        else -> 1f
    }
    val density = LocalDensity.current
    StillRisingTheme {
        CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * scale)) {
            if (!ui.ready) {
                Splash(onOpen = { openExternal(context, it) })
            } else {
                val owner = LocalLifecycleOwner.current
                DisposableEffect(owner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP) vm.lockIfNeeded()
                    }
                    owner.lifecycle.addObserver(observer)
                    onDispose { owner.lifecycle.removeObserver(observer) }
                }
                val needsLock = ui.data.settings.onboarded &&
                    ui.data.settings.lockEnabled &&
                    (ui.hasPin || ui.data.settings.biometricEnabled) &&
                    !ui.unlocked
                if (needsLock) {
                    LockScreen(vm, ui, onOpen = { openExternal(context, it) })
                } else {
                    MainShell(vm, ui)
                }
            }
        }
    }
}

@Composable
private fun Splash(onOpen: (String) -> Unit) {
    ScreenColumn {
        Title("Still Rising")
        Body("Every sober day is a sunrise you earned.")
        HelpList(onOpen)
    }
}

@Composable
private fun MainShell(vm: AppViewModel, ui: UiState) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    val showEmail = ui.data.settings.onboarded && !ui.emailSeen
    Scaffold(
        containerColor = Paper,
        bottomBar = {
            if (!showEmail) {
                NavigationBar(containerColor = Cream) {
                    tabs.forEach { (id, pair) ->
                        NavigationBarItem(
                            selected = route == id,
                            onClick = {
                                nav.navigate(id) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(pair.second, contentDescription = pair.first) },
                            label = { Text(pair.first) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.fillMaxSize()) {
                UpdateBanner(ui, onOpen = { openExternal(context, it) }, onDismiss = vm::dismissUpdate)
                NavHost(nav, startDestination = "home", modifier = Modifier.weight(1f)) {
                    composable("home") { HomeScreen(vm, ui, onOpen = { nav.navigate(it) }) }
                    composable("checkin") { CheckInScreen(vm, ui) }
                    composable("meetings") { MeetingsScreen(vm, ui, onSaved = { nav.navigate("mymeetings") }) }
                    composable("safety") { SafetyTab(vm, ui) }
                    composable("more") { MoreMenu(onOpen = { nav.navigate(it) }, faith = ui.data.settings.faithContent) }
                    composable("settings") { SettingsScreen(vm, ui, onOpen = { nav.navigate(it) }) }
                    composable("lock") { LockSetupScreen(vm, ui) }
                    composable("contacts") { ContactsScreen(vm, ui) }
                    composable("journal") { JournalScreen(vm, ui) }
                    composable("triggers") { TriggersScreen(vm, ui) }
                    composable("relapse") { RelapseScreen(vm, ui) }
                    composable("milestones") { MilestonesScreen(ui) }
                    composable("cleandate") { CleanDateScreen(vm, ui) }
                    composable("slip") { SlipScreen(vm, ui) }
                    composable("encouragement") { EncouragementScreen(ui) }
                    composable("prayer") { PrayerScreen(vm, ui) { nav.navigate("settings") } }
                    composable("quiet") { QuietScreen(ui) }
                    composable("ride") { RideScreen(ui) }
                    composable("resources") { ResourcesScreen() }
                    composable("articles") { ArticlesScreen() }
                    composable("export") { ExportScreen(vm) }
                    composable("about") { AboutScreen() }
                    composable("mymeetings") { MyMeetingsScreen(vm, ui) }
                    composable("log") { MeetingLogScreen(vm, ui) }
                }
            }
            if (showEmail) {
                EmailPrompt(
                    ui = ui,
                    onSkip = vm::skipEmail,
                    onSubmit = { email, newsletter -> vm.submitEmail(email, newsletter, "onboarding") },
                    onMeetings = {
                        vm.skipEmail()
                        nav.navigate("meetings") { launchSingleTop = true }
                    },
                    onHelplines = {
                        vm.skipEmail()
                        nav.navigate("safety") { launchSingleTop = true }
                    },
                    onCounter = {
                        vm.skipEmail()
                        nav.navigate("home") { launchSingleTop = true }
                    },
                )
            }
        }
    }
}

@Composable
private fun UpdateBanner(ui: UiState, onOpen: (String) -> Unit, onDismiss: () -> Unit) {
    val label = ui.updateLabel ?: return
    val url = ui.updateUrl ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Marker)
            .clickable { onOpen(url) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Medium)
        Text("✕", modifier = Modifier.clickable { onDismiss() }.padding(8.dp), color = Ink)
    }
}

@Composable
private fun EmailPrompt(
    ui: UiState,
    onSkip: () -> Unit,
    onSubmit: (String, Boolean) -> Unit,
    onMeetings: () -> Unit,
    onHelplines: () -> Unit,
    onCounter: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var newsletter by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .safeDrawingPadding(),
    ) {
        ScreenColumn {
            Text("Still Rising", color = Teal, fontWeight = FontWeight.SemiBold)
            Title("Want a note when there's an update?")
            Body("If you installed the app directly, we can email you when a new version is ready. No account. You can skip this and keep using everything.")
            PrimaryButton("Skip for now — stay anonymous", onClick = onSkip)
            QuietButton("Find meetings") { onMeetings() }
            QuietButton("Helplines") { onHelplines() }
            QuietButton("Sobriety counter") { onCounter() }
            Text("Or leave an email", fontWeight = FontWeight.SemiBold, color = Ink)
            Field("Email", email, { email = it })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = newsletter, onCheckedChange = { newsletter = it })
                Text("Also send me the Still Rising recovery newsletter")
            }
            MutedText("The newsletter box starts unchecked.")
            ui.emailError?.let { Text(it, color = Help) }
            QuietButton(if (ui.emailBusy) "Sending…" else "Email me about app updates") {
                if (!ui.emailBusy) onSubmit(email, newsletter)
            }
        }
    }
}

@Composable
private fun LockScreen(vm: AppViewModel, ui: UiState, onOpen: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var showMeetings by remember { mutableStateOf(false) }
    val context = LocalContext.current
    ScreenColumn {
        Title(if (ui.data.settings.discreet) "Sunrise" else "Still Rising")
        Body("This notebook is locked on this phone. Helplines and meeting search stay open.")
        HelpList(onOpen)
        if (ui.hasPin) {
            Field("PIN", pin, { pin = it.filter(Char::isDigit).take(8) })
            PrimaryButton("Unlock") {
                if (vm.matchesPin(pin)) vm.unlock() else error = "That PIN did not match."
            }
        }
        if (ui.data.settings.biometricEnabled) {
            QuietButton("Use fingerprint or device unlock") { launchBiometric(context, vm::unlock) }
        }
        if (error.isNotBlank()) Text(error, color = Help)
        QuietButton(if (showMeetings) "Hide meeting search" else "Search meetings") { showMeetings = !showMeetings }
        if (showMeetings) MeetingsScreen(vm, ui)
    }
}

private fun launchBiometric(context: Context, onUnlock: () -> Unit) {
    val activity = context as? FragmentActivity ?: return
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onUnlock()
            }
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Still Rising")
        .setSubtitle("Unlock this notebook")
        .setAllowedAuthenticators(authenticators)
        .build()
    runCatching { prompt.authenticate(info) }
}

@Composable
private fun HomeScreen(vm: AppViewModel, ui: UiState, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    val settings = ui.data.settings
    val today = SobrietyLogic.localDateKey(now)
    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val open = ui.data.episodes.find { it.endAt == null }
    val start = open?.let { TimeFormat.parseIso(it.startAt) }
    val line = Copy.encouragements[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % Copy.encouragements.size]
    ScreenColumn {
        if (!settings.onboarded) {
            SoftCard {
                Title("Before you start a notebook")
                Body("This notebook is for people 18 and older. If you are under 18, nothing is stored. If you need to talk to someone, call or text 988. For a U.S. treatment referral, call SAMHSA at 1-800-662-4357.")
                if (ui.declinedAge) {
                    Text("Nothing was saved.", color = Help, fontWeight = FontWeight.SemiBold)
                    QuietButton("Call 988") { openExternal(context, "tel:988") }
                } else {
                    PrimaryButton("I am 18 or older") { vm.confirmAdult() }
                    QuietButton("I am under 18") { vm.declineAdult() }
                }
                MutedText("Meetings and helplines stay available either way.")
            }
        }
        Text(SobrietyLogic.hello(settings.nickname, hour), color = Muted)
        Title("Still Rising")
        if (start == null) {
            SoftCard {
                Body("Set a clean date when you are ready. The counter runs on this phone, even offline.")
                if (settings.onboarded) PrimaryButton("Set a clean date") { onOpen("cleandate") }
            }
        } else {
            val elapsed = SobrietyLogic.elapsed(start, now)
            Text(SobrietyLogic.counterText(elapsed), style = androidx.compose.material3.MaterialTheme.typography.displaySmall, color = Teal, fontWeight = FontWeight.SemiBold)
            MutedText("Every sober day is a sunrise you earned.")
            val unseen = SobrietyLogic.reachedMilestones(start, now).lastOrNull { it.id !in settings.seenMilestones }
            if (unseen != null) {
                SoftCard {
                    Text(unseen.card, fontWeight = FontWeight.SemiBold, color = Accent)
                    QuietButton("Keep going") { vm.seeMilestone(unseen.id) }
                }
            }
        }
        val checked = SobrietyLogic.checkInOn(ui.data.checkIns.map { it.localDate }.toSet(), today)
        val streak = SobrietyLogic.checkInStreak(ui.data.checkIns.map { it.localDate }.toSet(), today)
        SoftCard {
            Text(if (checked) "Checked in today" else "No check-in yet today", fontWeight = FontWeight.SemiBold)
            MutedText(if (streak > 0) "$streak day streak" else "A check-in is optional.")
            QuietButton("Open check-in") { onOpen("checkin") }
        }
        SoftCard { Body(line) }
        if (settings.faithContent) {
            val verse = Copy.verses[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % Copy.verses.size]
            SoftCard {
                Text(verse.ref, color = Teal, fontWeight = FontWeight.SemiBold)
                Body(verse.text)
            }
        }
        QuietButton("Helplines") { onOpen("resources") }
        QuietButton("Find a meeting") { onOpen("meetings") }
    }
}

@Composable
private fun CheckInScreen(vm: AppViewModel, ui: UiState) {
    val today = SobrietyLogic.localDateKey(System.currentTimeMillis())
    val existing = ui.data.checkIns.find { it.localDate == today }
    var mood by remember(existing?.localDate) { mutableIntStateOf(existing?.mood ?: 3) }
    var craving by remember(existing?.localDate) { mutableStateOf(existing?.craving ?: "none") }
    var hungry by remember(existing?.localDate) { mutableStateOf(existing?.hungry ?: false) }
    var angry by remember(existing?.localDate) { mutableStateOf(existing?.angry ?: false) }
    var lonely by remember(existing?.localDate) { mutableStateOf(existing?.lonely ?: false) }
    var tired by remember(existing?.localDate) { mutableStateOf(existing?.tired ?: false) }
    var note by remember(existing?.localDate) { mutableStateOf(existing?.note ?: "") }
    var triggers by remember(existing?.localDate) { mutableStateOf(existing?.triggers?.joinToString(", ") ?: "") }
    ScreenColumn {
        Title("Today's check-in")
        MutedText(today)
        Text("Mood")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1 to "Rough", 2 to "Low", 3 to "Okay", 4 to "Steady", 5 to "Bright").forEach { (value, label) ->
                FilterChip(selected = mood == value, onClick = { mood = value }, label = { Text(label) })
            }
        }
        Text("Craving")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("none", "mild", "strong").forEach { level ->
                FilterChip(selected = craving == level, onClick = { craving = level }, label = { Text(level) })
            }
        }
        Text("HALT")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = hungry, onClick = { hungry = !hungry }, label = { Text("Hungry") })
            FilterChip(selected = angry, onClick = { angry = !angry }, label = { Text("Angry") })
            FilterChip(selected = lonely, onClick = { lonely = !lonely }, label = { Text("Lonely") })
            FilterChip(selected = tired, onClick = { tired = !tired }, label = { Text("Tired") })
        }
        Field("Triggers, separated by commas", triggers, { triggers = it })
        Field("A note", note, { note = it }, false)
        PrimaryButton("Save check-in") {
            vm.saveCheckIn(
                CheckIn(
                    localDate = today,
                    mood = mood,
                    craving = craving,
                    cravingLevel = when (craving) {
                        "mild" -> 1
                        "strong" -> 2
                        else -> 0
                    },
                    triggers = triggers.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                    hungry = hungry,
                    angry = angry,
                    lonely = lonely,
                    tired = tired,
                    note = note.trim(),
                ),
            )
        }
    }
}

@Composable
private fun MeetingsScreen(vm: AppViewModel, ui: UiState, onSaved: (() -> Unit)? = null) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var fellowship by remember { mutableStateOf("all") }
    ScreenColumn {
        Title("Find a meeting")
        Body("Search meetings on recoverytrack.org. This phone does not share your location.")
        Field("City and state", query, { query = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all", "aa", "na", "rd", "cma").forEach { id ->
                FilterChip(selected = fellowship == id, onClick = { fellowship = id }, label = { Text(id.uppercase()) })
            }
        }
        PrimaryButton(if (ui.meetingBusy) "Searching…" else "Search", enabled = !ui.meetingBusy) {
            vm.searchMeetings(query, fellowship)
        }
        ui.meetingError?.let { Text(it, color = Help) }
        val result = ui.meetingResult
        if (result != null) {
            if (result.title.isNotBlank()) Text(result.title, fontWeight = FontWeight.SemiBold)
            if (result.pageUrl.isNotBlank() && MeetingLogic.isRecoveryTrackHttps(result.pageUrl)) {
                QuietButton("View this list on recoverytrack.org") { openExternal(context, result.pageUrl) }
            }
            if (result.matches.size > 1) {
                MutedText("Places with this name")
                result.matches.forEach { match ->
                    if (MeetingLogic.isRecoveryTrackHttps(match.pageUrl)) {
                        LinkRow("${match.name}${if (match.detail.isBlank()) "" else ", ${match.detail}"}") {
                            openExternal(context, match.pageUrl)
                        }
                    }
                }
            }
            if (result.meetings.isEmpty()) MutedText("No meetings in this result. Try another city, or open the list on the site.")
            result.meetings.forEach { meeting ->
                SoftCard {
                    Text(meeting.name, fontWeight = FontWeight.SemiBold)
                    MutedText(listOf(meeting.fellowship, meeting.whenLabel).filter { it.isNotBlank() }.joinToString(" · "))
                    if (meeting.place.isNotBlank()) Body(meeting.place)
                    if (MeetingLogic.isRecoveryTrackHttps(meeting.pageUrl)) {
                        QuietButton("View on recoverytrack.org") { openExternal(context, meeting.pageUrl) }
                    }
                }
            }
            if (result.attribution.isNotBlank()) MutedText(result.attribution)
        }
        if (onSaved != null) QuietButton("Meetings I typed myself") { onSaved() }
    }
}

@Composable
private fun SafetyTab(vm: AppViewModel, ui: UiState) {
    val context = LocalContext.current
    ScreenColumn {
        Title("Get help")
        HelpList { openExternal(context, it) }
        SafetyEditor(vm, ui)
    }
}
