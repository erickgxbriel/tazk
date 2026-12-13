package com.tazk.app.ui.notes

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tazk.app.R
import com.tazk.app.data.local.NoteEntity
import com.tazk.app.domain.MarkdownParser
import com.tazk.app.domain.NoteBlock
import com.tazk.app.domain.NoteBlockCodec
import com.tazk.app.domain.NoteBlockType
import com.tazk.app.domain.NoteBlockVisualTransformation
import com.tazk.app.domain.NoteInlineFormat
import com.tazk.app.ui.components.FastBottomSheet
import com.tazk.app.ui.components.obsidianCard
import com.tazk.app.ui.theme.TazkColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableNoteCard(
    note: NoteEntity,
    selectionMode: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    if (selectionMode) {
        NoteCard(
            note = note,
            selected = selected,
            selectionMode = true,
            modifier = modifier,
            onClick = onClick,
            onLongClick = onLongClick,
            onTogglePin = onTogglePin
        )
        return
    }

    val currentOnTogglePin by rememberUpdatedState(onTogglePin)
    val currentOnDelete by rememberUpdatedState(onDelete)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> {
                    currentOnDelete()
                    true
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    currentOnTogglePin()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bgColor by animateColorAsState(
                targetValue = when (dir) {
                    SwipeToDismissBoxValue.EndToStart -> TazkColors.PriorityHigh.copy(alpha = 0.16f)
                    SwipeToDismissBoxValue.StartToEnd -> TazkColors.SilverPrimary.copy(alpha = 0.12f)
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "noteSwipeBg"
            )
            val contentScale by animateFloatAsState(
                targetValue = if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) 1.04f else 0.92f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "noteSwipeScale"
            )
            val alignment = when (dir) {
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                else -> Alignment.CenterStart
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        Row(
                            modifier = Modifier.scale(contentScale),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = TazkColors.SilverPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(if (note.isPinned) R.string.note_unpin else R.string.note_pin),
                                color = TazkColors.SilverPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    SwipeToDismissBoxValue.EndToStart -> {
                        Row(
                            modifier = Modifier.scale(contentScale),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_delete),
                                color = TazkColors.PriorityHigh,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = TazkColors.PriorityHigh,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    SwipeToDismissBoxValue.Settled -> Unit
                }
            }
        }
    ) {
        NoteCard(
            note = note,
            selected = selected,
            selectionMode = false,
            onClick = onClick,
            onLongClick = onLongClick,
            onTogglePin = onTogglePin
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: NoteEntity,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onTogglePin: () -> Unit
) {
    val snippet = remember(note.content) { MarkdownParser.previewSnippet(note.content) }
    val tags = remember(note.tags) { note.tagList() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .obsidianCard(shape = RoundedCornerShape(18.dp), active = selected || note.isPinned)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = selectionMode,
                    enter = expandHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                    exit = shrinkHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (selected) TazkColors.SilverPrimary else Color.Transparent)
                            .border(
                                1.4.dp,
                                if (selected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = TazkColors.AmoledBlack,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Text(
                    text = note.title,
                    color = TazkColors.SilverPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (note.isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.note_lock),
                        tint = TazkColors.SilverSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (note.isPinned && !selectionMode) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.note_pin),
                        tint = TazkColors.SilverPrimary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onTogglePin)
                    )
                }
            }
        }

        if (note.isLocked) {
            Text(
                text = stringResource(R.string.note_locked_preview),
                color = TazkColors.SilverMuted,
                fontSize = 12.5.sp,
                fontStyle = FontStyle.Italic
            )
        } else if (snippet.isNotBlank()) {
            Text(
                text = snippet,
                color = TazkColors.SilverSecondary,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (tags.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    Text(
                        text = "#$tag",
                        color = TazkColors.SilverSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(TazkColors.ObsidianElevated)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NoteEditorSheet(
    editingNote: NoteEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, tagsRaw: String, isPinned: Boolean, isLocked: Boolean) -> Unit,
    onDelete: (NoteEntity) -> Unit,
    onToggleChecklistLine: (NoteEntity, Int) -> Unit,
    onConvertToTask: (title: String, content: String, tagsRaw: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    var title by remember(editingNote?.id) { mutableStateOf(editingNote?.title ?: "") }
    var blocks by remember(editingNote?.id) {
        mutableStateOf(NoteBlockCodec.fromMarkdown(editingNote?.content ?: ""))
    }
    var focusedBlockId by remember(editingNote?.id) {
        mutableStateOf(blocks.firstOrNull()?.id)
    }
    var activeFormats by remember(editingNote?.id) {
        mutableStateOf<Set<NoteInlineFormat>>(emptySet())
    }
    var tagsInput by remember(editingNote?.id) { mutableStateOf(editingNote?.tags ?: "") }
    var showTagsRow by remember(editingNote?.id) {
        mutableStateOf(!editingNote?.tags.isNullOrBlank())
    }
    var isPinned by remember(editingNote?.id) { mutableStateOf(editingNote?.isPinned ?: false) }
    var isLocked by remember(editingNote?.id) { mutableStateOf(editingNote?.isLocked ?: false) }
    var showTextFormatSheet by remember { mutableStateOf(false) }
    var showParagraphStyleSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var handled by remember(editingNote?.id) { mutableStateOf(false) }

    val undoStack = remember(editingNote?.id) { mutableStateListOf<List<NoteBlock>>() }
    val redoStack = remember(editingNote?.id) { mutableStateListOf<List<NoteBlock>>() }

    val msgExported = stringResource(R.string.msg_note_exported_md)
    val msgExportedPdf = stringResource(R.string.msg_note_exported_pdf)
    val msgExportError = stringResource(R.string.msg_note_export_error)
    val msgAuthUnavailable = stringResource(R.string.note_auth_unavailable)

    val timestampLabel = remember(editingNote?.updatedAtMillis) {
        val millis = editingNote?.updatedAtMillis ?: System.currentTimeMillis()
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.getDefault()))
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val md = buildString {
                            if (title.isNotBlank()) {
                                append("# ").append(title.trim()).append("\n\n")
                            }
                            append(NoteBlockCodec.toMarkdown(blocks))
                        }
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(md.toByteArray(Charsets.UTF_8))
                        } ?: error("Null output stream")
                    }.isSuccess
                }
                onShowMessage(if (ok) msgExported else msgExportError)
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            NotePdfExporter.export(title, NoteBlockCodec.toMarkdown(blocks), out)
                        } ?: error("Null output stream")
                    }.isSuccess
                }
                onShowMessage(if (ok) msgExportedPdf else msgExportError)
            }
        }
    }

    fun commitBlocks(next: List<NoteBlock>, recordHistory: Boolean = true) {
        if (recordHistory && next != blocks) {
            if (undoStack.size >= 50) undoStack.removeAt(0)
            undoStack.add(blocks)
            redoStack.clear()
        }
        blocks = next
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeAt(undoStack.lastIndex)
        redoStack.add(blocks)
        blocks = prev
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeAt(redoStack.lastIndex)
        undoStack.add(blocks)
        blocks = next
    }

    fun submitIfValid() {
        val serialized = NoteBlockCodec.toMarkdown(blocks)
        if (title.isBlank() && serialized.isBlank()) {
            onDismiss()
            return
        }
        handled = true
        keyboardController?.hide()
        onSave(title, serialized, tagsInput, isPinned, isLocked)
    }

    fun handleDismiss() {
        if (handled) {
            keyboardController?.hide()
            onDismiss()
            return
        }
        val serialized = NoteBlockCodec.toMarkdown(blocks)
        val changed = editingNote == null ||
            title.trim() != editingNote.title ||
            serialized != editingNote.content ||
            tagsInput.trim() != editingNote.tags ||
            isPinned != editingNote.isPinned ||
            isLocked != editingNote.isLocked
        if (changed && (title.isNotBlank() || serialized.isNotBlank())) {
            submitIfValid()
        } else {
            keyboardController?.hide()
            onDismiss()
        }
    }

    val titleFocusRequester = remember { FocusRequester() }
    val blockFocusRequesters = remember(editingNote?.id) { mutableMapOf<Long, FocusRequester>() }
    var pendingFocusBlockId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(pendingFocusBlockId, blocks.size) {
        val targetId = pendingFocusBlockId ?: return@LaunchedEffect
        withFrameNanos {}
        runCatching { blockFocusRequesters[targetId]?.requestFocus() }
        focusedBlockId = targetId
        pendingFocusBlockId = null
    }

    fun currentBlockIndex(): Int {
        val idx = blocks.indexOfFirst { it.id == focusedBlockId }
        return if (idx >= 0) idx else blocks.lastIndex.coerceAtLeast(0)
    }

    fun setFocusedBlockType(type: NoteBlockType) {
        val idx = currentBlockIndex()
        val current = blocks.getOrNull(idx) ?: return
        if (type == NoteBlockType.DIVIDER) {
            val divider = NoteBlock(id = NoteBlockCodec.nextId(), type = NoteBlockType.DIVIDER)
            val trailing = NoteBlock(id = NoteBlockCodec.nextId(), type = NoteBlockType.PLAIN)
            val next = blocks.toMutableList()
            if (current.field.text.isEmpty() && current.type == NoteBlockType.PLAIN) {
                next[idx] = divider
                next.add(idx + 1, trailing)
            } else {
                next.add(idx + 1, divider)
                next.add(idx + 2, trailing)
            }
            commitBlocks(next)
            pendingFocusBlockId = trailing.id
            return
        }
        val nextType = if (current.type == type && type != NoteBlockType.PLAIN) NoteBlockType.PLAIN else type
        val next = blocks.toMutableList()
        next[idx] = current.copy(type = nextType, checked = if (nextType == NoteBlockType.CHECKLIST) current.checked else false)
        commitBlocks(next)
    }

    BackHandler(onBack = ::handleDismiss)

    LaunchedEffect(editingNote?.id) {
        if (editingNote == null) {
            withFrameNanos {}
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = TazkColors.AmoledBlack
    ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = ::handleDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.note_back),
                            tint = TazkColors.SilverPrimary
                        )
                    }

                    Text(
                        text = timestampLabel,
                        color = TazkColors.SilverMuted,
                        fontSize = 12.sp
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { isPinned = !isPinned }) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = stringResource(R.string.note_pin),
                                tint = if (isPinned) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.note_more_options),
                                    tint = TazkColors.SilverPrimary
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = TazkColors.ObsidianElevated
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.note_convert_to_task),
                                            color = TazkColors.SilverPrimary,
                                            fontSize = 14.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.TaskAlt,
                                            contentDescription = null,
                                            tint = TazkColors.SilverPrimary
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        handled = true
                                        onConvertToTask(title, NoteBlockCodec.toMarkdown(blocks), tagsInput)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.note_export_md),
                                            color = TazkColors.SilverPrimary,
                                            fontSize = 14.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.IosShare,
                                            contentDescription = null,
                                            tint = TazkColors.SilverPrimary
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        val safeName = title.trim()
                                            .ifEmpty { "tazk-note" }
                                            .replace(Regex("[^a-zA-Z0-9._-]+"), "-")
                                            .lowercase()
                                        exportLauncher.launch("$safeName.md")
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.note_export_pdf),
                                            color = TazkColors.SilverPrimary,
                                            fontSize = 14.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureAsPdf,
                                            contentDescription = null,
                                            tint = TazkColors.SilverPrimary
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        val safeName = title.trim()
                                            .ifEmpty { "tazk-note" }
                                            .replace(Regex("[^a-zA-Z0-9._-]+"), "-")
                                            .lowercase()
                                        pdfExportLauncher.launch("$safeName.pdf")
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(if (isLocked) R.string.note_unlock else R.string.note_lock),
                                            color = TazkColors.SilverPrimary,
                                            fontSize = 14.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = TazkColors.SilverPrimary
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        if (!isLocked && !NoteBiometricHelper.canAuthenticate(context)) {
                                            onShowMessage(msgAuthUnavailable)
                                        } else {
                                            isLocked = !isLocked
                                        }
                                    }
                                )
                                if (editingNote != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.action_delete),
                                                color = TazkColors.PriorityHigh,
                                                fontSize = 14.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = TazkColors.PriorityHigh
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            handled = true
                                            onDelete(editingNote)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showTagsRow,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tag,
                            contentDescription = null,
                            tint = TazkColors.SilverSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        BasicTextField(
                            value = tagsInput,
                            onValueChange = { tagsInput = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = TazkColors.SilverSecondary,
                                fontSize = 13.sp
                            ),
                            cursorBrush = SolidColor(TazkColors.SilverPrimary),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box {
                                    if (tagsInput.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.note_tags_placeholder),
                                            color = TazkColors.SilverMuted,
                                            fontSize = 13.sp
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    }
                }

                // Title
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TazkColors.SilverPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    cursorBrush = SolidColor(TazkColors.SilverPrimary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .focusRequester(titleFocusRequester),
                    decorationBox = { inner ->
                        Box {
                            if (title.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.note_title_placeholder),
                                    color = TazkColors.SilverMuted,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            inner()
                        }
                    }
                )

                // Body (Block-based WYSIWYG with real clickable checkboxes)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    var numberedIdx = 0
                    blocks.forEachIndexed { index, block ->
                        if (block.type == NoteBlockType.NUMBERED) numberedIdx++ else numberedIdx = 0
                        val currentNumber = numberedIdx
                        val requester = blockFocusRequesters.getOrPut(block.id) { FocusRequester() }

                        if (block.type == NoteBlockType.DIVIDER) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .clickable {
                                        val next = blocks.toMutableList()
                                        next.removeAt(index)
                                        if (next.isEmpty()) next.add(NoteBlock(id = NoteBlockCodec.nextId()))
                                        commitBlocks(next)
                                    }
                            ) {
                                HorizontalDivider(color = TazkColors.ObsidianBorderActive, thickness = 1.dp)
                            }
                        } else {
                            val blockTextStyle = when (block.type) {
                                NoteBlockType.H1 -> TextStyle(
                                    color = TazkColors.SilverPrimary,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 30.sp
                                )
                                NoteBlockType.H2 -> TextStyle(
                                    color = TazkColors.SilverPrimary,
                                    fontSize = 19.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 26.sp
                                )
                                NoteBlockType.H3 -> TextStyle(
                                    color = TazkColors.SilverPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 24.sp
                                )
                                NoteBlockType.QUOTE -> TextStyle(
                                    color = TazkColors.SilverSecondary,
                                    fontSize = 15.sp,
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 22.sp
                                )
                                NoteBlockType.CODE -> TextStyle(
                                    color = Color(0xFFE4E4E7),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp
                                )
                                else -> TextStyle(
                                    color = TazkColors.SilverPrimary,
                                    fontSize = 15.5.sp,
                                    lineHeight = 23.sp
                                )
                            }

                            val visual = remember(block.id) {
                                NoteBlockVisualTransformation {
                                    blocks.firstOrNull { it.id == block.id } ?: block
                                }
                            }

                            val rowModifier = if (block.type == NoteBlockType.CODE) {
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF141418))
                                    .padding(12.dp)
                            } else {
                                Modifier.fillMaxWidth()
                            }

                            Row(
                                modifier = rowModifier,
                                verticalAlignment = if (block.type == NoteBlockType.CHECKLIST) Alignment.Top else Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                when (block.type) {
                                    NoteBlockType.CHECKLIST -> {
                                        val checkScale by animateFloatAsState(
                                            targetValue = if (block.checked) 1f else 0.94f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            ),
                                            label = "noteCheckScale"
                                        )
                                        val boxBg by animateColorAsState(
                                            targetValue = if (block.checked) TazkColors.SilverPrimary else Color.Transparent,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "noteCheckBg"
                                        )
                                        val boxBorder by animateColorAsState(
                                            targetValue = if (block.checked) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "noteCheckBorder"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(19.dp)
                                                .scale(checkScale)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(boxBg)
                                                .border(1.4.dp, boxBorder, RoundedCornerShape(6.dp))
                                                .clickable {
                                                    val next = blocks.toMutableList()
                                                    next[index] = block.copy(checked = !block.checked)
                                                    commitBlocks(next)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (block.checked) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = TazkColors.AmoledBlack,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                    NoteBlockType.BULLET -> Text(
                                        text = "•",
                                        color = TazkColors.SilverSecondary,
                                        fontSize = 16.sp,
                                        modifier = Modifier.padding(top = 1.dp, start = 4.dp)
                                    )
                                    NoteBlockType.NUMBERED -> Text(
                                        text = "$currentNumber.",
                                        color = TazkColors.SilverSecondary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                                    )
                                    NoteBlockType.QUOTE -> Box(
                                        modifier = Modifier
                                            .padding(top = 3.dp)
                                            .width(3.dp)
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(TazkColors.SilverMuted)
                                    )
                                    else -> Unit
                                }

                                BasicTextField(
                                    value = block.field,
                                    onValueChange = { nextField ->
                                        val oldText = block.field.text
                                        val newText = nextField.text
                                        if (block.type != NoteBlockType.CODE && newText.length == oldText.length + 1 && newText.contains('\n') && !oldText.contains('\n')) {
                                            val withoutNewline = newText.replace("\n", "")
                                            val cursor = minOf(nextField.selection.start, withoutNewline.length)
                                            val updatedBlock = NoteBlockCodec.applyTextChange(
                                                block,
                                                TextFieldValue(withoutNewline, TextRange((cursor - 1).coerceAtLeast(0))),
                                                activeFormats
                                            )
                                            val split = NoteBlockCodec.splitOnEnter(updatedBlock)
                                            val next = blocks.toMutableList()
                                            next.removeAt(index)
                                            next.addAll(index, split)
                                            commitBlocks(next)
                                            pendingFocusBlockId = split.last().id
                                        } else {
                                            val updated = NoteBlockCodec.applyTextChange(block, nextField, activeFormats)
                                            val next = blocks.toMutableList()
                                            next[index] = updated
                                            commitBlocks(next, recordHistory = updated.field.text != block.field.text)
                                        }
                                    },
                                    textStyle = blockTextStyle,
                                    cursorBrush = SolidColor(TazkColors.SilverPrimary),
                                    visualTransformation = visual,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(requester)
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused) {
                                                focusedBlockId = block.id
                                            }
                                        }
                                        .onPreviewKeyEvent { event ->
                                            if (event.type == KeyEventType.KeyDown &&
                                                event.key == Key.Backspace &&
                                                block.field.text.isEmpty()
                                            ) {
                                                if (block.type != NoteBlockType.PLAIN) {
                                                    val next = blocks.toMutableList()
                                                    next[index] = block.copy(type = NoteBlockType.PLAIN, checked = false)
                                                    commitBlocks(next)
                                                    true
                                                } else if (index > 0) {
                                                    val prev = blocks[index - 1]
                                                    val next = blocks.toMutableList()
                                                    next.removeAt(index)
                                                    commitBlocks(next)
                                                    pendingFocusBlockId = prev.id
                                                    true
                                                } else false
                                            } else false
                                        },
                                    decorationBox = { inner ->
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            if (index == 0 && block.field.text.isEmpty() && blocks.size == 1) {
                                                Text(
                                                    text = stringResource(R.string.note_content_placeholder),
                                                    color = TazkColors.SilverMuted,
                                                    fontSize = 15.5.sp
                                                )
                                            }
                                            inner()
                                        }
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Floating Liquid Glass Capsule Dock (Graphite Flow style)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .obsidianCard(shape = RoundedCornerShape(28.dp), elevated = true)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { showTextFormatSheet = true }) {
                            Text(
                                text = "Aa",
                                color = if (activeFormats.isNotEmpty()) Color(0xFF60A5FA) else TazkColors.SilverPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = { setFocusedBlockType(NoteBlockType.CHECKLIST) }) {
                            val isChecklist = blocks.getOrNull(currentBlockIndex())?.type == NoteBlockType.CHECKLIST
                            Icon(
                                imageVector = Icons.Rounded.CheckBox,
                                contentDescription = stringResource(R.string.note_add_checklist),
                                tint = if (isChecklist) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { showParagraphStyleSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.note_sheet_paragraph_style),
                                tint = TazkColors.SilverPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { showTagsRow = !showTagsRow }) {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = stringResource(R.string.note_toggle_tags),
                                tint = if (showTagsRow || tagsInput.isNotBlank()) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(TazkColors.ObsidianBorder)
                        )
                        IconButton(onClick = ::undo, enabled = undoStack.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = stringResource(R.string.note_undo),
                                tint = if (undoStack.isNotEmpty()) TazkColors.SilverPrimary else TazkColors.SilverMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = ::redo, enabled = redoStack.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = stringResource(R.string.note_redo),
                                tint = if (redoStack.isNotEmpty()) TazkColors.SilverPrimary else TazkColors.SilverMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showTextFormatSheet) {
            val idx = currentBlockIndex()
            val focusedBlock = blocks.getOrNull(idx)
            TextFormatSheet(
                activeFormats = activeFormats,
                onDismiss = { showTextFormatSheet = false },
                onToggleFormat = { format ->
                    if (focusedBlock != null) {
                        val (updated, nextActive) = NoteBlockCodec.toggleInlineFormat(focusedBlock, format, activeFormats)
                        activeFormats = nextActive
                        if (updated != focusedBlock) {
                            val next = blocks.toMutableList()
                            next[idx] = updated
                            commitBlocks(next)
                        }
                    }
                    showTextFormatSheet = false
                }
            )
        }

        if (showParagraphStyleSheet) {
            val idx = currentBlockIndex()
            val focusedBlock = blocks.getOrNull(idx)
            ParagraphStyleSheet(
                currentBlock = focusedBlock,
                onDismiss = { showParagraphStyleSheet = false },
                onSelectType = { type ->
                    setFocusedBlockType(type)
                    showParagraphStyleSheet = false
                },
                onToggleComplete = {
                    if (focusedBlock != null && focusedBlock.type == NoteBlockType.CHECKLIST) {
                        val next = blocks.toMutableList()
                        next[idx] = focusedBlock.copy(checked = !focusedBlock.checked)
                        commitBlocks(next)
                    }
                    showParagraphStyleSheet = false
                }
            )
        }
}

@Composable
private fun TextFormatSheet(
    activeFormats: Set<NoteInlineFormat>,
    onDismiss: () -> Unit,
    onToggleFormat: (NoteInlineFormat) -> Unit
) {
    FastBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.note_sheet_text_format),
                    color = TazkColors.SilverPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = TazkColors.SilverSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.note_format_typeface),
                color = TazkColors.SilverMuted,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
            )
            listOf(
                Triple(NoteInlineFormat.BOLD, R.string.note_format_bold, Icons.Rounded.FormatBold),
                Triple(NoteInlineFormat.ITALIC, R.string.note_format_italic, Icons.Rounded.FormatItalic),
                Triple(NoteInlineFormat.UNDERLINE, R.string.note_format_underline, Icons.Rounded.FormatUnderlined),
                Triple(NoteInlineFormat.STRIKE, R.string.note_format_strike, Icons.Rounded.FormatStrikethrough)
            ).forEach { (fmt, labelRes, icon) ->
                SheetOptionRow(
                    label = stringResource(labelRes),
                    icon = icon,
                    selected = fmt in activeFormats,
                    onClick = { onToggleFormat(fmt) }
                )
            }

            Text(
                text = stringResource(R.string.note_format_highlights),
                color = TazkColors.SilverMuted,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
            )
            listOf(
                Triple(NoteInlineFormat.HIGHLIGHT, R.string.note_format_highlight, Icons.Rounded.BorderColor),
                Triple(NoteInlineFormat.CODE, R.string.note_format_code, Icons.Rounded.Code)
            ).forEach { (fmt, labelRes, icon) ->
                SheetOptionRow(
                    label = stringResource(labelRes),
                    icon = icon,
                    selected = fmt in activeFormats,
                    onClick = { onToggleFormat(fmt) }
                )
            }
        }
    }
}

