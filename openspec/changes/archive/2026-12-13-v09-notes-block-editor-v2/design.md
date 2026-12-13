# Design: Bloco de Notas v2

## Decisions
- **Compatibilidade total com Room:** `NoteEntity.content` continua armazenando Markdown padrão. `NoteBlockCodec.fromMarkdown(md)` gera `List<NoteBlock>` e `NoteBlockCodec.toMarkdown(blocks)` serializa de volta para Markdown (incluindo `<u>...</u>` para sublinhado, `==...==` para destaque e `---` para divisor).
- **Cada bloco possui `id: Long` estável, `type: NoteBlockType`, `checked: Boolean`, `field: TextFieldValue` e `spans: List<NoteInlineSpan>`:**
  - Usar `id` estável garante animações fluidas e foco preciso com `FocusRequester` por bloco!
  - Pressionar `Enter` (detectado por `\n` inserido no `TextFieldValue`) divide o bloco na posição do cursor, criando um novo bloco (continuando `CHECKLIST`, `BULLET` ou `NUMBERED`, ou saindo da lista se o item estava vazio!).
- **Slide lateral Notesnook:** `slideInHorizontally { it / 4 } + fadeIn(tween(240, FastOutSlowInEasing))` e `slideOutHorizontally { it / 4 } + fadeOut(tween(180, FastOutSlowInEasing))` em `MainActivity.kt`.
