# Proposal

## Why

O Tazk já cobre captura de tarefas, agenda, foco e hábitos 100% offline, mas ainda não oferece um espaço dedicado para anotações estruturadas em Markdown nem permite reordenar manualmente a sequência de execução das tarefas do dia. Adicionar Notas em Markdown nativas (sem WebView) e ordenação manual por Drag & Drop completa o fluxo de planejamento diário sem comprometer a leveza (~2,7 MB) nem a privacidade (`No Internet Permission`).

## What Changes

- Adicionar suporte completo a **Notas em Markdown** 100% offline:
  - Nova entidade `NoteEntity` no Room (migração `MIGRATION_4_5`) com título, conteúdo Markdown bruto, tags, fixação (pin) e timestamps.
  - Parser próprio em Kotlin puro (`AnnotatedString` + `VisualTransformation`) cobrindo títulos (`#`), **negrito**, *itálico*, listas, citações (`>`), blocos de código e checklists (`- [ ]` / `- [x]`), sem usar WebView.
  - Modo de edição rápida com barra de formatação e modo de visualização com checklists interativos (clique atualiza o Markdown bruto no Room).
  - Acesso via alternador na aba Tarefas (preservando os 4 ícones da barra inferior), conversão bidirecional Nota ↔ Tarefa, indexação no `GlobalSearchFilter`, inclusão no `BackupManager` (JSON v4) e exportação/espelhamento opcional em arquivos `.md` via Storage Access Framework (SAF).
- Adicionar **Ordenação manual (Drag & Drop)** para tarefas:
  - Novo campo `sortOrder` em `TaskEntity` (`MIGRATION_4_5`), suporte no `BackupManager` e gesto de arraste na lista de tarefas (Inbox e Hoje) persistindo a ordem no Room.
- **Fora de escopo:** sincronização em nuvem, colaboração em tempo real, anexos binários/imagens em notas e permissão `INTERNET`.

## Capabilities

### New Capabilities
- `markdown-notes`: Criação, edição com destaque ao vivo, visualização interativa de checklists, busca global, backup JSON, conversão bidirecional para tarefas e exportação `.md` via SAF.
- `task-manual-reorder`: Reordenação manual de tarefas ativas por gesto de arraste (Drag & Drop) com persistência de `sortOrder` no Room e restauração no backup JSON.

### Modified Capabilities
<!-- Nenhuma spec existente em openspec/specs/ ainda; primeira change spec-driven do projeto. -->

## Impact

- **Banco de Dados (`Room`):** `AionfyDatabase` (`version = 4` → `5`, `MIGRATION_4_5`), `Entities.kt` (`NoteEntity`, `TaskEntity.sortOrder`), `Daos.kt`, `AionfyRepository.kt`.
- **Backup & Busca:** `BackupManager.kt` (`BackupSnapshot` v4 compatível com v1–v3), `GlobalSearchFilter.kt`, `SettingsSheet.kt` (opcional para pasta de espelhamento `.md`).
- **UI & Domínio:** `TasksScreen.kt`, `TasksViewModel.kt`, novo parser Markdown e componentes de editor/lista em `ui/notes/`, `MainActivity.kt` (ação do `+` quando em Notas).
- **Localização & Testes:** `values/strings.xml`, `values-en/strings.xml`, `values-es/strings.xml`, testes unitários para parser Markdown, ordenação manual e `BackupManagerTest`, além do build R8 (`assembleRelease`).
