# Design: Melhorias em Notas (Graphite Flow)

## Decisions
- **Room v8 (`MIGRATION_7_8`):**
  - `ALTER TABLE notes ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0`
  - `ALTER TABLE notes ADD COLUMN deletedAtMillis INTEGER DEFAULT NULL`
  - `NoteDao.observeNotes()` passa a filtrar `WHERE deletedAtMillis IS NULL`; `observeTrashedNotes()` filtra `WHERE deletedAtMillis IS NOT NULL`.
- **Biometria nativa (zero dependências):** usar `android.hardware.biometrics.BiometricPrompt` + `BiometricManager.BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL` (API 33+ nativo!). Se o dispositivo não tiver biometria/PIN configurado, informar o usuário sem travar.
- **PDF nativo:** `NotePdfExporter` renderiza título + linhas via `android.graphics.pdf.PdfDocument` e `StaticLayout` em páginas A4 (`595×842`).
- **Grade 2 colunas:** `LazyVerticalStaggeredGrid` / `LazyVerticalGrid(GridCells.Fixed(2))` ou `AnimatedContent` entre `LazyColumn` e `LazyVerticalGrid` (com `FastBottomSheet` na Lixeira).
