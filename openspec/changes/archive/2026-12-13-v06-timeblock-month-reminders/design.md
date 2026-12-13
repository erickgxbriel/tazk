# Design: Etapa 2 (`v0.6.0-beta`) — Time Blocking, Visão Mensal & Múltiplos Lembretes

## Context

- **App:** Tazk (Android, Kotlin 2.1, Jetpack Compose, Room, Material 3, AMOLED `#000000` + Obsidian + Liquid Glass).
- **Restrições:** 100% offline (`No Internet Permission`), APK enxuto (~2,8 MB), todos os modais em `FastBottomSheet`, paridade 100% em `values/`, `values-en/`, `values-es/`.

## Decisions

### 1. Schema Room v6 & Backup v5
- Adicionar em `TaskEntity`:
  - `val durationMinutes: Int? = null`
  - `val reminderOffsetsMinutes: String = ""` (CSV de inteiros ordenados, ex.: `"0,15,60"`; vazio = comportamento padrão equivalente a `"0"` quando houver data + hora, preservando compatibilidade com tarefas existentes).
- `TazkDatabase`: incrementar `version = 6` e implementar `MIGRATION_5_6`:
  - `ALTER TABLE tasks ADD COLUMN durationMinutes INTEGER DEFAULT NULL`
  - `ALTER TABLE tasks ADD COLUMN reminderOffsetsMinutes TEXT NOT NULL DEFAULT ''`
- `BackupSnapshot`: incrementar `version = 5`, serializar/desserializar `durationMinutes` e `reminderOffsetsMinutes` mantendo leitura de backups `v1–v4`.

### 2. Duração & Time Blocking
- **`TaskNaturalLanguageParser`**: estender o parser de horário para reconhecer intervalos `HH:mm-HH:mm` / `HHh-HHhMM` (ex.: `14:00-15:30`, `14h-15h`) preenchendo `dueTimeMinutes` e `durationMinutes`.
- **`TaskEditorBottomSheet`**: quando a tarefa tiver horário definido, exibir chips compactos de duração (`15m`, `30m`, `45m`, `1h`, `1h30`, `2h`) e mostrar o intervalo resultante (`14:00 – 15:30`).
- **`AgendaTimelineBuilder` & `AgendaScreen`**:
  - `AgendaTimelineEntry.TaskEntry` passa a expor `durationMinutes: Int?` via `task.durationMinutes`.
  - Na UI da timeline (`AgendaScreen.kt`), calcular `endMinutes = (timeMinutes + durationMinutes) % 1440` para exibir `"14:00 – 15:30"` e escalar a altura mínima do bloco proporcionalmente (`baseHeight + extraDp` limitado entre `56.dp` e `168.dp` para manter a leitura limpa no celular).

### 3. Visão Mensal no Calendário
- **`AgendaViewModel`**:
  - Adicionar `isMonthView: Boolean` (ou `CalendarViewMode { WEEK, MONTH }`) e observar as tarefas e logs de hábitos no intervalo do mês corrente (`monthStartEpoch..monthEndEpoch`), computando `dayLoadByEpoch: Map<Long, Int>` (soma de tarefas pendentes + hábitos agendados no dia).
  - Métodos `toggleCalendarMode()`, `previousMonth()`, `nextMonth()`.
- **`AgendaScreen`**:
  - Alternância suave (`AnimatedContent` / `animateContentSize`) entre a faixa semanal de 7 dias e a grade mensal de 7 colunas × 5–6 semanas em Compose puro.
  - Cada célula do mês exibe o número do dia, destaque no dia selecionado / hoje e até 3 pontos discretos (`SilverSecondary`/`SilverPrimary`) representando a carga do dia.

### 4. Múltiplos Lembretes por Tarefa
- **Helper `TaskReminderOffsets`**:
  - Presets suportados: `0` (*Na hora*), `15` (*15 min antes*), `60` (*1 hora antes*), `1440` (*1 dia antes*).
  - Funções puras `parseOffsets(raw: String): List<Int>` e `formatOffsets(offsets: Collection<Int>): String` (se vazio e houver horário, assume `listOf(0)` para manter compatibilidade com lembretes existentes, ou permite desmarcar todos explicitamente usando `"none"` — melhor: se `raw == ""` usa `[0]` por padrão para tarefas antigas, e se o usuário desmarcar todos grava `"-"` ou permite escolher). Vamos padronizar: `""` = padrão `[0]` (na hora); `"none"` = sem lembrete; `"0,15,60"` = offsets ativos!
- **`TaskReminderScheduler`**:
  - `requestCode(taskId: Long, offsetMinutes: Int): Int` determinístico (ex.: `(taskId * 10007 + offsetMinutes).toInt()`).
  - `schedule(task)` cancela possíveis offsets conhecidos (`0, 15, 60, 1440`) e agenda cada offset ativo cujo `triggerTime` seja futuro.
  - `cancel(taskId)` cancela todos os offsets conhecidos para aquele `taskId`.
  - `TaskReminderReceiver` exibe no subtítulo/texto o contexto do lembrete quando antecipado (ex.: *"Em 15 min"* / *"Em 1 hora"* / *"Amanhã"*) passando `EXTRA_OFFSET_MINUTES` no `Intent`.

## Risks & Trade-offs
- **`PendingIntent` requestCodes ao cancelar tarefa editada:** como o conjunto de offsets suportados é finito (`0, 15, 60, 1440`), cancelar todos os presets conhecidos no `cancel(taskId)` garante que nenhum alarme órfão permaneça ativo mesmo após edição dos offsets.
- **Compatibilidade com Room & Backup:** `MIGRATION_5_6` usa `ALTER TABLE ADD COLUMN` com valores default seguros, sem perda de dados.
