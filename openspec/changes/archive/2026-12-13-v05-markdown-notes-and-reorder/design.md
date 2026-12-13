# Design

## Context

Veja `proposal.md` para motivação e escopo. Atualmente o `AionfyDatabase` está na `version = 4`, o `BackupSnapshot` está na `version = 3`, a aba `TasksScreen` usa `TaskFilter` (`INBOX`, `TODAY`, `MATRIX`) sobre `LiquidGlassSegmentedControl`, e todos os modais do app usam `FastBottomSheet` hospedado por `FastSheetHost`.

## Goals / Non-Goals

**Goals:**
- Persistir notas Markdown (`NoteEntity`) e ordem manual (`TaskEntity.sortOrder`) com migração segura `MIGRATION_4_5` sem perda de dados.
- Implementar parser/renderizador Markdown em Kotlin puro (`AnnotatedString` + `VisualTransformation`) sem `WebView` e sem dependências pesadas, mantendo o APK R8 em ~2,7–2,8 MB.
- Manter os 4 ícones da `LiquidGlassBottomBar`, acessando Notas pela aba Tarefas (`TaskFilter.NOTES` ou alternador no cabeçalho).
- Garantir compatibilidade retroativa no `BackupManager` (importar `v1–v3` e exportar `v4` com `notes` e `sortOrder`).

**Non-Goals:**
- Suporte completo à especificação CommonMark com tabelas HTML complexas, imagens locais/remotas ou LaTeX.
- Reordenação manual na Matriz de Eisenhower (2×2), onde os quadrantes têm ordenação própria por urgência/importância.

## Decisions

- **Parser Markdown próprio em Kotlin puro (`MarkdownParser.kt`):** escolhido em vez de `WebView` ou bibliotecas externas pesadas; gera `AnnotatedString` para visualização (com metadados de linhas de checklist clicáveis para alternar `- [ ]` ↔ `- [x]`) e `VisualTransformation` leve para destaque ao vivo no `BasicTextField`/`OutlinedTextField`.
- **Navegação sem 5ª aba no dock nem 4º ícone no topo:** adicionar `NOTES` como 4º segmento no `LiquidGlassSegmentedControl` de `TasksScreen` (`Entrada | Hoje | Matriz | Notas` em PT-BR, encurtando `filter_inbox` de *"Caixa de Entrada"* para *"Entrada"* para caber folgado em 1 linha) e rotear o botão `+` de `MainActivity` para abrir `NoteEditorSheet` quando em Notas. Alternativa descartada: 5º ícone no dock ou 4º ícone na barra superior (poluiria o cabeçalho).
- **Migração Room `MIGRATION_4_5`:** criar tabela `notes` (`id`, `title`, `content`, `tags`, `isPinned`, `createdAtMillis`, `updatedAtMillis`) e adicionar `ALTER TABLE tasks ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0`.
- **Drag & Drop sem biblioteca externa:** usar gesto nativo de `LazyColumn` + `detectDragGesturesAfterLongPress` (reordenando lista em memória durante o arraste e persistindo `sortOrder` no Room ao soltar) para zero impacto no tamanho do APK.
- **Exportação `.md` via SAF:** reutilizar o padrão `CreateDocument("text/markdown")` / `OpenDocumentTree` já existente em `SettingsSheet` para salvar notas individuais ou espelhar a pasta de notas localmente.

## Risks / Trade-offs

- **Cursor desalinhado em `VisualTransformation`:** se a transformação alterar comprimento de texto, o cursor quebra → **Mitigação:** aplicar apenas estilos (`SpanStyle`) sem esconder/remover caracteres no modo edição (`OffsetMapping.Identity`).
- **Conflito entre Swipe-to-Complete e Drag & Drop em `TaskCard`:** arraste horizontal completa/adia enquanto arraste vertical longo reordena → **Mitigação:** iniciar o Drag & Drop apenas após `longPress` (`detectDragGesturesAfterLongPress`) com feedback háptico, ou por alça discreta de arraste quando desejado.
- **Migração `v4 → v5` em aparelhos já com dados:** → **Mitigação:** validar `MIGRATION_4_5` com testes e preservar `BackupManager` importando `v1–v3` com valores padrão.
