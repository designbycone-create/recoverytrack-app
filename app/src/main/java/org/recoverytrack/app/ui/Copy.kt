package org.recoverytrack.app.ui

data class ArticleLink(val title: String, val detail: String, val url: String)

data class HelpLink(val title: String, val detail: String, val url: String)

data class Verse(val ref: String, val text: String)

object Copy {
    val encouragements = listOf(
        "You do not have to feel ready to take the next right step.",
        "A hard hour can still end. Stay through this one.",
        "Showing up counts, even when you do not speak.",
        "You can tell the truth to one safe person today.",
        "Rest is part of getting well. So is asking for a ride.",
        "The day is not ruined because the morning was rough.",
        "You belong in the room if you want to stop.",
        "Small plans made on a steady day are a kindness to your future self.",
        "Hunger, anger, loneliness, and tiredness are worth naming.",
        "You can leave a situation that is pulling you backward.",
        "One meeting, one call, one meal. Pick the next one.",
        "Progress is not a straight line, and it is still progress.",
        "You are allowed to be new at this.",
        "Protect the evening you have, not the perfect evening.",
        "If you are lonely, that is a reason to reach out, not a verdict.",
        "Write it down before the feeling talks you out of it.",
        "Your clean date is a fact. Your mood is weather.",
        "Someone else is glad you are still here. Let that be enough for now.",
        "You can start the next hour without fixing the last one.",
        "A quiet no is a complete sentence.",
    )

    val verses = listOf(
        Verse("Psalm 46:1", "God is our refuge and strength, a very present help in trouble."),
        Verse("Isaiah 41:10", "Don’t you be afraid, for I am with you. Don’t be dismayed, for I am your God. I will strengthen you. Yes, I will help you. Yes, I will uphold you with the right hand of my righteousness."),
        Verse("Psalm 34:18", "Yahweh is near to those who have a broken heart, and saves those who have a crushed spirit."),
        Verse("Lamentations 3:22–23", "It is because of Yahweh’s loving kindnesses that we are not consumed, because his compassion doesn’t fail. They are new every morning. Great is your faithfulness."),
        Verse("Matthew 11:28", "Come to me, all you who labor and are heavily burdened, and I will give you rest."),
        Verse("Psalm 30:5", "Weeping may stay for the night, but joy comes in the morning."),
        Verse("Micah 7:8", "Don’t rejoice against me, my enemy. When I fall, I will arise."),
        Verse("1 Peter 5:7", "Casting all your worries on him, because he cares for you."),
        Verse("Joshua 1:9", "Haven’t I commanded you? Be strong and courageous. Don’t be afraid. Don’t be dismayed, for Yahweh your God is with you wherever you go."),
        Verse("Psalm 121:1–2", "I will lift up my eyes to the hills. Where does my help come from? My help comes from Yahweh, who made heaven and earth."),
        Verse("Nahum 1:7", "Yahweh is good, a stronghold in the day of trouble; and he knows those who take refuge in him."),
        Verse("Matthew 5:4", "Blessed are those who mourn, for they shall be comforted."),
        Verse("Philippians 4:6–7", "In nothing be anxious, but in everything, by prayer and petition with thanksgiving, let your requests be made known to God. And the peace of God, which surpasses all understanding, will guard your hearts and your thoughts in Christ Jesus."),
        Verse("Psalm 55:22", "Cast your burden on Yahweh, and he will sustain you. He will never allow the righteous to be moved."),
        Verse("Romans 15:13", "Now may the God of hope fill you with all joy and peace in believing, that you may abound in hope, in the power of the Holy Spirit."),
        Verse("Psalm 23:1", "Yahweh is my shepherd; I shall lack nothing."),
    )

