# calendar-month-view Specification

## Purpose

TBD - created by archiving change v06-timeblock-month-reminders. Update Purpose after archive.

## Requirements

### Requirement: Weekly and monthly calendar mode toggle
A aba Calendário (`AgendaScreen` e `AgendaViewModel`) SHALL oferecer alternância fluida entre a faixa *Semanal* e a grade *Mensal* completa.

#### Scenario: Switching to monthly view and selecting a date
- **WHEN** o usuário alterna para a visualização Mensal, navega entre meses e toca em um dia do mês
- **THEN** o `selectedEpochDay` SHALL ser atualizado para o dia escolhido e a lista/linha do tempo abaixo MUST exibir as tarefas e hábitos daquele dia

### Requirement: Daily workload indicators in month grid
A grade mensal SHALL exibir indicadores visuais discretos em cada dia indicando a presença/carga de tarefas pendentes e hábitos agendados, preservando o tema AMOLED `#000000`.

#### Scenario: Day cell reflects scheduled load
- **WHEN** um dia do mês possui tarefas pendentes ou hábitos programados
- **THEN** a célula do dia na grade mensal MUST exibir indicadores visuais proporcionais (ex.: até 3 pontos ou barra sutil de carga) sem poluir a leitura dos números