@Composable
private fun ParagraphStyleSheet(
    currentBlock: NoteBlock?,
    onDismiss: () -> Unit,
    onSelectType: (NoteBlockType) -> Unit,
    onToggleComplete: () -> Unit
) {
    FastBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.note_sheet_paragraph_style),
                    color = TazkColors.SilverPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = TazkColors.SilverSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.note_style_text),
                color = TazkColors.SilverMuted,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
            )
            SheetOptionRow(stringResource(R.string.note_style_plain), Icons.Rounded.Tag, currentBlock?.type == NoteBlockType.PLAIN, badge = "Aa") {
                onSelectType(NoteBlockType.PLAIN)
            }
            SheetOptionRow(stringResource(R.string.note_heading_1), Icons.Rounded.Tag, currentBlock?.type == NoteBlockType.H1, badge = "H1") {
                onSelectType(NoteBlockType.H1)
            }
            SheetOptionRow(stringResource(R.string.note_heading_2), Icons.Rounded.Tag, currentBlock?.type == NoteBlockType.H2, badge = "H2") {
                onSelectType(NoteBlockType.H2)
            }
            SheetOptionRow(stringResource(R.string.note_heading_3), Icons.Rounded.Tag, currentBlock?.type == NoteBlockType.H3, badge = "H3") {
                onSelectType(NoteBlockType.H3)
            }

            Text(
                text = stringResource(R.string.note_style_lists),
                color = TazkColors.SilverMuted,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
            )
            SheetOptionRow(stringResource(R.string.note_style_bullet), Icons.AutoMirrored.Rounded.FormatListBulleted, currentBlock?.type == NoteBlockType.BULLET) {
                onSelectType(NoteBlockType.BULLET)
            }
            SheetOptionRow(stringResource(R.string.note_style_numbered), Icons.Rounded.FormatListNumbered, currentBlock?.type == NoteBlockType.NUMBERED) {
                onSelectType(NoteBlockType.NUMBERED)
            }
            SheetOptionRow(stringResource(R.string.note_style_checklist), Icons.Rounded.CheckBox, currentBlock?.type == NoteBlockType.CHECKLIST) {
                onSelectType(NoteBlockType.CHECKLIST)
            }
            if (currentBlock?.type == NoteBlockType.CHECKLIST) {
                SheetOptionRow(stringResource(R.string.note_style_mark_complete), Icons.Rounded.Check, currentBlock.checked) {
                    onToggleComplete()
                }
            }

            Text(
                text = stringResource(R.string.note_style_blocks),
                color = TazkColors.SilverMuted,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
            )
            SheetOptionRow(stringResource(R.string.note_style_quote), Icons.Rounded.FormatQuote, currentBlock?.type == NoteBlockType.QUOTE) {
                onSelectType(NoteBlockType.QUOTE)
            }
            SheetOptionRow(stringResource(R.string.note_style_divider), Icons.Rounded.HorizontalRule, false) {
                onSelectType(NoteBlockType.DIVIDER)
            }
            SheetOptionRow(stringResource(R.string.note_style_code_block), Icons.Rounded.Code, currentBlock?.type == NoteBlockType.CODE) {
                onSelectType(NoteBlockType.CODE)
            }
        }
    }
}

