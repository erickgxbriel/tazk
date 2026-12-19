# Spec: linux-glass-theme

## Purpose

Define o sistema de design translúcido espelhado no Sonora para o `tazk-linux`, incluindo materiais glass com blur/saturação/tint reais, opacidade ajustável de janela, fallback opaco quando o blur é desativado e tokens semânticos de cor, espaçamento e arredondamento.

## ADDED Requirements

### Requirement: Frosted glass material hierarchy
The UI SHALL provide distinct translucent surface materials modeled on Sonora: lightweight glass controls, raised popover/modal panels, and pinned frosted bars/headers that combine backdrop blur, saturation, and surface tinting.

#### Scenario: Rendering a raised modal or popover with blur enabled
- **WHEN** blur is enabled and a modal, menu, or popover is displayed over page content
- **THEN** the surface MUST apply backdrop blur and a translucent popover fill that preserves foreground text readability over underlying content

#### Scenario: Rendering pinned bars over scrolling content
- **WHEN** content scrolls beneath a pinned header or bar with blur enabled
- **THEN** the bar MUST apply a stronger backdrop blur, saturation boost, and tint calibrated to the current window opacity

### Requirement: Blur toggle with accessible opaque fallback
The application SHALL allow users to toggle in-app surface blur on or off and persist the preference.

#### Scenario: Disabling surface blur
- **WHEN** the user disables surface blur in Settings
- **THEN** glass popovers, overlays, and bars MUST fall back to opaque or high-contrast flat surface fills without requiring a restart

### Requirement: Configurable window opacity and surface rounding
The theme system SHALL expose adjustable window opacity and corner rounding tokens without forcing pure `#000000` AMOLED backgrounds, keeping secondary text and borders legible across opacity levels.

#### Scenario: Adjusting window opacity slider
- **WHEN** the user changes the window opacity preference
- **THEN** the root background MUST reflect the new opacity while interactive surfaces and borders retain minimum floor opacity and readable contrast

#### Scenario: Persisting appearance preferences retroactively
- **WHEN** the application loads an older `prefs.json` missing new appearance fields
- **THEN** the loader MUST apply default Sonora-style appearance values without failing or losing existing user preferences
