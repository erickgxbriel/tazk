# Tasks

- [x] 1.1 Adicionar `SmartFilterDueWindow`, `SmartFilterEntity`, `estimatedPomodoros` e `completedPomodoros` em `Entities.kt`; `SmartFilterDao` e `incrementCompletedPomodoros` em `Daos.kt`; `TazkDatabase` v7 (`MIGRATION_6_7`) e `TazkRepository.kt`.
- [x] 1.2 Atualizar `BackupSnapshot` (v6) e `BackupManager` + `BackupManagerTest.kt` para `smartFilters` e campos de Pomodoro mantendo compatibilidade `v1–v5`.
- [x] 2.1 Implementar `SmartFilterEvaluator.kt` e `SmartFilterEvaluatorTest.kt`.
- [x] 2.2 Integrar `smartFilters`, `selectedSmartFilterId` e `SmartFilterEditorSheet` (`FastBottomSheet`) em `TasksViewModel.kt` e `TasksScreen.kt`.
- [x] 3.1 Adicionar seletor de meta de Pomodoros no editor e badge `X/Y` no card de `TasksScreen.kt`, e incrementar `completedPomodoros` em `AppContainer.kt` ao concluir Pomodoro vinculado.
- [x] 4.1 Adicionar strings PT-BR / EN / ES com 100% de paridade e validar `./gradlew testDebugUnitTest assembleRelease` + ADB (`adb install -r`).
