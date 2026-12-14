# Guia Completo de Uso — Tazk

O **Tazk** é um aplicativo de produtividade **100% offline e privado** (sem contas, anúncios ou rastreamento) que reúne **Tarefas**, **Notas**, **Calendário (Time Blocking)**, **Modo Foco (Pomodoro)** e **Hábitos** em uma interface AMOLED minimalista.

---

## 1. Visão Geral da Interface

- **Barra inferior:** alterna entre as 4 abas principais (**Tarefas**, **Calendário**, **Foco** e **Hábitos**).
- **Botão `+` (canto inferior direito):** muda de acordo com onde você está:
  - Em **Tarefas** → cria uma nova tarefa (ou uma **nova nota**, se o filtro **Notas** estiver ativo).
  - Em **Calendário** → cria uma tarefa já agendada para o **dia selecionado**.
  - Em **Hábitos** → cria um novo hábito.
  - Em **Foco** → cria uma nova tarefa rápida.
- **Barra superior (ícones à direita):**
  - **Lupa:** Busca Global (tarefas, notas, hábitos e criação de filtros inteligentes).
  - **Gráfico:** Estatísticas de Foco e Hábitos.
  - **Engrenagem:** Configurações (nome, idioma, alertas, permissões e backups).

---

## 2. Tarefas e Adição Rápida por Texto (Linguagem Natural)

Você não precisa abrir o seletor de data, o relógio ou o menu de prioridade toda vez que cria uma tarefa. O campo de título reconhece **texto natural** automaticamente enquanto você digita.

### Como digitar data, hora, duração, prioridade e tags no texto

| O que você quer definir | Como digitar no título | Resultado automático |
| :--- | :--- | :--- |
| **Horário simples** | `Pagar conta 14:30` ou `Reunião às 9h` ou `Treino 18h30` | Define o horário e agenda para **Hoje** (se nenhuma data for informada). |
| **Intervalo / Duração (Time Blocking)** | `Estudar Kotlin 14:00-15:30` ou `Deep work 9h-11h30` | Define horário de início (`14:00`) + duração (`90 min`) para aparecer proporcional no Calendário. |
| **Hoje / Amanhã** | `Ligar para João hoje` ou `Enviar relatório amanhã` | Agenda para hoje ou amanhã (também aceita `today`, `tomorrow`, `hoy`, `mañana`). |
| **Dia da semana** | `Dentista quinta` ou `Mercado sábado 10h` | Agenda para a **próxima** ocorrência daquele dia (`segunda` a `domingo`, com ou sem `-feira`). |
| **Prioridade** | `!alta`, `!urgente`, `!3` / `!média`, `!2` / `!baixa`, `!1` | Define a prioridade da tarefa e remove o marcador do título final. |
| **Tags** | `#trabalho`, `#estudos`, `#saude` | Adiciona as tags automaticamente à tarefa. |

**Exemplos práticos do dia a dia:**
- `Tomar remédio 20h !alta #saude` → Título: *Tomar remédio* | Hoje às 20:00 | Prioridade Alta | Tag `#saude`.
- `Revisar contrato sexta 14:00-15:30 !media #trabalho` → Título: *Revisar contrato* | Próxima sexta | 14:00 (duração 1h30) | Prioridade Média | Tag `#trabalho`.
- `Comprar café amanhã` → Título: *Comprar café* | Amanhã (sem hora fixa).

> **Dica:** Os prefixos `às`, `as`, `at` e `a las` antes da hora são opcionais (`Reunião às 15h` ou `Reunião 15h` funcionam igual).

### Outros recursos de Tarefas
- **Subtarefas:** divida uma tarefa grande em etapas menores dentro do editor da tarefa.
- **Múltiplos lembretes:** configure mais de um alerta para a mesma tarefa (ex.: *na hora*, *15 min antes*, *1 dia antes*).
- **Ações na notificação:** quando um lembrete tocar, você pode **Concluir**, **Adiar +1h** ou **Passar para amanhã** direto pela notificação.
- **Recorrência:** repita tarefas diariamente, semanalmente ou mensalmente.
- **Estimativa de Pomodoros:** defina quantos blocos de foco a tarefa exige; ao concluir um Pomodoro vinculado a ela, o progresso (`ex.: 2/4`) sobe sozinho.
- **Gestos:** deslize uma tarefa na lista para concluir ou editar rapidamente, e reordene tarefas manualmente quando precisar.
- **Filtros na aba Tarefas:** alterne entre *Inbox*, *Hoje*, *Próximos 7 dias*, *Sem data*, *Notas* e seus **Filtros Inteligentes** salvos.

---

## 3. Notas Integradas (Bloco de Notas)

As notas ficam dentro da aba **Tarefas**, selecionando o filtro **Notas**.

- **Visualização em Lista ou Grade:** use o ícone de grade/lista no topo da seção de Notas para alternar como os cards aparecem.
- **Gestos na lista de Notas:** deslize para fixar/desafixar no topo ou mover para a lixeira (sem precisar abrir nota por nota).
- **Edição rápida e contínua:**
  - Ao abrir uma nota, o título fica no topo.
  - Tocar em **qualquer espaço vazio** abaixo do título ou do texto leva o cursor direto para o final da nota e abre o teclado.
  - Apertar **Próximo** no teclado do título também salta direto para o corpo da nota.
