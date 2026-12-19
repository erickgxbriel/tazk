# Proposal

## Why

O `tazk-linux` (`../tazk-linux`) já concluiu a migração para **Rust + GPUI** (fork do Sonora) com vidro fosco, blur/saturação reais, animações físicas por molas e ícones **Lucide**. No entanto, ele ainda cobre apenas o subconjunto básico de tarefas, agenda semanal, foco e hábitos, enquanto o Tazk Android já possui 11 specs implementadas em `openspec/specs/` (`smart-lists`, `task-manual-reorder`, `task-pomodoro-estimate`, `task-time-blocking`, `task-multi-reminders`, `calendar-month-view`, `habits-evolution`, `markdown-notes`, `notes-block-editor`, `notes-enhancements`, `launcher-polish`). Além disso, o `tazk-linux` ainda usa o SVG antigo em `assets/tazk.svg` em vez do ícone oficial do Tazk Android (`ic_launcher_foreground.webp` / `inspirações/icon.png`).

## What Changes

- **Ícone oficial do Tazk Android no Linux**: exportar e instalar o ícone do Tazk Android em `../tazk-linux/assets/` (PNG multi-resolução + SVG/fallback), atualizar `assets/tazk.desktop`, embutir no cabeçalho da sidebar e configurar ícone da janela quando suportado pelo Wayland/X11.
- **Evolução retrocompatível do schema SQLite e Backup JSON v2**: adicionar tabelas/colunas opcionais (`sort_order`, `estimated_pomodoros`, `completed_pomodoros`, `duration_minutes`, `reminder_offsets_json`, `smart_lists`, `notes`, campos de evolução de hábitos) preservando migração automática de bancos antigos e compatibilidade total de import/export JSON com o Tazk Android.
- **Tarefas avançadas (`linux-tasks-parity`)**:
  - Smart Lists (filtros salvos por prioridade, recorrência, data/atraso e status).
  - Reordenação manual persistente (`sort_order`).
  - Estimativa e progresso de Pomodoros por tarefa (incrementado automaticamente ao concluir um ciclo de Foco vinculado).
  - Time blocking com duração (`duration_minutes`).
  - Múltiplos lembretes por tarefa (`reminder_offsets_json`) disparados localmente via `notify-rust`.
- **Agenda completa (`linux-calendar-parity`)**:
  - Alternância entre visualização semanal e mensal (`calendar-month-view`) com indicadores de carga diária.
  - Blocos de tempo proporcionais na timeline diária para tarefas com horário e duração.
- **Hábitos evoluídos (`linux-habits-parity`)**:
  - Seções por período do dia (manhã, tarde, noite, qualquer hora), duração finita de meta, metas diárias de quantidade, modo compacto e painel de visão geral (*Overview*).
- **Notas Markdown offline (`linux-notes-parity`)**:
  - Nova aba **Notas (`Ctrl+5`)** na sidebar com CRUD completo 100% offline.
  - Preview/formatação leve de Markdown e blocos de checklist interativos.
  - Layout alternável entre grade e lista, lixeira com *soft delete* e restauração.
  - Conversão bidirecional nota ↔ tarefa, inclusão na Busca Global (`Ctrl+K`) e exportação `.md` via diálogo nativo (`rfd`).
- **Fora de escopo**:
  - Qualquer modificação no código do app Android (`app/`, Room, Widgets, APK).
  - Biometria de hardware Android (bloqueio biométrico), Android SAF, Android Launcher Shortcuts, ícone monocromático de statusbar Android e sync em nuvem/permissão de rede.
  - Exportação nativa de PDF via biblioteca pesada (fica como follow-up opcional se necessário).
  - Qualquer alteração nos ícones Lucide embutidos (mantém apenas Lucide por leveza).

## Capabilities

### New Capabilities

- `linux-app-icon`: Ícone oficial do Tazk Android aplicado no `tazk-linux` (assets embutidos, sidebar, `.desktop` e pacote `hicolor`).
- `linux-tasks-parity`: Paridade de tarefas avançadas no Linux (Smart Lists, reordenação manual persistente, estimativa/progresso de Pomodoro, time blocking e múltiplos lembretes locais).
- `linux-calendar-parity`: Paridade da Agenda no Linux (alternância semanal/mensal, indicadores de carga na grade mensal e blocos proporcionais de tempo).
- `linux-habits-parity`: Paridade de hábitos evoluídos no Linux (períodos do dia, metas finitas, metas de quantidade diária, visualização compacta e painel Overview).
- `linux-notes-parity`: Paridade do módulo de Notas Markdown offline no Linux (aba Notas `Ctrl+5`, checklist interativo, grade/lista, lixeira/restauração, conversão nota↔tarefa, busca global e exportação `.md`).

### Modified Capabilities

*(Nenhuma — as specs existentes em `openspec/specs/` cobrem apenas o app Android.)*

## Impact

- **Repositório alvo**: `../tazk-linux` (`assets/`, `src/model.rs`, `src/data/db.rs`, `src/data/backup.rs`, `src/domain/*`, `src/i18n.rs`, `src/app.rs`, `src/ui/*`, `src/icons.rs`, `src/main.rs`).
- **Android / Room / BackupManager / Busca Global / Widgets / APK**: Nenhum impacto no app Android; o JSON v2 no Linux adiciona campos com `#[serde(default)]` mantendo import/export bidirecional seguro com backups do Android.
- **Idiomas**: Paridade de 100% em PT-BR, EN e ES em `../tazk-linux/src/i18n.rs`.
- **Verificação**: `cargo test`, `cargo clippy --all-targets` e `cargo build --release` em `../tazk-linux`.
