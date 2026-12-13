# task-time-blocking Specification

## Purpose

TBD - created by archiving change v06-timeblock-month-reminders. Update Purpose after archive.

## Requirements

### Requirement: Task duration persistence and parsing
O sistema SHALL permitir associar uma duração em minutos (`durationMinutes: Int?`) às tarefas com horário definido, persistindo no Room (`TaskEntity`, `MIGRATION_5_6`) e no `BackupManager` (`BackupSnapshot` v5) com compatibilidade para backups anteriores.

#### Scenario: User sets task duration in editor
- **WHEN** o usuário define um horário inicial (ex.: `14:00`) e seleciona uma duração (ex.: `90` minutos) no editor de tarefas e salva
- **THEN** a tarefa MUST ser persistida com `dueTimeMinutes = 840` e `durationMinutes = 90`, e exibida com o intervalo `14:00 – 15:30`

#### Scenario: Natural language time range parsing
- **WHEN** o usuário digita um intervalo na entrada rápida (ex.: `"Reunião amanhã 14:00-15:30"` ou `"Estudar 19h-20h30"`)
- **THEN** o `TaskNaturalLanguageParser` SHALL extrair `dueTimeMinutes` e calcular `durationMinutes` automaticamente (quando o horário final for maior que o inicial)

### Requirement: Proportional time blocks in Agenda timeline
A linha do tempo da aba Calendário (`AgendaTimelineBuilder` e `AgendaScreen`) SHALL exibir blocos com faixa de horário (`HH:mm – HH:mm`) e altura proporcional à duração da tarefa.

#### Scenario: Time block height scales with duration
- **WHEN** uma tarefa na linha do tempo possui `durationMinutes` definido (ex.: `30` min vs `120` min)
- **THEN** o card correspondente MUST exibir o horário de início e fim e ter altura visual proporcional (limitada entre um mínimo legível e um máximo razoável)
