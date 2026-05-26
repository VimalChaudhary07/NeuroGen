# PHASE 2 — UI Agent | Main App Screens
## Start after Backend Phase 2 is complete

---

You are the UI Agent for NeuroGen. Phases 1 complete.
Now build the main app: chat, mood tracking, bottom navigation.

Pull latest: `git pull origin main`

---

## TASK 1 — Bottom Navigation Scaffold

`ui/home/MainScaffold.kt`:
```kotlin
@Composable
fun MainScaffold() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = NeuroGenSurface) {
                // Tab 1: Chat (ic_chat) — "Talk"
                // Tab 2: Insights (ic_insights) — "Insights"
                // Tab 3: Exercises (ic_exercises) — "Exercises"
                // Tab 4: Me (ic_person) — "Me"
            }
        }
    ) { padding ->
        NavHost(navController, startDestination = "chat_home") {
            composable("chat_home")  { SessionHomeScreen(...) }
            composable("insights")   { MoodDashboardScreen(...) }
            composable("exercises")  { ExerciseLibraryScreen(...) }
            composable("me")         { ProfileScreen(...) }
        }
    }
}
```

Commit: `[UI] Phase 2 Task 1: MainScaffold with 4-tab bottom navigation`

---

## TASK 2 — Session Home Screen

`ui/chat/SessionHomeScreen.kt`
Observe: `IChatViewModel.chatUiState`, `IWearableViewModel.wearableUiState`

```
Layout:
┌────────────────────────────┐
│ Good morning, [Name] ☀️    │  ← greeting varies by time of day
│ How are you feeling today? │
├────────────────────────────┤
│ [WearableStatusCard]       │  ← only if wearable connected
│  💓 72 bpm  😤 Stress: 4  │
├────────────────────────────┤
│ [Quick mood check row]     │
│ [😔] [😤] [😰] [😊] [😌]  │  ← tapping logs quick mood
├────────────────────────────┤
│                            │
│   [Start a Session]        │  ← large FilledButton, NeuroGenPurple
│                            │
│ Recent sessions (list):    │
│  📅 Yesterday • 24 min     │
│  📅 3 days ago • 18 min    │
└────────────────────────────┘
```

Commit: `[UI] Phase 2 Task 2: SessionHomeScreen — greeting, mood quick-tap, recent sessions`

---

## TASK 3 — Active Chat Screen (Most Important Screen)

`ui/chat/ActiveChatScreen.kt`
Observe: `IChatViewModel.chatUiState`, `IChatViewModel.voiceState`

```
TOP BAR:
- Back/close button (left)
- "NeuroGen" title (center)
- Session timer "00:12:34" (right)
- Heart rate indicator (right, only if wearable connected)

MESSAGES:
- LazyColumn of messages
- AI bubbles: left-aligned, NeuroGenPurpleContainer background, 16dp corner radius
- User bubbles: right-aligned, white background with warm shadow
- Long-press any message: show "Copy" and "Save Quote" options
- AI bubble shows streaming text live (observe streamingText while isStreaming==true)

TYPING INDICATOR:
- Show when isStreaming==true
- Three dots animating: ● ● ●  (stagger 150ms each)
- Same bubble style as AI messages

BREATHING BREAK BANNER:
- Show when breathingBreakAvailable==true
- Soft teal banner: "🌬️ You've been talking for 15 minutes. Take a breath?"
  [Start Breathing Exercise] TextButton | [X] dismiss

CRISIS BANNER (NON-DISMISSABLE):
- Show when crisisDetected==true
- Full-width red banner pinned above input bar
- "We hear you. Please reach out:" + helpline numbers
- [Call iCall: 9152987821] OutlinedButton  
- [More Resources] TextButton → CrisisResourcesScreen
- Cannot be dismissed — stays until user taps "I'm feeling safer now"

QUICK EMOTION CHIPS (above input):
- [😔 Sad] [😤 Frustrated] [😰 Anxious] [😊 Happy] [😌 Calm]
- Single-select, chip style, tapping sends that emotion as a message

INPUT BAR:
- OutlinedTextField: "Say something..." placeholder
- Mic FAB (right of text field):
    Normal: microphone icon, NeuroGenPurple
    Listening: pulsing animated ring, red dot
    Hold = push-to-talk, single tap = toggle continuous
- Send button appears when text is not empty

VOICE WAVEFORM OVERLAY:
- Show when isVoiceListening==true
- Overlay showing animated waveform bars
- Partial transcript shown below waveform in real time
- "Listening..." caption
```

