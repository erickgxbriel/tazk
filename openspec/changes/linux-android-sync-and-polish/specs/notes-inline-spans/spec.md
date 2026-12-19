# Spec: notes-inline-spans

## Purpose

Permitir formatação inline mista dentro da mesma linha no editor de Notas do `tazk-linux`, aproximando a experiência de edição do Tazk Android.

## ADDED Requirements

### Requirement: Linear Inline Span Parsing
O parser de Markdown em `../tazk-linux/src/domain/markdown.rs` SHALL converter uma linha em uma sequência ordenada de `InlineSpan`, suportando `**negrito**`, `*itálico*`, `<u>sublinhado</u>`, `~~tachado~~`, `==destaque==` e `` `código` `` na mesma linha.

#### Scenario: Mixed formatting in one sentence
- **WHEN** o usuário digita `"Reunião **urgente** às `10:00`"`
- **THEN** `parse_inline_spans` MUST retornar spans distintos para texto normal, `Bold("urgente")`, texto normal e `Code("10:00")`

#### Scenario: Unclosed delimiter or Unicode input
- **WHEN** a linha contém marcadores sem fechamento (ex.: `"texto **aberto"`) ou caracteres Unicode multi-byte / emojis
- **THEN** o parser MUST tratar o marcador órfão como texto literal e MUST NOT entrar em panic

### Requirement: Preserved Line Interaction
A renderização dos spans inline em `../tazk-linux/src/ui/notes.rs` SHALL preservar clique para selecionar a linha ativa, toggle de checkboxes e exibição do cursor `|`.

#### Scenario: Editing line with inline spans
- **WHEN** o usuário clica em uma linha com texto em negrito e texto normal
- **THEN** o editor MUST manter `note_active_line` naquela linha e continuar exibindo os trechos estilizados
