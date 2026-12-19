# Design

## Context

O `tazk-linux` (`../tazk-linux`) já opera sobre **Rust + GPUI (fork do Sonora)** com:
- Design system translúcido (`theme.rs`, `ui/glass.rs`, `ui/metrics.rs`), opacidade padrão `100%` (modo escuro) e `backdrop_blur`/`backdrop_saturate`/`backdrop_tint`.
- Motor de animações físicas do Sonora (`ui/motion.rs`: `Sprung`, `Pressing`, `Veiled`, `Fading`, `Rising`, `rising_staggered`).
- Pacote único **Lucide** embutido via `include_bytes!` em `src/icons.rs`.
- Persistência local em SQLite (`src/data/db.rs`), backup JSON v2 (`src/data/backup.rs`), preferências em `src/data/prefs.rs`, domínio puro em `src/domain/` e i18n PT-BR/EN/ES em `src/i18n.rs`.

O ícone oficial do Tazk Android está em `/home/gabriel/Documentos/tazk/inspirações/icon.png` (1.3 MB) e `/home/gabriel/Documentos/tazk/app/src/main/res/drawable-nodpi/ic_launcher_foreground.webp`.

Ver `proposal.md` para motivação e escopo.

## Goals / Non-Goals

**Goals:**
- Atingir paridade funcional offline-first entre `tazk-linux` e as specs do Tazk Android sem perder velocidade, leveza ou a linguagem visual do Sonora + Lucide.
- Evoluir o SQLite local via migrações idempotentes (`ALTER TABLE` / `CREATE TABLE IF NOT EXISTS`) sem quebrar bancos existentes.
- Manter compatibilidade bidirecional de JSON v2 entre Tazk Android e `tazk-linux` usando `#[serde(default)]` em todos os novos campos e coleções.
- Manter regras de negócio puras e testáveis em `src/domain/` (Smart Lists, Markdown/checklist parser, time blocks, lembretes, streaks/metas de hábitos).

**Non-Goals:**
- Não alterar nenhum arquivo do app Android (`app/`, Room, Widgets, APK).
- Não implementar biometria de hardware Android, Android SAF, Launcher Shortcuts Android ou exportação PDF pesada.
- Não adicionar dependências de rede, telemetria ou outros pacotes de ícones além do Lucide.

## Decisions

### D1: Ícone oficial do Tazk Android redimensionado e embutido
- **Decisão**: Gerar PNGs leves (64×64 para UI interna / sidebar embutido em `assets/tazk-icon-64.png`, e 256×256 para `hicolor` em `assets/tazk.png`) a partir de `inspirações/icon.png` (ou `ic_launcher_foreground.webp`), mantendo o binário leve e atualizando `assets/tazk.desktop` e `README.md`.
- **Motivo**: Evita embutir o arquivo original de 1.3 MB dentro do binário Rust.

### D2: Migração SQLite idempotente em `src/data/db.rs`
- **Decisão**: Executar `CREATE TABLE IF NOT EXISTS` para `smart_lists` e `notes`, e helper `ensure_column(conn, table, col, sql_type)` (consultando `PRAGMA table_info`) para adicionar com segurança em bancos existentes:
  - `tasks`: `sort_order INTEGER NOT NULL DEFAULT 0`, `estimated_pomodoros INTEGER`, `completed_pomodoros INTEGER NOT NULL DEFAULT 0`, `duration_minutes INTEGER`, `reminder_offsets_json TEXT NOT NULL DEFAULT '[]'`.
  - `habits`: `time_of_day TEXT NOT NULL DEFAULT 'ANYTIME'`, `target_quantity INTEGER`, `unit_label TEXT`, `goal_duration_days INTEGER`.
  - `habit_logs`: `quantity INTEGER NOT NULL DEFAULT 1`.
- **Motivo**: Zero risco de perda de dados em usuários que já têm `tazk.db` criado pela v0.1/v0.2.

