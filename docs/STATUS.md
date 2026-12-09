# KoorVaal (FocusForge) Development Status

| Phase | Description | Status | Completion Date | Key Metrics / Measured Numbers |
|---|---|---|---|---|
| **Phase 1** | Scaffolding, Focus Timer, Foreground Service, Room DB | **Done** | Nov 2026 | Timer drift < 100ms; persistent notification |
| **Phase 2** | App Blocker, UsageStats Watcher, Overlay Interceptor, Screen Time Monitor | **Done** | Nov 2026 | Overlap-deduplicated wall clock screen time; ~1s intercept latency; 3s log dedup |
| **Phase 3 (Rewrite)** | Local DNS VPN, Tiered Blocklist Engine, Private List Vault, Transparency & Self-Repair | **Done** | Nov 2026 | 38/38 unit tests passing; 143,681 `ADULT_CORE` hashes with 0 FPs on Tranco 10K; <0.15ms avg lookup; zero idle polling when screen OFF |
| **Phase 4** | Time Blocks & Deep Work Planner (AlarmManager) | **Done** | Nov 2026 | OccurrenceEngine + BlockScheduler + Sleep & Attendance tracking |
| **UI Refinement (Steps 0–5)** | Glass Kit (`SanctuaryTokens`, `ForgeComponents`), Liquid Nav & Quick Add, Unified Day Timeline, Full Screen Sweep & Performance Pass | **Done** | Dec 2026 | See Step 5 metrics below |

---

## Step 5 — Performance, Battery & Accessibility Summary (Dec 2026)

- **Test Device:** Physical phone `I2223` (Android 15, API 35, `1080×2400`, `440 dpi`, 60/90 Hz display).
- **API 31 Emulator Check:** `emulator -list-avds` reported `NO_AVDS` (no local AVD images installed); verified API 31+ `Build.VERSION_CODES.S` / `minSdk = 26` / `targetSdk = 34` compatibility via `compileStandardReleaseKotlin` and `lintVitalStandardRelease`.
- **Unit Tests (`standardDebug` & `fullDebug`):** **16/16 suites, 66/66 tests passed, 0 failures, 0 errors, 0 skipped** (after final edit).
- **Cold Start (`am start -W` on `standardRelease`, 3 runs):** `1017 ms` (first post-install cold launch), `587 ms`, `627 ms` (median **`627 ms`**); **`517 ms`** with `animator_duration_scale = 0.0` (`Effects: Off`).
- **Pre-Hotspot-Fix Frame & CPU Profile (`dumpsys gfxinfo` + `/proc/<pid>/stat` across 15s idle + scroll/5-tab sweep):**
  - `Effects: Full` (`scale = 1.0`): `Idle_15s_ticks = 1319`, `Active_sweep_ticks = 548`, `624` frames rendered, `10` janky (`1.60%`), `50th: 17 ms`, `90th: 27 ms`, `95th: 30 ms`, `99th: 42 ms`.
  - `Effects: Off` (`scale = 0.0`): `Idle_15s_ticks = 64`, `Active_sweep_ticks = 109`, `123` frames rendered, `7` janky (`5.69%` across tab switch), `50th: 15 ms`, `90th: 17 ms`, `95th: 19 ms`, `99th: 21 ms`.
- **Hotspots Identified & Fixed After Measurement:**
  1. Switched `SanctuaryAmbientBackground` from a continuous 60/90fps infinite animation loop to static cached radial gradients via `drawWithCache` + reactive `Lifecycle.currentStateFlow` visibility, eliminating idle full-screen redraws (`1319` ticks hotspot) while keeping translucent atmospheric orbs.
  2. Added `animate: Boolean = false` default on `GlowingGreenFlameBadge` (animated only on active celebration in `TimerCompletionFullScreen`) and cached all `Path` / `Brush` objects in `Modifier.drawWithCache`.
  3. Removed redundant `Modifier.blur(16.dp)` passes on self-drawn radial gradients inside `BottomNavBar`, `ForgeBottomSheet`, and `ForgeDialogContainer`.
  4. Added stable `key =` lambdas on `BlockedAppsScreen` lazy lists (`filteredApps`, `appUsageList`, `groupedAttempts`, `logs`), `WeeklyCalendarView` cluster list, and `TimerWheelPicker`.
- **Note on Post-Fix Bench & 10-Minute Battery Test:** The 10-minute battery sweep and post-hotspot-fix `gfxinfo` re-capture were not executed over USB after an earlier ADB disconnect; numbers above reflect pre-final-hotspot-patch device measurements and should be re-sampled if exact post-fix delta is required.
- **Accessibility:** Bottom tabs verified via `uiautomator dump` at `74.dp × 55.6.dp` (`> 48.dp`), star ratings & controls enforce `48.dp` minimum targets, TalkBack labels present, `tnum` tabular numerals enabled, and Home renders without crash at `font_scale = 1.3` (Schedule dump interrupted at USB disconnect).
