# Tazk — Roadmap Futuro

Este documento reúne as funcionalidades entregues e os princípios de evolução do **Tazk**, mantendo os pilares centrais do projeto: **100% offline**, **zero permissão de internet**, **AMOLED `#000000`** e **APK leve (~3,2 MB)**.

---

## Já entregue até a `v0.4.4-beta`

- Tarefas (`Inbox`, `Today`), subtarefas clicáveis na linha inteira, recorrência e salvamento automático ao fechar
- Parser offline de linguagem natural (`NLP`) para datas, horários, prioridades (`!1/!2/!3`) e `#tags`
- Listas personalizadas, filtro por `#tags` e **Matriz de Eisenhower (2×2)**
- Calendário unificado com faixa semanal e linha do tempo cronológica
- Pomodoro & Cronômetro com alerta em tela cheia (`USE_FULL_SCREEN_INTENT`) e Quick Settings Tile
- Hábitos com frequências flexíveis, grade de 7 dias e sequências (streaks)
- Lembretes de tarefas com ações rápidas (**Concluir**, **Adiar 1h**, **Amanhã**) e modo **Alarme** em tela cheia (**Concluir**, **Adiar 10 min**)
- Busca Global, 4 Widgets AMOLED, Estatísticas compactas (com gráfico de 7 dias), Configurações compactas em abas, modais unificados (`FastBottomSheet`), Backup JSON automático via SAF e troca instantânea de idioma (`PT-BR`, `EN`, `ES`)

---

## Etapa 1 (`v0.5.0-beta`) — Concluída (Notas & Ordenação)

- **Notas em Markdown (WYSIWYG em tela cheia)** *(Change OpenSpec arquivada: `2026-12-13-v05-markdown-notes-and-reorder`)*:
  - Editor nativo em Jetpack Compose (sem WebView) em página única unificada, barra inferior em 2 níveis (`A` → `H1/H2/H3`, `B`, `I`, `S`, `</>`, `>`, `•`), Undo/Redo, deslize para fixar/desafixar e excluir, seleção múltipla em lote, busca global, conversão bidirecional Nota ↔ Tarefa e exportação individual `.md` via SAF.
- **Ordenação manual (Drag & Drop)** *(Change OpenSpec arquivada: `2026-12-13-v05-markdown-notes-and-reorder`)*:
  - Reordenação manual das tarefas por arraste (`detectDragGesturesAfterLongPress`), preservando a ordem escolhida no Room.
- **Identidade visual:** mantido o tema padrão Prata + Obsidian sobre AMOLED `#000000` (paletas de acento descartadas para preservar a identidade minimalista).

---

## Etapa 2 (`v0.5.0-beta`) — Concluída (Tempo, Calendário & Lembretes)

- **Duração de tarefas e Time Blocking (`14:00 – 15:30`):** *(Change OpenSpec arquivada: `2026-12-13-v06-timeblock-month-reminders`)*
  - Seletor de duração, parser de intervalos (`14:00-15:30` / `14h-15h30`) e blocos proporcionais na linha do tempo do Calendário.
- **Visão Mensal no Calendário:**
  - Alternância *Semana | Mês* com grade mensal e indicadores discretos de carga diária.
- **Múltiplos lembretes por tarefa:**
  - Alertas antecipados (*Na hora*, *15m*, *1h*, *1d*) com agendamento determinístico no `AlarmManager`.

---

## Etapa 3 (`v0.5.0-beta`) — Concluída (Organização Avançada & Foco)

- **Filtros personalizados (Smart Lists):** *(Change OpenSpec arquivada: `2026-12-13-v07-smart-lists-pomodoro-estimate`)*
  - Criação e persistência no Room combinando prioridade, `#tag` e janela de datas (*Qualquer data*, *Hoje*, *7 dias*, *Atrasadas*).
- **Estimativa de Pomodoros por tarefa (`2/4`):**
  - Meta de blocos de foco por tarefa, badge nos cards e incremento automático ao concluir sessões Pomodoro vinculadas.

---

## Etapa 4 (`v0.6.0` – `v0.6.1+`) — Concluída (Sync Syncthing, Lembretes & Qualidade)

- **Sincronização offline via Syncthing (SAF):** *(Change OpenSpec arquivada: `2026-12-24-linux-android-sync-and-polish`)*
  - Merge *last-write-wins* (`tazk-android.json`) com desempate determinístico, tombstones para exclusões e remapeamento de chaves estrangeiras por `syncId` (Room v10).
  - Sincronização automática ao abrir o app (com toggle e throttle de 1 min), mutex contra concorrência e exibição da contagem de arquivos mesclados junto à data do último sync.
- **Lembretes refinados:**
  - Lembretes comuns de tarefas e hábitos (e snooze) usam `setExactAndAllowWhileIdle`, eliminando o ícone permanente de alarme na barra de status; `setAlarmClock` fica restrito a tarefas marcadas como alarme (`isAlarm`).
- **Acabamento e suporte:**
  - Ícone adaptativo refinado com borda Obsidian arredondada e safe-zone de 82%.
  - Card discreto **Support Tazk** nas Configurações Gerais.
- **Qualidade e manutenção:**
  - Widgets de Tarefas e Hábitos migrados para `RemoteViews.RemoteCollectionItems` (removendo `RemoteViewsService` e APIs deprecated).
  - CI no GitHub Actions (`.github/workflows/ci.yml`) executando `./gradlew --no-daemon testDebugUnitTest` em pushes na `main` e PRs.

---

## Fora do escopo (Não-objetivos)

Para preservar privacidade verificável (`No Internet Permission`), simplicidade e tamanho enxuto do APK, não fazem parte do roadmap:
- Sincronização em nuvem proprietária ou contas de usuário
- Listas compartilhadas com colaboradores em tempo real
- Lembretes por e-mail ou integração online com calendários externos
- Assistentes de IA baseados em nuvem
- Contagem regressiva (Countdown) dedicada
- Ruído branco / áudio sintético no Pomodoro (descartado para manter o foco e a simplicidade)
- Anexos pesados de mídia no banco/backup local
