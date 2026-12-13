# Proposal: Etapa 2 (`v0.6.0-beta`) — Time Blocking, Visão Mensal & Múltiplos Lembretes

## Why

O Tazk já possui tarefas com horário único (`dueTimeMinutes`), linha do tempo semanal no Calendário e lembrete único por tarefa via `AlarmManager`. Para aproximar o planejamento diário e mensal da experiência do TickTick — mantendo 100% offline, sem `android.permission.INTERNET` e APK leve — faltam três recursos integrados de alto impacto:
1. **Duração de tarefas e Time Blocking (`14:00 – 15:30`):** permitir definir duração (ou horário de término) para visualizar blocos proporcionais na linha do tempo do Calendário.
2. **Visão Mensal no Calendário:** alternar entre faixa *Semanal* e grade *Mensal* completa com indicadores visuais da carga de tarefas e hábitos por dia.
3. **Múltiplos lembretes por tarefa:** agendar alertas antecipados (ex.: *na hora*, *15 min antes*, *1 hora antes*, *1 dia antes*) sobre a infraestrutura atual de `AlarmManager`.

## What Changes

- **Room & Backup (`TazkDatabase` v6 / `BackupSnapshot` v5):**
  - Adicionar `durationMinutes: Int? = null` e `reminderOffsetsMinutes: String = ""` (lista CSV ordenada de offsets em minutos, ex.: `"0,30,1440"`, mantendo compatibilidade com tarefas existentes) em `TaskEntity`, com `MIGRATION_5_6` (`ALTER TABLE tasks ADD COLUMN ...`).
  - Atualizar `BackupManager` para exportar/importar os novos campos mantendo compatibilidade retroativa com backups `v1–v4`.
- **Duração & Time Blocking (`TaskEditorBottomSheet`, `AgendaTimelineBuilder`, `AgendaScreen`):**
  - Seletor rápido de duração no editor de tarefas (`15m`, `30m`, `45m`, `1h`, `1h30`, `2h` ou personalizado) e suporte leve no `TaskNaturalLanguageParser` (ex.: `14:00-15:30` / `14h-15h30`).
  - Exibição do intervalo (`14:00 – 15:30`) e altura proporcional à duração nos cards da linha do tempo do Calendário.
- **Visão Mensal no Calendário (`AgendaViewModel`, `AgendaScreen`):**
  - Alternância *Semanal | Mensal* no topo da aba Calendário usando `MonthCalendarGrid` em Compose puro, exibindo pontos/indicadores de carga (tarefas pendentes + hábitos agendados) por dia do mês e navegação entre meses.
- **Múltiplos Lembretes por Tarefa (`TaskReminderScheduler`, `TaskReminderReceiver`, `BootReceiver`):**
  - Chips multi-seleção de lembretes antecipados no editor de tarefas (*Na hora*, *15 min antes*, *1 hora antes*, *1 dia antes*).
  - Agendamento/cancelamento determinístico no `AlarmManager` usando `requestCode` único por `(taskId, offsetMinutes)` (com compatibilidade para o modo Alarme e ações rápidas *Concluir* / *Adiar 1h* / *Amanhã*).
- **Localização:** paridade 100% em `values/` (PT-BR), `values-en/` (EN) e `values-es/` (ES).

## Capabilities

### New Capabilities
- `task-time-blocking`: Definição de duração/intervalo de horário em tarefas e renderização proporcional de blocos de tempo na linha do tempo do Calendário.
- `calendar-month-view`: Grade mensal interativa no Calendário com alternância Semanal/Mensal e indicadores de carga diária.
- `task-multi-reminders`: Agendamento de múltiplos alertas antecipados por tarefa via `AlarmManager` e suporte em backups JSON.

### Modified Capabilities
- *(Nenhuma spec existente em `openspec/specs/` precisa ser alterada diretamente.)*

## Impact

- `Entities.kt`, `TazkDatabase.kt`, `BackupManager.kt`, `BackupManagerTest.kt`
- `TaskNaturalLanguageParser.kt`, `AgendaTimelineBuilder.kt`, `AgendaViewModel.kt`, `AgendaScreen.kt`
- `TasksScreen.kt`, `TasksViewModel.kt`, `TaskReminderScheduler.kt`, `TaskReminderReceiver.kt`, `BootReceiver.kt`
- `values/strings.xml`, `values-en/strings.xml`, `values-es/strings.xml`
