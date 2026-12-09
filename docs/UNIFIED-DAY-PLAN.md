# STEP 3 Plan — "Everything in One Place" Unified Day Timeline

> **Status:** Proposal awaiting owner approval (zero app code modified).  
> **Hard Rules Followed:** Read-only aggregation over existing Room DAOs and local stores; zero schema changes; zero new dependencies; no 6th bottom-nav tab; no per-item blur; instant cached rendering; existing views (`Week`, `Day`, `Month`, `Tasks`, `Activities`) stay intact.

---

## 1. Where It Lives (Without Adding a 6th Tab)

**Proposal (Recommended): Default view of the `Schedule` tab + calm summary link on `Home`.**

1. **`Schedule` Tab (`CalendarScreen`):**
   - **Unified Day Timeline** becomes the default entry view (`ScheduleSection.DAY_TIMELINE`, labeled **`Today` / `Timeline`**) inside the existing `Schedule` tab.
   - Existing views stay 1 tap away from the top segmented bar / view switcher:
     - `Timeline` (Unified Day — default)
     - `Week` (`WeeklyCalendarView`)
     - `Month` (`MonthlyCalendarView`)
     - `Tasks` (`TasksListView`)
     - `Activities` (`ActivitiesListView`)
2. **`Home` Tab (`HomeScreen`):**
   - Keeps `Home` focused on the single Hero Today's Focus card + calm Streak + `Now / Next` preview card that links in 1 tap directly into `Schedule` (the Unified Day Timeline), rather than duplicating a full 24-hour feed inside `Home`.
   - *(Alternative if you prefer: we can also embed the Anytime lane + next 3 timeline items directly on `Home` instead of `Schedule`, or both. Let me know which placement you prefer before implementation.)*

---

## 2. Read-Only Data Sources (No Schema Changes)

A new read-only aggregator (e.g., `UnifiedDayRepository` / `UnifiedDayViewModel` combining existing DAOs and local stores on `Dispatchers.Default`) reads from existing sources and delegates all writes to existing methods:

| Timeline / Summary Element | Exact Source (Read-Only) | Existing Write / Action Path (Unchanged) |
|---|---|---|
| **Scheduled Time Blocks & Categories** | `TimeBlockDao.getAllBlocks()` + `CustomBlockCategoryDao.getAllCategories()` + `OccurrenceEngine.segmentsForDay(...)` | `CalendarViewModel` (`openEditBlockEditor`, `startTimerForBlock`, `toggleBlockEnabled`) |
| **Block Execution & Attendance** | `BlockRunDao.getRunsInDateRange(dateKey, dateKey)` | `CalendarViewModel.submitAttendance(...)`, `TimerService.startTimer(...)` |
| **Skipped Blocks & Reasons** | `SkippedBlockStorage.isSkippedOnDate(...)`, `getSkipReason(...)`, `isDaySkipped(...)` | `CalendarViewModel` (`SkipReasonDialog` → `SkippedBlockStorage.setSkipWithReason(...)`, `clearSkipForDate(...)`) |
| **Completed Focus Sessions** | `SessionDao.getSessionsForDay(dayStartMillis, dayEndMillis)` | `TimerViewModel` / `SessionRepository` |
| **Sleep Band & Quality** | `BlockRunDao.getSleepLogsInDateRange(dateKey, dateKey)` + `BlockType.SLEEP` segments | `CalendarViewModel.submitSleepLog(...)` |
| **Tasks (Scheduled & Anytime)** | `TaskDao.getAllTasks()` (`scheduledBlockId`, `dueDate`, `reminderAtMillis`, `status`) | `CalendarViewModel.onTickTask(...)` (`TaskCompletionDialog`), `openEditTaskEditor(...)` |
| **Activities & Progress Chips** | `ActivityDao.getActiveActivities()` + `ActivityDao.getLogsInDateRange(...)` + `ActivityProgressCalculator.computeWeeklyProgress(...)` (excludes `AVOID_ZERO` vault items from public lane for biometric privacy) | `CalendarViewModel.logActivityQuick(...)` / `ActivityDao.insertLog(...)` |
| **Timestamped Notes** | `DailyNotesStorage.loadAll(context).filter { it.dateKey == selectedDateKey }` | `DailyNotesStorage.addNote(context, text, selectedDateKey)` |
| **Streak (Shown Once in Summary)** | `StreakCalculator.calculate(...)` (using `BlockRunDao.getAllRuns()`, `TimeBlockDao.getAllBlocks()`, `ActivityDao.getAllLogs()`) | Read-only |

> **Data-Layer Approval Note:** The only new code in the data/domain layer is the **read-only** `DayTimelineAggregator` / `UnifiedDayViewModel` combining these existing `Flow`s into a single immutable `DayTimelineUiState`. No Room entities, `@Database` version, DAOs, or backup JSON formats change.

---

## 3. UI Structure & Item Model (`@Immutable`)

