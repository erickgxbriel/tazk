# Design

## Context

O `tazk-linux` (`../tazk-linux`, ~4.680 linhas de Rust) já possui uma separação limpa entre:
- **Backend puro (sem dependência de UI)**: `src/data/` (`db.rs`, `backup.rs`, `prefs.rs`), `src/domain/` (`focus_engine.rs`, `recurrence.rs`, `search.rs`, `streaks.rs`), `src/model.rs` e `src/i18n.rs` (~2.000 linhas).
- **Camada de UI acoplada ao Iced 0.13**: `src/main.rs`, `src/app.rs`, `src/theme.rs` e `src/ui/*` (~2.680 linhas).

O código de referência do Sonora está clonado localmente em `../tazk-linux/sonora` e usa:
- `gpui` e `gpui_platform` do fork `https://github.com/sonorahq/gpui` (rev `db57a0a9606b454484316940813be1b80ab10b35`), com features `font-kit`, `wayland` e `x11`.
- Toolchain Rust `1.100.0` / `edition = "2024"` no workspace do Sonora.
- Primitivas de vidro em `sonora/crates/ui/src/glass.rs`: `backdrop_blur`, `backdrop_saturate`, `backdrop_tint`, com constantes calibradas (`GLASS_FILL = 0.2`, `GLASS_BLUR = 8px`, `POPOVER_FILL = 0.82`, `BAR_FILL = 0.7`, `BAR_BLUR = 18px`, `BAR_SATURATION = 1.8`).
- Tema e janela translúcida em `sonora/crates/ui/src/theme.rs`: `WindowBlur`, `WindowBackgroundAppearance::Blurred` / `Transparent` / `Opaque`, `COMPOSITOR_OPACITY` no Linux, pisos de opacidade (`SURFACE_FLOOR = 0.2`, `HEADER_FLOOR = 0.15`, `EDGE_FLOOR = 0.2`), e contraste mínimo WCAG (`READABLE = 4.5`).
- Física de molas em `sonora/crates/ui/src/motion.rs`: `SpringConfig`, `SpringState`, presets `Springs::PRESS`, `RELEASE`, `RESIZE`, `RESPONSIVE`, `FLIGHT`, `UNFOLD`, `shell()`, `PRESS_SCALE = 0.96`, `PRESS_SCALE_CARD = 0.975`.
- Escala e arredondamentos em `sonora/crates/ui/src/metrics.rs`: `Rounding::{Square, Subtle, Rounded, Round}` (`0, 6, 10, 20px`) e `Metrics`.

Ver `proposal.md` para motivação e escopo.

## Goals / Non-Goals

**Goals:**
- Reproduzir no `tazk-linux` a mesma qualidade de vidro fosco, blur/saturação de backdrop, transparência Wayland/X11, responsividade e física de molas do Sonora.
- Manter `data/`, `domain/`, `model.rs` e `i18n.rs` intactos (exceto novos campos opcionais em `UserPrefs` e novas chaves de aparência em `i18n.rs`).
- Organizar a nova camada de UI em módulos pequenos, coesos e fáceis de manter em `../tazk-linux/src/ui/`, sem inflar o projeto com crates de áudio/streaming do Sonora.
- Garantir fallback legível automático quando blur de superfície ou blur do compositor estiver indisponível/desativado.

**Non-Goals:**
- Adotar o workspace de 30+ crates, Fluent `.ftl`, `music`, `sound`, `engine`, `widevine`, `webview` ou qualquer dependência de rede do Sonora.
- Alterar o schema SQLite (`db.rs`) ou o formato JSON v2 (`backup.rs`).
- Alterar o app Android em `/home/gabriel/Documentos/tazk`.

## Decisions

### D1: Adotar o fork `sonorahq/gpui` no lugar do Iced 0.13
- **Decisão**: Substituir `iced = "0.13"` por `gpui` e `gpui_platform` (features `["font-kit", "wayland", "x11"]`) fixados no mesmo commit rev usado pelo Sonora (`db57a0a9606b454484316940813be1b80ab10b35`).
- **Motivo**: `backdrop_blur`, `backdrop_saturate`, `backdrop_tint`, `WindowBackgroundAppearance::Blurred` e `SpringConfig`/`SpringState` já existem e são testados no Linux dentro desse exato fork de GPUI.
- **Alternativas consideradas**:
  - *Manter Iced 0.13*: descartada porque o Iced não expõe backdrop blur/saturate por GPU nem o motor de molas do Sonora.
  - *Usar `gpui` upstream do Zed*: descartada porque perderia os patches específicos do Sonora usados para `backdrop_blur` / `backdrop_saturate` / `backdrop_tint` e suavidade de animações em layout.

### D2: Manter crate único no `tazk-linux` com módulos `theme`, `metrics`, `glass`, `motion`
- **Decisão**: Em vez de replicar a arquitetura multi-crate do Sonora, portar apenas as primitivas necessárias como módulos dentro de `../tazk-linux/src/ui/`:
  - `src/theme.rs`: `Theme`, `WindowBlur`, `backdrop(blur_window, transparent)`, paletas translúcidas espelhadas no Sonora (com piso de opacidade e contraste legível), `Rounding`.
  - `src/ui/metrics.rs`: tokens de espaçamento, tipografia, raios de canto e alturas de linha.
  - `src/ui/glass.rs`: trait `Glass` (`glass`, `popover_surface`, `bar_surface`, `pinned_glass`, `frost`, `frost_under`) e constantes calibradas do Sonora.
  - `src/ui/motion.rs`: `Springs`, helper `spring(duration, bounce)`, transições de opacidade/entrada e helper de press-scale para botões/cards.
  - `src/ui/components/`: primitivos reutilizáveis (`button`, `card`, `modal`, `input`, `toggle`, `slider`, `badge`).
  - `src/ui/{sidebar,tasks,calendar,focus,focus_orb,habits,search,stats,settings}.rs`.
