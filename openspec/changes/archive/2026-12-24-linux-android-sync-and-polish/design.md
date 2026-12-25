# Design

## Architectural Principles

1. **Offline-first e zero nuvem**: toda sincronização acontece exclusivamente via arquivo JSON local compartilhado (ex.: pasta sincronizada pelo Syncthing).
2. **Retrocompatibilidade estrita**: backups antigos sem `syncId`, `updatedAtMillis` ou `deletedAtMillis` continuam carregando sem erros em ambos os apps (valores padrão seguros).
3. **Execução incremental e leve na CPU**: implementar e testar em fases independentes (primeiro `tazk-linux` puro, depois tombstones, depois Android, por último tray).

## Phase Design

### 1. `notes-inline-spans` (`../tazk-linux`)
- Novo tipo em `src/domain/markdown.rs`:
  ```rust
  #[derive(Debug, Clone, PartialEq, Eq)]
  pub enum InlineStyle {
      Plain,
      Bold,
      Italic,
      Underline,
      Strike,
      Highlight,
      Code,
  }

  #[derive(Debug, Clone, PartialEq, Eq)]
  pub struct InlineSpan {
      pub style: InlineStyle,
      pub text: String,
  }

  pub fn parse_inline_spans(line: &str) -> Vec<InlineSpan>
  ```
- Regras do scanner linear (`O(n)` sem regex):
  - Prioridade na detecção de delimitadores: `` ` ``, `**`, `~~`, `==`, `<u>...</u>`, `*`.
  - Delimitador sem par de fechamento é tratado como texto literal (nunca engole o resto da linha e nunca dá panic em Unicode multi-byte).
- UI em `src/ui/notes.rs`:
  - Substituir `strip_inline_markers` por `flex().flex_wrap().items_center()` (ou `StyledText` se suportado) renderizando cada `InlineSpan` com o estilo correspondente, mantendo o cursor `|` no fim da linha ativa.

### 2. `sync-tombstones` (`../tazk-linux`)
- Modelo (`src/model.rs`):
  - Adicionar `#[serde(default)] pub deleted_at_millis: Option<i64>` em `Task`, `Habit` e `SmartFilter`.
- Banco (`src/data/db.rs`):
  - `ensure_column` idempotente para `deleted_at_millis INTEGER` em `tasks`, `habits` e `smart_filters`.
  - `get_all_tasks` / `get_all_habits` / `get_all_smart_filters` retornam apenas ativos (`WHERE deleted_at_millis IS NULL`) para UI, enquanto `export_snapshot` inclui tombstones (para propagar exclusões).
  - Novo método `soft_delete_*` (grava `deleted_at_millis = now` e `updated_at_millis = now`).
- Merge LWW (`src/data/sync.rs`):
  - Comparação continua por `updated_at_millis` (maior vence, seja atualização ou tombstone).
  - Testes garantem que item deletado no dispositivo A com timestamp maior não ressuscita ao mesclar com dispositivo B mais antigo.
- Snapshot `insta`:
  - Atualizar `backup_v7_contract.snap` (ou subir `version` para `8` se o contrato Android exigir — manter `#[serde(default)]` preserva leitura de `v7`).

### 3. `android-syncthing-lww` (`app/`)
- Room migration incremental adicionando `syncId`, `updatedAtMillis` e `deletedAtMillis` nas entidades que ainda não têm.
- `SyncthingManager.kt` espelhando exatamente a lógica de `../tazk-linux/src/data/sync.rs`:
  - Leitura/escrita atômica (`.tmp` → rename) em `<pasta>/tazk-sync.json` via Android SAF (`DocumentFile`).
  - LWW por `syncId` + `updatedAtMillis`, preservando tombstones.
  - Remapeamento de chaves estrangeiras de `subtasks`, `focusSessions` e `habitLogs` pelo `syncId` da tarefa/hábito pai.
- UI em `SettingsScreen.kt`: botão para escolher pasta Syncthing + botão "Sincronizar agora" + status da última sincronização.

### 4. `linux-system-tray` (`../tazk-linux`)
- Avaliar crate leve `ksni` (StatusNotifierItem puro em Rust via D-Bus — ideal para KDE Plasma Wayland sem depender de GTK/AppIndicator antigo).
- Nova preferência `close_to_tray: bool` (default `true` ou `false`, configurável em `settings.rs`).
- Quando `close_to_tray` estiver ativo, ocultar a janela em vez de encerrar o processo e manter o tick de lembretes (`notify-rust`) ativo em thread/task leve.
- Menu da bandeja: *Abrir Tazk*, *Iniciar Pomodoro 25m*, *Sair*.
