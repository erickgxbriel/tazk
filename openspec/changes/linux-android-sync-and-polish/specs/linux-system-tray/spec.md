# Spec: linux-system-tray

## Purpose

Permitir que o `tazk-linux` continue disparando lembretes e alarmes locais mesmo quando a janela principal estiver fechada/oculta.

## ADDED Requirements

### Requirement: Close to Tray Preference
O `UserPrefs` em `../tazk-linux/src/data/prefs.rs` SHALL expor `close_to_tray: bool` com `#[serde(default)]` e controle nas Configurações (PT-BR, EN e ES).

#### Scenario: Closing window with tray enabled
- **WHEN** `close_to_tray` está ativo e o usuário fecha a janela principal
- **THEN** o app MUST permanecer ativo na bandeja do sistema (`StatusNotifierItem`) mantendo a verificação periódica de lembretes

### Requirement: Tray Quick Actions
O ícone de bandeja SHALL oferecer ações rápidas para abrir a janela, iniciar um Pomodoro de 25 minutos ou encerrar o app completamente.

#### Scenario: Exiting completely from tray
- **WHEN** o usuário seleciona *Sair* no menu da bandeja
- **THEN** o processo `tazk` MUST encerrar de forma limpa
