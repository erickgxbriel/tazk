# Tasks

## 1. Persistência Room, Migração e Backup JSON

- [x] 1.1 Criar `NoteEntity` e adicionar `sortOrder: Int = 0` em `TaskEntity` (`Entities.kt`), além de `NoteDao` e consultas/atualizações de ordenação em `Daos.kt` e `AionfyRepository.kt`; verificar compilação do schema Room (`exportSchema = true`).
- [x] 1.2 Incrementar `AionfyDatabase` para `version = 5` implementando `MIGRATION_4_5` (`notes` + `ALTER TABLE tasks ADD COLUMN sortOrder ...`) e confirmar geração de schema sem erros em `testDebugUnitTest`.
- [x] 1.3 Atualizar `BackupSnapshot` (v4) e `BackupManager` para exportar/importar `notes` e `sortOrder` mantendo compatibilidade com backups `v1–v3`, e adicionar casos em `BackupManagerTest.kt` validando round-trip e importação legada.

## 2. Domínio Markdown e Busca Global

- [x] 2.1 Implementar `MarkdownParser.kt` em Kotlin puro (títulos, negrito, itálico, código, citações, listas e checklists `- [ ]` / `- [x]`, alternância de linha de checklist e `VisualTransformation` preservando offsets) e criar `MarkdownParserTest.kt` validando parsing, toggle de checklist e edge cases.
- [x] 2.2 Atualizar `GlobalSearchFilter.kt` para indexar título, conteúdo e tags de `NoteEntity` e adicionar testes em `GlobalSearchFilterTest.kt` confirmando busca em notas com/sem acentos.

## 3. UI de Notas em Markdown, Conversão e Exportação SAF

- [x] 3.1 Adicionar `TaskFilter.NOTES` como 4º segmento no `LiquidGlassSegmentedControl` de `TasksScreen.kt` (encurtando `filter_inbox` em PT-BR para `"Entrada"` para manter 1 linha limpa) e rotear o `+` em `MainActivity.kt` para abrir o editor de notas quando em `NOTES`; validar abertura e troca de abas.
- [x] 3.2 Construir lista de notas (com pin, filtro por `#tags` e preview) e `NoteEditorSheet` usando `FastBottomSheet`, barra rápida de formatação Markdown, alternância Editar/Visualizar com checklists interativos e conversão bidirecional Nota ↔ Tarefa.
- [x] 3.3 Adicionar exportação individual em `.md` via Storage Access Framework (`CreateDocument("text/markdown")`) no editor de notas e verificar criação do arquivo `.md` válido.

## 4. Ordenação Manual (Drag & Drop) em Tarefas

- [x] 4.1 Implementar ordenação por `sortOrder ASC` nas listas Inbox e Hoje (`TasksViewModel.kt`) e gesto de arraste (`detectDragGesturesAfterLongPress` + feedback háptico) nos cards de `TasksScreen.kt` sem conflitar com o swipe horizontal.
- [x] 4.2 Persistir a nova ordem em lote no Room ao soltar o card e adicionar teste unitário cobrindo reordenação e preservação da ordem.

## 5. Localização, Integração e Validação Final

- [x] 5.1 Adicionar todas as novas strings em `values/strings.xml` (PT-BR), `values-en/strings.xml` (EN) e `values-es/strings.xml` (ES) e confirmar 100% de paridade das chaves via script.
- [x] 5.2 Executar `./gradlew testDebugUnitTest assembleRelease` confirmando todos os testes passando, APK R8 enxuto (~2,7–2,8 MB) e ausência de `android.permission.INTERNET` no `AndroidManifest.xml`.
- [x] 5.3 Instalar no aparelho conectado via ADB (`adb install -r`), validar abertura de Notas, checklist interativo, Drag & Drop e `logcat -d -s AndroidRuntime:E` vazio.

## Workflow follow-up

- Após validação no aparelho, arquivar a change com `/openspec-archive-change` e atualizar `openspec/specs/`.
