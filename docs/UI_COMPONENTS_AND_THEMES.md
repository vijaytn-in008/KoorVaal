# KoorVaal — UI Design System, Components & Dark/Light Mode Reference

> **Purpose:** Complete inventory of KoorVaal's visual design tokens, Glass Kit (`SanctuaryTokens`), Material 3 Dark & Light color schemes, adaptive glassmorphic recipes, Canvas illustrations, typography, shapes, animations, and reusable UI components.
>
> Companion specs: [`VISUAL-LANGUAGE.md`](file:///home/vijay/Documents/Projects/KoorVaal/docs/VISUAL-LANGUAGE.md) • [`COMPLETE_TEST_CHECKLIST.md`](file:///home/vijay/Documents/Projects/KoorVaal/docs/COMPLETE_TEST_CHECKLIST.md)

---

## 1. Visual Identity & Theme Philosophy ("Sanctuary Palette")

- **Aesthetic Direction:** **Local-First Digital Sanctuary** — calm, high-contrast, slate neutrals paired with vibrant **Emerald** for Deep Focus/growth, **Amber** for Shallow Work/screen-time caution, **Sky Blue** for restorative breaks, **Indigo/Violet** for Sleep & DNS Protection, and **Rose** for Strict alerts/errors/skipped accountability.
- **Dynamic Color Disabled:** `FocusForgeTheme(dynamicColor = false)` intentionally locks Material 3 wallpaper dynamic coloring off so brand contrast, emerald identity, and glassmorphism remain consistent across all Android 12–15 devices.
- **System Adaptation:** `darkTheme: Boolean = isSystemInDarkTheme()`. Edge-to-edge enabled (`enableEdgeToEdge()`) with transparent status and navigation bars (`themes.xml`).

---

## 2. Color Tokens & Dark vs. Light Mode Mapping

### 2.1 Core Palette Tokens (`ui/theme/Color.kt`)

| Family | Token | Hex | Usage |
|---|---|---|---|
| **Slate Neutrals** | `Slate950` | `#070B14` | Dark background, Dark `onPrimary`/`onSecondary` |
| | `Slate900` | `#0F172A` | Dark `surface`, Light `onBackground`/`onSurface`/`onPrimaryContainer`/`onSecondaryContainer` |
| | `Slate850` | `#162033` | Dark `primaryContainer`, Hero gradient end, Launcher background |
| | `Slate800` | `#1E293B` | Dark `surfaceVariant` & `secondaryContainer`, Launcher inner ring |
| | `Slate700` | `#334155` | Dark `outline`, Launcher inactive track |
| | `Slate600` | `#475569` | Light `onSurfaceVariant` |
| | `Slate500` | `#64748B` | Neutral/Break block token, Day-0 Unlit Ember accent |
| | `Slate400` | `#94A3B8` | Dark `onSurfaceVariant`, Day-0 secondary |
| | `Slate200` | `#E2E8F0` | Light `outline` |
| | `Slate100` | `#F1F5F9` | Light `surfaceVariant` |
| | `Slate50` | `#F8FAFC` | Light `background`, Dark `onBackground`/`onSurface` |
| **Emerald & Teal** | `Emerald700` | `#047857` | Hero card gradient start, Light hero CTA text |
| | `Emerald600` | `#059669` | Light `primary`, Primary solid CTA buttons, Segmented active pill |
| | `Emerald500` | `#10B981` | Brand signature accent, glass borders, Timer deep ring, Streak Level 1 & 3 |
| | `Emerald400` | `#34D399` | Dark `primary`, Launcher focus arc, Widget accent text |
| | `Emerald100` | `#D1FAE5` | Light `primaryContainer`, Dark `onPrimaryContainer`, Deep Focus bar segment |
| | `Teal700` | `#0F766E` | Active DNS Shield hero gradient middle |
| | `Teal500` | `#14B8A6` | Streak Level 6 accent |
| | `Cyan500` | `#06B6D4` | Secondary cool accent |
| **Indigo / Sky** | `Indigo700` / `600` / `500` | `#4338CA` / `#4F46E5` / `#6366F1` | `BlockType.SLEEP` (`Indigo500`), Web/DNS protection tokens |
| | `Violet600` / `500` | `#7C3AED` / `#8B5CF6` | Protection accents |
| | `Sky500` | `#0EA5E9` | Break badges (`Deep Breaks`), Break Timer ring (`#38BDF8` / `#0284C7` text) |
| **Amber & Orange** | `Amber600` | `#D97706` | Light `secondary`, Shallow work text/badge |
| | `Amber500` | `#F59E0B` | Dark `secondary`, Shallow Focus bar/ring, Star ratings, Weekly `🔥` done circle |
| | `Amber100` | `#FEF3C7` | Light `secondaryContainer`, Dark `onSecondaryContainer` |
| | `Orange500` | `#F97316` | Warm accent |
| **Rose (Alert/Error)** | `Rose600` | `#E11D48` | Light `error`, Stop button icon, Discard/Delete action |
| | `Rose500` | `#F43F5E` | Dark `error`, Weekly calendar current-time indicator line & dot |

---

### 2.2 Side-by-Side Material 3 `ColorScheme` (`ui/theme/Theme.kt`)

| Material 3 Role | Dark Mode (`DarkColorScheme`) | Light Mode (`LightColorScheme`) |
|---|---|---|
| `primary` | `Emerald400` (`#34D399`) | `Emerald600` (`#059669`) |
| `onPrimary` | `Slate950` (`#070B14`) | `Color.White` (`#FFFFFF`) |
| `primaryContainer` | `Slate850` (`#162033`) | `Emerald100` (`#D1FAE5`) |
| `onPrimaryContainer` | `Emerald100` (`#D1FAE5`) | `Slate900` (`#0F172A`) |
| `secondary` | `Amber500` (`#F59E0B`) | `Amber600` (`#D97706`) |
| `onSecondary` | `Slate950` (`#070B14`) | `Color.White` (`#FFFFFF`) |
| `secondaryContainer` | `Slate800` (`#1E293B`) | `Amber100` (`#FEF3C7`) |
| `onSecondaryContainer` | `Amber100` (`#FEF3C7`) | `Slate900` (`#0F172A`) |
| `background` | `Slate950` (`#070B14`) | `Slate50` (`#F8FAFC`) |
| `onBackground` | `Slate50` (`#F8FAFC`) | `Slate900` (`#0F172A`) |
| `surface` | `Slate900` (`#0F172A`) | `Color.White` (`#FFFFFF`) |
| `onSurface` | `Slate50` (`#F8FAFC`) | `Slate900` (`#0F172A`) |
| `surfaceVariant` | `Slate800` (`#1E293B`) | `Slate100` (`#F1F5F9`) |
| `onSurfaceVariant` | `Slate400` (`#94A3B8`) | `Slate600` (`#475569`) |
| `outline` | `Slate700` (`#334155`) | `Slate200` (`#E2E8F0`) |
| `error` | `Rose500` (`#F43F5E`) | `Rose600` (`#E11D48`) |
| `onError` | `Color.White` (`#FFFFFF`) | `Color.White` (`#FFFFFF`) |
| `errorContainer` | `#3B1220` | `#FFE4E8` |
| `onErrorContainer` | `#FFD9E0` | `#7F1D32` |

### 2.3 Always-Dark Glassmorphic Surfaces (Consistent Across Light & Dark Mode)
Certain hero and showcase containers intentionally render as **deep frosted emerald glass** in **both** Light and Dark modes for brand contrast and visual depth:
- **Hero Today's Focus Card (`HomeScreen`):** `Brush.linearGradient(Emerald700, Emerald600, Slate850)` with `Color.White` text/CTA (`Emerald700` text on white button).
- **Web & Adult Shield Active Card (`ProtectionScreen`):** `Brush.linearGradient(Emerald700, Teal700, Slate850)` when VPN ON; adapts to `surfaceVariant -> surface` when OFF.
- **Widgets & Quick Tap Card (`HomeScreen`):** `Brush.linearGradient(#0A241C, #103A2D, #081B15)` with `#6EE7B7` / `#A7F3D0` / `#34D399` text and `1.1.dp` `Emerald500` (45% alpha) border.
- **Widgets Studio Dialog (`HomeScreen`):** Container `#071A14`, border `1.3.dp` `Emerald500` (55% alpha), inner preview cards `#3310B981` / `#2610B981` with `#9934D399` / `#806EE7B7` borders.
- **Screen Time Hero Card (`BlockedAppsScreen`):** `Brush.linearGradient(#0A241C, #0F382B, #081D16)`, border `1.2.dp` `Emerald500` (45% alpha).
- **Android Home Screen Widgets (`widget_bg_emerald.xml`):** Always-dark translucent emerald gradient (`#D908221A -> #CC0E382A -> #D9061711`), `24.dp` radius, `#9934D399` `1.3.dp` stroke, plus top white glass sheen (`#00FFFFFF -> #1AFFFFFF`).
- **Share Report Card (`FocusShareCardGenerator`):** `1080×1350` deep navy-emerald (`#0B1324 -> #0F2420 -> #0F172A`) with radial emerald glow (`#10B981` alpha 65).

---

## 3. Typography Scale (`ui/theme/Type.kt`)

Uses `FontFamily.Default` (Roboto / system sans-serif on Android). Tabular numerals (`fontFeatureSettings = "tnum"`) are applied to timer countdowns and wheel picker digits so numbers never jitter horizontally.

| Style | Weight | Size | Line Height | Letter Spacing | Primary Usage |
|---|---|---|---|---|---|
| `displayLarge` | Bold (`700`) | `44.sp` (Timer uses `46.sp`) | `52.sp` | `0.sp` (`1.sp` on Timer) | Main countdown clock (`tnum`) |
| `headlineMedium` | SemiBold (`600`) / Bold (`700`) | `24.sp` | `32.sp` | `0.sp` | Screen headers (`Welcome, <Name>`, `Focus Timer`, `Session History`, `Time to Focus`) |
| `titleLarge` | SemiBold (`600`) / ExtraBold (`800`) | `20.sp` | `28.sp` | `0.sp` | Section titles, dialog headers, total focus/duration numbers |
| `titleMedium` | Medium (`500`) / Bold (`700`) | `16.sp` | `24.sp` | `0.15.sp` | Card titles, primary button labels, active block titles |
| `bodyLarge` | Normal (`400`) | `16.sp` | `24.sp` | `0.5.sp` | Task row titles, active topic subtitles, reminder nudges |
| `bodyMedium` | Normal (`400`) | `14.sp` | `20.sp` | `0.25.sp` | Card body copy, subtitles, modal descriptions |
| `labelLarge` | Medium (`500`) / Bold (`700`) | `14.sp` | `20.sp` | `0.1.sp` | Uppercase card eyebrows (`TODAY'S FOCUS`), segmented tabs, primary chips |
| `labelSmall` (M3 default) | SemiBold / ExtraBold | `11.sp` | — | — | Status pills, micro badges, chart day labels |

---

## 4. Core Reusable Components (`ui/components/`)

### 4.1 `ForgeCard` & Glass Levels (`ForgeComponents.kt`, `SanctuaryTokens.kt`)
Tactile, glass-bordered card container used across Home, Timer, Completion, Schedule, Shield, Protection, Private Vault, History, and Onboarding.
- **Glass Levels (`GlassLevel`):** `SUBTLE` (list rows / timeline tiles), `STANDARD` (dashboard cards), `HERO` (1 per screen max), and `OVERLAY` (dialogs / sheets / nav).
- **Shape & Spacing (`LocalSanctuaryRadii`, `LocalSanctuarySpacing`):** Radii default to `subtle = 16.dp`, `standard = 22.dp`, `hero = 24.dp`, `overlay = 26.dp`, `pill = 999.dp`; padding adapts between `Comfortable` (`20.dp` gutter, `16.dp` card) and `Compact` (`16.dp` gutter, `12.dp` card), always keeping minimum tap targets `>= 48.dp`.
- **Translucent Layering:** Linear background gradient + diagonal specular border (`1.dp`–`1.25.dp`) + cached `1.dp` inner top-edge white highlight via `drawWithCache` (zero frame-loop allocations).
- **Interaction:** Press spring (`0.975f`) + subtle press sheen + optional haptic tick (`LocalHapticsEnabled`), snapping cleanly when `ResolvedEffects.OFF`.

### 4.2 Additional Glass Kit Primitives (`ForgeComponents.kt`)
- **`ForgeButton`:** `PRIMARY` (with optional semantic `glow` radial aura behind the button when `ResolvedEffects.FULL`) & `SECONDARY` (`OutlinedButton`), `48.dp` min height, AA-enforced colors via `adaptiveAccentFillColor` / `adaptiveAccentTextColor`, haptic tick.
- **`ForgeChip`:** `48.dp` min height pill chip with spring scale & AA contrast.
- **`ForgeSwitch`:** Emerald track switch with haptic feedback and TalkBack semantics.
- **`ForgeTextField`:** `SUBTLE` glass `OutlinedTextField` (`16.dp` subtle radius).
- **`ForgeBottomSheet` & `ForgeDialogContainer`:** `OVERLAY` glass containers with `navigationBarsPadding()` and adaptive light/dark scrim gradients.
- **`ForgeTopBar`:** Consistent screen header (`compactTitle` mode for sub-screens, single contextual action slot).
- **`ForgeProgress` & `ForgeListRow`:** Spring-animated `LinearProgressIndicator` (`gapSize = 0.dp`, `snap()` when `Effects = Off`) and `48.dp+` `SUBTLE` list rows.
- **`SanctuaryAmbientBackground`:** Cached static atmospheric Emerald & Indigo radial orbs rendered via `drawWithCache` when `ResolvedEffects.FULL` (automatically paused when off-screen and disabled on `Light`/`Off`/Battery Saver).
- **Geometry:** `RoundedCornerShape(24.dp)` (or `22.dp`), `shadowElevation = 6.dp`, `BorderStroke(1.dp, White @ 14%)`.
- **Usage:** Hero Today's Focus card (`HomeScreen`) and Web & Adult Shield Master Card (`ProtectionScreen`).

### 4.3 `ForgeStatusPill` (`ForgeComponents.kt`)
- **Geometry:** Pill (`RoundedCornerShape(50)`), `horizontal = 10.dp, vertical = 5.dp`.
- **Anatomy:** `7.dp` circular status dot + `6.dp` spacer + bold `labelSmall` text.
- **Active State (Dark & Light):** Fill `activeColor @ 15%`, border `1.dp` `activeColor @ 35%`, dot & text `activeColor` (`Emerald500` default).
- **Inactive State:** Fill `surfaceVariant`, border `outline @ 40%`, dot `onSurfaceVariant @ 50%`, text `onSurfaceVariant`.

### 4.4 `ForgeActionPill` (`ForgeComponents.kt`)
- **Geometry:** `RoundedCornerShape(999.dp)`, `padding(horizontal = 14.dp, vertical = 8.dp)`, single-line ellipsis-safe text.
- **Selected (`isPrimary = true`):** Solid `accentColor` (`Emerald500`) fill & border, `Color.White` bold label.
- **Unselected (`isPrimary = false`):** `accentColor @ 12%` fill, `accentColor @ 42%` border, `accentColor` bold label.
- **Usage:** Onboarding Step 2 chips, Daily Note tag chips (`Win`, `Idea`, `Reflection`, `Reminder`).

### 4.5 `ForgeDialogContainer` (`ForgeComponents.kt`)
- **Geometry:** Full-width custom `Dialog` (`horizontal = 18.dp, vertical = 24.dp`), `24.dp` corner radius, `surface` background, `1.2.dp` border (`accentColor @ 45%`), `12.dp` shadow elevation, scrollable `20.dp`-padded body with `14.dp` vertical spacing.
- **Anatomy:** ExtraBold `titleLarge` header + optional `bodySmall` subtitle + custom body slot + bottom `Row` of `10.dp`-spaced action buttons.

### 4.6 `ForgeInfoBanner` (`ForgeComponents.kt`)
- **Geometry:** `RoundedCornerShape(14.dp)`, `accentColor @ 11%` fill, `1.dp` `accentColor @ 38%` border, `horizontal = 14.dp, vertical = 12.dp` padding, optional `18.dp` leading icon.
- **Usage:** Local-privacy reassurance in Onboarding, Active Block/Allowlist summary in DNS Shield.

### 4.7 `ForgeSectionHeader` (`ForgeComponents.kt`)
- **Anatomy:** Bold `titleMedium` (`maxLines = 1`), optional `labelSmall` subtitle (`maxLines = 2`), optional trailing action composable.

### 4.8 `StrictWeakeningGateDialog` (`ForgeComponents.kt`)
- **Trigger:** Any rule-weakening action while `BlockingProfile.STRICT` is active.
- **Anatomy:** Standard M3 `AlertDialog` with red `Lock` icon, title `"STRICT Mode Safety Delay"`, action name, live countdown text (`15s -> 0s`), horizontal `LinearProgressIndicator`, disabled-until-ready `Confirm` button (`"Wait Xs"` -> `"Confirm"`), and `OutlinedButton("Cancel")`.

---

## 5. Custom Canvas Graphics & Gamification Badges (`GlowingGreenFlameBadge.kt`)

### 5.1 `GlowingGreenFlameBadge`
Animated infinite-pulse radial aura (`scale 0.88f <-> 1.10f` over `1400ms`) with tier-evolving Canvas geometry:
- **0d (`UNLIT EMBER`):** Dimmed slate stroke outline (`#64748B` @ 45% alpha), no radial glow.
- **1–6d (`EMERALD SPARK`):** Emerald outer flame (`#10B981` -> `#6EE7B7` -> `#047857`), luminous mint-white inner core (`#ECFDF5` -> `#6EE7B7`), plus orbiting spark dot (`#A7F3D0`).
- **7–29d (`TWIN BLAZE`):** Primary flame + secondary side flame tongue (`#6EE7B7` @ 65%).
- **30–99d (`VERDANT MASTERY`):** Adds rotated diamond crest stroke (`#2DD4BF` @ 55%) behind the flame.
- **100–364d (`CENTURY CROWN`):** Adds outer lime-emerald halo ring (`#A3E635`) and 3-point gradient crown above flame.
- **365+d (`ETERNAL VANGUARD`):** Adds 16-vertex 8-point gold starburst (`#FACC15`), double orbital rings (`#FACC15` + `#34D399`), and 5-point royal gold crown (`#FDE047 -> #F59E0B`).

### 5.2 `FocusHourBadgeEmblem`
Geometric progression badges rendered on Canvas (`38.dp`–`44.dp`) with centered bold white label (`5h`, `10h`, `25h`, `50h`, `70h`, `100h`, `1K`, `10K`):
- **5h–25h:** Hexagonal Emerald Crest.
- **50h–100h:** Pointed Shield Crest.
- **1,000h–10,000h:** 8-Point Vanguard Star.
- *Unattained state:* Hollow `#64748B` @ 45% stroke; *Earned state:* Radial glow + vertical gradient fill.

---

## 6. Navigation, Controls, Pickers & Screen-Specific Components

### 6.1 `ForgeBottomNav` / `BottomNavBar` (`ui/navigation/BottomNavBar.kt`)
- **Container:** `OVERLAY` frosted gradient bar topped by a `1.dp` divider, `navigationBarsPadding()`, `68.dp` height.
- **Tab Items (5 equal-weight tabs, ≥ 48.dp height):** `Home`, `Timer`, `Schedule`, `Shield`, `History`.
- **Liquid Active Indicator:** Shared sliding rounded pill (`999.dp` / `18.dp` capsule) driven by spring physics that stretches briefly across travel and settles behind the active icon & label, paired with a light haptic tick (snaps directly when `Effects = Off`).

### 6.2 Segmented Section Switchers (`CalendarScreen`, `BlockEditorScreen`)
- **Container:** `RoundedCornerShape(16.dp)`, `surfaceVariant @ 50%`, `1.dp` `outline @ 22%` border, `4.dp` inner padding.
- **Active Segment:** `RoundedCornerShape(12.dp)`, solid `Emerald600` (`#059669`) fill, bold `Color.White` text.
- **Inactive Segment:** Transparent fill, `onSurfaceVariant` text.

### 6.3 `FocusTypeGlassCard` (`TimerScreen.kt`)
Used in the 2×2 Timer Preset grid (`Deep Focus`, `Shallow Focus`, `Deep Breaks`, `Short Break`):
- **Dark Mode:** Linear gradient from `accentColor @ 28%` (or `surfaceVariant @ 55%`) through `surface @ 88%`; border `accentColor @ 90% -> 40%` (`1.5.dp` selected) or `outline @ 45% -> 25%` (`1.dp` unselected).
- **Light Mode:** Translucent glass sheen `accentColor @ 8–34%` -> `White @ 6–16%` -> `surface @ 20–35%`; border `White` specular highlight + `accentColor` (`18–90%`).
- **Motion:** Press scales to `0.95f`; selected scales to `1.0f` (unselected `0.97f`); icon scales to `1.12f`; top-right `22.dp` circular checkmark pops in with `scaleIn + fadeIn`.

### 6.4 `TimerWheelPicker` & `ManualTimeInputRow` (`TimerWheelPicker.kt`, `TimerScreen.kt`)
- **Wheel Mode:** 3 snap-flinging `LazyColumn` columns (`68.dp` wide, `3 × 44.dp` tall) for `HRS (0..12)`, `MIN (0..59)`, `SEC (0..59)` separated by primary `:` colons and framed by two horizontal `primary @ 28%` selection dividers. Centered digits render at `26.sp` `Bold` `onSurface` (`100%` alpha); flanking digits render at `18.sp` `Medium` `onSurfaceVariant` (`40%` alpha).
- **Type Mode:** 3 equal-width `OutlinedTextField`s (`12.dp` radius) with centered `titleMedium` bold numeric input.

### 6.5 Switches, Chips & Inputs (Dark vs. Light)
- **`FilterChip`:** Used extensively for timeframes, alert modes, categories, Pomodoro intervals, and selection filters. Default selected styling uses `primaryContainer` / `primary` (or explicit `primary` / `onPrimary` in `BlockerMasterHeader`).
- **Master Shield `Switch`:** Checked track `Emerald500`, white thumb with `Check` icon; unchecked track `surfaceVariant` with `outline` border.
- **Blocked App Row `Switch`:** Checked thumb `error`, checked track `errorContainer` (visually signals blocking/restriction); unchecked uses muted `surfaceVariant` & `outline`.
- **`PrivateDomainTextField` (`PrivateListScreen`):** Native Android `EditText` wrapped in `Surface(surface, 10.dp, 1.dp outline)` using `onSurface` / `onSurfaceVariant` ARGB colors, `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`, `IME_FLAG_NO_PERSONALIZED_LEARNING`, and `IMPORTANT_FOR_AUTOFILL_NO`.

### 6.6 Calendar Visualizations (`WeeklyCalendarView`, `MonthlyCalendarView`, `DayDetailView`)
- **Block Category Color Tokens (`BlockType.kt`):**
  - `DEEP_WORK` (`🧠 Deep Focus`): `Emerald500` (`#10B981`)
  - `SHALLOW_WORK` (`📋 Shallow Focus`): `Amber500` (`#F59E0B`)
  - `BREAK` (`☕ Deep Breaks`): `Slate500` (`#64748B`)
  - `SHORT_BREAK` (`⚡ Short Break`): `Slate500` (`#64748B`)
  - `SLEEP` (`🌙 Sleep`): `Indigo500` (`#6366F1`)
- **Weekly Grid Contrast (`WeeklyCalendarView`):** Adapts cleanly to both Light and Dark mode using `onSurface @ 14%` horizontal hour dividers, `onSurface @ 16%` vertical day borders, `onSurface @ 2.5%` alternating odd-hour zebra striping, `primary @ 4.5%` Today column tint, and a `Rose500` `2.dp` current-time line with `8.dp` leading dot. Block bars have `7.dp` radius, `Color.White` text, `1.5.dp` white border when active, and `45%` alpha when disabled. Dense 3+ overlap slots show a `surfaceVariant` `"+N"` pill with `Emerald500` border & text.
- **Monthly Grid (`MonthlyCalendarView`):** `42.dp` cells (`10.dp` radius), `surfaceVariant @ 25%` default, `primaryContainer @ 80%` selected, `1.5.dp` `primary` border + `22.dp` `primary` circle on Today, `6.dp` category dots (or `error` `⏭` icon when skipped).

### 6.7 Data Visualization Charts (`HomeScreen`, `BlockedAppsScreen`)
- **7-Day Deep Focus Chart (`HomeScreen`):** `20.dp` wide pill tracks (`78.dp` tall, `surfaceVariant @ 60%`) containing stacked `Amber500` (Shallow) and `Emerald500` (Deep) spring-animated bars, paired with a `ForgeCard(SUBTLE)` selected-day summary row.
- **5-Day Screen Time Trend (`BlockedAppsScreen`):** Unified layout matching the 7-Day Focus chart (`22.dp` wide `78.dp` tracks, `Sky500` spring-animated bars, `"daily avg"` pill, and `ForgeCard(SUBTLE)` selected-day top-app breakdown).
- **Usage by Medium & Attempts Bars:** `8.dp` (or `5.dp`) rounded `LinearProgressIndicator` (`ForgeProgress`) with `gapSize = 0.dp` and no stop indicator, color-coded by risk (`error` Social/Gaming/Attempts, `Amber500` Media, `Emerald500` Productivity).

### 6.8 Full-Screen Interceptors & Popups
- **`BlockedAppActivity`:** `SanctuaryAmbientBackground` + `ForgeCard(HERO)` shield container, `88.dp` app icon with `34.dp` `error` circular lock badge, `ForgeCard(STANDARD)`/`SUBTLE` timer status card, glowing primary CTA + `ForgeDialogContainer` 3-second hold-to-bypass modal with `ForgeProgress`.
- **`ReminderPopupActivity`:** Clean `background` surface; `64.dp` `primary` alarm icon; `primary @ 12%` action banner; `50.dp` primary `"Start Now"` button; `48.dp` outlined `"Delay 5m"` snooze button.
- **`TimerCompletionFullScreen`:** `SanctuaryAmbientBackground` + `ForgeCard(HERO)` summary card, `ForgeCard(STANDARD)` Streak card (`GlowingGreenFlameBadge(animate = true)` + `ForgeProgress` + 7-day strip — or calm `SUBTLE` single-row streak summary when `Quiet Mode` is ON), `48.dp` star rating targets with haptic ticks, `ForgeTextField` reflection + collapsible `"State & Next Step"` `ForgeChip`s, and primary glowing `"Record & Save Journey"` `ForgeButton`.

---

## 7. Quick Design Checklist for Google Stitch Prompts

When generating new or refined screens in Google Stitch for KoorVaal, apply these invariants:
1. **Default Light Surface Stack:** `#F8FAFC` canvas → `#FFFFFF` cards (`22.dp` radius, `1.2.dp` subtle emerald-slate glass border) → `#F1F5F9` recessed chips/tracks → `#059669` primary actions → `#0F172A` headings / `#475569` secondary copy.
2. **Default Dark Surface Stack:** `#070B14` canvas → `#0F172A` cards (frosted `84%` + `6%` white sheen, `1.2.dp` `Emerald500 @ 34%` border) → `#1E293B` recessed chips/tracks → `#34D399` primary highlights (`#059669` solid button fills with white text) → `#F8FAFC` headings / `#94A3B8` secondary copy.
3. **Hero Anchor:** Preserve at least one deep emerald gradient hero card (`#047857 → #059669 → #162033` or `#0A241C → #103A2D → #081B15`) per analytics/dashboard view so KoorVaal's signature "Sanctuary" depth carries consistently across both themes.
4. **Semantic Color Discipline:** Never use `Emerald` for errors/skips or `Rose` for positive habits; keep `Sky #0EA5E9` strictly for Breaks, `Indigo #6366F1` for Sleep/DNS protection, `Amber #F59E0B` for Shallow/Screen-Time caution/Stars, and `Emerald #10B981` for Deep Focus & Streaks.
