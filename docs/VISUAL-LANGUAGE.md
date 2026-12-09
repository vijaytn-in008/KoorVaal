# KoorVaal — Visual Language & Glass Kit Specification (STEP 0)

> **Scope:** Design tokens, glassmorphic levels, liquid motion, typography, haptics, Appearance settings, Glass Kit component APIs, accessibility rules, and performance rules for **KoorVaal** (`com.koorvaal.app`).  
> **Companion docs:** [`UI_COMPONENTS_AND_THEMES.md`](file:///home/vijay/Documents/Projects/KoorVaal/docs/UI_COMPONENTS_AND_THEMES.md) • [`COMPLETE_TEST_CHECKLIST.md`](file:///home/vijay/Documents/Projects/KoorVaal/docs/COMPLETE_TEST_CHECKLIST.md)

---

## 1. Sanctuary Semantic Palette (Locked)

Category semantics stay fixed across all themes and Appearance presets:

| Semantic Role | Token | Hex | Dark `on`/Contrast | Light `on`/Contrast |
|---|---|---|---|---|
| **Deep Focus / Growth** | `Emerald500` / `600` / `400` | `#10B981` / `#059669` / `#34D399` | `#34D399` on `#070B14` (10.4:1) | `#059669` button + `#FFFFFF` (4.6:1) |
| **Shallow Work / Caution** | `Amber500` / `600` | `#F59E0B` / `#D97706` | `#F59E0B` on `#0F172A` (8.1:1) | `#B45309` / `#D97706` text on `#FFFFFF` |
| **Restorative Breaks** | `Sky500` (`#0EA5E9`) | `#0EA5E9` (`#38BDF8` ring) | `#38BDF8` on `#0F172A` (8.7:1) | `#0284C7` on `#FFFFFF` (4.6:1) |
| **Sleep / DNS Sanctuary** | `Indigo500` / `600` | `#6366F1` / `#4F46E5` | `#818CF8` on `#0F172A` | `#4338CA` on `#FFFFFF` (7.9:1) |
| **Errors / Strict / Skips** | `Rose500` / `600` | `#F43F5E` / `#E11D48` | `#FB7185` / `#F43F5E` on `#0F172A` | `#E11D48` on `#FFFFFF` (4.9:1) |

- **Canvas:** Dark `Slate950` (`#070B14`), Light `Slate50` (`#F8FAFC`).
- **Base Surface:** Dark `Slate900` (`#0F172A`), Light `Color.White` (`#FFFFFF`).
- **Recessed Surface:** Dark `Slate800` (`#1E293B`), Light `Slate100` (`#F1F5F9`).

---

## 2. Spacing Grid & Density Tokens (4 dp Grid)

| Token | Comfortable (Default) | Compact | Notes |
|---|---|---|---|
| `screenPaddingHorizontal` | `20.dp` | `16.dp` | Consistent outer gutter on every screen |
| `cardPadding` | `16.dp` | `12.dp` | Internal padding for `STANDARD` / `HERO` cards |
| `listRowPaddingH` / `V` | `14.dp` / `12.dp` | `12.dp` / `10.dp` | `SUBTLE` list row padding |
| `cardGap` | `12.dp` | `8.dp` | Vertical gap between cards/rows |
| `sectionGap` | `20.dp` | `16.dp` | Gap between major sections (`20–24.dp`) |
| `minTapTarget` | `48.dp` | `48.dp` | Never below `48.dp` in either density |

### Corner Radii
- `radiusSubtle` (list rows, inputs): `16.dp`
- `radiusStandard` (cards): `22.dp`
- `radiusHero` (hero card): `24.dp`
- `radiusOverlay` (dialogs, bottom sheets): `26.dp`
- `radiusPill` (chips, pills, nav indicator): `999.dp`

---

## 3. Glass Levels (Exact Alpha Tokens for Dark & Light)

Every glass surface is built from three cheap layers:
1. **Translucent Fill** (diagonal `linearGradient` from top-left to bottom-right)
2. **Diagonal Specular Border** (`1.dp`–`1.2.dp`, brighter top-left -> softer bottom-right)
3. **Faint `1.dp` Inner Top-Edge Highlight** (white highlight inside the clipped shape)

| Glass Level | Where Used | Dark Mode Fill / Border / Inner Highlight | Light Mode Fill / Border / Inner Highlight | Real Blur? |
|---|---|---|---|---|
| **`SUBTLE`** | List rows, nested tiles, timeline items | Fill: `Slate900 @ 0.68f -> Slate800 @ 0.48f`<br>Border (`1.dp`): `White @ 0.14f -> Slate700 @ 0.40f`<br>Inner: `White @ 0.05f` | Fill: `White @ 0.86f -> Slate100 @ 0.72f`<br>Border (`1.dp`): `White @ 0.90f -> Slate200 @ 0.65f`<br>Inner: `White @ 0.60f` | **Never** |
| **`STANDARD`** | Dashboard cards, Streak card, History, Shield | Fill: `Slate900 @ 0.82f -> Slate850 @ 0.68f`<br>Border (`1.2.dp`): `accent @ 0.32f -> Slate700 @ 0.55f -> White @ 0.10f`<br>Inner: `White @ 0.08f` | Fill: `White @ 0.94f -> Slate50 @ 0.86f`<br>Border (`1.2.dp`): `accent @ 0.24f -> Slate200 @ 0.60f`<br>Inner: `White @ 0.85f` | **Never** |
| **`HERO`** | **Max 1 per screen** (Home Today's Focus, Active Shield, Timer Ring Card) | Fill: `Emerald700 @ 0.92f -> Emerald600 @ 0.86f -> Slate850 @ 0.94f`<br>Border (`1.25.dp`): `Emerald400 @ 0.45f -> White @ 0.18f`<br>Inner: `White @ 0.14f`<br>Glow: Soft radial behind CTA/`Now` | Same Sanctuary emerald-slate anchor (keeps AA white text) with reduced outer glow (`0.18f` vs `0.36f`) | Optional on API 31+ (`Effects = Full`) |
| **`OVERLAY`** | Bottom Nav Bar, Bottom Sheets, Modals/Dialogs | Fill: `Slate900 @ 0.88f -> Slate950 @ 0.92f`<br>Border (`1.2.dp`): `Emerald500 @ 0.42f -> White @ 0.14f`<br>Inner: `White @ 0.10f` | Fill: `White @ 0.92f -> Slate50 @ 0.88f`<br>Border (`1.2.dp`): `Emerald500 @ 0.30f -> Slate200 @ 0.70f`<br>Inner: `White @ 0.85f` | **Yes on API 31+** when `Effects = Full/Auto` (`16.dp` blur radius), gradient fallback otherwise |

### Backdrop Blur Strategy (GPLv3-Compatible)
- **Primary (Zero new dependencies):** Android 12+ (`Build.VERSION.SDK_INT >= 31`) native `RenderEffect.createBlurEffect` / `Modifier.blur` on dedicated overlay backdrop layers, with translucent gradient fallback on API <31 or reduced effects.
- **Optional Library Note:** `dev.chrisbanes.haze:haze` (Apache-2.0, GPLv3-compatible) can be evaluated later only with explicit owner approval; STEP 1 uses native Android 12+ `RenderEffect` + layered gradients with zero new dependencies.

---

## 4. Glow & Ambient Background Rules

- **Semantic & Rare:** Maximum **1 strong glow per screen**, reserved strictly for the **primary action** or the **"Now" / active** element.
- **Implementation:** Cached `drawWithCache` `Brush.radialGradient` behind the target element (no `shadowElevation` blur or `BlurMaskFilter` inside scrolling lists).
- **Alpha Limits:**
  - Dark Mode: peak `0.36f` -> `0.12f` -> `0.00f`
  - Light Mode: peak `0.18f` -> `0.06f` -> `0.00f`
- **Ambient Orbs (`Effects = Full` / `Auto` when capable):**
  - 2 slow-drifting low-alpha radial orbs (`Emerald500 @ 0.06f` dark / `0.04f` light; `Indigo500 @ 0.04f` dark / `0.025f` light) over `24s` `RepeatMode.Reverse`.
  - **Auto-disabled** when screen is not visible (`Lifecycle.State.STARTED` check), when `PowerManager.isPowerSaveMode` is true, when system `ANIMATOR_DURATION_SCALE == 0f`, or when `Effects = Light/Off`.

---

## 5. Liquid Motion & Haptics

| Interaction | Physics / Duration | `Effects = Off` / Reduce Motion |
|---|---|---|
| **Card / Button Press** | `scale(0.975f)` cards / `0.95f` pills via `spring(stiffness = Spring.StiffnessMediumLow)` (~16ms first-frame response) | Instant state change (`snap()`) |
| **Bottom Nav Liquid Pill** | Indicator `offset` & `width` animate with `spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)` so it stretches & settles smoothly | Instant jump |
| **Progress Rings & Bars** | `spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessLow)` gentle overshoot | Instant fill |
| **Tab / Screen Transitions** | `fadeIn(tween(200)) + fadeOut(tween(150))` (<= `250 ms`) | `0 ms` snap |
| **Haptics** | `HapticFeedbackType.TextHandleMove` (light tick) on primary CTA, tab selection, task check, and completion | **Off** when `Haptics = Off` or `Quiet Mode = On` |

---

## 6. Typography & Tabular Numerals

Keep `Type.kt` scale (`displayLarge 44.sp`, `headlineMedium 24.sp`, `titleLarge 20.sp`, `titleMedium 16.sp`, `bodyLarge 16.sp`, `bodyMedium 14.sp`, `labelLarge 14.sp`), with stricter hierarchy:
- **1 Hero Number per card** (`34–44.sp` Bold, `tnum`).
- **Small calm eyebrow labels** (`11–12.sp`, `SemiBold`, tracked `0.6.sp`, `onSurfaceVariant`).
- **Tabular numerals (`fontFeatureSettings = "tnum"`)** required on all clocks, countdowns, durations, streak counts, and progress ratios.

---

## 7. Premium Personalization ("Appearance" in Settings / Profile)

| Setting | Options | Default | Behavior |
|---|---|---|---|
| **Effects** | `Auto` / `Full` / `Light` / `Off` | `Auto` | `Auto` = `Full` on API 31+ off Battery Saver, `Light` on API <31 or Battery Saver, `Off` when Reduce Motion enabled |
| **Density** | `Comfortable` / `Compact` | `Comfortable` | Adjusts `4.dp`-grid padding & gaps globally via `LocalSanctuaryDensity` |
| **Theme** | `System` / `Light` / `Dark` | `System` | Overrides `isSystemInDarkTheme()` |
| **Haptics** | `On` / `Off` | `On` | Controls `LocalSanctuaryHaptics` |
| **Quiet Mode** | `On` / `Off` | `Off` | Suppresses streak celebrations, animations, and haptics |

---

## 8. Glass Kit Component API (`ui/components/`)

```kotlin
enum class GlassLevel { SUBTLE, STANDARD, HERO, OVERLAY }
enum class EffectsMode { AUTO, FULL, LIGHT, OFF }
enum class UiDensity { COMFORTABLE, COMPACT }
enum class ThemePreference { SYSTEM, LIGHT, DARK }

// CompositionLocals provided by FocusForgeTheme:
val LocalEffectsMode: ProvidableCompositionLocal<EffectsMode>
val LocalUiDensity: ProvidableCompositionLocal<UiDensity>
val LocalHapticsEnabled: ProvidableCompositionLocal<Boolean>
val LocalQuietMode: ProvidableCompositionLocal<Boolean>
```

### Shared Components
- **`ForgeCard(level = GlassLevel.STANDARD, onClick, containerColor, borderColor, cornerRadius, content)`** — existing signature preserved with optional `level: GlassLevel = GlassLevel.STANDARD`.
- **`ForgeButton(text, onClick, style = ForgeButtonStyle.PRIMARY | SECONDARY, leadingIcon, enabled, accentColor)`** — `48.dp+` height, spring press, optional semantic glow on `PRIMARY`, haptic tick.
- **`ForgeChip(label, selected, onClick, leadingIcon, accentColor)`** — `48.dp` min touch target, pill shape, spring scale.
- **`ForgeSwitch(checked, onCheckedChange, accentColor, contentDescription)`** — emerald active track, haptic tick, accessible label.
- **`ForgeTextField(value, onValueChange, label, placeholder, leadingIcon, ...)`** — `SUBTLE` glass container, `16.dp` radius, clear focus border.
- **`ForgeBottomSheet(onDismissRequest, title, subtitle, content)`** — `OVERLAY` glass, drag handle, generous `20.dp` padding.
- **`ForgeDialog(onDismissRequest, title, subtitle, accentColor, content, actions)`** — replaces/extends `ForgeDialogContainer` with `OVERLAY` glass.
- **`ForgeTopBar(title, subtitle, navigationIcon, action)`** — consistent height, 1 title + 1 contextual action.
- **`ForgeBottomNav(navController)`** — `OVERLAY` glass + liquid stretching emerald pill indicator.
- **`ForgeProgress(progress, accentColor, trackColor, height)`** — spring-animated rounded progress bar (`gapSize = 0.dp`).
- **`ForgeListRow(title, subtitle, leading, trailing, onClick)`** — `SUBTLE` glass, `48.dp+` height, single-line overflow-safe text.

---

## 9. Home Hero Card Mock Across All 4 Glass Levels

```text
+-------------------------------------------------------------------+  <- SUBTLE (List Row)
|  [●]  Compiler Design                     25m  •  DEEP   ★ 5/5   |     68%/86% fill, 1dp border
+-------------------------------------------------------------------+

+-------------------------------------------------------------------+  <- STANDARD (Dashboard Card)
|  🔥  7-DAY TWIN BLAZE                       [ 7d • Best 12d ]     |     82%/94% fill, 1.2dp specular border
|  Complete 15m+ Deep Focus or Activity daily.                      |
|  [M] [T] [W] [T] [F] [S] [S]                                      |
+-------------------------------------------------------------------+

╔═══════════════════════════════════════════════════════════════════╗  <- HERO (Today's Focus — 1 per screen)
║  TODAY'S FOCUS                                   [ 3 sessions ]   ║     Emerald700->600->Slate850 + inner 1dp sheen
║  2h 15m Deep                           2h 45m Total (tnum)        ║     + soft radial emerald glow behind CTA
║  [████████████████████████████░░░░░]  82% Deep • 18% Shallow       ║
║  [              Start Focus Session  →              ]  (glowing)  ║
╚═══════════════════════════════════════════════════════════════════╝

┌───────────────────────────────────────────────────────────────────┐  <- OVERLAY (Bottom Sheet / Dialog / Nav)
│  ═══  Quick Add                                                   │     API 31+ 16dp backdrop blur + 88%/92% fill
│  [ Task ]   [ Event ]   [ Activity ]   [ Note ]                   │     1.2dp emerald-tinted specular border
│  [ Title...                                                   ]   │
│  [ Cancel ]                                     [ Save → ]        │
└───────────────────────────────────────────────────────────────────┘
```

---

## 10. Accessibility & Performance Rules

- **Accessibility:** Every interactive element `>= 48.dp` touch target; TalkBack `contentDescription` / `semantics(mergeDescendants = true)` on cards and nav pills; tested at `fontScale = 1.0f` and `1.3f` without text clipping; high-contrast scrim behind text over any glow or blur; clear focus traversal order.
- **Performance:** Zero allocations in `draw`; `Canvas` / gradient brushes cached with `Modifier.drawWithCache`; `remember` / `derivedStateOf` for derived UI state; `key` on every `LazyColumn` / `LazyRow` item; **no per-item backdrop blur**; tab transitions `<= 250 ms`; target `60/90/120 fps` with JankStats / Macrobenchmark verification in STEP 1 & STEP 5.
