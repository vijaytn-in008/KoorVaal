# KoorVaal — Complete Feature, UI/UX Spec & End-to-End Test Checklist (v1.3.0)

> **Purpose:** This document serves two roles:
> 1. **Complete Product & UI/UX Blueprint (for Google Stitch / UI Design):** Every feature in **KoorVaal** (`com.focusforge.app`), what it does functionally, how its UI looks visually, and how its UX behaves interactively.
> 2. **End-to-End QA Checklist:** Every `[ ]` item must be verified before shipping to testers or Play Store.
>
> Companion design token & component reference: [`UI_COMPONENTS_AND_THEMES.md`](file:///home/vijay/Documents/Projects/FocusForge/docs/UI_COMPONENTS_AND_THEMES.md)

---

## 0. App Information Architecture & Navigation Map

- **App Brand:** **KoorVaal** (Discreet alias option: `"Focus Notes"`) — *Local-First Digital Sanctuary*
- **Main Shell (`MainActivity`):** Edge-to-edge `Scaffold` with a custom 5-tab `BottomNavBar` (`Home`, `Timer`, `Schedule`, `Shield`, `History`).
  - **Bottom Nav Behavior:** Preserves tab state (`saveState = true`, `restoreState = true`, `launchSingleTop = true`). Sub-routes under Shield (`protection`, `private_list`, `why_blocked`, `permissions`) keep the `Shield` tab highlighted.
- **Top-Level Tabs:**
  1. `Home` (`HomeScreen`) — Dashboard, Streaks, Hero Focus Card, 7-Day Chart, Notes, Widgets Studio, Share Studio (`Koorgers Studio`), Profile & Backup Vault, Onboarding (`ForgeBotGuideDialog`), and Feature Tour (`FeatureGuideTourDialog`).
  2. `Timer` (`TimerScreen`) — Circular countdown ring, Wheel/Type duration picker, Focus/Break presets, Multi-cycle Pomodoro, Sound/Vibration alert config, Partial & Full-Screen Completion Journey (`TimerCompletionFullScreen`), and Saved-for-Later Pending Journeys.
  3. `Schedule` (`CalendarScreen`) — Segmented 3-section planner (`Calendar` [Week / Day / Month], `Tasks`, `Activities`) + full-screen `BlockEditorScreen` + Bad Activities Biometric Vault + Task/Block/Sleep completion dialogs.
  4. `Shield` (`BlockedAppsScreen`) — Master App Blocker (`OFF / RELAXED / STRICT`), 4 sub-tabs (`Apps`, `Screen Time`, `Attempts`, `Bypass`), plus top-bar links to `Web & Adult Shield` (`ProtectionScreen`) and `Shield Permissions` (`PermissionsScreen`).
  5. `History` (`HistoryScreen`) — Daily / Weekly / Monthly review dashboard, Sleep quality metrics, 7-day skipped block accountability banner, and session log list with delete confirmation.
- **Standalone / System-Level Activities & Surfaces:**
  - `BlockedAppActivity` — Full-screen distractor interceptor with 3-second hold-to-bypass dialog.
  - `ReminderPopupActivity` — Full-screen exact-second alarm popup with looping alarm/vibration, Start Now, and 5-minute snooze.
  - `TimerCompletionActivity` — Full-screen focus session completion popup launched from background timer service.
  - `ShareAddPrivateRuleActivity` — Android Share Sheet receiver (`FLAG_SECURE`, `noHistory`, `excludeFromRecents`) to hash & block shared URLs discreetly.
  - **Home Screen Widgets:** `KoorVaal Focus & Streak` (`KoorVaalShowcaseWidgetProvider`) and `KoorVaal Quick Studio` (`KoorVaalQuickLogWidgetProvider`).

---

## 1. Installation, Branding, Notifications & Permissions

### Feature Inventory & UI/UX Spec

1. **App Icon & Branding (`ic_launcher`, `ic_notification`)**
   - **What it does:** Identifies KoorVaal across launcher, app switcher, notification shade, and share cards. Supports a discreet alias (`"Focus Notes"`) toggled in Private Rules.
   - **How it looks:** Deep slate concentric circular badge (`#162033` outer, `#1E293B` inner ring) with a 270° emerald focus ring (`#34D399` active arc, `#334155` track), upward mint checkmark (`#6EE7B7`), and an amber spark dot (`#FBBF24`) at 12 o'clock. Status-bar notification icon (`ic_notification`) is a crisp monochrome white pointed shield containing a checkmark.
   - **UX:** Clean, non-alarming visual identity; zero legacy clock-shield silhouettes.

2. **Shield Permissions Hub (`PermissionsScreen`)**
   - **What it does:** Audits and links to all Android system permissions required for local enforcement: **Usage Access**, **Display Over Other Apps**, **Battery Optimization Exemption**, **Notification Silencing / DND** (flavor-dependent via `NotificationSilenceManager`), and **Local DNS Filter (VPN)** (`VpnService.prepare`). Also configures **DND Focus Behavior** (`DndFilterMode` chips + shortcut to Android allowed calls/apps).
   - **How it looks:** `TopAppBar("Shield Permissions")` with back arrow; rounded explanation card (`surfaceVariant`, `16.dp` radius) with `Security` icon + `"KoorVaal runs 100% locally..."` copy; stacked `PermissionItemCard` rows showing icon, bold title, circular status badge (green check in `primaryContainer` vs red X in `errorContainer`), description, and `Grant in Settings` `OutlinedButton` when missing. When all are granted, a full-width `50.dp` `"All Permissions Granted — Done"` button appears.
   - **UX:** Automatically re-checks every permission on `Lifecycle.Event.ON_RESUME` when the user returns from Android Settings — zero manual refresh needed.

### Test Checklist
- [ ] **Android 12+ Clean Install:** Install `app-standard-release.apk` (`CN=KoorVaal`, ~5 MB) from **My Files / Downloads** on Android 12 (and Android 13–15). Confirm it installs cleanly without hanging at 25%.
- [ ] **App Name & Icon:** Launcher shows **KoorVaal** with the new emerald checkmark-arc logo.
- [ ] **Top-Left Notification Icon:** Active notifications (Timer, App Shield, DNS Shield, Reminders) show the clean KoorVaal checkmark-arc silhouette (no old shield-inside-clock icon).
- [ ] **Permissions Screen:** Usage Access, Display Over Other Apps, Notifications, and Battery Optimization Exemption can be granted and refresh automatically on return.

---

## 2. Onboarding, Feature Guide, Profile & Encrypted Backup/Restore

### Feature Inventory & UI/UX Spec

1. **5-Step Guided New-User Setup (`ForgeBotGuideDialog`)**
   - **What it does:** Collects user's display name, profession/role, current focus project, and main goal; walks through granting the 4 core permissions; surfaces top distracting apps from UsageStats (or fallback popular apps); and launches an instant 2-minute Deep Focus starter block + timer.
   - **How it looks:** Full-screen dialog with a top emerald radial-fade gradient (`Emerald500` 14% alpha fading into `background`), header badge `WELCOME SETUP • X/5` with a `School` icon in a `40.dp` emerald circle, `Skip` text button, and a 5-segment horizontal pill progress bar (`6.dp` tall, filled segments in `Emerald500`). Each step renders `GuideContentBubble` (`ForgeCard`) + interactive pills (`ForgeActionPill`), `OutlinedTextField`s (`16.dp` radius), and `ForgeInfoBanner`. Step 3 highlights the next ungranted setting with an animated bouncing hand (`TouchApp` icon oscillating vertically) and `Amber500` border/tint, flipping to `Emerald500` `ON` badge once granted. Step 5 showcases `GlowingGreenFlameBadge(days = 1, size = 72.dp)` and CTA `"Create 2m Block & Start Focus →"`.
   - **UX:** Animated step transitions (`AnimatedContent`), auto-refreshing permission states on `ON_RESUME`, and instant gratification via a 2-minute first win.

2. **Existing-User Feature Guide Tour (`FeatureGuideTourDialog`)**
   - **What it does:** 4-page interactive tour for returning users or version updates, covering Home/Vault/Notes, Schedule/10-Block Weekly Grid, App Shield/DNS/Allowlist, and `koorvaal.json` Backup Vault.
   - **How it looks:** Centered glass-bordered dialog (`26.dp` radius, `Emerald500` 50% border, `14.dp` shadow) with `KOORVAAL GUIDE • X/4` header, `Close` button, bold `titleLarge` headline, `bodyMedium` summary, `Back` + primary emerald CTA button (`"Got it"`, `"Open Schedule →"`, `"Open Shield →"`, `"Finish Tour"`), and `"Next Tip →"` link.
   - **UX:** Can jump straight into Schedule or Shield mid-tour or step linearly through all 4 pages.

3. **Profile, Personalization & Encrypted Backup Vault (`Profile & Vault Backup` Dialog)**
   - **What it does:** Edits display name and focus role (propagated dynamically across Home greeting, Reminders, Completion screen, Blocked App screen, and Share cards via `ReminderMessageFormatter.styleWithUserName`). Configures **Daily Auto-Backup (AES-256)** with custom `TimePickerDialog` schedule, manages the smart in-place `Downloads/KoorVaal/koorvaal.json` vault (toggle AES-256 encryption, update in place without `(1)` duplicates, restore, or confirm delete), saves timestamped `.kvbak` files, and supports SAF (`Save As (SAF)` / `Import Any File`).
   - **How it looks:** Full-width scrollable modal (`26.dp` radius, `Emerald500` border) headed by a `48.dp` emerald gradient circular monogram avatar + `"Profile & Vault Backup"` + `"<Role> • Level X • Yd Streak"` subtitle. Contains two `OutlinedTextField`s, a `ForgeCard` for **Daily Auto-Backup** (with `AES-256 ON` / `OFF` pill, `Switch`, and clickable `🕒 HH:MM AM/PM (Change)` emerald pill), a tinted emerald `ForgeCard` for **`koorvaal.json` Vault** (file size + encryption status, AES-256 `Switch`, full-width emerald `Update/Export` button, and 50/50 `Restore` + red-bordered `Delete File` buttons), inline red confirmation card for delete, secondary `Save Timestamped .kvbak` button, and 50/50 SAF buttons.
   - **UX:** Inline feedback banner confirms exact counts of blocks, tasks, activities, and sessions exported/restored; destructive delete uses an inline two-button confirmation box rather than a jarring nested modal.

### Test Checklist
- [ ] **5-Step Guided New-User Setup (Clean Install):** Complete **Welcome Setup (1/5 – 5/5)**:
  - [ ] **Step 1 (Name):** Enter your name first and verify local-privacy banner.
  - [ ] **Step 2 (Profession, Work & Goal):** Pick your profession, what you're currently working on, and your goal with KoorVaal.
  - [ ] **Step 3 (Guided Hand Settings):** Follow the animated pointing hand and tap-by-tap instructions to turn ON **Notifications**, **Usage Access**, **Display Over Other Apps**, and **Battery Unrestricted** (auto-refreshes `ON` on return).
  - [ ] **Step 4 (Top Distraction Block):** Review your most-used apps today and select 1+ distracting app to block for 2 minutes.
  - [ ] **Step 5 (First 2m Win & Reward):** Tap **Create 2m Block & Start Focus →**, complete the 2-minute session, and confirm you receive your first reward celebration.
- [ ] **Existing-User Feature Guide Tour (Tested at least twice per release):** Tap the Guide icon on Home (or update from a prior version) and walk through `FeatureGuideTourDialog` (Home/Notes, Schedule/Weekly Grid, Shield/Allowlist, `koorvaal.json` Vault).
- [ ] **Profile Name & Role Everywhere:** Confirm your entered name (NOT `"Friend"`) appears on Home (`Welcome, <Name>`), Reminders, App-Block pop-ups, Session Completion, and Share Cards — highlighted in bold vibrant color.
- [ ] **Scheduled Auto-Backup Time & `.kvbak`:** Tap your name on Home → toggle **Daily Auto-Backup (AES-256)**, tap **Scheduled Backup Time** to pick a custom `HH:mm` time, and tap **Save Timestamped .kvbak** to `Downloads/KoorVaal/`.
- [ ] **`koorvaal.json` Smart Vault (Overwrite, Encrypt, Restore, Delete):**
  - [ ] Toggle **Encrypt koorvaal.json (AES-256)** ON/OFF and tap **Export / Update koorvaal.json** → confirm it writes to `Downloads/KoorVaal/koorvaal.json` and updates that same file in place (no `(1)` duplicates) when `koorvaal.json` already exists.
  - [ ] Tap **Restore** on the `koorvaal.json` card (or **Import Any File** for `.kvbak`/`.json`) and confirm Time Blocks, Tasks, Activities, Sessions, and Name restore without duplicates.
  - [ ] Tap **Delete File** → confirm dialog deletes `Downloads/KoorVaal/koorvaal.json` and refreshes status.

---

## 3. Home Screen, Streak Vault, Daily Notes & Widgets

### Feature Inventory & UI/UX Spec

1. **Home Header & Action Buttons (`HomeScreen`)**
   - **What it does:** Displays personalized greeting (`Welcome, <Name>`), `"Local-First Digital Sanctuary"` tagline, tappable **Streak Pill** (opens Streak & Focus Vault), **Share Focus Report** button (opens `Koorgers Studio`), and **Focus Guide** button (opens `FeatureGuideTourDialog` or `ForgeBotGuideDialog`).
   - **How it looks:** Top row with editable name + subtle `Edit` icon, emerald-tinted rounded pill (`Emerald500` 14% fill, 38% border) containing mini `GlowingGreenFlameBadge` (`18.dp`) + `"Xd Streak • Best Yd"`, and two `44.dp` circular `primaryContainer` icon buttons (`Share` and `School`).
   - **UX:** Tapping name/subtitle opens Profile & Backup Vault; tapping Streak Pill opens Streak Vault.

2. **Emotional Streak & Accountability Card + 7-Day Window**
   - **What it does:** Tracks streak days earned strictly via **15m+ Deep Focus Time Blocks** or **15m+ logged Activities** (quick <15m test sessions do not increment streak). Surfaces a 7-day weekly completion strip (`M T W T F S S`) and an accountability banner when blocks were skipped in the past 7 days.
   - **How it looks:** `ForgeCard` with animated streak counter (`animateIntAsState`, 850ms), `GlowingGreenFlameBadge(46.dp)`, tier title (`EMERALD SPARK`, `TWIN BLAZE`, `VERDANT MASTERY`, `CENTURY CROWN`, `ETERNAL VANGUARD`), pill `"Xd • Best Yd"`, gradient progress bar to next milestone, 7 circular `30.dp` day badges (`Amber500` fill with `🔥` when completed, `primaryContainer` when Today), and optional `errorContainer` banner `"⚠️ N skipped block(s) this week | Recover Now →"` (or `"Start a Recovery Block Now"` button at day 0).
   - **UX:** Tapping anywhere on the card opens the Streak Vault; tapping `"Recover Now →"` jumps directly to `TimerScreen`.

3. **Hero Today's Focus Card**
   - **What it does:** Summarizes today's logged Deep Work vs Shallow Work minutes and session count, with a primary CTA to start a focus session.
   - **How it looks:** `ForgeGradientCard` (`Emerald700 -> Emerald600 -> Slate850`, `24.dp` radius, `6.dp` shadow) with `"TODAY'S FOCUS"` uppercase label, `"X session(s)"` translucent white pill, bold `38.sp` Deep Work duration on left + Total Focus on right, dual-segment horizontal progress bar (`Emerald100` for Deep + `Amber500` for Shallow with `2.dp` gap), legend dots, and a crisp white `50.dp` `"Start Focus Session →"` button with `Emerald700` text.
   - **UX:** Spring-animated segment ratios (`deepSegmentRatio`, `shallowSegmentRatio`); single-tap navigation to Timer.

4. **Active / Next Schedule Block Card & Streak Showcase Card**
   - **What it does:** Shows currently running or upcoming scheduled Time Block (category emoji, name, time range, purpose, tasks) and a quick-share Streak Showcase card.
   - **How it looks:** `ForgeCard` tinted with the active block's `BlockType.colorToken` (`NOW: <Category>` + `⏭ NEXT: <Block>`) and a dedicated `StreakShowcaseCard` with `50.dp` `GlowingGreenFlameBadge` + `"Share"` `OutlinedButton`.
   - **UX:** Tapping Active Block card jumps to `Schedule`; tapping Streak Showcase opens `Koorgers Studio`.

5. **Quick Protection Cards (`App Shield` & `Web & DNS`)**
   - **What it does:** Displays live App Shield status (`RELAXED` / `STRICT` / `OFF`, guarded app count) and DNS VPN status (`ON` / `OFF`, blocked sites today) side by side.
   - **How it looks:** Two equal-width (`weight(1f)`) `ForgeCard` tiles (`12.dp` spacing) with top icon + `ForgeStatusPill`, bold title, and muted subtitle. Border glows `Emerald500` when active.
   - **UX:** Taps route straight to `Shield` or `ProtectionScreen`.

6. **Interactive 7-Day Deep Focus Chart (`SevenDayFocusChartCard`)**
   - **What it does:** Displays stacked daily Deep (`Emerald500`) + Shallow (`Amber500`) focus bars across the last 7 days with weekly deep total.
   - **How it looks:** `ForgeCard` (`22.dp` radius) with `"7-DAY DEEP FOCUS"` header, right-aligned weekly deep work pill, `124.dp` bar chart with `20.dp` rounded pill tracks (`surfaceVariant`), and a bottom detail summary strip (`"<Day> • <Date> | Xm deep focus"`).
   - **UX:** Tapping any day column highlights it (`primaryContainer` 55%) with spring-animated bar heights and updates the bottom detail readout.

7. **Today's Screen Time Summary Card**
   - **What it does:** Shows today's total device screen time and most-used app from `UsageStats`.
   - **How it looks:** `ForgeCard` with `40.dp` `primaryContainer` icon box (`PhoneAndroid`), title + `"Most used: <App>"`, and right-aligned bold `titleLarge` duration in `primary`.
   - **UX:** Refreshes on `ON_RESUME`; tapping opens Shield.

8. **Daily Notes & Ideas (`DailyNotesStorage`)**
   - **What it does:** Captures tagged quick notes (`Win`, `Idea`, `Reflection`, `Reminder`) saved locally and included in `.kvbak` and `koorvaal.json` backups.
   - **How it looks:** `ForgeCard` with `"+ Add Note"` `OutlinedButton`, displaying up to 4 recent notes as `surfaceVariant` rounded rows (`12.dp` radius) with timestamp in `Emerald500` and `✕` delete button. The **Add Daily Note** modal uses `ForgeDialogContainer` with `ForgeActionPill` tag chips + 3–6 line `OutlinedTextField`.
   - **UX:** Clean modal padding; instant list update on save or delete.

9. **Glassmorphic Widgets & Quick Tap Card + Widgets Studio (`WidgetsStudioDialog`) + Android Home Screen Widgets**
   - **What it does:** Lets users increment habit/activity counts (`+1` or `+15m`) directly from Home, inside the Widgets Studio modal, or from pinned Android Home Screen Widgets (`KoorVaal Focus & Streak` & `KoorVaal Quick Studio`). Also triggers 1-tap `▶ Start 25m Focus` and deep-links to `+ Time Block`, `+ Add Task`, `+ Log Activity`.
   - **How it looks:** Deep frosted emerald glass card (`#0A241C -> #103A2D -> #081B15` linear gradient, `Emerald500` border) with `"WIDGETS & QUICK TAP"` header, `"Open Studio →"` pill, and horizontal scrollable activity quick-tap chips (`+1 <Name> (3/5)` or `+15m <Name>`). The **Widgets Studio** dialog (`#071A14` dark emerald glass container, `28.dp` radius) previews both home-screen widgets live and offers `"Pin Focus & Streak Widget"` / `"Pin Quick Studio Widget"` buttons (`AppWidgetManager.requestPinAppWidget`). Native Android XML widgets use `widget_bg_emerald.xml` (`#D908221A -> #CC0E382A -> #D9061711` with top glass sheen and `#9934D399` stroke) and `widget_chip_emerald.xml`.
   - **UX:** Single tap increments Room DB `ActivityLogEntity` + updates widget cache immediately with toast confirmation on home screen.

10. **Streak & Focus Vault (`StreakAndFocusBadgesDialog`)**
    - **What it does:** Showcases all 10 Streak Levels (`1d` to `1,000d`) with custom Canvas `GlowingGreenFlameBadge` tiers, explains the 15m+ effort rule and reset-to-Day-0 penalty, and displays 8 Real Focus Hour Badges (`5h` to `10,000h`) with custom geometric `FocusHourBadgeEmblem` (Hexagon for 5–25h, Shield for 50–100h, 8-point Star for 1,000–10,000h).
    - **How it looks:** Full-width scrollable modal (`26.dp` radius) with top flame badge + level readout, highlighted rules callout (`Emerald500` bold spans + `error` bold reset warning), 10 stacked level rows (`UNLOCKED` vs `Nd` pill), and a 2-column grid of Focus Hour Badge cards with mini progress bars.
    - **UX:** All badges are revealed upfront to motivate progression; `"Keep Grinding"` closes modal.

11. **Today's Sessions List (`TodaySessionItem`)**
    - **What it does:** Lists today's completed focus sessions (or displays a Cal Newport *Deep Work* quote card when empty).
    - **How it looks:** `16.dp` `ForgeCard` rows with color-coded category pill (`DEEP WORK` emerald, `SHALLOW WORK` amber, `BREAK` sky blue), start time, subject, topic, duration (`Xm`), and amber star rating (`X/5`).

### Test Checklist
- [ ] **15m+ Effort Streak Rule:** Confirm quick 1-minute or 10-second test sessions do **not** increment the streak; completing a **15m+ Deep Focus Time Block** or **15m+ logged Activity** earns a streak day.
- [ ] **Glowing Emerald Flame & Tap-to-Open Vault:** Tap the Emerald Streak pill or Streak Card to open the **Streak & Focus Vault**, verifying all 5 revealed Streak Level flame badges (`1d, 7d, 30d, 100d, 365d`), break-penalty highlight, and **Real Focus Hour Badges** (`5h, 10h, 25h, 50h, 70h, 100h, 1,000h, 10,000h`).
- [ ] **7-Day Weekly Streak Window (`M T W T F S S`):** Today's day is highlighted; completed days glow in emerald green.
- [ ] **Glassmorphic Widgets & Simple-Tap Activity Counts:**
  - [ ] On Home, tap the **Widgets & Quick Tap** glassmorphic card (or open **Widgets Studio**) and tap `+1` / `+15m` on activities to verify live count increments.
  - [ ] Pin **KoorVaal Focus & Streak** and **KoorVaal Quick Studio** widgets to your Android home screen; verify frosted-emerald glassmorphism, live activity count (`+1 Name (3/5)` or `+15m Name`), and deep-link buttons work.
- [ ] **Accountability Banner:** When blocks were skipped in the last 7 days, Home shows `⚠️ N skipped block(s) this week` with **Recover Now →**.
- [ ] **Daily Notes & Improved Add Note Pop-Up:** On Home, tap **+ Add Note** → pick a tag (`Win`, `Idea`, `Reflection`, `Reminder`), enter a note with clean padding, save, and verify it persists and exports in `.kvbak` / `koorvaal.json`.
- [ ] **Light & Dark Mode:** Toggle system Light/Dark mode and verify crisp borders, padding, text fit, and contrast across Home, Schedule, Timer, Shield, and History.

---

## 4. Focus Timer & Multi-Cycle Pomodoro

### Feature Inventory & UI/UX Spec

1. **Circular Countdown Ring & Active Session Header (`TimerScreen`)**
   - **What it does:** Runs foreground `TimerService` countdown down to exact seconds, tracking elapsed/remaining time, Pomodoro focus/break cycle state, and start/end wall-clock timestamps.
   - **How it looks:** Centered `240.dp` circular Canvas ring (`14.dp` round-cap stroke) over `surfaceVariant` track. Ring color dynamically switches: `Emerald500` (Deep Focus), `Amber500` (Shallow Work), `Sky #38BDF8` (Break phase). Center displays `46.sp` tabular-numeral (`tnum`) `HH:MM:SS` / `MM:SS` countdown + status pill (`DEEP FOCUS`, `BREAK • <NAME>`, `PAUSED`, or `<DURATION> GOAL`). When active, the top header shows the actual block/subject name, a `Focus 1/4` or `Break 1/3` pill, `"Started: HH:mm • Ends: HH:mm"`, and topic.
   - **UX:** Smooth `animateFloatAsState` sweep angle; controls swap cleanly between full-width `56.dp` `"Begin Focus Session"` button (idle) and `56.dp` circular Stop (`Rose500`/`Rose600`) + `72.dp` Pause/Resume (`Amber500` / `Emerald600`) buttons (active).

2. **Session Configuration & Alert Style Card**
   - **What it does:** Configures Subject/Discipline, Topic/Goal, and Completion & Reminder Alert sound (`Default Sound`, `Custom Music` audio picker via `OpenDocument`, `Vibration`).
   - **How it looks:** `20.dp` rounded `Card` with `"SESSION CONFIGURATION"` uppercase primary label, two `12.dp` `OutlinedTextField`s, and a `FlowRow` of 3 `FilterChip` alert options.

3. **Wheel & Typed Time Picker (`TimerWheelPicker` & `ManualTimeInputRow`) + Mode Glass Cards**
   - **What it does:** Sets custom Hours (`0..12`), Minutes (`0..59`), and Seconds (`0..59`, including seconds-only like `10s`) via either an Android Clock-style 3-column snap-fling scroll wheel or numeric text boxes. Provides 4 interactive `FocusTypeGlassCard` presets (`Deep Focus` 25m, `Shallow Focus` 15m, `Deep Breaks` 5m, `Short Break` 30s) and quick duration chips (`30s, 2m, 5m, 15m, 25m, 50m`).
   - **How it looks:** `Wheel` / `Type` toggle chips above a 3-column `HRS : MIN : SEC` picker with primary-tinted center selection dividers, or 3 balanced `OutlinedTextField` boxes. Below sits a 2×2 grid of frosted `FocusTypeGlassCard`s (`18.dp` radius, animated press scale `0.95f`, glowing top-right checkmark badge when selected, `38.dp` icon tile).
   - **UX:** Nested scroll connection prevents parent `LazyColumn` from stealing vertical wheel drags; tapping any wheel item smoothly animates it to center.

4. **Multi-Cycle Focus + Break Intervals (Pomodoro)**
   - **What it does:** Alternates Focus sessions (`1..12`) and Breaks (`0..12`) using presets (`Single`, `15m + 2m`, `25m + 5m`, `45m + 10m`, `50m + 10m`) or custom stepper counts. Logs only focus duration (not break minutes) upon final completion.
   - **How it looks:** `FlowRow` of interval `FilterChip`s; when multi-cycle is active, two side-by-side `surfaceVariant` stepper cards display `Focus Sessions (- N +)` and `Breaks (- N +)`.
   - **UX:** Break cycles automatically transition with Sky Blue ring and never masquerade as Deep Focus; finishing the final focus cycle opens `TimerCompletionFullScreen`.

5. **Pending Saved-for-Later Journeys**
   - **What it does:** Preserves sessions dismissed with **Save Later** as tappable banners on the idle Timer screen so users can rate/reflect and save them later without losing data.
   - **How it looks:** `16.dp` `primaryContainer` cards showing `"Saved for Later • Xm <Subject>"` and an `EditNote` icon.

6. **Session Completion & Partial Journey Celebration (`TimerCompletionFullScreen` & `TimerCompletionActivity`)**
   - **What it does:** Appears on timer completion (from in-app or background via `TimerCompletionActivity`) or when stopping an active timer early (`Partial Journey`). Records Journey State (`Completed`, `In Progress`, `Paused`, `Needs Review`), Next Step chips, 1–5 star rating, reflection quick-tags (`Deep flow`, `Zero distractions`, `Milestone hit`) + custom note, and offers **Record & Save Journey**, **Save Later**, or **Discard**.
   - **How it looks:** Full-screen gradient backdrop (`Emerald500` or `Amber500` 22% top glow into `background`) with `76.dp` circular trophy (`EmojiEvents`), bold `"Focus Complete!"` / `"Partial Journey"` title, personalized completion message with bold username highlight, duration pill, **Duolingo-style Bouncing Streak Card** (spring-bounced `76.dp` `GlowingGreenFlameBadge`, animated streak counter, milestone badge pill, progress bar, and `M T W T F S S` flame row), three frosted glassmorphic cards (Journey State, Interactive 5-Star Rating with dynamic label, Reflection Note), and bottom CTA stack (`54.dp` emerald primary button + 50/50 `Save Later` / rose `Discard` outlined buttons).
   - **UX:** Opening triggers configured completion sound/vibration (`playCompletionAlert`); tapping outside defaults safely to `Save Later` so focus logs aren't accidentally lost.

### Test Checklist
- [ ] **Scroll Wheel & Typed Input:** Set custom hours, minutes, and **seconds alone** (e.g., `10s`) via Wheel or Type mode; verify countdown runs and completes accurately.
- [ ] **Focus + Break Intervals (Pomodoro):**
  - [ ] Select a preset (e.g., `25m + 5m` or `15m + 2m`).
  - [ ] Customize **Focus Sessions** (`1..12`) and **Breaks** (`0..12`).
  - [ ] Start timer and verify UI keeps the actual time-block name (`Subject`) while showing `Focus 1/4` pill and `Started: HH:mm • Ends: HH:mm`.
  - [ ] Auto-transition to break shows Sky Blue ring (`BREAK • <NAME>`) and `Break 1/3` pill (never labeled as Deep Focus), then auto-transitions to `Focus 2/4`.
  - [ ] Confirm final completion screen launches after the final focus session and logs focus-only duration without duplicating hours.
- [ ] **Custom Sound / Vibration:** Test Default Sound, Custom Music picker, and Vibration-only alert modes.
- [ ] **Duolingo-Style Completion Celebration:** After finishing a session, confirm the bouncing `🔥` streak card, animated streak count, and `M T W T F S S` weekly window appear, plus your bold personalized completion message.
- [ ] **Save Now / Save Later / Discard:** Verify saving logs the session to History and updates Today's Focus minutes & Streak.

---

## 5. Schedule: Time Blocks, Tasks & Activities

### Feature Inventory & UI/UX Spec

1. **Schedule Hub (`CalendarScreen`)**
   - **What it does:** Unified planner split by a 3-way segmented control (`Calendar` | `Tasks` | `Activities`) and a persistent `FloatingActionButton(+)` that defaults to the active section's creation type. Under `Calendar`, top-bar `FilterChip`s toggle between `Week`, `Day`, and `Month` views.
   - **How it looks:** Clean `TopAppBar("Schedule")` with right-aligned `Week / Day / Month` chips, rounded segmented pill bar (`surfaceVariant` container, `Emerald600` active pill with white bold text), and full-height content area.

2. **Weekly 24-Hour Timeline Grid (`WeeklyCalendarView`)**
   - **What it does:** Plots all recurring and date-specific blocks across `Mon..Sun` for the full 24 hours (`00:00–23:59`), auto-scrolling to 7 AM on open. Handles single blocks, 2-way splits, and 3–10+ concurrent overlapping blocks cleanly via clustering (`OverlapCluster`).
   - **How it looks:** Sticky `Mon..Sun` header (`primary` pill for Today), `48.dp` left hour axis, alternating subtle hour bands (`onSurface` 2.5% alpha), `Rose500` current-time dot + line across Today's column, and color-coded block bars (`BlockType.colorToken`). 1 block = 100% column width with emoji + title + time; 2 blocks = 50/50 split; 3+ blocks = 56% primary lane + 44% emerald-bordered `"+N"` overflow pill. Tapping `"+N"` opens an `AlertDialog` listing all concurrent blocks with `LIVE` badge.
   - **UX:** Full scroll down to 11 PM / 12 AM with zero bottom dead space; tapping any empty hour slot opens `BlockEditorScreen` pre-filled with that day and start hour; tapping a day header jumps to `DayDetailView`.

3. **Day Detail View (`DayDetailView`)**
   - **What it does:** Shows a 7-day strip and full cards for all blocks on the chosen day, including live `ACTIVE NOW` status, `Start Xm Timer` button during active blocks, explicit `Not started yet` vs `▶ Started` indicator, attendance status badges (`✓ Completed`, `◐ Partial`, `✕ Skipped`), mandatory Skip Reason dialog (`Rescheduled to later`, `Health / Emergency`, `Completed earlier`, or ≥5-char custom reason), inline clickable attached Tasks, and resolved Policy Badges (`Shield`, `DNS Distraction`, `DND`, `Timer Prompt`).
   - **How it looks:** 7 equal-width day chips (`primary` selected, `primaryContainer` today), followed by block `ForgeCard`s tinted with `type.colorToken` (14% alpha when active, 8% otherwise), status pills, enable/disable `Switch`, inline task chips, and policy tag badges.
   - **UX:** Skipping requires choosing or typing a valid reason (≥5 chars) and updates Monthly calendar + Accountability reports; tapping `"Skipped (...)"` restores the block.

4. **Monthly Calendar View (`MonthlyCalendarView`)**
   - **What it does:** Full month grid with prev/next month navigation and `"Today"` reset button. Filters blocks by `specificDate` and creation date (newly created recurring blocks do not retroactively clutter past dates). Shows colored block dots, `⏭` / red dots for skipped blocks/days, whole-day skip toggle, and selected-day agenda list below.
   - **How it looks:** 7-column day grid (`42.dp` cells, `10.dp` radius) with `primary` border/circle on Today, `primaryContainer` fill on selected day, up to 3 color-coded `6.dp` dots (or `+` overflow / red `⏭` indicator), horizontal divider, agenda header with `Skip Day` chip + `+ Add`, and compact block cards with left `4.dp` color bar + quick `Skip` chip.

5. **2-Page Time Block, Task & Activity Creator/Editor (`BlockEditorScreen`)**
   - **What it does:** Creates or edits Time Blocks, Tasks, and Activities in one unified screen (switching kind via segmented bar when creating; locked to `"Edit Time Block"` / `"Edit Task"` / `"Edit Activity"` when editing). Blocks editing/deleting a currently running STRICT block while still permitting creating new blocks/tasks/activities or skipping other days.
   - **Time Block Form (2 Pages):**
     - *Page 1 (Basics & Category):* Title, Place, Focus Type (`Deep Focus`, `Shallow Focus`, `Deep Breaks`, `Short Break`), Category grid (built-in `BlockType` + custom categories with emoji — long-press to edit/delete), inline Tasks input + existing open Task chips (`+ <task>`), and linked Activities chips.
     - *Page 2 (Time & Policy):* Repeat presets (`Today only`, `Pick date`, `Every day`, `Weekdays`, `Weekends`, `M T W T F S S`), Start/End `TimePickerDialog` (supports overnight wrap past midnight) + quick duration chips (`+30m, +1h, +2h, +8h`), Pomodoro Focus/Break intervals (`Single`, `25m / 5m`, `50m / 10m`, `15m / 2m`, `Custom` + frequent break popup & completion alert style), `Allow overlapping time blocks` toggle, expandable `More` (count toward activities, `BlockSpecificAppsPicker` with category filters, `ReminderPickerRow` with Full-Screen vs Notification-Only, Auto-Start Strict mode, Custom Reminder Message builder with `{name}/{streak}/{task}` tokens, custom ringtone/vibration), and expandable **Advanced Policy** (Shield override `OFF/RELAXED/STRICT`, `DNS Filter (Local VPN)` override with live VPN status card + `"Turn ON VPN"` button + Allowlist guidance, `Auto-Start Timer`, `Silence Notifications (DND)`).
   - **Task Form & List (`TasksListView`):**
     - Captures single or multi-add (`+` icon) objectives, optional Place, Due Date (`Inbox`, `Today`, `Tomorrow`, `Pick date`), expandable `More` (focus type, link to block/activities, block apps, reminder, schedule as Time Block).
     - List separates `"Today & Upcoming"` and `"Inbox"`, showing `Overdue`, `Due Today`, and `Due <date>` pills. Ticking a task opens `TaskCompletionDialog` (progress note, status `DONE / IN_PROGRESS / BLOCKED / DROPPED`, optional follow-up Inbox task). Deleting prompts `Yes, Keep` / `No` / `Cancel` for completion history.
   - **Activity Form & List (`ActivitiesListView`):**
     - Captures single/multi-add activities, Focus Type, Place with quick chips (`Study Desk`, `Home`, `Gym`, `Library`, `Outside`), Goal cadence (`Daily`, `Weekly`, `Monthly`, `Skip goal`, `Bad Activity (Zero Done)`), Times/Custom units (`times`, `pages`, `chapters`, `topics`, `meters`, `litres`, or custom text) vs Minutes (`+15` stepper), app blocking, reminder, and optional Time Block schedule.
     - List displays a summary banner (`X not started · Y in progress · Z goal hit`), neutral Day-1 UX (`"Ready for your first step"` + `Start Now` instead of false missed warnings), multi-day `"Yesterday: X / Y ✓ Hit or • Missed"`, progress bar, and **Weekly/Monthly Review** next-goal suggestion cards (`Keep`, `Try <up>`, `Lower <down>`, `Dismiss`) when a goal is hit.
   - **Bad Activities Private Vault (Biometric / PIN Locked):**
     - `AVOID_ZERO` activities can be locked behind `BiometricPrompt` (`BIOMETRIC_STRONG` or `DEVICE_CREDENTIAL`) in `Bad Activities Vault`. Shows clean day streak (`0 Slips Today • Pattern Breaking ✓`), `Break Craving` identity-shift/breathing dialog, and `Log Slip (+1)`.

6. **Post-Block Attendance & Morning Sleep Quality Dialogs**
   - **What it does:** `EventAttendanceDialog` prompts completion rating (`✓ Completed`, `◐ Partial`, `✕ Skipped` + work note). `SleepCompletionDialog` prompts after overnight Sleep blocks end (never prematurely before wake time) to confirm Asleep/Awake times, compute sleep duration, rate **1★–5★ Sleep Quality** (`Poor` to `Deep Rest`), and add a sleep note.

### Test Checklist
#### 5A. Time Blocks
- [ ] **Create & Edit Headers:** New block shows **New Time Block**; editing shows **Edit Time Block**.
- [ ] **Categories & Custom Categories:** Select Deep, Shallow, Break, Short Break, Sleep, or create a Custom Category with emoji; long-press custom category to edit/delete.
- [ ] **Overlap Toggle:** Confirm overlapping blocks are blocked by default, and allowed when **Allow overlapping time blocks** is toggled ON.
- [ ] **Specific-Date & Today-Only Blocks:** Create a block for a specific date (`yyyy-MM-dd`) and confirm it appears **only** on that exact date in Day & Monthly views.
- [ ] **Creation-Date Filtering:** Confirm a newly created recurring block does **not** appear on past dates in the Monthly calendar before its creation date.
- [ ] **Existing Tasks in Block:** On Time Block page 1, tap existing open Task chips (`+ <task>`) to attach them to the block.
- [ ] **Optional Place Field:** Enter a Place (e.g., `Study Desk`) on Time Block, Task, and Activity.
- [ ] **Pomodoro on Time Block:** Set `25m / 5m` on a Time Block, start timer from the block, and confirm it runs 25m focus + break cycles (and auto-stops when the block ends).
- [ ] **Advanced Policy (DNS Filter VPN & Allowlist Preview):** In Time Block → **Advanced Policy**, toggle **DNS Filter (Local VPN)**, test **Turn ON VPN**, and verify the blocked apps/sites + Allowlist guidance card displays clearly.
- [ ] **Strict Running Block Rule:** While a Strict Time Block is actively running, confirm you **cannot** edit/delete that running block itself, but you **can** create new blocks (even overlapping), tasks, activities, or skip other days.

#### 5B. Block Start, Status & Skip Accountability
- [ ] **Explicit Start Tracking:** Active block shows `Not started yet` until `Start Timer` or Reminder `Start Now` is tapped, then flips to `▶ Started`.
- [ ] **Status Badges:** Day detail view shows `✓ Completed`, `◐ Partial`, `✕ Skipped`, or `⏭ Skipped: <reason>`.
- [ ] **Mandatory Skip Reason:** Tapping **Skip Today** opens the reason dialog (`Rescheduled to later`, `Health / Emergency`, `Completed earlier`, or custom ≥ 5 chars).
- [ ] **Monthly Skip View & Legacy Preservation:** Monthly calendar cells show `⏭` / red dots for skipped days/blocks and preserve any previously skipped dates.

#### 5C. Tasks
- [ ] **Create, Edit & Delete:** Creating shows **New Task**; editing shows **Edit Task**.
- [ ] **Due Date Badges:** Overdue, Due Today, and Upcoming due-date pills display clearly.
- [ ] **Delete Confirmation (YES/NO):** Deleting asks *"Do you want to keep the completion status & history?"* with **Yes, Keep**, **No**, and **Cancel**.

#### 5D. Activities
- [ ] **Create, Edit & Delete:** Editing shows **Edit Activity**.
- [ ] **Place & One-Tap Units:** Test quick place chips (`Study Desk`, `Gym`, etc.) and one-tap units (`times`, `pages`, `chapters`, `topics`, `meters`, `litres`, `min`).
- [ ] **Day-1 UX & Yesterday View:** Newly created daily activity shows *"Ready for your first step"* + **Start Now** (no false `"Yesterday: Missed"` on Day 1); multi-day daily activity shows Yesterday's status.
- [ ] **Daily / Weekly / Monthly Goals & Reviews:** Hit a goal and verify the **Weekly Review / Monthly Review** next-goal card appears.
- [ ] **Delete Confirmation (YES/NO):** Deleting asks whether to keep past status & logs (**Yes, Keep** / **No**).

---

## 6. Reminders, Exact Timing & Full-Screen Pop-Ups

### Feature Inventory & UI/UX Spec

1. **Exact-Second Alarm Engine & Full-Screen Popup (`ReminderPopupActivity`)**
   - **What it does:** Schedules exact alarms (`AlarmManager` exact timing) for Time Blocks, Tasks, and Activities with either **Full-Screen** delivery or **Notification-Only** delivery, optional **Auto-Start Timer** (Strict mode), looping alarm/custom ringtone/vibration, and **Delay 5m (Remind Until Ready)** snooze. Overnight Sleep blocks guard against premature wake triggers and notify at wake-up time.
   - **How it looks:** Clean centered full-screen layout with `64.dp` `NotificationsActive` primary icon, uppercase kind badge (`TIME BLOCK` / `TASK` / `ACTIVITY`), bold `headlineMedium` title, personalized nudge text (`ReminderMessageFormatter.styleWithUserName` with bold primary user name), optional `"Timer auto-started (Xm)"` pill, tinted `"ACTION: Tap Start Now..."` callout box, `50.dp` full-width primary button (`"Start Now"` or `"Open Timer"`), `48.dp` `"Delay 5m (Remind Until Ready)"` `OutlinedButton`, `"Dismiss"`, and `"Choose Reminder Sound"` link.
   - **UX:** Tapping `"Start Now"` stops looping ringtone/vibration, logs explicit block start for Streak verification, starts Timer if idle, and opens `TimerScreen`. Separate custom message templates exist for Reminders vs Completion vs App-Block popups so editing one never overwrites another.

### Test Checklist
- [ ] **Exact-Second Alarm Trigger (0s Drift):** Schedule a reminder 1–2 minutes ahead (both Full-Screen and Notification-Only) and confirm it triggers at `:00` without a 1–2 minute Doze delay.
- [ ] **Delay 5m Snooze:** On `ReminderPopupActivity`, tap **Delay 5m (Remind Until Ready)** and confirm the reminder re-fires 5 minutes later.
- [ ] **Wake-Up Sleep Reminder & Guard:** Schedule an overnight Sleep block (`11:45 PM – 6:28 AM`) and confirm the Sleep Tracker does **not** pop up before 6:28 AM, and posts a wake-up notification at 6:28 AM.
- [ ] **Weekly Grid Full Scroll & Dense Overlap Layout:** Open Schedule → **Weekly** view, scroll down to `11 PM / 12 AM` (confirm no ugly bottom gap), and test both a single block (full column width) and **10 overlapping blocks** in the same hour (confirm clean primary lane + `+9` overflow badge that opens the full list on tap).
- [ ] **Notification-Only Mode:** Enable **Notification only** on a block/task and confirm it posts a notification instead of a full-screen pop-up.
- [ ] **Auto-Start Timer:** Enable **Auto-start timer** on reminder and verify timer starts automatically when reminder fires.
- [ ] **Separate Custom Templates:** Confirm editing Reminder custom message (`+ Name`, `+ Streak`, `+ Block`, `+ Skip Nudge`) does not overwrite Completion or App-Block pop-up messages.

---

## 7. App Shield, Web/Adult DNS Shield, Private Vault & Screen Time Analytics

### Feature Inventory & UI/UX Spec

1. **App Shield Master Control & Apps Tab (`BlockedAppsScreen`)**
   - **What it does:** Monitors foreground apps via `UsageEvents` (`AppBlockerService`) and enforces `OFF`, `RELAXED`, or `STRICT` blocking profiles. Categorizes installed apps (`Social`, `Games`, `Short Video`, `Other`), protects system essentials (`EXEMPT`), supports search, category filtering, distraction-only filter, and bulk `Block All (Non-Exempt)` / `Allow Filtered` actions. Weakening rules under `STRICT` mode triggers `StrictWeakeningGateDialog` (15-second safety countdown with progress bar).
   - **How it looks:** `TopAppBar("App Shield")` with `Public` (DNS Protection) and `Security` (Permissions) actions. Master `ForgeCard` header (`primaryContainer` tint + `Emerald500` border when running) showing Shield icon, `"Shield: <PROFILE>"` + `ForgeStatusPill("ACTIVE"/"PAUSED")`, check-badged `Switch`, `OFF / RELAXED / STRICT` `FilterChip` selector, `"Web & Adult Shield (DNS Filter)"` `OutlinedButton`, and conditional `errorContainer` warnings for missing permissions or active 60s emergency bypass. Below is a 4-tab `TabRow` (`Apps (N)`, `Screen Time`, `Attempts (N)`, `Bypass`). App rows (`12.dp` `Card`, tinted `errorContainer` 35% when blocked) show `42.dp` app icon, name, category badge, package name (or `"System Essential (Protected)"`), and red-tinted block `Switch` (or `EXEMPT` label).

2. **Screen Time Analytics (`ScreenTimeTrendsView` under Shield → Screen Time)**
   - **What it does:** Aggregates the last 5 days of device `UsageStats` into daily totals, Peak Day, Top App (5d), Usage by Medium (`Social`, `Video / Media`, `Productivity`, `Gaming`, `News`, `General`), and top 15 Apps Breakdown.
   - **How it looks:**
     1. **Glassmorphic Emerald Hero Card:** Deep emerald gradient (`#0A241C -> #0F382B -> #081D16`, `24.dp` radius, `Emerald500` border) with pill badge (`TODAY'S SCREEN TIME` or selected day), `34.dp` refresh icon circle, `displaySmall` white duration, and mint `"Most used: <App>"` subtitle.
     2. **Interactive 5-Day Trend Card:** `20.dp` `ForgeCard` with `"Avg X/day"` pill and 5 vertical pill-shaped gradient bars (`74.dp` max height). Tapping any day column highlights it in `Emerald500` gradient and updates the Hero Card, Usage by Medium, and Apps Breakdown to that day.
     3. **Peak Day & Top App Stat Tiles:** Side-by-side `18.dp` `ForgeCard`s — `Amber500` tinted for `PEAK DAY` and `Emerald500` tinted for `TOP APP (5D)`.
     4. **Usage by Medium Card:** Rounded (`8.dp` tall) `LinearProgressIndicator` bars color-coded by medium (`error` Social/Gaming, `Amber500` Media, `Emerald500` Productivity) with duration + percentage.
     5. **Apps Breakdown List:** `16.dp` `ForgeCard` rows with `40.dp` app icon, name, category label, percentage, formatted duration, and `5.dp` inline usage bar.

3. **Intercepted Attempts & Emergency Bypass Logs (`AttemptsLogView`, `BypassLogsList`)**
   - **What it does:** Tracks how many times blocked apps were intercepted and logs every 60-second emergency bypass timestamp.
   - **How it looks:** Empty state shows `56.dp` emerald shield circle + `"Zero Distractions Breached"`. When populated, shows `"OVERALL INTERCEPTED ATTEMPTS"` summary card + per-app attempt cards with red `N×` pills and `8.dp` error progress bars.

4. **Distraction & Site Interceptor (`BlockedAppActivity`)**
   - **What it does:** Launches full-screen over blocked apps or blocked adult/distracting browser domains (`android.net.VpnService` DNS block). Protects private rules with `FLAG_SECURE` and masks target names. For blocked domains, requires device lockscreen credential (`KeyguardManager`) before revealing the domain name. Includes a **3-second Hold-to-Confirm Emergency Bypass** (`HoldToConfirmBypassDialog`) granting 60s temporary access and logging to history.
   - **How it looks:** Vertical gradient backdrop (`background -> primaryContainer 25% -> background`), top `"SHIELD <PROFILE> • FOCUS PROTECTED"` pill, `92.dp` app icon (or `Lock` tile) with `36.dp` `error` circular lock badge, bold `"Time to Focus"`, personalized user nudge, active Timer status card (or reflection card), `54.dp` `"Focus on <task> →"` primary button, `"Return to Home Screen"`, and `"Emergency 60-second unlock"` error link. The Bypass modal features a `120.dp` circular `"PRESS & HOLD 3 SEC"` target wrapped in an animated `6.dp` `CircularProgressIndicator`.

5. **Web & Adult Shield (`ProtectionScreen`)**
   - **What it does:** Runs an on-device local DNS-over-VPN filter (`DnsVpnService`) with CleanBrowsing Adult Filter / selectable upstream resolvers, encrypted adult domain cache (`adult_dns_cache.enc`), 4 filter tiers (`Adult Content Filter`, `Aggressive Adult & Mirror Filter`, `Distracting Websites (Strict Mode)`, `Browser Bypass Guard (DoH)`), `NXDOMAIN` vs `0.0.0.0 / ::` response modes, 5-minute pause/restart (and fail-open network protection), third-party VPN coexistence guide (`adult-filter-dns.cleanbrowsing.org` copy + Private DNS Settings shortcut), custom App/Site Block pop-up message editor, live **Test a Domain** evaluator, and debug **DNS decision buffer (`WhyBlockedScreen`)** with false-positive reporting.
   - **How it looks:** `TopAppBar("Web & Adult Shield")`; hero `ForgeGradientCard` (`Emerald700 -> Teal700 -> Slate850` when ON, `surfaceVariant` when OFF) with `"ON / OFF"` `ForgeStatusPill`, blocked-today counter, and `Switch`. Includes `errorContainer` alerts for 5-min pause / fail-open / Private DNS strict mode, third-party VPN coexistence card, prominent `primaryContainer` **Custom Block & Allowlist** card, `ForgeInfoBanner` explaining active blocks & allowlist usage, `TierToggleRow` cards (showing `"Locked ON"` lock badge when Strict Mode locks Distraction sites), `FilterChip` lists, domain tester, and `"Why was this blocked? (N)"` button.

6. **Custom Block & Allowlist / Private Rules (`PrivateListScreen`) & Share Receiver (`ShareAddPrivateRuleActivity`)**
   - **What it does:** Biometric/PIN-gated vault (`BiometricPrompt` + `FLAG_SECURE` + auto-hide on background or accelerometer shake >2.3G) for managing private blocked domains (with incognito `EditText` disabling IME personalized learning & autofill), paste-and-clear clipboard import, private blocked app rules, hashed **User Allowlist** (overrides Distraction/Private blocks without bypassing Adult filters), and Discreet Settings (`Hash-only mode`, `Stealth labels` ["Custom rules"], `Discreet launcher icon` ["Focus Notes"]). Includes 10s temporary eye-icon reveal and 15s delayed weakening countdown.

### Test Checklist
- [ ] **App Blocker (`RELAXED` & `STRICT`):** Block an app (Social, Games, Short Video, or Other) and open it → confirm `BlockedAppActivity` appears with your bold personalized nudge and **Focus on \<task\> →** button.
- [ ] **3-Second Emergency Bypass:** Hold bypass button for 3 seconds and verify temporary bypass works and logs to Shield → **Bypass**.
- [ ] **Web & Adult Shield (CleanBrowsing DNS):**
  - [ ] Turn ON Web & Adult Shield and confirm VPN notification shows **KoorVaal**.
  - [ ] Visit a known adult domain or `.xxx` / adult subdomain in Chrome → confirm it is blocked, `BlockedAppActivity` appears in browser, and root domain + subdomains are cached encrypted (`adult_dns_cache.enc`) for instant local blocking.
  - [ ] Open non-browser apps (e.g., WhatsApp, YouTube) → confirm background tracker DNS blocks do **not** trigger false full-screen "Site Protected" pop-ups.
- [ ] **Custom Block & Allowlist + Blocked Summary:** On DNS Shield, confirm the **Blocked right now & Allowlist** banner clearly explains what is blocked and how to allowlist needed apps/sites; open **Custom Block & Allowlist**, authenticate, add a private blocked site / allowlist exception, and verify **Test a Domain** reflects it.
- [ ] **Other VPN Coexistence:** When another VPN is active, confirm Shield explains Android's single-VPN limit and offers **Copy DNS Host** (`adult-filter-dns.cleanbrowsing.org`) + **Private DNS Settings** shortcut.
- [ ] **Screen Time Analytics (Shield → Screen Time):** Open Shield → **Screen Time** and verify the glassmorphic emerald hero card, interactive **5-Day Trend** bar chart (tap any day), **Peak Day / Top App** tiles, **Usage by Medium** formatted durations, and **Apps Breakdown** inline usage bars.

---

## 8. Share Studio (`Koorgers Studio`) & 30s Video Trimmer

### Feature Inventory & UI/UX Spec

1. **Koorgers Studio Report Card & 30s Video Reel Exporter (`HomeScreen` → Share)**
   - **What it does:** Generates a high-resolution `1080×1350` social report card (`FocusShareCardGenerator`) or a trimmed `≤30s` video reel (`VideoTrimmer.trimAndOverlayReport`) composited with the transparent focus report overlay, optional original audio muting, and optional external audio track replacement, then opens Android Share Sheet for WhatsApp/Instagram/etc. Supports `Today` and `7 Days` timeframes, background photo with dark translucent scrim, and granular toggles (`Name`, `Time Blocks & Sessions`, `Streaks`, `Tasks`, `Activities`, `7-Day`, `Rating`) plus per-item selection chips.
   - **How it looks:** Full-screen dialog with top `Surface` header (`Close` `OutlinedButton`, `"Koorgers Studio | Cards & 30s Focus Reels"`, emerald `Share` button showing `"Exporting…"` during video render). Below is either a live `340.dp` card preview (deep navy-emerald gradient `#0B1324 -> #0F2420 -> #0F172A` with circular KoorVaal logo, `"<Name>'s Daily/Weekly Focus Report"`, glassmorphic hero focus card) OR a `460.dp` `VideoView` preview layered under the transparent report overlay and an `"ALL LOGS (N) — Scroll"` translucent black (`65%`) scrollable bottom box when >4 items are selected. Video mode reveals an `8`-thumbnail filmstrip (`54.dp` tall) overlaid with a `RangeSlider` capped at 30s, timestamp readout, and audio chips (`Mute Original Audio`, `Add External Audio`).
   - **UX:** Dragging the `RangeSlider` start handle seeks the looping `VideoView` preview live; selecting items dynamically regenerates the preview bitmap/overlay.

### Test Checklist
- [ ] **Today & 7-Day Reports:** Toggle **Today** and **7 Days**; verify Time Blocks & Sessions, Tasks, and Activities are selectable and all selected items render on the 1080×1350 card.
- [ ] **Photo Background:** Pick a photo and verify crisp scrim + text readability.
- [ ] **WhatsApp-Style 30s Video Trimmer:**
  - [ ] Pick a video > 30s → confirm filmstrip thumbnails load, `RangeSlider` caps selection at ≤ 30s, dragging start seeks preview live, and **ALL LOGS — Scroll** overlay scrolls cleanly when > 4 items exist.
  - [ ] Test **Mute Original Audio** and **Add External Audio**, export, and share via WhatsApp/Instagram.

---

## 9. History & Sleep Quality

### Feature Inventory & UI/UX Spec

1. **Session History & Multi-Period Review (`HistoryScreen`)**
   - **What it does:** Aggregates completed Focus Sessions, Attended Time Blocks, Activity Logs, and Sleep Logs across **Daily**, **Weekly**, and **Monthly** tabs. Displays 7-day skipped block accountability reasons and lets users delete individual sessions with a full-detail confirmation dialog.
   - **How it looks:** `"Session History"` `headlineMedium` header + subtitle, 3 equal-width period `FilterChip`s (`Daily | Weekly | Monthly`), emerald-bordered `ForgeCard` Review Summary (pill `"X sessions • Y blocks"`, 3 equal stat tiles for `DEEP` emerald, `SHALLOW` amber, and `SLEEP` `surfaceVariant` showing duration + `"★X.X"` average sleep quality, plus activity logs count), conditional `errorContainer` `"Accountability • N Skipped Block(s) (7d)"` card listing up to 3 recent skip dates/reasons, `primaryContainer` summary strip (`"N Sessions | X total logged"` + `"★ X.X avg"` amber pill), and `HistorySessionCard` list (`16.dp` `Card`, category badge, date/time, subject, topic, 5-star row, right-aligned duration + trash icon).
   - **UX:** Empty state displays large `64.dp` `History` icon and guidance to switch tabs or complete a session; delete confirmation (`AlertDialog` with `Rose600` button) displays exact subject, duration, and timestamp before deleting.

### Test Checklist
- [ ] **Daily / Weekly / Monthly Review:** Switch tabs and verify Deep, Shallow, Sleep, Attended Blocks, and Activity Logs totals.
- [ ] **Sleep Quality Rating:** End a Sleep block (or trigger Sleep prompt), rate **1★–5★** + optional note, save, and verify average Sleep Quality (`★ X.X`) displays in History Review.
- [ ] **Accountability & Delete Confirmation:** Verify recent skipped blocks + reasons appear in History, and deleting a session shows full details before confirming.

---

## 10. Appearance Personalization, Global Quick Add, Unified Day Timeline & Private Habit Vault

### Feature Inventory & UI/UX Spec

1. **Appearance & Effects Engine (`SanctuaryTokens.kt`, `Theme.kt`, Settings on `HomeScreen`)**
   - **What it does:** Exposes local-first personalization in Settings → **Appearance**: **Effects** (`Auto` / `Full` / `Light` / `Off`), **Theme** (`System` / `Light` / `Dark`), **Density** (`Comfortable` / `Compact`), **Haptics** (`On` / `Off`), and **Quiet Mode** (disables celebratory streaks/flames & mutes haptics). `Effects = Auto` automatically scales down on Android Battery Saver (`PowerManager.isPowerSaveMode`) or `ANIMATOR_DURATION_SCALE == 0`.
   - **How it looks:** Glass levels (`SUBTLE`, `STANDARD`, `HERO`, `OVERLAY`) across `ForgeCard`, `ForgeButton`, `ForgeChip`, `ForgeSwitch`, `ForgeTextField`, `ForgeBottomSheet`, `ForgeDialogContainer`, `ForgeTopBar`, `ForgeProgress`, and `ForgeBottomNav` with liquid pill indicator and AA contrast (`adaptiveAccentTextColor`).

2. **Global Quick Add & Consistent Navigation (`QuickAddSheet.kt`, `BottomNavBar.kt`, `NavGraph.kt`)**
   - **What it does:** Reaches every destination in ≤ 2 taps with unified `ForgeTopBar` headers, fade-through + spring tab transitions, state preservation across tabs, and a persistent Quick Add `+` sheet supporting **Task**, **Event**, **Activity**, and **Note** (`Title` + 1-tap **Save**, full fields under **More**).

3. **Everything-in-One-Place Unified Day Timeline (`DayTimelineAggregator.kt`, `UnifiedDayViewModel.kt`, `UnifiedDayTimelineView.kt`)**
   - **What it does:** Read-only timeline aggregating scheduled blocks, completed sessions, sleep logs, daily notes, skipped blocks/reasons, unscheduled Anytime tasks (checkable), and regular Anytime activities (excluding `AVOID_ZERO`). Supports date switching, week overview ribbon, filter chips (`All | Blocks | Tasks | Activities | Notes`), detail bottom sheet, swipe actions (right = Done/Start, left = Skip), and inline bottom **"Add a note"** field.
   - **Bad Habit Privacy (`PrivateHabitVaultDialog`):** `AVOID_ZERO` ("Bad Activity") habits never appear on Home, Unified Timeline, regular Activities list, widgets, or pickers. Double-tap the **Activities** segment pill or summary banner in **Schedule → Activities** to open via Biometric / PIN and track daily + all-time **Resisted** vs **Slips**.

### Test Checklist
- [ ] **Appearance Effects & Reduce-Motion:** Toggle `Effects` between **Auto / Full / Light / Off**, toggle **Dark / Light / System**, toggle **Comfortable / Compact**, toggle **Haptics**, and enable **Quiet Mode** → confirm celebratory animations & haptics pause cleanly.
- [ ] **Font Scale 1.3× & Touch Targets:** Set system font scale to `1.3×` → confirm Home, Timer, Completion, Schedule Timeline, Shield, and History render without text clipping or overlap.
- [ ] **Global Quick Add:** Tap `+` on Home/Schedule/Timer/History → create a Task, Event, Activity, and Note with title + 1 tap **Save**, and test **More** to jump into full editor.
- [ ] **Unified Day Timeline:** On Schedule → **Today**, verify summary bar (`Streak` pill without emoji), `Anytime` tasks/activities, `Now` marker, filter chips (`All..Notes`), swipe-right Done/Start, swipe-left Skip, bottom inline note box, and date strip history (read-only past days).
- [ ] **Private Habit Vault (Bad Activities):** Create an `AVOID_ZERO` habit → confirm it is absent from Home, Timeline, Activities list, pickers, and widgets; double-tap **Activities** tab/banner → unlock with Biometric/PIN, log both **Resisted (+1)** and **Log Slip (+1)**, and verify counts update and vault auto-locks on background (`ON_STOP`).