@Composable
private fun SheetOptionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    badge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) TazkColors.ObsidianElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (badge != null) {
                Text(
                    text = badge,
                    color = TazkColors.SilverSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(22.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                color = TazkColors.SilverPrimary,
                fontSize = 14.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = TazkColors.SilverPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun NotesTrashSheet(
    trashedNotes: List<NoteEntity>,
    onDismiss: () -> Unit,
    onRestore: (NoteEntity) -> Unit,
    onDeleteForever: (NoteEntity) -> Unit,
    onEmptyTrash: () -> Unit
) {
    FastBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.notes_trash_title, trashedNotes.size),
                    color = TazkColors.SilverPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (trashedNotes.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.action_empty_trash),
                        color = TazkColors.PriorityHigh,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onEmptyTrash)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.notes_trash_hint),
                color = TazkColors.SilverMuted,
                fontSize = 11.5.sp
            )

            if (trashedNotes.isEmpty()) {
                Text(
                    text = stringResource(R.string.notes_trash_empty),
                    color = TazkColors.SilverSecondary,
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    trashedNotes.forEach { note ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(shape = RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = note.title.ifBlank { stringResource(R.string.note_title_placeholder) },
                                color = TazkColors.SilverPrimary,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onRestore(note) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestoreFromTrash,
                                        contentDescription = stringResource(R.string.action_restore),
                                        tint = TazkColors.SilverPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteForever(note) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = TazkColors.PriorityHigh,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
