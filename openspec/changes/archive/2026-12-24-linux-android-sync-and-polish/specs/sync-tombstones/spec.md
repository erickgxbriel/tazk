# Spec: sync-tombstones

## Purpose

Impedir que tarefas, hábitos e filtros inteligentes excluídos em um dispositivo reapareçam após sincronização LWW via Syncthing.

## ADDED Requirements

### Requirement: Logical Deletion Fields
`Task`, `Habit` e `SmartFilter` em `../tazk-linux/src/model.rs` SHALL possuir `deleted_at_millis: Option<i64>` com `#[serde(default)]`, garantindo leitura retrocompatível de backups antigos.

#### Scenario: Loading legacy backup without tombstones
- **WHEN** um arquivo JSON v7 sem `deletedAtMillis` em tarefas/hábitos/filtros é importado
- **THEN** o desserializador MUST assumir `None` (item ativo) sem falhar

### Requirement: Tombstones Win in LWW Merge
O `merge_snapshots` em `../tazk-linux/src/data/sync.rs` SHALL comparar `updated_at_millis` independentemente de o registro ser ativo ou tombstone.

#### Scenario: Deleted item is not resurrected by older peer
- **WHEN** o dispositivo A exclui uma tarefa (`deleted_at_millis = Some(5000)`, `updated_at_millis = 5000`) e o dispositivo B possui a mesma tarefa ativa com `updated_at_millis = 2000`
- **THEN** o resultado do merge MUST manter o tombstone e a UI MUST NOT exibir a tarefa excluída