### 3.1 Top Summary Strip + Week Ribbon + Filter Chips
1. **Top Summary Line** (`DaySummaryHeader`, `GlassLevel.SUBTLE`):
   - Focus minutes on selected day (`Xm Focus` in `tnum`)
   - Tasks (`done / total`)
   - Activity goals progress (`goalsHit / activeGoals`)
   - Streak (`🔥 Xd`, shown **once** on the day view)
   - On past days (`selectedDateKey < todayDateKey`): shows **Planned vs Actual** pill (`Planned Xm • Actual Ym`, read-only badge).
2. **Week Ribbon & Date Strip** (`Mon..Sun` + `<` / `>` week navigation + `"Today"` chip):
   - Tapping any day switches `selectedDateKey` instantly from cached flows.
   - Days before today enter **read-only inspection mode** (`isReadOnlyPastDay = true`).
3. **One-Tap Filter Chips** (`TimelineFilter` via `ForgeChip` / `ForgeActionPill`):
   - `All` | `Blocks` | `Tasks` | `Activities` | `Notes`
4. **"Anytime" Lane** (visible when filter is `All`, `Tasks`, or `Activities`):
   - Unscheduled open tasks (`dueDate == selectedDateKey` or `dueDate == null` Inbox / overdue on Today) as checkable rows (`TaskCompletionDialog` on tap).
   - Active non-private activities as progress chips (`"Reading • 2 of 5"`, `"Deep Study • 30/60m"`) with 1-tap log on Today (`+1` / `+15m`, disabled on past read-only days).

### 3.2 Unified Timeline Item Model

```kotlin
enum class TimelineFilter(val label: String) {
    ALL("All"),
    BLOCKS("Blocks"),
    TASKS("Tasks"),
    ACTIVITIES("Activities"),
    NOTES("Notes")
}

@Immutable
data class DaySummaryHeader(
    val dateKey: String,
    val focusMinutes: Int,
    val plannedBlockMinutes: Int,
    val tasksDone: Int,
    val tasksTotal: Int,
    val activityGoalsMet: Int,
    val activityGoalsTotal: Int,
    val streakDays: Int,
    val isReadOnlyPastDay: Boolean
)

@Immutable
sealed interface DayTimelineItem {
    val id: String
    val sortMinuteOfDay: Int
    val contentType: String

    @Immutable
    data class SleepBand(
        override val id: String,
        override val sortMinuteOfDay: Int,
        val endMinuteOfDay: Int,
        val title: String,
        val sleepMinutes: Int,
        val qualityRating: Int?,
        val qualityNote: String,
        val isPlannedOnly: Boolean
    ) : DayTimelineItem {
        override val contentType: String = "SleepBand"
    }

    @Immutable
    data class NowMarker(
        override val sortMinuteOfDay: Int,
        val formattedTime: String
    ) : DayTimelineItem {
        override val id: String = "now_marker"
        override val contentType: String = "NowMarker"
    }

    @Immutable
    data class TimeBlockItem(
        override val id: String,
        override val sortMinuteOfDay: Int,
        val segment: DayBlockSegment,
        val categoryName: String,
        val categoryEmoji: String,
        val accentColorHex: Long,
        val isNow: Boolean,
        val isNext: Boolean,
        val isSkipped: Boolean,
        val skipReason: String?,
        val attendance: BlockAttendance?,
        val isExplicitlyStarted: Boolean,
        val attachedTasks: List<TaskEntity>,
        val linkedActivities: List<ActivityEntity>,
        val run: BlockRunEntity?
    ) : DayTimelineItem {
        override val contentType: String = "TimeBlockItem"
    }

    @Immutable
    data class SessionItem(
        override val id: String,
        override val sortMinuteOfDay: Int,
        val endMinuteOfDay: Int,
        val session: SessionEntity
    ) : DayTimelineItem {
        override val contentType: String = "SessionItem"
    }

    @Immutable
    data class NoteMarker(
        override val id: String,
        override val sortMinuteOfDay: Int,
        val note: DailyNoteEntry
    ) : DayTimelineItem {
        override val contentType: String = "NoteMarker"
    }
}
```

---

## 4. Chronological Ordering & Visual Semantics

1. **Sorting Rule:**
   - Primary key: `sortMinuteOfDay` ascending (`0..1439`).
   - Tie-breaker priority at the same minute:
     1. `SleepBand` (overnight spillover `00:00..wake`)
     2. `NowMarker` (only when `selectedDateKey == todayDateKey`)
     3. `TimeBlockItem`
     4. `SessionItem`
     5. `NoteMarker`
   - Tertiary tie-breaker: `id` ascending for deterministic key stability.
