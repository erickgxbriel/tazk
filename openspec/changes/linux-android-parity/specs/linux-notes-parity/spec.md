# Spec: linux-notes-parity

## Purpose

Garante paridade do módulo de Notas Markdown offline do Tazk Android no `tazk-linux`: nova aba Notas (`Ctrl+5`), preview leve de Markdown, blocos de checklist interativos, layout grade/lista, lixeira com restauração, conversão bidirecional nota↔tarefa, busca global e exportação `.md`.

## ADDED Requirements

### Requirement: Offline Markdown Notes CRUD and navigation
The application SHALL provide a dedicated Notes tab (`Ctrl+5`) supporting creating, editing, pinning, searching, and persisting Markdown notes in local SQLite with zero network access.

#### Scenario: Creating and pinning a Markdown note
- **WHEN** the user opens the Notes tab, creates a note with title and Markdown body, pins it, and saves
- **THEN** the note MUST persist in SQLite and appear at the top of the Notes list

### Requirement: Interactive checklist blocks and lightweight Markdown preview
The Notes view SHALL render Markdown headings, emphasis, code spans, bullet items, and interactive `- [ ]` / `- [x]` checklist items whose completion state updates the underlying Markdown text.

#### Scenario: Toggling a checklist line inside a note
- **WHEN** the user clicks a rendered checklist item inside a note
- **THEN** the underlying Markdown MUST toggle between `- [ ]` and `- [x]` and persist to SQLite immediately

### Requirement: Grid/list layout toggle and soft-delete Trash
Notes SHALL support toggling between Grid and List layouts, soft-deleting notes to Trash (`deleted_at_millis`), restoring notes from Trash, and permanently deleting trashed notes.

#### Scenario: Moving a note to Trash and restoring it
- **WHEN** the user deletes a note from the main view and later restores it from Trash
- **THEN** the note MUST disappear from the active list while trashed and reappear intact after restoration

### Requirement: Bidirectional note-task conversion, global search, and `.md` export
Users SHALL be able to convert a note into a task (and a task into a note), discover notes via Global Search (`Ctrl+K`), and export any note as a local `.md` file via native file dialog.

#### Scenario: Exporting a note to Markdown and finding it in search
- **WHEN** the user searches for a word inside a note via `Ctrl+K` or exports the note via the `.md` export action
- **THEN** Global Search MUST return the matching note and export MUST write valid UTF-8 Markdown to the chosen local path
