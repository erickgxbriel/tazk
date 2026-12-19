# Tasks

## 1. Setup GPUI e Preferências

- [x] 1.1 Verificar `rustc --version` e dependências nativas de sistema Linux para compilar `sonorahq/gpui` (Wayland, X11, `font-kit`, xkbcommon, shader/Vulkan) e registrar qualquer requisito faltante; verificar que o ambiente consegue resolver o crate `gpui` do rev `db57a0a9606b454484316940813be1b80ab10b35`.
- [x] 1.2 Atualizar `../tazk-linux/Cargo.toml` removendo `iced` e adicionando `gpui` e `gpui_platform` (git `https://github.com/sonorahq/gpui`, rev `db57a0a9606b454484316940813be1b80ab10b35`, features `["font-kit", "wayland", "x11"]`), além de ajustar `edition` se exigido pelo fork; verificar resolução de dependências com `cargo metadata --no-deps` ou `cargo check` inicial.
- [x] 1.3 Estender `UserPrefs` em `../tazk-linux/src/data/prefs.rs` com `blur_enabled` (default `true`), `window_blur` (default `true`), `window_opacity` (default `0.86`, clamp `0.35..=1.0`) e `rounding` (default `"rounded"`) usando `#[serde(default = "...")]`; adicionar testes unitários em `prefs.rs` validando carregamento retroativo de `prefs.json` antigo e verificar com `cargo test --lib prefs`.

## 2. Design System Espelhado no Sonora (Theme, Glass, Metrics, Motion)

- [x] 2.1 Implementar `../tazk-linux/src/theme.rs` com `Theme`, `WindowBlur`, `backdrop(blur_window, transparent)`, `Rounding` (`Square`, `Subtle`, `Rounded`, `Round`), paletas translúcidas inspiradas no Sonora com piso de opacidade (`SURFACE_FLOOR`, `HEADER_FLOOR`, `EDGE_FLOOR`) e contraste legível; verificar testes unitários da função `backdrop(...)` e cálculo de contraste/opacidade com `cargo test`.
- [x] 2.2 Criar `../tazk-linux/src/ui/metrics.rs` e `../tazk-linux/src/ui/glass.rs` portando os tokens de espaçamento/tipografia e a trait `Glass` (`glass`, `popover_surface`, `bar_surface`, `pinned_glass`, `frost`, `frost_under`) com constantes calibradas do Sonora (`GLASS_FILL`, `GLASS_BLUR`, `POPOVER_FILL`, `BAR_FILL`, `BAR_BLUR`, `BAR_SATURATION`) e fallback opaco quando `blur_enabled == false`; verificar compilação sem warnings com `cargo check`.
- [x] 2.3 Criar `../tazk-linux/src/ui/motion.rs` com `Springs` (`PRESS`, `RELEASE`, `RESIZE`, `RESPONSIVE`, `FLIGHT`, `UNFOLD`, `shell()`), helper `spring(duration, bounce)`, press-scale responsivo e helpers de entrada/saída suave de overlays e troca de abas; verificar com `cargo test` que os parâmetros de mola são válidos e `cargo check` passa.
- [x] 2.4 Criar primitivos reutilizáveis em `../tazk-linux/src/ui/components/` (`button`, `card`, `modal`, `input`, `toggle`, `slider`, `badge`) usando `Theme`, `Metrics`, `Glass` e `Springs`; verificar compilação com `cargo check`.

## 3. Internacionalização e Shell GPUI

- [x] 3.1 Adicionar chaves de strings de aparência em `../tazk-linux/src/i18n.rs` (blur de superfície, blur de janela, opacidade da janela, arredondamento, blur indisponível no compositor) com paridade de 100% entre PT-BR, EN e ES; verificar paridade via teste unitário em `i18n.rs` ou inspeção + `cargo test`.
- [x] 3.2 Reescrever `../tazk-linux/src/main.rs` e `../tazk-linux/src/app.rs` como `Entity<TazkApp>` em GPUI com `WindowBackgroundAppearance` dinâmico, `WindowBlur::update`, roteamento de abas (`Tasks`, `Calendar`, `Focus`, `Habits`), pilha de overlays (`TaskEditor`, `HabitEditor`, `Search`, `Stats`, `Settings`), atalhos `Ctrl+1..4`, `Ctrl+K` e `Escape`, e timer assíncrono para o `FocusTimerEngine`; verificar inicialização da janela e troca de abas/atalhos com `cargo run`.
- [x] 3.3 Implementar `../tazk-linux/src/ui/sidebar.rs` com superfície glass fosca fixa, indicador ativo animado por mola e atalhos para Busca, Estatísticas e Configurações; verificar visualmente no app em execução que a sidebar mantém legibilidade e animações fluidas.

## 4. Migração das Views e Overlays Principais

- [x] 4.1 Portar `../tazk-linux/src/ui/tasks.rs` (filtros Inbox/Today/Completed com indicador animado, cartões de tarefa translúcidos com press-scale, adiar atrasadas, link rápido para Foco e modal `TaskEditor` com título, notas, prioridade, data/hora, recorrência e subtarefas); verificar criação, edição, conclusão e exclusão persistidas em SQLite.
- [x] 4.2 Portar `../tazk-linux/src/ui/calendar.rs` (faixa semanal navegável e timeline diária de tarefas e hábitos agendados em superfícies glass); verificar seleção de dias e renderização correta de tarefas/hábitos da data.
- [x] 4.3 Portar `../tazk-linux/src/ui/focus_orb.rs` e `../tazk-linux/src/ui/focus.rs` (orb animado fluido via GPUI `canvas`, modos Pomodoro/Cronômetro, presets `15/3`, `25/5`, `50/10`, vínculo com tarefa, tela de conclusão, auto-start e notificações desktop `notify-rust`); verificar execução e salvamento de uma sessão de foco no SQLite.
- [x] 4.4 Portar `../tazk-linux/src/ui/habits.rs` (regras diária/dias específicos/X por semana, streak, pontos de 7 dias e modal `HabitEditor`); verificar criação, marcação diária e cálculo de streak.
- [x] 4.5 Portar `../tazk-linux/src/ui/search.rs` e `../tazk-linux/src/ui/stats.rs` (overlays glass com busca global instantânea em tarefas/notas/subtarefas/hábitos/sessões e painel de estatísticas); verificar atalho `Ctrl+K`, navegação para resultados e fechamento via `Escape`.
- [x] 4.6 Portar `../tazk-linux/src/ui/settings.rs` com idioma (PT-BR/EN/ES), modo de alerta de foco, auto-start, backup/restore JSON v2 (`rfd`) e controles de aparência (toggle blur de superfície, toggle blur de janela quando suportado pelo compositor, slider de opacidade e seletor de arredondamento); verificar aplicação instantânea, persistência em `prefs.json` e round-trip de export/import JSON v2.

## 5. Verificação Final e Documentação

- [x] 5.1 Executar `cargo test`, `cargo clippy --all-targets` e `cargo build --release` em `../tazk-linux` garantindo zero falhas e regressão zero em `data/` e `domain/`; confirmar explicitamente que o app Android (`assembleRelease`) não foi afetado por não haver alterações fora de `../tazk-linux`.
- [ ] 5.2 Testar o binário release em execução verificando transparência/blur, fallback com blur desativado, fluidez das animações spring e velocidade de troca de abas/overlays.
- [x] 5.3 Atualizar `../tazk-linux/README.md` refletindo a stack Rust + GPUI e os recursos de glass/blur/animações modelados no Sonora.

## Workflow follow-up

- Arquivar o change `linux-gpui-sonora-redesign` após aprovação e conclusão da implementação.
