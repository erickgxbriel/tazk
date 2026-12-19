# Tasks

## 1. Spans Inline Mistos nas Notas (`notes-inline-spans`)

- [x] 1.1 Implementar `InlineStyle`, `InlineSpan` e `parse_inline_spans(line: &str) -> Vec<InlineSpan>` em `../tazk-linux/src/domain/markdown.rs` com scanner linear seguro para Unicode (`**`, `*`, `<u></u>`, `~~`, `==`, `` ` ``) e delimitadores não fechados tratados como texto literal.
- [x] 1.2 Atualizar `../tazk-linux/src/ui/notes.rs` para renderizar `parse_inline_spans` nas linhas do editor (preservando clique-por-linha, checkboxes e cursor `|`).
- [x] 1.3 Adicionar testes unitários e `proptest` cobrindo spans mistos, acentos/emojis, marcadores órfãos e idempotência; verificar com `cargo test -j 2`.

## 2. Tombstones LWW (`sync-tombstones`)

- [x] 2.1 Adicionar `deleted_at_millis: Option<i64>` (`#[serde(default)]`) em `Task`, `Habit` e `SmartFilter` em `../tazk-linux/src/model.rs` e migração `ensure_column` em `../tazk-linux/src/data/db.rs`.
- [x] 2.2 Separar consultas ativas (UI) de consultas com tombstones (`export_snapshot`) e atualizar exclusão de tarefas/hábitos/smart filters em `../tazk-linux/src/app.rs` para gravar tombstone com `updated_at_millis = now`.
- [x] 2.3 Atualizar `merge_snapshots` em `../tazk-linux/src/data/sync.rs` para propagar tombstones LWW, adicionar testes de não-ressurreição e atualizar o snapshot `insta`; verificar com `cargo test -j 2`.

## 3. Lado Android do Syncthing (`android-syncthing-lww`)

- [x] 3.1 Adicionar colunas `syncId`, `updatedAtMillis` e `deletedAtMillis` com migração Room retrocompatível nas entidades Android correspondentes (`Task`, `Habit`, `Note`, `SmartFilter`).
- [x] 3.2 Implementar `SyncthingSyncManager.kt` espelhando o merge LWW do `tazk-linux` (`tazk-android.json`, remapeamento de FKs por `syncId` para `subtasks`, `focusSessions` e `habitLogs`, respeito a tombstones).
- [x] 3.3 Adicionar seleção de pasta (SAF) e ação "Sincronizar agora" em `SettingsSheet.kt` do Tazk Android (`tazk-android.json` via `DocumentFile`).
- [x] 3.4 Instalar JDK / configurar `JAVA_HOME` (ou abrir no Android Studio) e executar `./gradlew testDebugUnitTest --tests "com.tazk.app.data.SyncthingSyncManagerTest"` para validar o merge LWW, tombstones e remapeamento de FKs no Android.

## 4. System Tray & Lembretes em Background (`linux-system-tray`)

- [ ] 4.1 Adicionar preferência `close_to_tray: bool` (`#[serde(default)]`) em `../tazk-linux/src/data/prefs.rs` e toggle correspondente em `../tazk-linux/src/ui/settings.rs` (PT-BR/EN/ES).
- [ ] 4.2 Integrar `StatusNotifierItem` (`ksni`) compatível com KDE Plasma Wayland com menu (*Abrir*, *Pomodoro 25m*, *Sair*) e ícone oficial `tazk`.
- [ ] 4.3 Manter o loop de verificação de lembretes (`collect_due_reminders` e `collect_due_habit_reminders`) ativo enquanto o app estiver oculto na bandeja.

## 5. Verificação Final

- [ ] 5.1 Executar `cargo test -j 2`, `cargo clippy --all-targets` e um único `cargo build --release -j 2` em `../tazk-linux` (zero erros e zero warnings).
- [ ] 5.2 Validar sincronização real bidirecional Android ↔ Linux (criar, editar, concluir e excluir itens nos dois lados) e verificar comportamento da bandeja no KDE Plasma Wayland.
