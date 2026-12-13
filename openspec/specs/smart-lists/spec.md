# smart-lists Specification

## Purpose

TBD - created by archiving change v07-smart-lists-pomodoro-estimate. Update Purpose after archive.

## Requirements

### Requirement: Smart filter persistence and evaluation
O sistema SHALL permitir criar, editar, excluir e aplicar filtros personalizados (`SmartFilterEntity`) combinando prioridade (`TaskPriority?`), `#tag` (`String`) e janela de datas (`ANY`, `TODAY`, `NEXT_7_DAYS`, `OVERDUE`).

#### Scenario: Filtering active tasks by saved smart filter
- **WHEN** o usuário seleciona um filtro salvo na aba Tarefas (ex.: prioridade `HIGH`, tag `trabalho`, janela `NEXT_7_DAYS`)
- **THEN** o `SmartFilterEvaluator` SHALL retornar apenas as tarefas ativas que satisfazem todos os critérios definidos
