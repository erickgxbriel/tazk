# task-manual-reorder Specification

## Purpose

Capacidade de ordenação manual de tarefas ativas via gesto de arraste (Drag & Drop) dentro das visualizações de lista (Inbox e Hoje), persistindo a ordem escolhida localmente no Room e no backup JSON.

## Requirements

### Requirement: Persistent Manual Task Ordering
The system SHALL store an explicit `sortOrder` integer on `TaskEntity` (via Room `MIGRATION_4_5`) and sort active tasks in Inbox and Today lists by `sortOrder ASC` followed by existing priority/date tie-breakers.

#### Scenario: Reordering active tasks by drag-and-drop
- **WHEN** the user long-presses and drags an active task card to a new position in Inbox or Today
- **THEN** the list animates smoothly to the new order and persists updated `sortOrder` values in Room so the order remains intact after closing and reopening the app

### Requirement: Backup Compatibility for Task Sort Order
The system SHALL serialize `sortOrder` in `BackupManager` JSON exports and default missing `sortOrder` values cleanly when importing older backup snapshots.

#### Scenario: Importing legacy tasks without sortOrder
- **WHEN** `BackupManager.fromJson` parses a task object missing the `sortOrder` field
- **THEN** it assigns a deterministic default (`0`) without failing import