    val articles = listOf(
        ArticleLink("What to expect at your first meeting", "A plain walk-through for AA and NA.", "https://recoverytrack.org/articles/first-aa-na-meeting"),
        ArticleLink("Open, closed, and online meetings", "What those words mean before you go.", "https://recoverytrack.org/articles/meeting-types-open-closed-online"),
        ArticleLink("AA and NA, side by side", "How the two fellowships differ.", "https://recoverytrack.org/articles/aa-vs-na"),
        ArticleLink("How to find a sponsor", "Questions worth asking, in ordinary language.", "https://recoverytrack.org/articles/how-to-find-a-sponsor"),
        ArticleLink("The Twelve Steps in plain language", "A guide beside the fellowship text, not a replacement.", "https://recoverytrack.org/articles/12-steps-explained-in-plain-language"),
        ArticleLink("Warning signs before a slip", "Patterns people often notice before a slip.", "https://recoverytrack.org/articles/relapse-warning-signs"),
        ArticleLink("Staying sober through the holidays", "A simple plan for a hard season.", "https://recoverytrack.org/articles/how-to-stay-sober-during-the-holidays"),
        ArticleLink("Holiday triggers", "Why this time of year can feel sharp.", "https://recoverytrack.org/articles/holiday-recovery-triggers"),
        ArticleLink("When someone you love is using", "A starting point for families.", "https://recoverytrack.org/articles/help-a-loved-one-with-addiction"),
        ArticleLink("Family support groups", "Al-Anon, Nar-Anon, and other rooms for families.", "https://recoverytrack.org/articles/family-support-groups-al-anon-nar-anon-and-more"),
        ArticleLink("Children and a parent’s addiction", "How kids are affected, and where to start.", "https://recoverytrack.org/articles/helping-children-when-a-parent-has-addiction"),
        ArticleLink("Grief and the holidays", "When recovery and loss land in the same month.", "https://recoverytrack.org/articles/grief-and-recovery-during-the-holidays"),
        ArticleLink("Recovery after prison", "Meetings, housing, and the first weeks out.", "https://recoverytrack.org/articles/recovery-after-prison"),
        ArticleLink("Finding a Christian recovery group", "Optional. For readers who want faith in the room.", "https://recoverytrack.org/articles/how-to-find-a-christian-recovery-group-near-you"),
        ArticleLink("Prayer in early sobriety", "Optional. A short article on daily devotion.", "https://recoverytrack.org/articles/prayer-and-daily-devotion-in-early-sobriety"),
        ArticleLink("Bible verses for a hard day", "Optional. Public passages the site discusses.", "https://recoverytrack.org/articles/bible-verses-for-strength-in-recovery"),
    )

    val helpLinks = listOf(
        HelpLink("Call 988", "988 Suicide & Crisis Lifeline (U.S.). Free, 24/7.", "tel:988"),
        HelpLink("Text 988", "Opens a message to 988.", "sms:988"),
        HelpLink("Chat 988", "Needs a connection.", "https://chat.988lifeline.org/"),
        HelpLink("Call SAMHSA", "SAMHSA National Helpline, 1-800-662-4357. U.S. treatment referral, 24/7. Not a crisis counselor.", "tel:18006624357"),
        HelpLink("Call 911", "If you or someone else is in danger now.", "tel:911"),
        HelpLink("Canada: call 9-8-8", "9-8-8 Suicide Crisis Helpline (Canada).", "tel:988"),
        HelpLink("Canada: text 9-8-8", "9-8-8 Suicide Crisis Helpline (Canada).", "sms:988"),
    )

    val legal = listOf(
        "What this is" to "Still Rising is a self-help tracker and planner for people 18 and older, and for families walking with them, in the United States and Canada. It is published by RecoveryTrack (recoverytrack.org).",
        "What this is not" to "It is not medical care, counseling, or a treatment program. It is not affiliated with Alcoholics Anonymous, Narcotics Anonymous, or any other fellowship. Stopping alcohol, benzodiazepines, or another substance suddenly can be life-threatening. Seek immediate medical care or call 911. In the U.S. call or text 988. In Canada call or text 9-8-8. For a U.S. treatment referral, call SAMHSA at 1-800-662-4357.",
        "Age" to "Still Rising is for people 18 and older. Before a notebook is saved, the app asks you to confirm that. If you say you are under 18, nothing is stored. If you need to talk to someone, call or text 988.",
        "No account" to "You do not create an account. There is no login and no cloud sync of your notebook.",
        "What stays on this phone" to "Clean dates, slips, check-ins, journal entries, meeting notes you type, plans, support contacts, prayer notes, and settings stay on the device. A PIN, if you set one, is stored only as a salted hash in the device keystore. Uninstalling the app deletes this data.",
        "Optional email" to "Update alerts are optional. If you type an email and send it, that address, an anonymous install id, the app version, and whether you asked for the newsletter are sent to recoverytrack.org. Skip sends nothing. You can remove the saved address from this phone in Settings. Removing it here does not reach into someone else's mailbox.",
        "Meetings" to "Meeting search sends the city words you type to recoverytrack.org and shows the list in the app. Your location is not sent. A meeting you save is only what you typed. Articles open in the browser and are not copied into the app.",
        "What we do not do" to "This version has no ads, no analytics, and no tracking SDKs.",
        "Faith content" to "Scripture and prayer are off until you turn them on. Verses shown are from the World English Bible, which is in the public domain. Other encouragement is original to this app.",
        "Draft" to "These words describe how this version behaves. They are not legal advice.",
    )

    val meetingTypes = listOf("AA", "NA", "Celebrate Recovery", "SMART Recovery", "Recovery Dharma", "CMA", "Other", "Online")
    val days = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
}