### D3: Módulos de domínio puros e testáveis em `src/domain/`
- **Decisão**: Criar módulos sem dependência de GPUI:
  - `src/domain/smart_lists.rs`: avaliação de filtros salvos (`SmartListRule`).
  - `src/domain/markdown.rs`: parser leve de Markdown (títulos, listas, código, ênfase, checklists `- [ ]` / `- [x]`) + toggle seguro de linha por índice.
  - `src/domain/reminders.rs`: cálculo de lembretes locais vencidos com dedup em memória `(task_id, epoch_day, due_time, offset_min)` disparados no loop de tick de 1s já existente em `TazkApp`.
- **Motivo**: Facilita cobertura completa com `cargo test` em milissegundos.

### D4: Manter JSON v2 compatível com Android
- **Decisão**: Todos os novos campos em `Task`, `Habit`, `HabitLog` e `BackupSnapshot` (`smart_lists`, `notes`) usam `#[serde(default)]` e `#[serde(rename_all = "camelCase")]`. Backups antigos do Android ou do Linux continuam importando sem erro.

### D5: Reuso do design system Sonora + ícones Lucide
- **Decisão**: A nova aba **Notas (`Ctrl+5`)**, os modais de **Smart Lists**, **Overview de Hábitos** e **Lixeira de Notas** reutilizam exclusivamente `glass_card`, `modal_overlay` (com `fading` frost separado atrás do `rising` content), `Pressing`, `rising_staggered` e ícones Lucide embutidos (adicionando apenas os poucos SVGs Lucide necessários, ex.: `file-text`, `pin`, `trash`, `layout-grid`, `list`, `bell`, `arrow-up-down`, `chevron-left`, `chevron-right` — todos já disponíveis em `../tazk-linux/sonora/assets/icons/lucide/`!).

## Risks / Trade-offs

- **[Risk] Divergência de nomes camelCase no JSON v2 entre Android e Linux** → Conferir os nomes exatos dos campos nos DTOs de backup do app Android (`BackupManager`) antes de finalizar `src/model.rs`.
- **[Risk] Loop de tick de 1s verificar lembretes repetidamente** → Manter `HashSet<(i64, i64, i32, i32)>` de notificações já disparadas na sessão em `TazkApp`.
- **[Risk] Crescimento do tempo de `cargo build` ao adicionar views** → Manter crate único e usar módulos enxutos em `src/ui/`; compilar apenas após cada fase concluída.
- **[Risk] Paridade de strings entre PT-BR, EN e ES** → Expandir o teste unitário `i18n::tests` cobrindo todas as novas chaves adicionadas.

## Migration Plan

1. **Fase 1 (Ícone)**: Gerar `assets/tazk-icon-64.png` e `assets/tazk.png` a partir do ícone oficial do Tazk Android, registrar em `LucideAssets`/sidebar e atualizar `assets/tazk.desktop` e `README.md`.
2. **Fase 2 (Dados & Backup)**: Evoluir `src/model.rs`, `src/data/db.rs` (migrações idempotentes) e `src/data/backup.rs` com testes unitários de migração e round-trip JSON v2.
3. **Fase 3 (Domínio)**: Implementar `src/domain/smart_lists.rs`, `src/domain/markdown.rs` e `src/domain/reminders.rs` + atualizar `src/domain/search.rs` para incluir notas.
4. **Fase 4 (Tarefas & Foco)**: UI de `sort_order`, Smart Lists, `estimated_pomodoros`/`completed_pomodoros` (incremento automático no Foco), `duration_minutes` e lembretes múltiplos.
5. **Fase 5 (Agenda & Hábitos)**: Modo mensal + indicadores de carga + blocos proporcionais na Agenda; períodos do dia, metas finitas/quantidade, modo compacto e Overview em Hábitos.
6. **Fase 6 (Notas)**: Nova aba Notas (`Ctrl+5`) com CRUD, preview Markdown, checklists clicáveis, grade/lista, lixeira/restauração, conversão nota↔tarefa, busca global e exportação `.md`.
7. **Fase 7 (Verificação)**: `cargo test`, `cargo clippy --all-targets`, `cargo build --release` e validação de paridade PT-BR/EN/ES.
