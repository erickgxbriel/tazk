# Design: v10 — Habits Goals & Overview, Launcher Shortcuts, Notes Polish & Support

## Database (`TazkDatabase` v8 → v9)
- `HabitSection` enum (`MORNING`, `AFTERNOON`, `EVENING`, `ANYTIME`) persisted via `TazkConverters`.
- `MIGRATION_8_9` alters `habits` and `habit_logs` with safe defaults (`section = 'ANYTIME'`, `dailyTargetCount = 1`, `progressCount = 1`) so existing rows and backups remain 100% compatible.
- `HabitDao.insertLog` uses `OnConflictStrategy.REPLACE` paired with `getLogForDay` so `setHabitProgress` updates daily counts idempotently.

## UI Architecture
- `HabitsScreen` renders `CompactHabitCard` when `habitsCompactMode` is enabled and groups by `HabitSection` whenever more than one section is active.
- `HabitsOverviewSheet` reuses `FastBottomSheet` and `LiquidGlassSegmentedControl` with 3 sub-tabs (`WEEK`, `MONTH`, `RECORD`) backed by the existing 365-day `HabitLogEntity` stream.
- `Shortcuts` use static `res/xml/shortcuts.xml` actions (`NEW_TASK`, `NEW_NOTE`, `START_FOCUS`) handled in `MainActivity.dispatchLaunchIntent`.
- `SettingsSheet` (`GENERAL`) renders a compact 4-chip support card using `Intent.ACTION_VIEW` and `ClipboardManager` (no `INTERNET` permission required).
