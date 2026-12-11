# Tazk — Roadmap Futuro

Este documento reúne as funcionalidades planejadas e avaliadas para as próximas versões do **Tazk**, mantendo os princípios centrais do projeto: **100% offline**, **zero permissão de internet**, **AMOLED `#000000`** e **APK leve (~2,7 MB)**.

---

## Já entregue até a `v0.4.0-beta`

- Tarefas (`Inbox`, `Today`), subtarefas clicáveis na linha inteira, recorrência e salvamento automático ao fechar
- Parser offline de linguagem natural (`NLP`) para datas, horários, prioridades (`!1/!2/!3`) e `#tags`
- Listas personalizadas, filtro por `#tags` e **Matriz de Eisenhower (2×2)**
- Calendário unificado com faixa semanal e linha do tempo cronológica
- Pomodoro & Cronômetro com alerta em tela cheia (`USE_FULL_SCREEN_INTENT`) e Quick Settings Tile
- Hábitos com frequências flexíveis, grade de 7 dias e sequências (streaks)
- Lembretes de tarefas com ações rápidas (**Concluir**, **Adiar 1h**, **Amanhã**) e modo **Alarme** em tela cheia (**Concluir**, **Adiar 10 min**)
- Busca Global, 4 Widgets AMOLED, Estatísticas compactas, Backup JSON automático via SAF e troca instantânea de idioma (`PT-BR`, `EN`, `ES`)

---

## Previsto para a `v0.5.0-beta`

- **Notas em Markdown:**
  - Editor nativo em Jetpack Compose (sem WebView) usando `AnnotatedString` / `VisualTransformation` com barra de formatação rápida (`H1`, **Negrito**, *Itálico*, checklist `- [ ]`, código).
  - Checklists interativos na visualização (atualizando o conteúdo bruto no Room ao clicar).
  - Indexação na Busca Global e conversão bidirecional entre nota e tarefa.
  - Exportação/espelhamento opcional em arquivos `.md` individuais via Storage Access Framework (SAF).
- **Ordenação manual (Drag & Drop):**
  - Reordenação manual das tarefas dentro do dia por arraste, preservando a ordem escolhida no Room.

---

## Próximos recursos de alto impacto (Compatíveis com Offline-First)

1. **Duração de tarefas e Time Blocking (`14:00 – 15:30`):**
   - Definir duração ou horário de início e fim nas tarefas, exibindo blocos proporcionais na linha do tempo do Calendário.
2. **Visão Mensal no Calendário:**
   - Alternância entre visualização *Semanal* e *Mensal* completa com indicadores visuais da carga de tarefas/hábitos em cada dia.
3. **Múltiplos lembretes por tarefa:**
   - Agendamento de mais de um alerta para a mesma tarefa (ex.: *1 dia antes*, *30 min antes*, *na hora*) sobre a infraestrutura atual de `AlarmManager`.
4. **Filtros personalizados (Smart Lists):**
   - Criação de visualizações salvas combinando prioridade, `#tags`, listas e janela de datas diretamente via consultas no Room.
5. **Estimativa de Pomodoros por tarefa (`2/4`):**
   - Meta de blocos de foco por tarefa e incremento automático ao concluir sessões vinculadas no modo Foco.

---

## Polimento e extras leves

6. **Ruído branco / som ambiente procedural no Pomodoro:**
   - Síntese de ruído branco, marrom ou chuva suave em tempo real via `AudioTrack` em Kotlin puro (sem arquivos MP3 embutidos, mantendo o APK leve).
7. **Contagem regressiva (Countdown):**
   - Marcadores de *"Faltam X dias"* para provas, entregas ou marcos importantes no Calendário ou em card/widget dedicado.
8. **Paletas de acento AMOLED:**
   - Seleção opcional de cor de destaque nas Configurações (Prata padrão, Azul, Esmeralda, Âmbar, Violeta) preservando o fundo `#000000` absoluto.

---

## Fora do escopo (Não-objetivos)

Para preservar privacidade verificável (`No Internet Permission`), simplicidade e tamanho enxuto do APK, não fazem parte do roadmap:
- Sincronização em nuvem proprietária ou contas de usuário
- Listas compartilhadas com colaboradores em tempo real
- Lembretes por e-mail ou integração online com calendários externos
- Assistentes de IA baseados em nuvem
- Anexos pesados de mídia no banco/backup local
