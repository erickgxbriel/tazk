# Design: Etapa 3 (`v0.7.0-beta`) — Smart Lists & Estimativa de Pomodoros

## Decisions
- **Room v7 (`MIGRATION_6_7`):**
  - `ALTER TABLE tasks ADD COLUMN estimatedPomodoros INTEGER DEFAULT NULL`
  - `ALTER TABLE tasks ADD COLUMN completedPomodoros INTEGER NOT NULL DEFAULT 0`
  - `CREATE TABLE IF NOT EXISTS smart_filters (...)`
- **Backup v6:** adiciona `smartFilters` e campos Pomodoro em `tasks`, mantendo leitura de backups `v1–v5`.
- **Smart Lists na UI:** integradas como chips na barra horizontal de filtros de `TasksScreen` (ao lado das `#tags`), com botão `+` abrindo `SmartFilterEditorSheet` em `FastBottomSheet`.
- **Pomodoro `2/4`:** seletor rápido no `TaskEditorBottomSheet`, badge compacto no `TaskCard` e incremento direto em `AppContainer.focusTimerEngine.onPersistSession`.