Commit: `[UI] Phase 2 Task 3: ActiveChatScreen — streaming, voice, crisis banner, emotion chips`

---

## TASK 4 — Session Summary Screen

`ui/chat/SessionSummaryScreen.kt`

```
Layout:
- "Session Complete" title
- Duration: "You talked for 24 minutes"
- Summary card (AI-generated text from chatUiState.sessionSummary)
- Key moments (saved quotes from this session, if any)
- Mood after session: [😔][😤][😰][😊][😌] (post-session mood log)
- [Save Session] FilledButton → home
- [View Full Transcript] TextButton
```

Commit: `[UI] Phase 2 Task 4: SessionSummaryScreen`

---

## TASK 5 — Mood Dashboard Screen

`ui/insights/MoodDashboardScreen.kt`
Observe: `IMoodViewModel.moodUiState`

```
Layout (scrollable):
- "Your Mood Story" title
- Streak card: "🔥 7 days in a row" (NeuroGenPurple card)
- Weekly bar chart:
    7 bars (Mon-Sun), height = mood score (1-10)
    Bar color = mood color (MoodHappy/MoodSad/etc.)
    Use: Vico library (implementation "com.patrykandpatrick.vico:compose:1.13.1")
- Monthly heatmap (5 weeks × 7 days grid):
    Cell color intensity = mood score
    Empty cells = no entry that day (light gray)
- AI Insight card (NeuroGenPurpleContainer background):
    "📊 NeuroGen noticed..."
    Insight text from moodUiState.weeklyInsight
- "Add Today's Mood" FilledButton → MoodEntryScreen
```

Commit: `[UI] Phase 2 Task 5: MoodDashboardScreen — bar chart, heatmap, AI insight card`

---

## TASK 6 — Mood Entry Screen

`ui/insights/MoodEntryScreen.kt`

```
Layout:
- "How are you feeling?" Nunito 24sp
- Score slider: 1–10 with emoji endpoints (😭 ... 😄)
  Slider thumb color changes with score (red→yellow→green)
- Emotion wheel (8 emotion buttons in 2 rows):
    [😊 Happy] [😔 Sad] [😤 Angry] [😰 Anxious]
    [😌 Calm] [🥺 Lonely] [😤 Stressed] [🥳 Excited]
- Optional note: OutlinedTextField "What's on your mind? (optional)"
- [Log Mood] FilledButton → MoodDashboard
```

Commit: `[UI] Phase 2 Task 6: MoodEntryScreen — slider, emotion wheel, note`

---

## TASK 7 — Update Main Navigation

Update `navigation/NeuroGenNavGraph.kt` to add all new screens:
```
"chat_home" → SessionHomeScreen
"active_chat" → ActiveChatScreen
"session_summary/{sessionId}" → SessionSummaryScreen
"mood_dashboard" → MoodDashboardScreen
"mood_entry" → MoodEntryScreen
```

Commit: `[UI] Phase 2 Task 7: Navigation — all Phase 2 routes added`

---

## PHASE 2 FINAL — CHANGELOG + Push

```markdown
### UI - [TODAY'S DATE]
- MainScaffold: 4-tab bottom navigation (Talk, Insights, Exercises, Me)
- SessionHomeScreen: greeting, wearable card, quick mood chips, recent sessions
- ActiveChatScreen: streaming tokens, voice waveform, crisis banner, emotion chips, breathing break
- SessionSummaryScreen: duration, AI summary, post-session mood log
- MoodDashboardScreen: Vico bar chart, monthly heatmap, AI insight card, streak
- MoodEntryScreen: 1-10 slider, 8-emotion wheel, optional note
- Navigation: all Phase 2 routes connected
```

Push: `git push origin main`

**Milestone: User can now have a full AI therapy session with voice, see mood trends, and log emotions.**