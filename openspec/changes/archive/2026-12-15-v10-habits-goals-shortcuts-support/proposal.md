# Proposal: v10 — Habits Goals & Overview, Launcher Shortcuts, Notes Polish & Support

## Why
After completing the v0.5 block-based notes editor (`v09-notes-block-editor-v2`), user feedback and store-readiness review for `v0.6.0` highlighted several high-impact usability gaps:
1. Habits lacked finite goal durations (e.g. 21-day/30-day challenges), time-of-day grouping, daily quantity targets (e.g. `2/3 cups`), a compact list mode, and weekly/monthly/record overview charts.
2. The status bar notification icon (`ic_stat_tazk`) still used the legacy double-check vector, cold-start had an artificial 320ms root fade delay, and the launcher lacked quick App Shortcuts.
3. Tapping empty space below note blocks did not focus the editor, and Settings lacked a subtle offline-safe way to support the project.

## What Changes
- **Habits Evolution (`v8 → v9` Room migration):**
  - Added `section` (`MORNING`, `AFTERNOON`, `EVENING`, `ANYTIME`), `startEpochDay`, `goalDays`, `dailyTargetCount`, `unitLabel` to `HabitEntity`, and `progressCount` to `HabitLogEntity`, with `MIGRATION_8_9` and `BackupManager` JSON parity.
  - Added `CompactHabitCard` + `habitsCompactMode` preference and `HabitsOverviewSheet` (`Week`, `Month` heatmaps, `Record` timeline).
- **Launcher & Performance Polish:**
  - Updated `ic_stat_tazk.xml` to the monochrome Tazk ring + checkmark.
  - Pre-warmed `userPreferences` and `repository` on `Dispatchers.IO` in `TazkApplication` and removed the 320ms root fade delay in `MainActivity`.
  - Added static launcher App Shortcuts (`shortcuts.xml`): New task, New note, Start focus.
- **Notes & Settings Polish:**
  - Tapping empty space below note blocks focuses the end of the note and opens the keyboard.
  - Added a subtle **Support Tazk** card at the bottom of Settings → General (Ko-fi external link + 1-click copy for USDT Polygon, BTC, and Binance Pay ID) with zero `INTERNET` permission.

## Impact
- Database bumped cleanly from `v8` to `v9` with zero data loss.
- Fastlane store metadata (`en-US`, `pt-BR`, `es-ES`), user guide (`docs/GUIA_DE_USO.md`), and landing page (`site/`) added alongside the `v0.6.0` release.
