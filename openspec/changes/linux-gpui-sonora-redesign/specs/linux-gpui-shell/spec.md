# Spec: linux-gpui-shell

## Purpose

Define o comportamento da janela principal e do shell de navegação do `tazk-linux`, incluindo transparência e blur nativo do compositor Linux (Wayland/X11), detecção de suporte a blur, sidebar fixa translúcida e atalhos globais de teclado.

## ADDED Requirements

### Requirement: Native window backdrop and compositor blur detection
The application window SHALL support translucent backgrounds and compositor-level blur on Linux (Wayland and X11), dynamically detecting whether the active compositor supports background blur.

#### Scenario: Compositor supports background blur
- **WHEN** the user enables window blur and the compositor reports blur support
- **THEN** the window MUST request a blurred background appearance and render its root background with the configured opacity

#### Scenario: Compositor does not support background blur
- **WHEN** the active compositor does not support background blur (or support changes while running)
- **THEN** the application MUST fall back cleanly to a transparent or opaque window background without crashing and disable or hide the compositor-blur toggle in Settings

### Requirement: Persistent frosted navigation shell
The shell SHALL provide a persistent left sidebar and a main content viewport supporting instant switching among Tasks, Calendar, Focus, and Habits, plus quick access to Search, Stats, and Settings.

#### Scenario: Navigating via sidebar or keyboard shortcuts
- **WHEN** the user clicks a tab in the sidebar or presses `Ctrl+1`, `Ctrl+2`, `Ctrl+3`, or `Ctrl+4`
- **THEN** the shell MUST switch to the corresponding view immediately and update the active navigation indicator

#### Scenario: Opening and closing overlays
- **WHEN** the user presses `Ctrl+K` or triggers Search, Stats, Settings, or an editor modal
- **THEN** the overlay MUST appear above the current view over a blurred translucent backdrop, and pressing `Escape` MUST close the topmost overlay
