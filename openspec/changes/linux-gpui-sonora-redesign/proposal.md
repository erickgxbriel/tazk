# Proposal

## Why

O `tazk-linux` (`../tazk-linux`) atualmente usa **Iced 0.13**, que não oferece `backdrop_blur`/`backdrop_saturate`/`backdrop_tint` reais por GPU, nem transparência/blur nativo de janela via compositor Wayland/X11, nem o motor de animações físicas por molas (`SpringConfig`/`SpringState`) usado no Sonora. Como o código do Sonora já está clonado localmente em `../tazk-linux/sonora` e é construído em Rust sobre o fork [`sonorahq/gpui`](https://github.com/sonorahq/gpui) (rev `db57a0a9606b454484316940813be1b80ab10b35`), migrar apenas a camada de UI do `tazk-linux` para GPUI permite reproduzir fielmente o visual translúcido/glass, a velocidade e a fluidez de animações do Sonora, mantendo intacta toda a lógica de dados e domínio em Rust.

## What Changes

- **BREAKING (stack de UI Linux)**: Substituir `iced 0.13` pelo fork GPUI do Sonora (`gpui` e `gpui_platform` com features `font-kit`, `wayland`, `x11`) no `../tazk-linux/Cargo.toml`.
- Introduzir camada de design system local (`theme`, `metrics`, `glass`, `motion`) modelada diretamente sobre `../tazk-linux/sonora/crates/ui/src/`:
  - Superfícies translúcidas com `backdrop_blur`, `backdrop_saturate` e `backdrop_tint`, com opacidade ajustável pelo usuário e sem forçar preto `#000000` puro.
  - Suporte nativo a blur do compositor Linux (Wayland/X11) via `WindowBackgroundAppearance::Blurred` e detecção dinâmica de `WindowBlur`.
  - Toggle de blur com fallback automático para preenchimentos sólidos de alto contraste quando desativado.
  - Física de animações por molas (`Springs::PRESS`, `RELEASE`, `RESIZE`, `RESPONSIVE`, `FLIGHT`, `UNFOLD`, `shell()`), press-scale responsivo e transições suaves de abas, overlays e popovers.
- Reescrever as telas e overlays (`sidebar`, `tasks`, `calendar`, `focus`, `focus_orb`, `habits`, `search`, `stats`, `settings`) como elementos GPUI reutilizáveis e rápidos.
- Estender `UserPrefs` (`../tazk-linux/src/data/prefs.rs`) com preferências opcionais de aparência (`#[serde(default)]` para compatibilidade retroativa): `blur_enabled`, `window_blur`, `window_opacity` e `rounding`/`theme_mode`.
- Preservar integralmente `data/` (SQLite `rusqlite` e `backup.rs` JSON v2 compatível com Tazk Android), `domain/` (`focus_engine`, `recurrence`, `search`, `streaks`), `model.rs` e `i18n.rs` (PT-BR, EN, ES).
- **Fora de escopo**:
  - Qualquer alteração no app Android (`app/`, Room, Widgets, `BackupManager`, `GlobalSearchFilter`, tamanho do APK).
  - Sync em nuvem, acesso à rede, autenticação ou dependências de rede (o `tazk-linux` permanece 100% offline-first).
  - Copiar código de streaming de áudio, provedores de música, Widevine ou webview do Sonora.
  - Mudanças de schema SQLite ou do formato JSON v2 de backup.

## Capabilities

### New Capabilities

- `linux-gpui-shell`: Shell principal em GPUI (Wayland/X11) com janela translúcida/blurred, detecção de suporte a blur do compositor, sidebar em vidro fosco, navegação por abas e atalhos (`Ctrl+1..4`, `Ctrl+K`, `Escape`), e loop de foco sem travamentos.
- `linux-glass-theme`: Sistema de tema, métricas e materiais glass espelhado no Sonora (`glass`, `popover_surface`, `bar_surface`, `pinned_glass`), com opacidade de janela ajustável, toggle de blur com fallback legível e contraste mínimo garantido.
- `linux-spring-motion`: Sistema de animações físicas por molas (`Springs`) e transições fluidas para pressão de botões/cards, troca de abas, abertura/fechamento de modais/overlays e foco visual.
- `linux-core-views`: Migração completa de todas as telas e overlays existentes do `tazk-linux` (Tarefas, Calendário, Foco + orb, Hábitos, Busca Global, Estatísticas e Configurações de aparência/idioma/backup) preservando paridade funcional e compatibilidade JSON v2 com Tazk Android.

### Modified Capabilities

*(Nenhuma — as specs existentes em `openspec/specs/` cobrem apenas o app Android.)*

## Impact

- **Repositório alvo**: `../tazk-linux` (`Cargo.toml`, `Cargo.lock`, `src/main.rs`, `src/app.rs`, `src/theme.rs`, `src/data/prefs.rs`, `src/ui/*`, `src/i18n.rs` para novas chaves de aparência, `README.md`).
- **Módulos preservados sem alteração estrutural**: `../tazk-linux/src/data/db.rs`, `../tazk-linux/src/data/backup.rs`, `../tazk-linux/src/domain/*`, `../tazk-linux/src/model.rs`.
- **Android / Room / BackupManager / Busca Global / Widgets / APK**: Nenhum impacto. A compatibilidade de importação/exportação JSON v2 com o Tazk Android permanece inalterada.
- **Requisitos de build Linux**: Dependências nativas do GPUI (Wayland/X11, `font-kit`, GPU/Vulkan/shader compiler) e Rust toolchain compatível com `sonorahq/gpui` (verificar `edition = "2024"` / MSRV em `../tazk-linux/sonora/rust-toolchain.toml` durante a implementação).
