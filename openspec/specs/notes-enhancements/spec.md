# notes-enhancements Specification

## Purpose

TBD - created by archiving change v08-notes-graphite-flow-features. Update Purpose after archive.

## Requirements

### Requirement: Notes grid and list layout toggle
A aba Notas SHALL permitir alternar entre visualização em Lista (1 coluna) e Grade (2 colunas) com transição animada, persistindo a preferência em `UserPreferences`.

#### Scenario: Switching notes layout
- **WHEN** o usuário toca no botão de alternar grade/lista na aba Notas
- **THEN** o layout MUST alternar suavemente entre 1 coluna e 2 colunas mantendo seleção múltipla e deslize/ações funcionais

### Requirement: Note soft delete trash and restore
Excluir uma nota na aba Notas SHALL movê-la para a Lixeira (`deletedAtMillis != null`) com possibilidade de restaurar ou excluir definitivamente, além de limpeza automática de itens com mais de 30 dias.

#### Scenario: Moving note to trash and restoring
- **WHEN** o usuário exclui uma nota ativa
- **THEN** a nota MUST sair da lista principal, aparecer na Lixeira e poder ser restaurada integralmente para as notas ativas

### Requirement: Native PDF export for notes
O editor de notas SHALL permitir exportar a nota em PDF via SAF (`application/pdf`) usando `android.graphics.pdf.PdfDocument` nativo.

#### Scenario: Exporting note to PDF
- **WHEN** o usuário seleciona "Exportar PDF" no menu `⋮` da nota e escolhe um destino
- **THEN** um arquivo PDF válido contendo título e corpo da nota MUST ser gravado no `OutputStream` do SAF

### Requirement: Biometric lock for private notes
O usuário SHALL poder marcar uma nota como privada (`isLocked = true`), ocultando seu preview na lista/busca e exigindo autenticação biométrica/credencial do aparelho (`BiometricPrompt`) antes de abrir.

#### Scenario: Opening a locked note
- **WHEN** o usuário toca em uma nota com `isLocked = true`
- **THEN** o sistema MUST ocultar o preview no card e solicitar `BiometricPrompt` antes de abrir o editor