2. **Visual Treatments (Glass Kit & Sanctuary Semantics):**
   - **Scheduled Time Blocks:** `ForgeCard(level = GlassLevel.STANDARD)` (or `HERO` glow accent only on the single `isNow` block) tinted by `BlockType.colorToken` (`Emerald` Deep Focus, `Amber` Shallow, `Sky` Breaks, `Indigo` Sleep).
   - **Glowing `"Now"` Marker & Emphasized Next Item:** Soft radial emerald glow via `Modifier.drawWithCache` (disabled when `Effects = Off`) + bold `"NEXT"` pill on the next upcoming block.
   - **Completed Sessions:** Filled `GlassLevel.SUBTLE` segment rows with category badge, `tnum` duration, and star rating.
   - **Sleep Band:** Calm `Indigo500` band (`#6366F1`) showing scheduled window or logged sleep duration + `★X/5` rating.
   - **Skipped Blocks:** Calm neutral/amber card (`no guilt / no harsh red`) showing `"Skipped"` and the recorded `skipReason` (tappable to restore on Today/future).
   - **Notes:** Compact `GlassLevel.SUBTLE` timestamped marker rows + inline `"Add a note"` `ForgeTextField` at the bottom of the timeline.

---

## 5. Interactions & Gestures

1. **Tap Any Item → Unified Detail `ForgeBottomSheet` (`GlassLevel.OVERLAY`):**
   - Shows complete details (time window, category, attached tasks, linked activities, policy summary, skip reason, or session/note note) and direct actions:
     - **Time Block:** `Start Timer`, `Mark Attended / Partial`, `Skip (with Reason)` / `Restore`, `Edit in Full Form`.
     - **Task:** `Complete / Update`, `Edit`, `Move to Tomorrow`.
     - **Activity:** `+1 / +15m Log`, `Edit`.
     - **Note:** `Delete`.
   - On past days (`isReadOnlyPastDay == true`), action buttons are hidden/locked with a calm `"Past day (Planned vs Actual — read-only)"` note.
2. **Swipe Actions on Rows (Today & Future Only):**
   - Uses Material 3 `SwipeToDismissBox` (with `confirmValueChange` returning `false` so rows snap back smoothly after triggering action + `HapticFeedbackType.TextHandleMove` when `LocalHapticsEnabled` is true):
     - **Swipe Right (Start-to-End):** `Start Timer` (Blocks) / `Mark Done` (Tasks) / `Quick Log` (Activities).
     - **Swipe Left (End-to-Start):** `Skip` (opens existing `SkipReasonDialog` for Blocks) / `Tomorrow` (moves Task `dueDate` +1 day).
   - Disabled on past read-only days. Tap-to-open bottom sheet provides full accessibility/TalkBack parity for every swipe action.
3. **Inline `"Add a Note"` Footer:**
   - Single-line `ForgeTextField` (`"Add a note for <Day>..."`) + optional quick tag chip (`Win / Idea / Reflection / Reminder`) + Save button writing directly via `DailyNotesStorage.addNote(...)`.

---

## 6. Performance Plan

- **Zero Loading Screens:** `UnifiedDayViewModel` exposes `StateFlow<DayTimelineUiState>` initialized with `SharingStarted.WhileSubscribed(5_000)` and an immediate initial state; all aggregation runs on `Dispatchers.Default` with `distinctUntilChanged()`.
- **No Per-Item Blur:** Timeline rows use `GlassLevel.SUBTLE` / `STANDARD` gradients only; `Modifier.blur(16.dp)` is used strictly on the detail `ForgeBottomSheet` (`OVERLAY`).
- **LazyColumn Optimization:** Every item provides a stable `key = { it.id }` and `contentType = { it.contentType }`; `"Now"` marker glow uses `drawWithCache` with zero allocations inside `draw`; `derivedStateOf` used for scroll-to-Now / sticky indicator state.
- **Now Clock Tick:** Minute ticker updates only when `selectedDateKey == todayDateKey` and screen is `STARTED` (pauses automatically in background).

---

## 7. Checklist Items Touched (`/docs/COMPLETE_TEST_CHECKLIST.md`)

- **Section 0 (App IA & Navigation Map):** `Schedule` tab opens the Unified Day Timeline by default while preserving `Week`, `Month`, `Tasks`, and `Activities` views.
- **Section 3 (Home, Streak & Daily Notes):** Streak shown once in Day summary (`15m+` Deep Focus/Activity rule unchanged); Daily Notes appear chronologically at timestamps and inline `"Add a note"` writes to `DailyNotesStorage` (included in `.kvbak` / `koorvaal.json` backups).
- **Section 4 (Focus Timer):** Starting a block from the timeline or detail sheet launches `TimerService` with the block's subject/duration/Pomodoro settings.
- **Section 5A / 5B / 5C / 5D (Schedule, Start/Skip, Tasks, Activities):**
  - Explicit `▶ Started` vs `Not started yet` indicators preserved.
  - Mandatory Skip Reason dialog enforced on skip/swipe-left.
  - Task completion dialog (`DONE / IN_PROGRESS / BLOCKED / DROPPED`) and due-date badges preserved.
  - Activity quick-tap logging (`+1` / `+15m`) updates Room `ActivityLogEntity` and home-screen widgets via `KoorVaalWidgetUpdater.refreshAll(context)`.
  - Sleep bands reflect `SleepLogEntity` quality ratings & wake-up dates.
- **Section 9 (History & Sleep Quality):** Past-day timeline inspection matches logged sessions, attendance, and sleep quality in read-only **Planned vs Actual** mode.
