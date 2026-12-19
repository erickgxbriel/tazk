# Spec: linux-app-icon

## Purpose

Garante que o `tazk-linux` utilize o ícone oficial do Tazk Android de forma consistente no binário, na sidebar e na integração com o desktop Linux (`.desktop` e `hicolor`).

## ADDED Requirements

### Requirement: Official Tazk Android icon bundled for Linux
The Linux application SHALL bundle the official Tazk Android launcher icon artwork (`ic_launcher_foreground.webp` / `inspirações/icon.png`) resized into lightweight PNG assets without relying on external filesystem paths.

#### Scenario: Viewing the app icon inside the sidebar
- **WHEN** the user launches `tazk-linux`
- **THEN** the sidebar header MUST display the embedded Tazk Android icon cleanly beside the app title

#### Scenario: Installing desktop integration assets
- **WHEN** the user installs `tazk-linux` locally using the documented install commands
- **THEN** `assets/tazk.desktop` and the `hicolor` icon files MUST point to the official Tazk icon so desktop launchers display it accurately
