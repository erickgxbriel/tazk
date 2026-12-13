# Tasks

## 1. Persistência Room v6, Backup v5 e Helpers de Domínio

- [x] 1.1 Adicionar `durationMinutes: Int? = null` e `reminderOffsetsMinutes: String = ""` em `TaskEntity` (`Entities.kt`), atualizar `TazkDatabase` para `version = 6` com `MIGRATION_5_6` e verificar geração do schema Room.
- [x] 1.2 Atualizar `BackupSnapshot` (v5) e `BackupManager` para exportar/importar `durationMinutes` e `reminderOffsetsMinutes` mantendo compatibilidade com backups `v1–v4`, e adicionar testes em `BackupManagerTest.kt`.
- [x] 1.3 Implementar `TaskReminderOffsets.kt` (parse/format de offsets `"0,15,60,1440"` e `"none"`) e estender `TaskNaturalLanguageParser.kt` para intervalos `HH:mm-HH:mm` / `HHh-HHhMM`, com testes unitários cobrindo ambos.

## 2. Duração e Time Blocking no Editor e no Calendário

- [x] 2.1 Adicionar seletor de duração (`15m`, `30m`, `45m`, `1h`, `1h30`, `2h`) e exibição do intervalo (`HH:mm – HH:mm`) em `TaskEditorBottomSheet` (`TasksScreen.kt`) e `TasksViewModel.kt`.
- [x] 2.2 Atualizar `AgendaTimelineBuilder.kt` e `AgendaScreen.kt` para exibir blocos com horário de início–fim e altura proporcional à duração da tarefa, adicionando teste em `AgendaTimelineBuilderTest.kt`.

## 3. Visão Mensal no Calendário

- [x] 3.1 Estender `AgendaViewModel.kt` para alternar entre modo Semanal e Mensal, navegar entre meses (`previousMonth`/`nextMonth`) e calcular `dayLoadByEpoch` (tarefas pendentes + hábitos agendados no mês).
- [x] 3.2 Construir a grade mensal (`MonthCalendarGrid`) em `AgendaScreen.kt` com transição fluida Semanal ↔ Mensal e indicadores discretos de carga diária no tema AMOLED `#000000`.

## 4. Múltiplos Lembretes por Tarefa

- [x] 4.1 Adicionar seleção múltipla de lembretes antecipados (*Na hora*, *15 min*, *1 hora*, *1 dia*) em `TaskEditorBottomSheet` (`TasksScreen.kt`).
- [x] 4.2 Atualizar `TaskReminderScheduler.kt`, `TaskReminderReceiver.kt` e `BootReceiver.kt` para agendar/cancelar múltiplos alarmes determinísticos por `(taskId, offsetMinutes)` e exibir o contexto de antecedência na notificação.

## 5. Localização e Validação Final

- [x] 5.1 Adicionar todas as novas strings em `values/strings.xml` (PT-BR), `values-en/strings.xml` (EN) e `values-es/strings.xml` (ES) e confirmar 100% de paridade.
- [x] 5.2 Executar `./gradlew testDebugUnitTest assembleRelease` confirmando todos os testes passando, APK enxuto (~2,8 MB) e ausência de `android.permission.INTERNET`.
- [x] 5.3 Instalar e validar no aparelho via ADB (`adb install -r`) testando Time Blocking, Visão Mensal e múltiplos lembretes sem erros no `logcat`.
