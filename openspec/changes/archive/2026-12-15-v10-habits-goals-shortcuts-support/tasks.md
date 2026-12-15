# Tasks: v10 — Habits Goals & Overview, Launcher Shortcuts, Notes Polish & Support

- [x] Update `ic_stat_tazk.xml` to monochrome Tazk ring + checkmark and `ic_launcher_background.xml` / `ic_launcher_foreground.webp` adaptive icon framing
- [x] Pre-warm `userPreferences` and `repository` on `Dispatchers.IO` in `TazkApplication` and remove root fade delay in `MainActivity`
- [x] Add static launcher App Shortcuts (`res/xml/shortcuts.xml`) for New task, New note, and Start focus
- [x] Make tapping empty space in `NoteEditorSheet` (`NotesComponents.kt`) focus the end of the note and open the keyboard
- [x] Bump `TazkDatabase` to `v9` with `MIGRATION_8_9`, update `Entities.kt`, `Daos.kt`, `TazkRepository.kt`, and `BackupManager.kt`
- [x] Implement `HabitSection`, `goalDays`, `dailyTargetCount` / `unitLabel`, `CompactHabitCard`, and `HabitsOverviewSheet` (`Week`, `Month`, `Record`)
- [x] Add subtle Support Tazk card (Ko-fi, USDT Polygon, BTC, Binance Pay ID) in `SettingsSheet.kt` (General tab) with PT/EN/ES strings
- [x] Verify unit tests and release build (`./gradlew testDebugUnitTest assembleRelease`)
