# Proposal: Etapa 3 (`v0.7.0-beta`) — Smart Lists & Estimativa de Pomodoros

## Why

Para completar o roadmap de organização avançada e foco mantendo o Tazk 100% offline e minimalista:
1. **Filtros personalizados (Smart Lists):** permitir salvar combinações de prioridade, `#tag` e janela de datas diretamente no Room, acessíveis por pílulas discretas na barra de filtros da aba Tarefas.
2. **Estimativa de Pomodoros (`2/4`):** permitir definir uma meta de ciclos de foco por tarefa e incrementar automaticamente o contador ao concluir sessões Pomodoro vinculadas a essa tarefa.

## What Changes

- **Room v7 & Backup v6:**
  - `SmartFilterEntity` + `SmartFilterDao` (`smart_filters`).
  - `estimatedPomodoros: Int? = null` e `completedPomodoros: Int = 0` em `TaskEntity`, com `MIGRATION_6_7`.
  - Atualização de `BackupSnapshot` (v6) mantendo compatibilidade retroativa com `v1–v5`.
- **Smart Lists (`SmartFilterEvaluator`, `SmartFilterEditorSheet`, `TasksScreen`, `TasksViewModel`):**
  - Pílula `+ Filtro` / filtros salvos na linha de tags das abas `Entrada` e `Hoje`, modal em `FastBottomSheet` para criar/editar/excluir filtros por nome, prioridade, `#tag` e janela de datas (*Qualquer data*, *Hoje*, *Próximos 7 dias*, *Atrasadas*).
- **Estimativa de Pomodoros (`TasksScreen`, `AppContainer`, `TaskDao`):**
  - Seletor discreto de meta de Pomodoros (`1`, `2`, `3`, `4`, `6`, `8`) no editor de tarefas, badge `2/4` nos cards e incremento automático ao concluir Pomodoro vinculado em `AppContainer.kt`.

## Capabilities

### New Capabilities
- `smart-lists`: Criação, persistência, edição e avaliação local de filtros personalizados combinando prioridade, `#tag` e janela de datas.
- `task-pomodoro-estimate`: Meta de blocos Pomodoro por tarefa, exibição de progresso (`X/Y`) e incremento automático ao finalizar sessões de foco vinculadas.

## Impact

- `Entities.kt`, `Daos.kt`, `TazkDatabase.kt`, `TazkRepository.kt`, `BackupManager.kt`, `AppContainer.kt`
- `SmartFilterEvaluator.kt`, `TasksViewModel.kt`, `TasksScreen.kt`
- `values/strings.xml`, `values-en/strings.xml`, `values-es/strings.xml`
