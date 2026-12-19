# Tasks

## 1. Ícone Oficial do Tazk Android no Linux

- [x] 1.1 Gerar versões leves do ícone oficial do Tazk Android (`../tazk-linux/assets/tazk-icon-64.png` e `../tazk-linux/assets/tazk.png` 256×256) a partir de `inspirações/icon.png` / `ic_launcher_foreground.webp` e verificar dimensões e tamanho de arquivo (< 100 KB total).
- [x] 1.2 Embutir o ícone no `AssetSource` (`../tazk-linux/src/icons.rs`), exibi-lo ao lado de "Tazk" na sidebar (`../tazk-linux/src/ui/sidebar.rs`) e atualizar `../tazk-linux/assets/tazk.desktop` e as instruções de instalação no `README.md`; verificar compilação com `cargo check`.

## 2. Schema SQLite, Modelos e Backup JSON v2

- [x] 2.1 Conferir os nomes exatos dos campos `camelCase` no `BackupManager` do Tazk Android e estender `Task`, `Habit`, `HabitLog` e `BackupSnapshot` em `../tazk-linux/src/model.rs` com `SmartList`, `Note`, `TimeOfDay`, `sort_order`, `estimated_pomodoros`, `completed_pomodoros`, `duration_minutes`, `reminder_offsets`, `time_of_day`, `target_quantity`, `unit_label`, `goal_duration_days` e `quantity` (todos com `#[serde(default)]`); verificar round-trip de JSON legado com `cargo test`.
- [x] 2.2 Implementar migração idempotente (`ensure_column` + `CREATE TABLE IF NOT EXISTS smart_lists` e `notes`) e CRUD completo em `../tazk-linux/src/data/db.rs` (incluindo `export_snapshot` / `import_snapshot`); adicionar testes unitários cobrindo migração e round-trip JSON v2 com `cargo test`.

## 3. Módulos de Domínio Puros

- [x] 3.1 Criar `../tazk-linux/src/domain/smart_lists.rs` com avaliação dinâmica de regras (prioridade, recorrência, atraso/hoje/sem data, status) e testes unitários com `cargo test`.
- [x] 3.2 Criar `../tazk-linux/src/domain/markdown.rs` com parser leve de Markdown (títulos, listas, código, ênfase, checklists `- [ ]` / `- [x]`) e função `toggle_checklist_line` + testes unitários com `cargo test`.
- [x] 3.3 Criar `../tazk-linux/src/domain/reminders.rs` para detecção de lembretes locais vencidos com deduplicação em memória e atualizar `../tazk-linux/src/domain/search.rs` para incluir `notes`; verificar com `cargo test`.

## 4. Tarefas Avançadas & Integração com Foco

- [x] 4.1 Adicionar novas chaves de strings PT-BR, EN e ES em `../tazk-linux/src/i18n.rs` (Smart Lists, reordenação, Pomodoro, time blocking, lembretes, Agenda mensal, Hábitos evoluídos, Notas/Lixeira) e expandir `appearance_strings_have_full_parity` cobrindo 100% de paridade; verificar com `cargo test`.
- [x] 4.2 Atualizar `../tazk-linux/src/ui/tasks.rs` e `../tazk-linux/src/app.rs` com botões de reordenação manual (`sort_order`), barra/modal de Smart Lists, campos de `estimated_pomodoros`, `duration_minutes` e `reminder_offsets` no editor de tarefa, badges nos cards e disparo de lembretes locais via `notify-rust` no tick de 1s; verificar com `cargo test` e `cargo build`.
- [x] 4.3 Atualizar conclusão de sessão Pomodoro em `../tazk-linux/src/app.rs` para incrementar `completed_pomodoros` na tarefa vinculada e persistir no SQLite; verificar com teste unitário/integração.

## 5. Agenda Mensal, Time Blocking e Hábitos Evoluídos

- [x] 5.1 Adicionar os poucos SVGs Lucide adicionais necessários (`chevron-left`, `chevron-right`, `layout-grid`, `list`, `arrow-up-down`, `bell`, `file-text`, `pin`, `undo-2`) em `../tazk-linux/assets/icons/lucide/` e `src/icons.rs`.
- [x] 5.2 Atualizar `../tazk-linux/src/ui/calendar.rs` com alternância Semana/Mês, grade mensal navegável com indicadores de carga diária e blocos proporcionais de tempo (`HH:MM–HH:MM`) para tarefas com horário e duração; verificar com `cargo build`.
- [x] 5.3 Atualizar `../tazk-linux/src/ui/habits.rs` com agrupamento por período do dia (Qualquer hora, Manhã, Tarde, Noite), duração finita de meta, metas diárias de quantidade com contador, modo compacto e modal Overview de hábitos; verificar com `cargo test` e `cargo build`.

## 6. Módulo de Notas Markdown Offline

- [x] 6.1 Adicionar aba **Notas (`Ctrl+5`)** na sidebar (`../tazk-linux/src/ui/sidebar.rs`) e no roteador (`../tazk-linux/src/app.rs`).
- [x] 6.2 Criar `../tazk-linux/src/ui/notes.rs` com CRUD completo de notas Markdown, fixar nota, preview leve com checklists clicáveis (`toggle_checklist_line`), alternância grade/lista, lixeira com *soft delete*/restauração/exclusão permanente, conversão nota↔tarefa e exportação `.md` via `rfd`; integrar resultados de notas no overlay de Busca Global (`../tazk-linux/src/ui/search.rs`); verificar com `cargo build`.

## 7. Verificação Final

- [x] 7.1 Executar `cargo test`, `cargo clippy --all-targets` e `cargo build --release` em `../tazk-linux` garantindo zero erros e regressão zero em backups JSON v2 antigos e novos; confirmar explicitamente que o app Android (`assembleRelease`) não foi alterado.
- [ ] 7.2 Testar manualmente o binário release (ícone na sidebar/desktop, Smart Lists, reordenação, Pomodoro vinculado, lembrete local, Agenda mensal + time blocking, Hábitos evoluídos, Notas + checklist + lixeira + `.md` export).

## Workflow follow-up

- Arquivar `linux-gpui-sonora-redesign` e `linux-android-parity` após conclusão e validação.
