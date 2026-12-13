# markdown-notes Specification

## Purpose

Capacidade de criação, edição, visualização interativa, busca, backup JSON e exportação local em Markdown (`.md`) de notas 100% offline dentro do Tazk, mantendo o tema AMOLED `#000000` e sem dependências de WebView ou rede.

## Requirements

### Requirement: Native Offline Markdown Notes CRUD and Navigation
The system SHALL allow users to create, edit, pin, filter by `#tags`, and delete Markdown notes stored locally in Room (`NoteEntity`) from a fourth segment (`Notas` / `Notes`) in the Tasks tab's `LiquidGlassSegmentedControl` (`Entrada | Hoje | Matriz | Notas`), without adding a fifth bottom bar tab, a fourth top-bar icon, or declaring `android.permission.INTERNET`.

#### Scenario: Viewing all saved notes from the Tasks segmented control
- **WHEN** the user selects the `Notas` segment inside the Tasks tab
- **THEN** the list area displays all saved notes (pinned first, filterable by `#tags`) with Markdown previews, and the `+` button creates a new note directly

### Requirement: Lightweight Markdown Parsing and Live Formatting
The system SHALL render and highlight Markdown syntax natively in Jetpack Compose (`AnnotatedString` and `VisualTransformation`) without `WebView`, supporting headings (`#`), bold (`**`), italic (`*`), inline/block code, blockquotes (`>`), bullet lists, and checklists (`- [ ]` / `- [x]`), accompanied by a quick formatting toolbar above the keyboard.

#### Scenario: Toggling a checklist item in preview mode
- **WHEN** the user taps a `- [ ]` checklist line while viewing a rendered note
- **THEN** the parser/editor updates that exact line in the raw Markdown stored in Room to `- [x]` (and vice versa) immediately without requiring manual text editing

### Requirement: Bidirectional Note-Task Conversion and Global Search
The system SHALL index note titles and Markdown content in `GlobalSearchFilter` and allow converting a note into an active `TaskEntity` (or linking/creating a note from a task).

#### Scenario: Searching note content globally
- **WHEN** the user searches a keyword in Global Search matching the body of a saved note
- **THEN** the matching note appears under a Notes section in search results and opens that note on tap

### Requirement: Backup Snapshot and SAF `.md` Export
The system SHALL include notes in `BackupManager` JSON export/import (`BackupSnapshot` v4, backwards compatible with v1–v3) and allow exporting individual notes as `.md` files via Android Storage Access Framework (`DocumentsContract`).

#### Scenario: Restoring an older v3 JSON backup
- **WHEN** the user imports a `v3` backup JSON file that does not contain a `notes` array
- **THEN** `BackupManager` restores all tasks, subtasks, focus sessions, and habits normally with an empty notes list without errors
