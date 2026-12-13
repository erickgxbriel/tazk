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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TaskAlt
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
import com.tazk.app.domain.HeadingLevel
import com.tazk.app.domain.InlineFormat
import com.tazk.app.domain.MarkdownParser
import com.tazk.app.domain.RichNoteCodec
import com.tazk.app.domain.RichNoteState
import com.tazk.app.domain.RichNoteVisualTransformation
import com.tazk.app.ui.components.FastBottomSheet
import com.tazk.app.ui.components.obsidianCard
import com.tazk.app.ui.theme.TazkColors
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
    var richState by remember(editingNote?.id) {
        mutableStateOf(RichNoteCodec.fromMarkdown(editingNote?.content ?: ""))
    }
    var tagsInput by remember(editingNote?.id) { mutableStateOf(editingNote?.tags ?: "") }
    var showTagsRow by remember(editingNote?.id) {
        mutableStateOf(!editingNote?.tags.isNullOrBlank())
    }
    var isPinned by remember(editingNote?.id) { mutableStateOf(editingNote?.isPinned ?: false) }
    var isLocked by remember(editingNote?.id) { mutableStateOf(editingNote?.isLocked ?: false) }
    var isFormattingBarOpen by remember(editingNote?.id) { mutableStateOf(false) }
    var showHeadingMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var handled by remember(editingNote?.id) { mutableStateOf(false) }

    val undoStack = remember(editingNote?.id) { mutableStateListOf<RichNoteState>() }
    val redoStack = remember(editingNote?.id) { mutableStateListOf<RichNoteState>() }

    val msgExported = stringResource(R.string.msg_note_exported_md)
    val msgExportedPdf = stringResource(R.string.msg_note_exported_pdf)
    val msgExportError = stringResource(R.string.msg_note_export_error)
    val msgAuthUnavailable = stringResource(R.string.note_auth_unavailable)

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
                            append(RichNoteCodec.toMarkdown(richState))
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
                            NotePdfExporter.export(title, RichNoteCodec.toMarkdown(richState), out)
                        } ?: error("Null output stream")
                    }.isSuccess
                }
                onShowMessage(if (ok) msgExportedPdf else msgExportError)
            }
        }
    }

    fun commitRichState(next: RichNoteState) {
        if (next.field.text != richState.field.text ||
            next.spans != richState.spans ||
            next.headings != richState.headings
        ) {
            if (undoStack.size >= 50) undoStack.removeAt(0)
            undoStack.add(richState)
            redoStack.clear()
        }
        richState = next
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeAt(undoStack.lastIndex)
        redoStack.add(richState)
        richState = previous
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeAt(redoStack.lastIndex)
        undoStack.add(richState)
        richState = next
    }

    fun submitIfValid() {
        val serialized = RichNoteCodec.toMarkdown(richState)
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
        val serialized = RichNoteCodec.toMarkdown(richState)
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
    val bodyFocusRequester = remember { FocusRequester() }
    val visualTransformation = remember { RichNoteVisualTransformation { richState } }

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
                                        onConvertToTask(title, RichNoteCodec.toMarkdown(richState), tagsInput)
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

                // Body (Unified single-page WYSIWYG)
                BasicTextField(
                    value = richState.field,
                    onValueChange = { nextField ->
                        commitRichState(RichNoteCodec.applyTextChange(richState, nextField))
                    },
                    textStyle = TextStyle(
                        color = TazkColors.SilverPrimary,
                        fontSize = 15.5.sp,
                        lineHeight = 23.sp
                    ),
                    cursorBrush = SolidColor(TazkColors.SilverPrimary),
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .focusRequester(bodyFocusRequester),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (richState.field.text.isEmpty()) {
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

                // Bottom TickTick-style 2-level bar
                HorizontalDivider(color = TazkColors.ObsidianBorder, thickness = 1.dp)
                if (!isFormattingBarOpen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showTagsRow = !showTagsRow }) {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = stringResource(R.string.note_toggle_tags),
                                tint = if (showTagsRow || tagsInput.isNotBlank()) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(onClick = {
                            commitRichState(RichNoteCodec.toggleLinePrefix(richState, "☐ "))
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.CheckBox,
                                contentDescription = stringResource(R.string.note_add_checklist),
                                tint = TazkColors.SilverSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = {
                            isFormattingBarOpen = true
                        }) {
                            Text(
                                text = "A",
                                color = TazkColors.SilverPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            )
                        }
                        IconButton(
                            onClick = ::undo,
                            enabled = undoStack.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = stringResource(R.string.note_undo),
                                tint = if (undoStack.isNotEmpty()) TazkColors.SilverPrimary else TazkColors.SilverMuted,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = ::redo,
                            enabled = redoStack.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = stringResource(R.string.note_redo),
                                tint = if (redoStack.isNotEmpty()) TazkColors.SilverPrimary else TazkColors.SilverMuted,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { keyboardController?.hide() }) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardHide,
                                contentDescription = stringResource(R.string.note_hide_keyboard),
                                tint = TazkColors.SilverSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { isFormattingBarOpen = false }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.note_back),
                                tint = TazkColors.SilverPrimary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (showHeadingMenu) TazkColors.ObsidianElevated else Color.Transparent)
                                        .clickable { showHeadingMenu = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "H",
                                        color = if (showHeadingMenu) Color(0xFF60A5FA) else TazkColors.SilverPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                DropdownMenu(
                                    expanded = showHeadingMenu,
                                    onDismissRequest = { showHeadingMenu = false },
                                    containerColor = TazkColors.ObsidianElevated
                                ) {
                                    listOf(
                                        "H1" to (R.string.note_heading_1 to HeadingLevel.H1),
                                        "H2" to (R.string.note_heading_2 to HeadingLevel.H2),
                                        "H3" to (R.string.note_heading_3 to HeadingLevel.H3)
                                    ).forEach { (badge, pair) ->
                                        val (labelRes, level) = pair
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = badge,
                                                        color = TazkColors.SilverSecondary,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = stringResource(labelRes),
                                                        color = TazkColors.SilverPrimary,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            },
                                            onClick = {
                                                showHeadingMenu = false
                                                commitRichState(RichNoteCodec.toggleHeading(richState, level))
                                            }
                                        )
                                    }
                                }
                            }
                            FormatBarButton(
                                label = "B",
                                fontWeight = FontWeight.Bold,
                                active = InlineFormat.BOLD in richState.activeFormats
                            ) {
                                commitRichState(RichNoteCodec.toggleInlineFormat(richState, InlineFormat.BOLD))
                            }
                            FormatBarButton(
                                label = "I",
                                fontStyle = FontStyle.Italic,
                                active = InlineFormat.ITALIC in richState.activeFormats
                            ) {
                                commitRichState(RichNoteCodec.toggleInlineFormat(richState, InlineFormat.ITALIC))
                            }
                            FormatBarButton(
                                label = "S",
                                textDecoration = TextDecoration.LineThrough,
                                active = InlineFormat.STRIKE in richState.activeFormats
                            ) {
                                commitRichState(RichNoteCodec.toggleInlineFormat(richState, InlineFormat.STRIKE))
                            }
                            IconButton(onClick = {
                                commitRichState(RichNoteCodec.toggleInlineFormat(richState, InlineFormat.CODE))
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = "</>",
                                    tint = if (InlineFormat.CODE in richState.activeFormats) Color(0xFF60A5FA) else TazkColors.SilverPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = {
                                commitRichState(RichNoteCodec.toggleLinePrefix(richState, "│ "))
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.FormatQuote,
                                    contentDescription = ">",
                                    tint = TazkColors.SilverPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = {
                                commitRichState(RichNoteCodec.toggleLinePrefix(richState, "• "))
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                    contentDescription = "•",
                                    tint = TazkColors.SilverPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(onClick = { keyboardController?.hide() }) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardHide,
                                contentDescription = stringResource(R.string.note_hide_keyboard),
                                tint = TazkColors.SilverSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
}

@Composable
private fun FormatBarButton(
    label: String,
    fontWeight: FontWeight = FontWeight.SemiBold,
    fontStyle: FontStyle = FontStyle.Normal,
    textDecoration: TextDecoration = TextDecoration.None,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (active) TazkColors.ObsidianElevated else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Color(0xFF60A5FA) else TazkColors.SilverPrimary,
            fontSize = 16.sp,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            textDecoration = textDecoration
        )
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