- **Motivo**: O `tazk-linux` tem ~4.700 linhas; um único crate compila muito mais rápido e mantém a manutenção simples.

### D3: Arquitetura de estado reativo em `Entity<TazkApp>`
- **Decisão**: Substituir `TazkApp::update(Message)` + `view()` do Iced por uma entidade GPUI `Entity<TazkApp>` com métodos de ação diretos, `cx.notify()` após mutações e timer assíncrono em task GPUI para o tick de 1s/frame do `FocusTimerEngine` (rodando ticks mais suaves apenas enquanto o orb está animando ou o timer está ativo, para manter uso de CPU próximo de zero em idle).
- **Alternativas consideradas**:
  - *Manter enum `Message` gigante em um dispatcher central*: descartada porque em GPUI callbacks tipados diretamente na entidade são mais ergonômicos, rápidos e idiomáticos.

### D4: Compatibilidade retroativa de `UserPrefs`
- **Decisão**: Adicionar ao `UserPrefs` em `src/data/prefs.rs` com `#[serde(default = "...")]`:
  - `blur_enabled: bool` (padrão `true`)
  - `window_blur: bool` (padrão `true`)
  - `window_opacity: f32` (padrão `0.86`, faixa `0.35..=1.0`)
  - `rounding: String` (padrão `"rounded"`)
  - Remover `Eq` do derive de `UserPrefs` (por conta de `f32`), mantendo `Debug, Clone, PartialEq, Serialize, Deserialize`.
- **Motivo**: Garante que arquivos `prefs.json` antigos carreguem sem erro e mantenham nome, idioma e preferências de foco do usuário.

### D5: Renderização fluida do Focus Orb e animações
- **Decisão**: Implementar `focus_orb.rs` via GPUI `canvas` (ou path/arc paint com glow radial em camadas), animado suavemente enquanto o timer está rodando, com zero alocações por frame.
- **Motivo**: Substitui diretamente o `iced::widget::canvas` atual preservando o visual e elevando a fluidez para 60–120 fps.

### D6: Manter `i18n.rs` (struct `Strings`) em vez de migrar para Fluent
- **Decisão**: Continuar usando `src/i18n.rs` (PT-BR, EN, ES), adicionando apenas as novas chaves para configurações de aparência (blur de superfície, blur de janela, opacidade, arredondamento, indicação de blur indisponível no compositor).
- **Motivo**: Zero overhead de build/runtime e paridade imediata entre os 3 idiomas já existentes.

## Risks / Trade-offs

- **[Risk] Divergência de Rust toolchain / `edition = "2024"` / dependências de sistema Linux para compilar `sonorahq/gpui`** → Verificar logo na primeira task a versão do `rustc` instalada, `edition` do `tazk-linux/Cargo.toml` e bibliotecas de sistema (Wayland/X11/xkbcommon/vulkan/fontconfig); manter o diff de `Cargo.toml` isolado até o primeiro `cargo check` verde.
- **[Risk] Tempo de compilação inicial maior ao puxar `sonorahq/gpui` do Git** → Reaproveitar cache do Cargo e não incluir crates desnecessários do Sonora.
- **[Risk] Compositor sem suporte a blur (ex.: alguns ambientes X11 ou Wayland sem ext/kde blur)** → Usar `WindowBlur::update(window, cx)` e `backdrop(...)` idênticos ao Sonora para cair graciosamente em fundo transparente/opaco sem travar nem degradar contraste.
- **[Risk] Custo de GPU com muitos `backdrop_blur` simultâneos em listas grandes** → Aplicar `backdrop_blur` apenas em chrome fixo (sidebar, cabeçalho fixo), popovers, menus e overlays modais — exatamente a regra do `glass.rs` do Sonora — deixando os itens de lista com preenchimentos translúcidos leves.
- **[Risk] Mudança de `Eq` em `UserPrefs` ao adicionar `window_opacity: f32`** → Atualizar eventuais matches/asserts existentes e validar com `cargo test`.

## Migration Plan

1. Validar toolchain Rust e dependências nativas de build do GPUI no ambiente Linux atual.
2. Atualizar `../tazk-linux/Cargo.toml` substituindo `iced` por `gpui` + `gpui_platform` (e verificar `edition` se necessário).
3. Criar a fundação visual (`theme.rs`, `ui/metrics.rs`, `ui/glass.rs`, `ui/motion.rs`, `ui/components/`) espelhando as primitivas do Sonora.
4. Estender `src/data/prefs.rs` e `src/i18n.rs` com as preferências e strings de aparência.
5. Implementar o shell GPUI (`main.rs`, `app.rs`, `ui/sidebar.rs`) com janela translúcida/blurred, detecção de `WindowBlur` e atalhos `Ctrl+1..4`, `Ctrl+K`, `Escape`.
6. Portar todas as views e overlays (`tasks`, `calendar`, `focus`, `focus_orb`, `habits`, `search`, `stats`, `settings`).
7. Executar `cargo test`, `cargo clippy --all-targets` e `cargo build --release` em `../tazk-linux`, verificando testes de domínio/backup/busca e inicialização real da janela.
8. Atualizar `../tazk-linux/README.md` refletindo a nova stack Rust + GPUI e o visual inspirado no Sonora.
9. **Rollback**: Como o código de dados/domínio não muda e `../tazk-linux` é um repositório Git separado, qualquer falha crítica pode ser revertida via `git checkout`/`git reset` sem perda de dados SQLite ou backups JSON v2.