- **Barra flutuante de formatação:**
  - **Estilos de parágrafo (`Aa`):** Texto normal, Título 1 (`H1`), Título 2 (`H2`), Título 3 (`H3`), Lista com marcadores, Lista numerada, **Checklist interativo** (toque na caixinha para marcar/desmarcar), Citação, Divisor e Bloco de código.
  - **Formatação de texto:** Negrito, Itálico, Sublinhado, Riscado, Destaque e Código inline.
  - **Ações extras:** adicionar **#tags**, **Desfazer / Refazer** edições, **Converter nota em tarefa** com um toque, **Exportar para PDF** e **Fixar** no topo.
- **Lixeira:** notas excluídas vão para a lixeira e podem ser restauradas ou apagadas definitivamente.

---

## 4. Calendário e Time Blocking

- **Visão Semanal e Mensal:** alterne entre a faixa da semana e o calendário mensal completo para enxergar sua carga de tarefas e hábitos em cada dia.
- **Linha do tempo (Time Blocking):** tarefas com horário e duração aparecem como blocos proporcionais na linha do tempo do dia.
- **Criação contextual:** tocar no `+` enquanto está no **Calendário** abre a nova tarefa já preenchida com o dia selecionado.

---

## 5. Modo Foco (Pomodoro e Cronômetro)

- **Modos:** ciclo **Pomodoro** (foco + pausa curta + pausa longa) e **Cronômetro** livre.
- **Vincular tarefa:** selecione uma tarefa antes ou durante o foco para registrar o tempo nela e incrementar seus Pomodoros concluídos.
- **Segundo plano:** o timer continua rodando com notificação persistente na barra de status (pausar/retomar/parar direto pela notificação).
- **Atalho no Painel Rápido do Android (Quick Settings Tile):** você pode adicionar o botão do **Tazk Foco** na central de controle/notificações do Android para iniciar ou pausar o foco sem nem abrir o app.
- **Alertas e automação:** em *Configurações → Dados e Alertas*, escolha entre **Som e vibração**, **Somente vibração** ou **Silencioso**, além de ativar início automático de pausas e do próximo Pomodoro.

---

## 6. Hábitos

- **Frequências flexíveis:**
  - **Todos os dias**;
  - **Dias específicos da semana** (ex.: Seg, Qua, Sex);
  - **X vezes por semana** (ex.: 3x na semana, em qualquer dia).
- **Sequência (*Streak*):** acompanha dias seguidos (`Xd`) ou semanas seguidas (`Xw`).
- **Lembretes dedicados:** ative horário de lembrete individual para cada hábito.
- **Dois modos de exibição (apenas na aba Hábitos):**
  - **Detalhado:** mostra o card completo com os 7 dias da semana (`S T Q Q S S D`).
  - **Compacto:** mostra 1 linha por hábito (ideal quando você acompanha muitos hábitos ao mesmo tempo).
- **Visão Geral de Hábitos (`Semana · Mês · Registro`):**
  - **Semana:** grade com todos os seus hábitos × 7 dias e navegação `< >` entre semanas (toque em qualquer quadrado para marcar/desmarcar).
  - **Mês:** mini calendários heatmap por hábito mostrando a consistência do mês inteiro.
  - **Registro:** histórico cronológico dia a dia com status e barra de progresso.

---

## 7. Busca Global, Filtros Inteligentes e Estatísticas

- **Busca Global (ícone de lupa):** pesquisa instantaneamente em **Tarefas**, **Notas** e **Hábitos**.
- **Filtros Inteligentes (Smart Lists):** na Busca Global você pode criar filtros salvos combinando **prioridade**, **#tags** e **janela de datas**; eles ficam disponíveis na barra de filtros da aba Tarefas.
- **Estatísticas (ícone de gráfico):**
  - Resumo de foco (hoje, últimos 7 dias, eficiência, ranking de tarefas mais focadas);
  - Consistência semanal e melhor streak de hábitos;
  - Opção de **registrar foco manualmente** caso tenha focado sem o timer.

---

## 8. Atalhos Fora do App (Launcher e Widgets)

### App Shortcuts (segurar o ícone do Tazk)
Pressione e segure o ícone do Tazk na tela inicial do celular para acessar direto:
- **Nova tarefa**
- **Nova nota**
- **Iniciar foco**

*(Você também pode arrastar qualquer um desses atalhos para a tela inicial como um ícone separado.)*

### Widgets para a Tela Inicial
O Tazk inclui 4 widgets nativos para colocar na tela inicial do Android:
- **Tazk • Hoje:** lista interativa das tarefas do dia (com conclusão direta no widget).
- **Tazk • Hábitos:** acompanhe e marque seus hábitos pela tela inicial.
- **Tazk • Foco:** acesso rápido ao timer Pomodoro.
- **Tazk • Adicionar:** botão direto para criar tarefa rapidamente.

---

## 9. Backup, Idioma e Permissões

Em **Configurações** (ícone de engrenagem):
- **Idioma:** escolha independentemente entre **Português**, **English** e **Español** sem precisar mudar o idioma do sistema.
- **Backup Manual (JSON):** exporte todos os seus dados (tarefas, subtarefas, notas, hábitos, histórico de foco e filtros) para um arquivo `.json` e restaure quando trocar de celular.
- **Backup Automático local:** escolha uma pasta no aparelho (ex.: *Downloads/TazkBackups* ou pasta sincronizada) para o Tazk salvar backups periódicos automaticamente sem depender de nuvem proprietária.
- **Permissões:** na aba *Dados e Alertas* você confere rapidamente se **Notificações**, **Alarmes Exatos** e **Alertas em Tela Cheia** estão liberados para nenhum lembrete ou fim de Pomodoro falhar.
