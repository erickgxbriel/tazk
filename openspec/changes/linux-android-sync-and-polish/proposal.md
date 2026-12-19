# Proposal

## Why

O `tazk-linux` (`../tazk-linux`) já possui paridade funcional ampla com o Tazk Android, design dark fosco em **Rust + GPUI**, ícones **Lucide**, 38 testes (`cargo test` + `integration_tests` + `proptest` + `insta`), ícone squircle oficial e CI em GitHub Actions. Porém, ainda faltam 4 capacidades de alto impacto que diferenciam o Tazk de qualquer outro app de produtividade offline-first:

1. **Spans inline mistos nas Notas** (hoje **negrito/itálico/destaque/código** só estiliza a linha inteira).
2. **Tombstones (`deleted_at_millis`)** em `tasks`, `habits` e `smart_filters` para impedir ressurreição de itens excluídos durante o merge LWW.
3. **Lado Android do Syncthing** (para sincronização P2P real Android ↔ Linux sem conta/nuvem).
4. **Ícone de bandeja (system tray)** no Linux para manter lembretes e alarmes funcionando mesmo com a janela fechada.

## What Changes

- **Spans inline mistos nas Notas (`notes-inline-spans`)**:
  - Parser puro de trechos inline em `../tazk-linux/src/domain/markdown.rs` suportando `**negrito**`, `*itálico*`, `<u>sublinhado</u>`, `~~tachado~~`, `==destaque==` e `` `código` `` misturados na mesma frase (ex.: `"Reunião **urgente** às `10:00`"`).
  - Renderização de trechos estilizados lado a lado em `../tazk-linux/src/ui/notes.rs` sem perder clique-por-linha nem cursor `|`.
  - Cobertura com `proptest` garantindo zero panics em entradas Unicode e marcadores não fechados.
- **Tombstones LWW (`sync-tombstones`)**:
  - Adicionar `deleted_at_millis: Option<i64>` (`#[serde(default)]`) em `Task`, `Habit` e `SmartFilter` no `../tazk-linux/src/model.rs`, com migração idempotente `ensure_column` em `src/data/db.rs`.
  - Trocar exclusão física imediata por soft delete lógico onde necessário no merge LWW (`src/data/sync.rs`), garantindo que um item deletado com `updated_at_millis` mais recente vença e não volte a aparecer após sincronização.
  - Atualizar o snapshot `insta` (`backup_v7_contract.snap`) ou elevar a versão de contrato com retrocompatibilidade total.
- **Lado Android do Syncthing (`android-syncthing-lww`)**:
  - Adicionar `syncId`, `updatedAtMillis` e `deletedAtMillis` (retrocompatíveis) no banco Room / `BackupManager` do Tazk Android.
  - Implementar leitor/mesclador LWW no Android operando sobre a mesma pasta Syncthing (`tazk-sync.json`) com remapeamento de FKs (`subtasks`, `focusSessions`, `habitLogs`) por `syncId`.
  - Adicionar controles simples de escolha de pasta (SAF) e sincronização manual/ao abrir nas Configurações do Android.
- **System tray / lembretes em background (`linux-system-tray`)**:
  - Integrar ícone de bandeja via D-Bus / `StatusNotifierItem` (compatível com KDE Plasma Wayland e outros DEs modernos).
  - Opção nas Configurações para minimizar/fechar para a bandeja mantendo o loop de `collect_due_reminders` e `collect_due_habit_reminders` ativo em background.
  - Menu da bandeja com *Abrir Tazk*, *Novo Pomodoro* e *Sair*.
- **Fora de escopo**:
  - Qualquer serviço em nuvem, login/conta ou permissão de rede (`--share=network`).
  - Publicação na Play Store / Flathub (fica como etapa posterior após validação deste change).

## Capabilities

### New Capabilities

- `notes-inline-spans`: Parsing e renderização de formatação inline mista dentro da mesma linha no editor de Notas do `tazk-linux`.
- `sync-tombstones`: Soft delete lógico (`deleted_at_millis`) em `tasks`, `habits` e `smart_filters` para merge LWW seguro no `tazk-linux`.
- `android-syncthing-lww`: Sincronização offline P2P via pasta Syncthing no Tazk Android compatível com o contrato LWW do `tazk-linux`.
- `linux-system-tray`: Ícone de bandeja `StatusNotifierItem` no Linux para manter lembretes/alarmes ativos com a janela fechada.

### Modified Capabilities

*(Nenhuma spec existente em `openspec/specs/` é quebrada; os campos de sync são adicionados com defaults retrocompatíveis.)*
