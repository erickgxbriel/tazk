# Proposal: Bloco de Notas v2 (Blocos Interativos, Cápsula Flutuante & Slide Lateral)

## Why

Para unir o melhor do Graphite Flow (checklists com quadrado arredondado real clicável direto na página, cápsula flutuante elegante acima do teclado e modais claros de formato de texto e estilo de parágrafo) com a fluidez do slide lateral do Notesnook e a identidade Obsidian + Prata sobre AMOLED `#000000` do Tazk.

## What Changes

- **Modelo por Blocos (`NoteBlockDocument.kt`):**
  - Parsing e serialização bidirecional Markdown ↔ `List<NoteBlock>` (`PLAIN`, `H1`, `H2`, `H3`, `BULLET`, `NUMBERED`, `CHECKLIST(checked)`, `QUOTE`, `DIVIDER`, `CODE`) mantendo 100% compatibilidade com Room (`NoteEntity.content`), `BackupManager`, `GlobalSearchFilter` e exportação `.md`/`.pdf`.
  - Suporte inline WYSIWYG para **Negrito**, *Itálico*, Sublinhado (`<u>...</u>`), ~~Riscado~~, Destaque (`==...==`) e `Código inline`.
- **Editor por Blocos (`NotesComponents.kt`):**
  - Checklists com quadrado arredondado real (`19.dp`, preenchido em `SilverPrimary` com check escuro quando marcado) clicável com 1 toque na própria página.
  - Enter inteligente para continuar listas/checklists e sair quando vazio; Backspace no início do bloco converte lista/checklist em texto normal ou mescla com o bloco anterior.
  - Cápsula flutuante Obsidian/Liquid Glass acima do teclado (`Aa`, `☑`, `≡`, `#`, `↩`, `↪`).
  - Modais `FastBottomSheet` para **`Aa` (Formato de texto)** e **`≡` (Estilo de parágrafo)**.
  - Cabeçalho com `←`, data/hora discreta de atualização, `Pin` e menu `⋮`.
- **Transição lateral fluida (`MainActivity.kt`):**
  - Slide horizontal suave estilo Notesnook ao abrir e fechar o editor de notas.

## Capabilities

### New Capabilities
- `notes-block-editor`: Editor de notas por blocos editáveis com checklists clicáveis reais, barra em cápsula flutuante, modais `Aa`/`≡` e transição lateral fluida.
