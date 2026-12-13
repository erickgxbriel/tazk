# Tasks

- [x] 1.1 Implementar `NoteBlockDocument.kt` (modelo de blocos `PLAIN`, `H1`, `H2`, `H3`, `BULLET`, `NUMBERED`, `CHECKLIST`, `QUOTE`, `DIVIDER`, `CODE`; spans `BOLD`, `ITALIC`, `UNDERLINE`, `STRIKE`, `HIGHLIGHT`, `CODE`; serialização Markdown round-trip) e `NoteBlockDocumentTest.kt`.
- [x] 1.2 Atualizar `RichNoteCodec` / `MarkdownParser.previewSnippet` para limpar `<u>`, `==`, `---` e `1. ` também nos cards.
- [x] 2.1 Construir o editor por blocos em `NotesComponents.kt` com checkboxes arredondados clicáveis reais, divisor horizontal, bloco de código, Enter inteligente e foco por bloco.
- [x] 2.2 Construir a cápsula flutuante Obsidian/Liquid Glass (`Aa`, `☑`, `≡`, `#`, `↩`, `↪`), os modais `FastBottomSheet` (`Text format` e `Paragraph style`) e o cabeçalho com data/hora discreta.
- [x] 2.3 Atualizar a transição do `NoteEditorSheet` em `MainActivity.kt` para slide lateral fluido estilo Notesnook.
- [x] 3.1 Adicionar strings PT-BR / EN / ES com 100% de paridade e validar `./gradlew testDebugUnitTest assembleRelease` + ADB (`adb install -r`).
