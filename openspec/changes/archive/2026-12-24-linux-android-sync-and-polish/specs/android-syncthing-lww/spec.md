# Spec: android-syncthing-lww

## Purpose

Habilitar sincronização offline P2P bidirecional entre Tazk Android e Tazk Linux através de uma pasta compartilhada pelo Syncthing, sem conta ou servidor em nuvem.

## ADDED Requirements

### Requirement: Shared LWW Sync Contract
O Tazk Android SHALL ler e gravar `tazk-sync.json` com os mesmos campos `camelCase`, `syncId`, `updatedAtMillis` e `deletedAtMillis` utilizados pelo `tazk-linux`.

#### Scenario: Atomic sync file write
- **WHEN** o Tazk Android exporta o snapshot após merge
- **THEN** a gravação MUST ser feita em arquivo temporário seguida de substituição atômica para evitar corrupção pelo Syncthing

### Requirement: Foreign Key Remapping by Sync ID
Ao mesclar `subtasks`, `focusSessions` e `habitLogs`, o Android SHALL remapear `taskId` e `habitId` usando o `syncId` da entidade pai correspondente.

#### Scenario: Subtask created on Linux arrives on Android
- **WHEN** uma tarefa e sua subtarefa criadas no Linux são mescladas em um banco Android com IDs numéricos diferentes
- **THEN** a subtarefa MUST permanecer vinculada à tarefa correta no Room
