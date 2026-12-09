# KoorVaal — UX & "Hooked" Habit-Loop Audit (Phase 1)

> **Scope:** Diagnostic audit only (zero code changes). Every score, count, and hypothesis verdict below is verified directly against KoorVaal v1.3.0 source files, [`UI_COMPONENTS_AND_THEMES.md`](file:///home/vijay/Documents/Projects/KoorVaal/docs/UI_COMPONENTS_AND_THEMES.md), and [`COMPLETE_TEST_CHECKLIST.md`](file:///home/vijay/Documents/Projects/KoorVaal/docs/COMPLETE_TEST_CHECKLIST.md).
>
> **Evaluation Lens:** Nir Eyal's *Hooked* model (**Trigger → Action → Variable Reward → Investment**) + **Mental Weight** + KoorVaal's **Facilitator Ethics** (no guilt, no shame, no loss-framing, no chance/loot-box randomness, local-first privacy).

---

## a) Screen & Flow Scorecard (1–5 Scale)

> **Scoring Key:**
> - **Trigger / Action / Variable Reward / Investment:** `1` = missing/weak, `3` = present with friction, `5` = crisp, timely, effortless.
> - **Mental Weight:** `1` = whisper-light / 1 decision, `3` = moderate, `5` = heavy cognitive & visual load (high is bad).

| Screen / Flow | Trigger (1–5) | Action (1–5) | Variable Reward (1–5) | Investment (1–5) | Mental Weight (1–5) | Code / Doc Evidence (1 Line per Row) |
|---|---|---|---|---|---|---|
| **Home (`HomeScreen`)** | **3** | **2** | **3** | **3** | **5** | Stacks 10–11 cards + 2 competing CTAs (`Recover Now →` & `Start Focus Session`); Hero CTA sits below the ~260dp Streak Card (`HomeScreen.kt:157–1116`). |
| **Timer (`TimerScreen`)** | **2** | **2** | **2** | **2** | **4** | `FormState` hardcodes `"General Focus"` / `25m` with no last-used memory; `Begin Focus Session` sits at bottom below 8 config groups (`TimerScreen.kt:142–757`, `TimerViewModel.kt:166–194`). |
| **Completion (`TimerCompletionFullScreen`)** | **4** | **2** | **3** | **3** | **4** | Celebration flame & streak card appear (`1128–1270`), but 3 expanded input cards (~15 controls) block `"Record & Save Journey"` (`TimerScreen.kt:1273–1501`). |
| **Schedule Calendar (`CalendarScreen` + Views)** | **3** | **3** | **2** | **4** | **3** | Weekly grid supports empty-slot tap-to-create (`WeeklyCalendarView.kt:287`) and dense `+N` clusters, while Day Detail mixes status, timer, skip & 4 policy badges (`DayDetailView.kt:167–490`). |
| **Block / Task / Activity Editor (`BlockEditorScreen`)** | **2** | **2** | **1** | **4** | **5** | Time Block spans 2 pages + `Advanced Policy` (13 chips + VPN card); Activity form renders 9 sections (~28+ controls) uncollapsed (`BlockEditorScreen.kt:498–827, 831–1566`). |
| **Block Screen (`BlockedAppActivity`)** | **5** | **2** | **1** | **1** | **3** | Fires right at distraction urge, but primary CTA only opens `MainActivity` home (`439–455`) with no tiny commitment (`10m`), and copy uses streak loss-framing (`ReminderMessageFormatter.kt:108`). |
| **Reminder Popup (`ReminderPopupActivity` + Receivers)** | **4** | **4** | **1** | **2** | **2** | Exact `setAlarmClock` popup offers 1-tap `Start Now` + `Delay 5m`, but notification-only mode has zero action buttons (`ReminderNotificationReceiver.kt:52–75`) and no quiet hours/cap. |
| **Shield (`BlockedAppsScreen` + `ProtectionScreen`)** | **3** | **4** | **3** | **4** | **4** | 4 Shield tabs + master card + DNS Protection + Private Vault offer rich Screen Time insights (`ScreenTimeTrendsView`), at the cost of deep sub-screen nesting (`BlockedAppsScreen.kt:131–328`). |
| **History (`HistoryScreen`)** | **2** | **3** | **3** | **2** | **3** | Daily/Weekly/Monthly review surfaces Deep/Shallow/Sleep ★ averages (`111–191`), yet offers no pattern insights (best hour/trends) and puts a red 7d Skip card above sessions (`197–222`). |
| **Onboarding (`ForgeBotGuideDialog`)** | **3** | **4** | **4** | **4** | **3** | Step 5 ends with a real 2m first-win timer + flame reward (`571–644`), though Step 3 asks for 4 system permissions *before* the user experiences any win (`408–500`). |
| **Widgets (`KoorVaalWidgets`)** | **4** | **5** | **2** | **3** | **1** | Home-screen `▶ 25m Focus` and `+1`/`+15m` activity chips fire directly via `BroadcastReceiver` in 1 tap without opening the app (`KoorVaalWidgets.kt:201–398`). |
| **Share Studio (`Koorgers Studio`)** | **2** | **3** | **4** | **3** | **4** | Live `1080×1350` card + 30s video overlay delivers strong tribe reward, but requires configuring timeframe, media, 7 toggles, and item-selection chips (`HomeScreen.kt:1306–1817`). |

---

## b) Mental Weight Inventory (Exact Counts from Code)

### 1. Cards Above the Fold & Total Stack on `HomeScreen` (`HomeScreen.kt:149–1116`)
- **Total top-level items in `LazyColumn`:** **10 cards/sections** unconditionally (Header, Emotional Streak & Accountability Card, Hero Today's Focus Card, Streak Showcase Card, 2-card App Shield / Web & DNS Row, 7-Day Deep Focus Chart, Today's Screen Time Card, Daily Notes & Ideas Card, Glassmorphic Widgets & Quick Tap Card, Today's Sessions header + Quote/Session cards) — **11 items** whenever `activeBlock != null || nextBlock != null`.
- **Above the fold (~680dp usable height on a typical 6.3"–6.5" screen):**
  - Header (`Welcome, <Name>` + subtitle + Streak Pill + Share & Guide buttons): **1 item**
  - Emotional Streak & Accountability Card (flame badge, tier title, streak pill, progress bar, rule caption, 7-day `M–S` circles, conditional skip/recovery banner): **1 large card** (~240–290dp)
  - Hero `TODAY'S FOCUS` Card (top portion or full card depending on whether skip banner is shown): **1 card**
  - **Cards visible above/at the fold: ~2.5–3 cards**, with `Start Focus Session` pushed near or below the bottom of the first viewport.
- **Redundancy count:** Streak state is rendered **3 separate times** on Home (Header Streak Pill `191–217`, Emotional Streak Card `267–470`, Streak Showcase Card `2938–2994`).

### 2. Fields & Controls Before First `Start` on `TimerScreen` (`TimerScreen.kt:142–757`)
When `TimerStatus.IDLE`, before reaching the `"Begin Focus Session"` button (`736–756`), the user scrolls past **6 `LazyColumn` items** containing:
1. Header (`Focus Timer` + subtitle)
2. Conditional `Saved for Later` Pending Journey banner(s)
3. `240.dp` Circular Countdown Ring
4. `SESSION CONFIGURATION` Card (**3 input groups**):
   - `Subject / Discipline` `OutlinedTextField` (1)
   - `Topic / Specific Goal` `OutlinedTextField` (2)
   - `Completion & Reminder Alert` (`Default Sound`, `Custom Music`, `Vibration` = 3 `FilterChip`s)
5. Duration & Interval Picker Column (**5 interactive groups**):
   - `Wheel` / `Type` mode toggle (2 `FilterChip`s)
   - `TimerWheelPicker` (`3` scroll wheels: `HRS`, `MIN`, `SEC`) OR `ManualTimeInputRow` (`3` numeric `OutlinedTextField`s)
   - 2×2 `FocusTypeGlassCard` grid (**4 cards**: `Deep Focus`, `Shallow Focus`, `Deep Breaks`, `Short Break`)
   - Quick Duration presets (**6 `FilterChip`s**: `30s, 2m, 5m, 15m, 25m, 50m`)
   - `Focus + Break Intervals` (**5 `FilterChip`s**: `Single`, `15m+2m`, `25m+5m`, `45m+10m`, `50m+10m`; expands **2 stepper cards** with 4 `+/-` buttons when Pomodoro selected)
- **Summary count before first Start:** **2 text fields + 3 picker columns + 4 mode cards + 16 chips = 25 visible interactive controls** before the `"Begin Focus Session"` button.
- **Taps to Start from App Launch (cold open on Home):**
  - Tap `Timer` tab (`1`) or `Start Focus Session` (`1`) → Scroll down past config/wheel (`swipe`) → Tap `Begin Focus Session` (`2`). If user accepts default `"General Focus"` / `25m`, it is **2 taps + 1 scroll**, but **0 memory** of last-used subject/duration (`TimerViewModel.kt:166–194`).

### 3. Decisions & Taps to Create a Block / Task / Activity (`CalendarScreen.kt` + `BlockEditorScreen.kt`)
- **Create Time Block (`EventCreationForm`, 2 pages):**
  - **Visible sections on Page 1:** `7` (`Title`, `Place`, `Focus Type` [4 chips], `Category` [5 built-in + N custom + Custom button], `Tasks inside this Time Block` [text field + `+` + up to 8 open task chips], `Activities` chips, `Next` button).
  - **Visible sections on Page 2:** `7` (`Repeat` [5 presets + 7 day chips], `Start/End` pickers + 4 duration chips, `Pomodoro` [5 interval chips + 6 extra controls when enabled], `Allow overlap` switch, collapsed `More`, collapsed `Advanced Policy`, `Back` button).
  - **Minimum taps from Schedule tab (accepting defaults):** Tap `+` FAB (`1`) → Type `Title` → Tap `Save` (`2`) = **2 taps + typing** (3 taps if starting on Home). Changing time + day + Pomodoro + reminder takes **8–14+ taps** across 2 pages.
- **Create Task (`TaskCreationForm`):**
  - **Visible sections (collapsed `More`):** `3` (`Objective` + `+` multi-add, `Place`, `Due Date` [4 chips]), plus `6` more subsections inside `More`.
  - **Minimum taps from Schedule (Calendar view):** Tap `Tasks` segment (`1`) → Tap `+` FAB (`2`) → Type `Objective` → Tap `Save` (`3`) = **3 taps + typing** (or `+` FAB then `Task` segment in editor = 3 taps + typing).
- **Create Activity (`ActivityCreationForm`):**
  - **Visible sections (no `More` collapse at all!):** `9` (`Name` + `+`, `Focus Type` [4 chips], `Place` field + 5 chips, `Goal` cadence [5 chips], `Times/Minutes` [2 chips], `- / value / +` stepper, `6` unit chips + `Custom unit` field, `Block specific apps` collapsed header, `Reminder` collapsed header, `Schedule as Time Block` switch).
  - **Total controls rendered immediately without expanding anything:** **~28–30 controls**.
  - **Minimum taps from Schedule (Calendar view):** Tap `Activities` segment (`1`) → Tap `+` FAB (`2`) → Type `Name` → Tap `Save` (`3`) = **3 taps + typing**.

### 4. Inputs on Completion Screen (`TimerCompletionFullScreen`, `TimerScreen.kt:969–1505`)
Displayed simultaneously above `"Record & Save Journey"`:
1. `JOURNEY STATE & NEXT STEP` Card: **3** state chips (`Completed` / `In Progress` / `Needs Review` or `Paused`) + **3** `Next:` action chips (`Continue next block`, `Review notes`, `Wrap up`) = **6 chips**
2. `RATE YOUR FOCUS QUALITY` Card: **5** tappable star icons = **5 controls**
3. Reflection Card: **3** quick-tag chips (`Deep flow`, `Zero distractions`, `Milestone hit`) + **1** multi-line `OutlinedTextField` (`"Record your journey (optional)"`) = **4 controls**
- **Total inputs/controls before Save:** **4 input groups (15 interactive controls)**, all expanded by default. Minimum taps to save: **1 tap** (if accepting 5★ default and skipping everything) or **2+ taps** if changing rating/note.

### 5. Controls in `Advanced Policy` (`BlockEditorScreen.kt:1416–1522`)
Inside the expandable `Advanced Policy` card on Page 2 of Time Block:
- **4 Policy Override Rows + 1 Live VPN Guidance Card:**
  1. `Shield Profile` override (`4` `FilterChip`s: `Default (<TYPE>)`, `OFF`, `RELAXED`, `STRICT`)
  2. `DNS Filter (Local VPN)` override (`3` `FilterChip`s: `Default`, `ON`, `OFF`)
  3. Live `Local DNS VPN` status card + conditional `"Turn ON VPN"` `TextButton` + Allowlist guidance text
  4. `Auto-Start Timer` override (`3` `FilterChip`s: `Default`, `ON`, `OFF`)
  5. `Silence Notifications (DND)` override (`3` `FilterChip`s: `Default`, `ON`, `OFF`)
- **Total inside `Advanced Policy`:** **4 toggle/override groups (13 `FilterChip`s + 1 VPN action button)**.

---

## c) Current Habit Loop Map (*Hooked* Model)

```mermaid
flowchart LR
    ET["External Triggers<br/>• Full-screen ReminderPopupActivity<br/>• BlockTransitionReceiver notif<br/>• BlockedAppActivity interceptor<br/>• 2 Android Home Widgets<br/>• 3-day-visible Update/Guide icon"] --> ACT["Action<br/>• Start Timer / 25m Widget<br/>• Open App & Navigate<br/>• Log +1/+15m Activity<br/>• Dismiss / Delay 5m"]
    IT["Internal Triggers (Addressed)<br/>• Reaching for distraction out of boredom/avoidance<br/>• Anxiety around starting study/work<br/>• Fear of breaking streak (loss framing)"] --> ACT
    ACT --> VR["Variable Reward (Current)<br/>• Self: Bouncing Flame, 10 Streak Levels, 8 Hour Badges<br/>• Hunt: Minimal (static 7d/5d charts, no pattern insights)<br/>• Tribe: 1080x1350 Koorgers Studio Share Card/Reel"]
    VR --> INV["Investment<br/>• Saved Sessions, Notes & BlockRuns<br/>• Custom Categories, Tasks & Activities<br/>• Private Rules & Allowlist hashes<br/>• AES-256 koorvaal.json / .kvbak vault"]
    INV -.->|"Partially improves next use<br/>(widgets & backups; Timer defaults don't adapt)"| ET
```

1. **External Triggers:**
   - `ReminderAlarmReceiver` → `ReminderPopupActivity` (full-screen alarm + looping sound/vibration, `Start Now` / `Delay 5m`).
   - `ReminderNotificationReceiver` → notification-only alert (`contentIntent` opens `MainActivity`, **no** inline `Start` / `Snooze` action buttons).
   - `BlockTransitionReceiver` → posts notification when a scheduled block starts (`"Shield: STRICT • Tap to start Xm timer"`, **no** action buttons; auto-starts timer only if `timerAutoSuggest = true`).
   - `TimerService` persistent notification → live countdown with `Pause`/`Resume` and `Stop` actions.
   - `BlockedAppActivity` → intercepts distracting app launches and adult/blocked browser domains.
   - Home Screen Widgets (`KoorVaalShowcaseWidgetProvider`, `KoorVaalQuickLogWidgetProvider`) → `▶ 25m Focus`, `+1`/`+15m` activity tap, `✓` top task tap, `+ Block`.
2. **Internal Triggers Addressed:**
   - **Distraction impulse / boredom / task avoidance:** Caught by `AppBlockerService` → `BlockedAppActivity` and `DnsVpnService`.
   - **Starting friction / overwhelm:** Addressed partially by 2m onboarding quest and quick-tap presets, but undermined by heavy Timer/Home/Editor screens.
   - **Fear of slipping / inconsistency:** Currently triggered through **loss-framing** (`"streak is on the line"`, `"Don't trade your streak"`, `"RESETS ACTIVE STREAK TO DAY 0"`).
3. **Simplest Action Today:**
   - *Best case (Widget):* **1 tap** (`▶ 25m Focus` or `+1` Activity).
   - *In-app (Timer):* Open app → `Timer` tab → scroll past configuration → `Begin Focus Session` (**2 taps + scroll**, no smart memory).
   - *In-app (Block Screen):* `"Focus on <task> →"` opens `MainActivity` Home (**does not start** a timer or tiny commitment).
4. **Rewards Today (Self / Hunt / Tribe):**
   - **Self (Mastery):** Animated `GlowingGreenFlameBadge` across 5 visual tiers / 10 streak levels (`1d..1000d`), 8 `FocusHourBadgeEmblem`s (`5h..10,000h`), completion trophy + 7-day flame row.
   - **Hunt (Discovery):** Mostly static charts (`7-Day Deep Focus`, `5-Day Screen Time`, `History` totals). **Gap:** Zero computed behavioral insights (e.g., best focus hour, personal longest session, most consistent day, subject trends).
   - **Tribe (Social):** `Koorgers Studio` `1080×1350` report cards & 30s video reels.
5. **Investments Today (Stored Data Making Next Use Better):**
   - Room DB stores `SessionEntity`, `TimeBlockEntity`, `BlockRunEntity`, `TaskEntity`, `ActivityEntity`, `ActivityLogEntity`, `SleepLogEntity`, `CustomBlockCategoryEntity`, plus `DailyNotesStorage` and `PrivateListStore`.
   - **What already pays back:** Widgets cache & surface top open task + top activity; Share Studio pre-selects today's sessions/tasks/activities; `koorvaal.json` / `.kvbak` protects all user data.
   - **What does NOT pay back yet:** `TimerViewModel` ignores past sessions/blocks (always defaults to `"General Focus"` / `25m`); `BlockEditorScreen` doesn't suggest best historical focus hours; completion `"Next: ..."` / `nextAction` is saved inside a string note (`"Next: Review notes ..."`) and **never resurfaced** as the primary action on next app open.

---

## d) Verification of Hypotheses Against Real Code

| # | Hypothesis | Verdict | Code Evidence |
|---|---|---|---|
| **1** | *Home stacks about ten cards with no clear single next action.* | **CONFIRMED** | `HomeScreen.kt:157–1116` has **10 unconditional items (11 with active/next block)** plus session cards. Streak appears 3×, and both the Streak Card (`Recover Now →` / `Start a Recovery Block Now`) and Hero Card (`Start Focus Session`) compete as primary CTAs (`HomeScreen.kt:452, 461, 606`). |
| **2** | *Timer shows heavy configuration (subject, topic, alert style, wheel, presets, Pomodoro) before the first Start.* | **CONFIRMED** | `TimerScreen.kt:327–682` renders `SESSION CONFIGURATION` (Subject, Topic, 3 alert chips), `Wheel/Type` toggle, 3-column picker, 4 `FocusTypeGlassCard`s, 6 duration chips, and 5 Pomodoro chips + steppers **above** `"Begin Focus Session"` (`736–756`), and `TimerViewModel` doesn't remember last-used settings (`166–194`). |
| **3** | *The completion screen asks for many inputs (state, rating, tags, note) before saving.* | **CONFIRMED** | `TimerCompletionFullScreen` (`TimerScreen.kt:1273–1501`) displays 3 uncollapsed cards above `"Record & Save Journey"`: `JOURNEY STATE & NEXT STEP` (6 chips), `RATE YOUR FOCUS QUALITY` (5 stars), and Reflection (3 quick-tag chips + text field) = **15 controls** visible at once. |
| **4** | *The streak resets to Day 0 and a red "skipped blocks" banner with a "Recover Now" action can read as punishment, which conflicts with the no-guilt rule.* | **CONFIRMED** | `StreakCalculator.kt:62–70` resets `currentStreak` to `0` on any missed day. `HomeScreen.kt:309, 434–459` uses `error` border + `errorContainer` banner `"⚠️ N skipped block(s) this week"` + red `"Recover Now →"`. `HomeScreen.kt:3078–3079` warns `"RESETS ACTIVE STREAK TO DAY 0"` in `error` red. `ReminderMessageFormatter.kt:70, 108` uses loss-framing (`"streak is on the line"`, `"Don't trade your X-day streak"`). `HistoryScreen.kt:199–221` shows a red `Accountability • N Skipped Block(s)` card. |
| **5** | *The block screen (internal-trigger moment) offers `"Focus on <task>"` but not a tiny commitment such as `"10 minutes"`.* | **CONFIRMED** | `BlockedAppActivity.kt:439–455` button reads `"Focus on $activeWork →"` (or `"Open KoorVaal & Focus →"`) and only launches `MainActivity` without starting `TimerService` or offering a tiny `"Start 10 minutes"` micro-commitment. |
| **6** | *The block/task/activity editor has many options visible at once.* | **PARTIALLY CONFIRMED (Strongest on Block & Activity, Lighter on Task)** | **Activity (`BlockEditorScreen.kt:498–827`):** **9 sections (~28–30 controls)** are shown uncollapsed at once. **Time Block (`831–1566`):** Split across 2 pages with `More` & `Advanced Policy` collapsed, yet Page 1 still renders 7 visible groups and Page 2 renders 6 groups + 13 chips inside `Advanced Policy`. **Task (`261–494`):** Already relatively lean (3 top groups + collapsed `More`), though multi-control when `More` expands. |
| **7** | *There is no way to hide modules the user doesn't need.* | **CONFIRMED** | `UserPreferencesRepository.kt` stores only `userName`, `userRole`, `userGoal`, `currentWorking`, `lastSeenGuideVersion`, and `onboardingCompleted` (`122–128`). `BottomNavBar.kt:62` always renders all 5 tabs (`Screen.bottomNavScreens`), and `HomeScreen.kt` has no visibility/reordering preferences for cards or modules. |

---

*Phase 1 complete. No application code was modified. Ready for your review before proceeding to Phase 2 (`/docs/UX-HOOKED-PROPOSAL.md`, `/docs/DESIGN.md`, and `/docs/stitch-briefs/`).*
