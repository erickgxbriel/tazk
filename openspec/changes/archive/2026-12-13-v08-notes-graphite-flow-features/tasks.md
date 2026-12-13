# Tasks

- [x] 1.1 Adicionar `isLocked` e `deletedAtMillis` em `NoteEntity` (`Entities.kt`), atualizar `NoteDao` (`observeNotes`, `observeTrashedNotes`, `softDelete`, `restore`, `purgeExpiredTrash`), `TazkDatabase` v8 (`MIGRATION_7_8`), `TazkRepository.kt` e `BackupManager.kt` (v7).
- [x] 1.2 Adicionar `notesGridEnabled` em `UserPreferences.kt`.
- [x] 2.1 Implementar `NotePdfExporter.kt` usando `android.graphics.pdf.PdfDocument` e `CreateDocument("application/pdf")` em `NotesComponents.kt`.
- [x] 2.2 Implementar `NoteBiometricHelper.kt` usando `android.hardware.biometrics.BiometricPrompt`, ocultar preview em `NoteCard` e `GlobalSearchFilter` quando `isLocked = true`, e exigir autenticação ao abrir nota trancada.
- [x] 2.3 Implementar alternância Lista ↔ Grade 2 colunas e Lixeira (`NotesTrashSheet` em `FastBottomSheet`) em `TasksScreen.kt` e `TasksViewModel.kt`.
- [x] 3.1 Adicionar strings PT-BR / EN / ES com 100% de paridade e validar `./gradlew testDebugUnitTest assembleRelease` + ADB (`adb install -r`).
