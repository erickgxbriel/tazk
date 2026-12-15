# launcher-polish Specification

## Purpose

TBD - created by archiving change v10-habits-goals-shortcuts-support. Update Purpose after archive.

## Requirements

### Requirement: Launcher App Shortcuts and monochrome notification icon
The application SHALL expose static launcher shortcuts (`New task`, `New note`, `Start focus`) via `res/xml/shortcuts.xml` and use the updated monochrome Tazk ring-and-checkmark icon (`ic_stat_tazk.xml`) for all notifications.

#### Scenario: Launching from New note shortcut
- **WHEN** the user triggers the `com.tazk.app.action.NEW_NOTE` launcher shortcut
- **THEN** `MainActivity` switches to the Tasks tab, selects the Notes filter, and opens a new note editor.

### Requirement: Continuous tapping in Note Editor
The note editor SHALL focus the last text block and open the soft keyboard when the user taps empty space below the title or note blocks.

#### Scenario: Tapping empty body area
- **WHEN** the user taps empty space below the note blocks
- **THEN** the cursor moves to the end of the last text block (or creates a trailing paragraph if the last block is a divider) and requests keyboard focus.

### Requirement: Offline-safe Support card in Settings
Settings → General SHALL include a compact Support card with Ko-fi link and 1-click clipboard copy for USDT (Polygon), Bitcoin (BTC), and Binance Pay ID without requiring `android.permission.INTERNET`.

#### Scenario: Copying a crypto address
- **WHEN** the user taps USDT or BTC in Settings → General
- **THEN** the address is copied to the system clipboard and a snackbar confirms the required network.
