# notes-block-editor Specification

## Purpose

TBD - created by archiving change v09-notes-block-editor-v2. Update Purpose after archive.

## Requirements

### Requirement: Interactive checklist blocks in note editor
O editor de notas SHALL renderizar itens de checklist com um quadrado arredondado real clicável diretamente na página, alternando o estado marcado/desmarcado (`- [ ]` ↔ `- [x]`) com feedback visual imediato e sem exibir marcadores Markdown brutos.

#### Scenario: Tapping checklist box toggles completion
- **WHEN** o usuário toca no quadrado arredondado de um item de checklist dentro da nota
- **THEN** o quadrado MUST alternar entre vazio e preenchido (`SilverPrimary` com ícone de check escuro) e atualizar o estado salvo da nota em Markdown

### Requirement: Floating capsule dock and format/style sheets
O editor de notas SHALL exibir uma barra flutuante em cápsula acima do teclado contendo `Aa` (Formato de texto), `☑` (Checklist), `≡` (Estilo de parágrafo), `#` (Tags), `↩` (Desfazer) e `↪` (Refazer), abrindo modais em `FastBottomSheet` para formatos inline e estilos de parágrafo.

#### Scenario: Applying paragraph style from ≡ sheet
- **WHEN** o usuário abre o modal `≡` e seleciona `Heading 1`, `Numbered list`, `Quote`, `Divider` ou `Code block`
- **THEN** o bloco focado MUST assumir imediatamente o estilo escolhido e o modal MUST fechar suavemente
