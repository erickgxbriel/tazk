# Proposal: Melhorias em Notas (Inspiração Graphite Flow)

## Why

Trazer os recursos mais úteis de notas do Graphite Flow para o Tazk preservando 100% o visual atual (AMOLED `#000000`, Obsidian + Prata, sem cores extras nos cards) e animações fluidas, mantendo o APK leve e 100% offline:
1. **Grade (2 colunas) ↔ Lista** na aba Notas com transição fluida.
2. **Exportar nota em PDF** via `PdfDocument` nativo do Android (sem dependências externas).
3. **Lixeira de Notas com restauração** e limpeza automática após 30 dias.
4. **Trava biométrica em notas privadas** usando `android.hardware.biometrics.BiometricPrompt` nativo (API 33+, zero bibliotecas extras).

## What Changes

- **Room v8 & Backup v7:** adicionar `isLocked: Boolean = false` e `deletedAtMillis: Long? = null` em `NoteEntity` (`MIGRATION_7_8`), consultas ativas vs lixeira em `NoteDao` e suporte em `BackupSnapshot` (v7).
- **Preferência de Grade:** `notesGridEnabled` em `UserPreferences`.
- **Exportação PDF:** `NotePdfExporter.kt` usando `android.graphics.pdf.PdfDocument` + `RichNoteCodec.fromMarkdown`.
- **Biometria nativa:** `NoteBiometricHelper.kt` usando `android.hardware.biometrics.BiometricPrompt` (digital/PIN do sistema), ocultando preview nos cards trancados e exigindo autenticação ao abrir.
- **Lixeira & Grade 2 colunas:** barra discreta na aba Notas com alternância Lista/Grade e acesso à Lixeira quando houver notas apagadas.

## Capabilities

### New Capabilities
- `notes-enhancements`: Visualização em Grade/Lista, Exportação PDF, Lixeira com restauração e Trava biométrica em notas privadas.
