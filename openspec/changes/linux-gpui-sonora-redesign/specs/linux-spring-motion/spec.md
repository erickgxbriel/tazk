# Spec: linux-spring-motion

## Purpose

Define o sistema de animações físicas por molas e microinterações fluidas do `tazk-linux`, modelado no comportamento do Sonora para pressão de controles, transições de layout, troca de abas e entrada/saída de overlays.

## ADDED Requirements

### Requirement: Physics-based spring feedback for interactive controls
Buttons, cards, and navigation items SHALL provide tactile press-and-release spring feedback modeled on Sonora's motion presets, scaling down briefly on press and settling cleanly back to rest.

#### Scenario: Pressing and releasing a button or task card
- **WHEN** the user presses and releases an interactive button or card
- **THEN** the element MUST animate smoothly down on press and spring back to full scale on release without jitter or stuck intermediate scale

### Requirement: Fluid view and overlay transitions
Tab switches, filter indicator changes, popovers, and modal overlays SHALL animate smoothly using spring/eased transitions rather than snapping abruptly.

#### Scenario: Switching between primary views or task filters
- **WHEN** the user switches between Tasks, Calendar, Focus, or Habits, or changes Inbox/Today/Completed filters
- **THEN** the active indicator and incoming view content MUST transition smoothly and settle precisely on the pixel grid once idle

#### Scenario: Opening and dismissing modal overlays
- **WHEN** an overlay (Task editor, Habit editor, Search, Stats, Settings) opens or closes
- **THEN** the overlay and its blurred backdrop MUST animate in and out smoothly without blocking keyboard or pointer input after settlement
