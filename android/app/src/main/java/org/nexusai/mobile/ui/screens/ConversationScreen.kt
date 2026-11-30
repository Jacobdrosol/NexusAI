package org.nexusai.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.nexusai.mobile.ChatAttachment
import org.nexusai.mobile.ChatConversation
import org.nexusai.mobile.ChatMessage
import org.nexusai.mobile.ChatRouteOption
import org.nexusai.mobile.NexusApiClient
import org.nexusai.mobile.PendingAttachment
import org.nexusai.mobile.ui.ErrorNote
import org.nexusai.mobile.ui.Hairline
import org.nexusai.mobile.ui.IconAction
import org.nexusai.mobile.ui.MarkdownBody
import org.nexusai.mobile.ui.MAX_ATTACHMENTS
import org.nexusai.mobile.ui.MAX_TOTAL_ATTACHMENT_BYTES
import org.nexusai.mobile.ui.NexusDialog
import org.nexusai.mobile.ui.NexusField
import org.nexusai.mobile.ui.NexusSheet
import org.nexusai.mobile.ui.NexusSwitch
import org.nexusai.mobile.ui.OutlineButton
import org.nexusai.mobile.ui.Overline
import org.nexusai.mobile.ui.PrimaryButton
import org.nexusai.mobile.ui.SettingRow
import org.nexusai.mobile.ui.TextAction
import org.nexusai.mobile.ui.TopBar
import org.nexusai.mobile.ui.attachmentTextPreview
import org.nexusai.mobile.ui.dayKey
import org.nexusai.mobile.ui.dayLabel
import org.nexusai.mobile.ui.decodeAttachmentImage
import org.nexusai.mobile.ui.formatBytes
import org.nexusai.mobile.ui.messageTime
import org.nexusai.mobile.ui.parseMarkdown
import org.nexusai.mobile.ui.readAttachment
import org.nexusai.mobile.ui.shortModelName
import org.nexusai.mobile.ui.toChatAttachment
import org.nexusai.mobile.ui.theme.MonoCode
import org.nexusai.mobile.ui.theme.MonoMeta
import org.nexusai.mobile.ui.theme.Spacing
import org.nexusai.mobile.ui.theme.nexus

private sealed interface ChatRow {
    data class Day(val key: String) : ChatRow
    data class Msg(val message: ChatMessage) : ChatRow
    data object Streaming : ChatRow
}

@Composable
fun ConversationScreen(
    api: NexusApiClient,
    initial: ChatConversation,
    onBack: () -> Unit,
    onExit: () -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nexus
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    var conversation by remember(initial.id) { mutableStateOf(initial) }
    var messages by remember(initial.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var bots by remember { mutableStateOf<List<ChatRouteOption>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var streamText by remember { mutableStateOf("") }
    var streamStatus by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var attachments by remember { mutableStateOf<List<PendingAttachment>>(emptyList()) }
    var sendJob by remember { mutableStateOf<Job?>(null) }
    var reloadTick by remember { mutableStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    var archiveOpen by remember { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var previewAttachment by remember { mutableStateOf<ChatAttachment?>(null) }
    var deleteTarget by remember { mutableStateOf<ChatMessage?>(null) }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    suspend fun reload(showSpinner: Boolean = false) {
        if (showSpinner) loading = true
        runCatching { withContext(Dispatchers.IO) { api.listMessages(conversation.id) } }
            .onSuccess { messages = it }
            .onFailure {
                error = it.message ?: "Could not load messages."
                if (it.message?.contains("session", true) == true) onSessionExpired()
            }
        loading = false
    }

    LaunchedEffect(conversation.id, reloadTick) { reload(showSpinner = true) }
    LaunchedEffect(Unit) {
        runCatching { withContext(Dispatchers.IO) { api.chatBootstrap() } }.onSuccess { bots = it.bots }
    }

    val rows = remember(messages, sending) {
        buildList {
            var lastDay = ""
            messages.forEach { message ->
                val key = dayKey(message.createdAt)
                if (key != lastDay) {
                    add(ChatRow.Day(key))
                    lastDay = key
                }
                add(ChatRow.Msg(message))
            }
            if (sending) add(ChatRow.Streaming)
        }
    }
    LaunchedEffect(rows.size, streamText.length) {
        if (rows.isNotEmpty()) runCatching { listState.scrollToItem(rows.lastIndex) }
    }

    val botName = bots.firstOrNull { it.id == conversation.defaultBotId }?.name
        ?: if (conversation.defaultBotId.isNullOrBlank()) "Instance default" else conversation.defaultBotId!!

    fun startStream(payloadContent: String, rerunId: String?, botId: String?, outgoing: List<PendingAttachment>) {
        if (sending) return
        error = ""
        sending = true
        streamText = ""
        streamStatus = if (rerunId != null) "Regenerating" else "Thinking"
        sendJob = scope.launch {
            var failure: String? = null
            runCatching {
                api.streamMessage(
                    conversationId = conversation.id,
                    content = payloadContent,
                    botId = botId,
                    attachments = outgoing,
                    rerunAssistantMessageId = rerunId,
                    useWorkspaceTools = conversation.toolAccessEnabled,
                ).collect { update ->
                    when (update.type) {
                        "token" -> {
                            streamText += update.text.orEmpty()
                            if (streamText.isNotBlank()) streamStatus = "Responding"
                        }
                        "status" -> streamStatus = update.text ?: streamStatus
                        "error" -> failure = update.text ?: "The instance reported an error."
                        else -> Unit
                    }
                }
            }.onFailure { throwable ->
                if (throwable !is CancellationException) failure = friendlyStreamError(throwable.message)
            }
            sending = false
            streamText = ""
            streamStatus = ""
            runCatching { withContext(Dispatchers.IO) { api.listMessages(conversation.id) } }
                .onSuccess { messages = it }
                .onFailure { if (it.message?.contains("session", true) == true) onSessionExpired() }
            if (failure != null) error = failure!!
        }
    }

    fun send() {
        val text = draft.trim()
        if (sending || (text.isBlank() && attachments.isEmpty())) return
        val outgoing = attachments
        val optimistic = ChatMessage(
            id = "local-${System.nanoTime()}",
            role = "user",
            content = text.ifBlank { "(attachment)" },
            createdAt = java.time.Instant.now().toString(),
            botId = null,
            provider = null,
            model = null,
            attachments = outgoing.map { it.toChatAttachment() },
            variants = emptyList(),
            variantIndex = 1,
            deliveryFailed = false,
            mode = null,
            usageTotal = 0,
        )
        messages = messages + optimistic
        draft = ""
        attachments = emptyList()
        startStream(text, null, conversation.defaultBotId, outgoing)
    }

    fun regenerate(message: ChatMessage) {
        startStream(
            payloadContent = "Regenerate the selected response.",
            rerunId = message.id,
            botId = message.botId ?: conversation.defaultBotId,
            outgoing = emptyList(),
        )
    }

    fun stop() {
        api.cancelStream()
        sendJob?.cancel()
        sendJob = null
        sending = false
        streamText = ""
        streamStatus = ""
        scope.launch { reload() }
    }

    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val next = attachments.toMutableList()
        var failure: String? = null
        for (uri in uris) {
            if (next.size >= MAX_ATTACHMENTS) {
                failure = "Up to $MAX_ATTACHMENTS attachments per message."
                break
            }
            readAttachment(context, uri)
                .onSuccess { attachment ->
                    if (next.sumOf { it.sizeBytes } + attachment.sizeBytes > MAX_TOTAL_ATTACHMENT_BYTES) {
                        failure = "Attachments exceed ${formatBytes(MAX_TOTAL_ATTACHMENT_BYTES)} total."
                    } else {
                        next += attachment
                    }
                }
                .onFailure { failure = it.message ?: "Could not attach that file." }
            if (failure != null) break
        }
        attachments = next
        if (failure != null) error = failure!!
    }

    BackHandler { onBack() }

    Column(modifier.fillMaxSize().background(colors.canvas)) {
        TopBar(
            title = conversation.title,
            onBack = {
                if (sending) stop()
                onBack()
            },
            subtitle = botName,
            actions = {
                Box {
                    IconAction(Icons.Rounded.MoreVert, "Chat actions", { menuOpen = true })
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        MenuRow("Rename", Icons.Rounded.Edit) { menuOpen = false; renameOpen = true }
                        MenuRow("Chat settings", Icons.Rounded.Settings) { menuOpen = false; settingsOpen = true }
                        MenuRow("Copy reference", Icons.Rounded.ContentCopy) {
                            menuOpen = false
                            clipboard.setText(AnnotatedString("conversation:${conversation.id}"))
                        }
                        MenuRow("Archive", Icons.Rounded.Archive) { menuOpen = false; archiveOpen = true }
                        MenuRow("Delete", Icons.Rounded.DeleteOutline, destructive = true) {
                            menuOpen = false
                            deleteOpen = true
                        }
                    }
                }
            },
        )
        when {
            loading && messages.isEmpty() -> {
                Column(Modifier.fillMaxSize().padding(Spacing.xl), verticalArrangement = Arrangement.Center) {
                    Text("Loading conversation", style = MonoMeta, color = colors.inkMuted)
                }
            }
            messages.isEmpty() && !sending -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.padding(horizontal = Spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Overline("Empty chat")
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            "Send the first message.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            "Replies route through $botName.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkMuted,
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = Spacing.lg,
                        end = Spacing.lg,
                        top = Spacing.md,
                        bottom = Spacing.lg,
                    ),
                ) {
                    items(rows.size, key = { index ->
                        when (val row = rows[index]) {
                            is ChatRow.Day -> "day-${row.key}"
                            is ChatRow.Msg -> "msg-${row.message.id}"
                            ChatRow.Streaming -> "streaming"
                        }
                    }) { index ->
                        when (val row = rows[index]) {
                            is ChatRow.Day -> DayHeader(row.key)
                            is ChatRow.Msg -> MessageBlock(
                                message = row.message,
                                botLabel = if (row.message.isUser) {
                                    "You"
                                } else {
                                    row.message.botId?.let { id -> bots.firstOrNull { it.id == id }?.name }
                                        ?: if (row.message.botId.isNullOrBlank()) "NexusAI" else row.message.botId!!
                                },
                                onCopy = { clipboard.setText(AnnotatedString(row.message.content)) },
                                onActions = { actionMessage = row.message },
                                onOpenAttachment = { previewAttachment = it },
                            )
                            ChatRow.Streaming -> StreamingBlock(streamStatus, streamText)
                        }
                    }
                }
            }
        }
        if (error.isNotBlank()) {
            Box(Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs)) {
                ErrorNote(error, onDismiss = { error = "" })
            }
        }
        Composer(
            draft = draft,
            onDraftChange = { draft = it },
            attachments = attachments,
            onRemoveAttachment = { attachments = attachments - it },
            onAttach = { pickFiles.launch("*/*") },
            onSend = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                send()
            },
            onStop = { stop() },
            sending = sending,
            botName = botName,
            onOpenSettings = { settingsOpen = true },
        )
    }

    if (settingsOpen) {
        ChatSettingsSheet(
            api = api,
            conversation = conversation,
            onDismiss = { settingsOpen = false },
            onSaved = { updated ->
                conversation = updated
                settingsOpen = false
                reloadTick++
            },
            onRename = { settingsOpen = false; renameOpen = true },
            onCopyReference = { clipboard.setText(AnnotatedString("conversation:${conversation.id}")) },
            onArchive = { settingsOpen = false; archiveOpen = true },
            onDelete = { settingsOpen = false; deleteOpen = true },
            onSessionExpired = onSessionExpired,
        )
    }

    val action = actionMessage
    if (action != null) {
        MessageActionsSheet(
            message = action,
            onDismiss = { actionMessage = null },
            onCopy = {
                clipboard.setText(AnnotatedString(action.content))
                actionMessage = null
            },
            onRegenerate = {
                actionMessage = null
                regenerate(action)
            },
            onSelectVariant = { variantId ->
                actionMessage = null
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { api.selectResponseVariant(conversation.id, variantId) } }
                        .onSuccess { reload() }
                        .onFailure { error = it.message ?: "Could not switch response." }
                }
            },
            onDelete = {
                actionMessage = null
                deleteTarget = action
            },
        )
    }

    val target = deleteTarget
    if (target != null) {
        NexusDialog(
            title = "Delete this exchange?",
            onDismiss = { deleteTarget = null },
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { api.deleteMessagePair(conversation.id, target.id) } }
                        .onSuccess { reload() }
                        .onFailure { error = it.message ?: "Could not delete messages." }
                }
            },
        ) {
            Text(
                "This removes the message and its reply from the conversation. It cannot be undone.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted,
            )
        }
    }

    if (renameOpen) {
        var title by remember { mutableStateOf(conversation.title) }
        NexusDialog(
            title = "Rename chat",
            onDismiss = { renameOpen = false },
            confirmText = "Save",
            confirmEnabled = title.isNotBlank(),
            onConfirm = {
                renameOpen = false
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { api.renameConversation(conversation.id, title.trim()) } }
                        .onSuccess {
                            conversation = it
                            reloadTick++
                        }
                        .onFailure { error = it.message ?: "Could not rename chat." }
                }
            },
        ) {
            NexusField(
                value = title,
                onValueChange = { title = it },
                label = "Title",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (archiveOpen) {
        NexusDialog(
            title = "Archive this chat?",
            onDismiss = { archiveOpen = false },
            confirmText = "Archive",
            onConfirm = {
                archiveOpen = false
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { api.archiveConversation(conversation.id) } }
                        .onSuccess { onExit() }
                        .onFailure { error = it.message ?: "Could not archive chat." }
                }
            },
        ) {
            Text(
                "Archived chats leave the main list. You can restore this one later from Archived.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted,
            )
        }
    }

    if (deleteOpen) {
        NexusDialog(
            title = "Delete this chat?",
            onDismiss = { deleteOpen = false },
            confirmText = "Delete chat",
            destructive = true,
            onConfirm = {
                deleteOpen = false
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { api.deleteConversation(conversation.id) } }
                        .onSuccess { onExit() }
                        .onFailure { error = it.message ?: "Could not delete chat." }
                }
            },
        ) {
            Text(
                "The conversation and its messages are removed permanently.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted,
            )
        }
    }

    val preview = previewAttachment
    if (preview != null) {
        AttachmentPreviewSheet(preview) { previewAttachment = null }
    }
}

@Composable
private fun MenuRow(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, destructive: Boolean = false, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (destructive) MaterialTheme.nexus.danger else MaterialTheme.nexus.ink,
            )
        },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = if (destructive) MaterialTheme.nexus.danger else MaterialTheme.nexus.inkMuted)
        },
        onClick = onClick,
    )
}

@Composable
private fun DayHeader(key: String) {
    val colors = MaterialTheme.nexus
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(Spacing.md))
        Text(dayLabel(key).uppercase(), style = MonoMeta, color = colors.inkMuted)
        Spacer(Modifier.height(Spacing.xs))
        Hairline()
        Spacer(Modifier.height(Spacing.md))
    }
}

@Composable
private fun MessageBlock(
    message: ChatMessage,
    botLabel: String,
    onCopy: () -> Unit,
    onActions: () -> Unit,
    onOpenAttachment: (ChatAttachment) -> Unit,
) {
    val colors = MaterialTheme.nexus
    if (message.isUser) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            Column(
                Modifier
                    .widthIn(max = 320.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 6.dp))
                    .background(colors.signalSoft)
                    .border(
                        1.dp,
                        colors.ruleStrong,
                        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 6.dp),
                    )
                    .padding(horizontal = Spacing.md, vertical = Spacing.md),
            ) {
                Text(message.content, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                if (message.attachments.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.sm))
                    AttachmentStrip(message.attachments, onOpenAttachment)
                }
            }
            Spacer(Modifier.height(Spacing.xs))
            Text(messageTime(message.createdAt), style = MonoMeta, color = colors.inkMuted)
            Spacer(Modifier.height(Spacing.lg))
        }
    } else {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(colors.signal, RoundedCornerShape(2.dp)),
            )
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        botLabel.uppercase(),
                        style = MonoMeta,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(messageTime(message.createdAt), style = MonoMeta, color = colors.inkMuted)
                    IconAction(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = "Message actions",
                        onClick = onActions,
                        tint = colors.inkMuted,
                    )
                }
                val blocks = remember(message.content) { parseMarkdown(message.content) }
                MarkdownBody(blocks, modifier = Modifier.fillMaxWidth())
                if (message.attachments.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.sm))
                    AttachmentStrip(message.attachments, onOpenAttachment)
                }
                if (message.deliveryFailed) {
                    Spacer(Modifier.height(Spacing.sm))
                    ErrorNote("That reply failed to deliver.")
                }
                val provenance = listOfNotNull(
                    shortModelName(message.model).ifBlank { null },
                    if (message.usageTotal > 0) "${message.usageTotal} tokens" else null,
                ).joinToString(" · ")
                if (provenance.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(provenance, style = MonoMeta, color = colors.inkMuted)
                }
                Spacer(Modifier.height(Spacing.xl))
            }
        }
    }
}

@Composable
private fun StreamingBlock(status: String, text: String) {
    val colors = MaterialTheme.nexus
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(colors.signal, RoundedCornerShape(2.dp)),
        )
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                (status.ifBlank { "Responding" }).uppercase(),
                style = MonoMeta,
                color = colors.accent,
                maxLines = 1,
            )
            Spacer(Modifier.height(Spacing.sm))
            if (text.isBlank()) {
                Text("…", style = MaterialTheme.typography.bodyLarge, color = colors.inkFaint)
            } else {
                MarkdownBody(parseMarkdown(text), modifier = Modifier.fillMaxWidth())
                Text("▌", style = MonoMeta, color = colors.danger)
            }
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun AttachmentStrip(attachments: List<ChatAttachment>, onOpen: (ChatAttachment) -> Unit) {
    val colors = MaterialTheme.nexus
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        attachments.forEach { attachment ->
            val bitmap = remember(attachment.dataUrl) {
                if (attachment.isImage) decodeAttachmentImage(attachment.dataUrl, 420) else null
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = attachment.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 132.dp, height = 96.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, colors.rule, RoundedCornerShape(8.dp))
                        .clickable { onOpen(attachment) },
                )
            } else {
                Row(
                    Modifier
                        .widthIn(max = 220.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, colors.rule, RoundedCornerShape(8.dp))
                        .clickable { onOpen(attachment) }
                        .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(Spacing.xs))
                    Column {
                        Text(
                            attachment.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(formatBytes(attachment.sizeBytes), style = MonoMeta, color = colors.inkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun Composer(
    draft: String,
    onDraftChange: (String) -> Unit,
    attachments: List<PendingAttachment>,
    onRemoveAttachment: (PendingAttachment) -> Unit,
    onAttach: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    sending: Boolean,
    botName: String,
    onOpenSettings: () -> Unit,
) {
    val colors = MaterialTheme.nexus
    val canSend = draft.isNotBlank() || attachments.isNotEmpty()
    Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
        Hairline()
        if (attachments.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                attachments.forEach { attachment ->
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceMuted)
                            .padding(start = Spacing.sm, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            attachment.name,
                            style = MonoMeta,
                            color = colors.ink,
                            maxLines = 1,
                            modifier = Modifier.widthIn(max = 180.dp),
                        )
                        IconAction(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Remove ${attachment.name}",
                            onClick = { onRemoveAttachment(attachment) },
                            tint = colors.inkMuted,
                        )
                    }
                }
            }
        }
        Column(
            Modifier
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                .fillMaxWidth()
                .shadow(1.dp, RoundedCornerShape(18.dp), clip = false)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.ruleStrong, RoundedCornerShape(18.dp))
                .padding(start = Spacing.md, end = Spacing.sm, top = Spacing.sm, bottom = Spacing.sm),
        ) {
            BasicTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.signal),
                maxLines = 6,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Default,
                ),
                decorationBox = { inner ->
                    Box(Modifier.heightIn(min = 26.dp), contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty()) {
                            Text(
                                "Message NexusAI",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.inkFaint,
                            )
                        }
                        inner()
                    }
                },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconAction(
                    icon = Icons.Rounded.AttachFile,
                    contentDescription = "Attach files",
                    onClick = onAttach,
                    tint = colors.inkMuted,
                )
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onOpenSettings)
                        .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        botName,
                        style = MonoMeta,
                        color = colors.inkMuted,
                        maxLines = 1,
                        modifier = Modifier.widthIn(max = 160.dp),
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.inkFaint, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (sending) colors.surfaceSunk else if (canSend) colors.signal else colors.surfaceSunk)
                    .border(1.dp, colors.ruleStrong, RoundedCornerShape(12.dp))
                        .clickable(
                            enabled = sending || canSend,
                            role = Role.Button,
                            onClick = { if (sending) onStop() else onSend() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (sending) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                        contentDescription = if (sending) "Stop generating" else "Send message",
                        tint = if (!sending && canSend) colors.onSignal else colors.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageActionsSheet(
    message: ChatMessage,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onSelectVariant: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.nexus
    NexusSheet(onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Spacing.xl).padding(bottom = Spacing.xl)) {
            Overline(if (message.isUser) "Your message" else "Reply")
            Spacer(Modifier.height(Spacing.sm))
            TextAction(
                "Copy text",
                onCopy,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = Icons.Rounded.ContentCopy,
                alignStart = true,
            )
            if (!message.isUser) {
                TextAction(
                    "Regenerate reply",
                    onRegenerate,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = Icons.Rounded.Refresh,
                    alignStart = true,
                )
                message.variants
                    .filter { it.id != message.id }
                    .forEach { variant ->
                        TextAction(
                            "Switch to ${if (variant.index <= 1) "original response" else "response ${variant.index}"}",
                            { onSelectVariant(variant.id) },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = Icons.Rounded.SwapHoriz,
                            alignStart = true,
                        )
                    }
            }
            TextAction(
                "Delete exchange",
                onDelete,
                destructive = true,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = Icons.Rounded.DeleteOutline,
                alignStart = true,
            )
            Spacer(Modifier.height(Spacing.sm))
            Hairline()
            Spacer(Modifier.height(Spacing.sm))
            Text(
                if (message.isUser) "Deleting removes this message and the reply that followed it." else "Deleting removes this reply and the message that prompted it.",
                style = MonoMeta,
                color = colors.inkFaint,
            )
        }
    }
}

@Composable
private fun ChatSettingsSheet(
    api: NexusApiClient,
    conversation: ChatConversation,
    onDismiss: () -> Unit,
    onSaved: (ChatConversation) -> Unit,
    onRename: () -> Unit,
    onCopyReference: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val colors = MaterialTheme.nexus
    val scope = rememberCoroutineScope()
    var memory by remember { mutableStateOf(conversation.memoryEnabled) }
    var botId by remember { mutableStateOf(conversation.defaultBotId) }
    var toolsEnabled by remember { mutableStateOf(conversation.toolAccessEnabled) }
    var toolsFilesystem by remember { mutableStateOf(conversation.toolAccessFilesystem) }
    var toolsRepoSearch by remember { mutableStateOf(conversation.toolAccessRepoSearch) }
    var bots by remember { mutableStateOf<List<ChatRouteOption>>(emptyList()) }
    var botMenuOpen by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        runCatching { withContext(Dispatchers.IO) { api.chatBootstrap() } }.onSuccess { bots = it.bots }
    }

    NexusSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Spacing.xl)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text("Chat settings", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Column {
                Overline("Default bot")
                Spacer(Modifier.height(Spacing.sm))
                Box {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .background(colors.surface, RoundedCornerShape(12.dp))
                            .clickable { botMenuOpen = true }
                            .padding(horizontal = Spacing.md, vertical = Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            bots.firstOrNull { it.id == botId }?.name
                                ?: if (botId.isNullOrBlank()) "Instance default" else botId!!,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text("Change", style = MaterialTheme.typography.labelMedium, color = colors.signal)
                    }
                    DropdownMenu(expanded = botMenuOpen, onDismissRequest = { botMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Instance default", color = if (botId == null) colors.signal else colors.ink) },
                            onClick = { botId = null; botMenuOpen = false },
                        )
                        bots.forEach { bot ->
                            DropdownMenuItem(
                                text = { Text(bot.name, color = if (botId == bot.id) colors.signal else colors.ink) },
                                onClick = { botId = bot.id; botMenuOpen = false },
                            )
                        }
                    }
                }
            }
            Column {
                SettingRow(
                    title = "Memory",
                    subtitle = "Use instance memory profiles in this chat.",
                    trailing = { NexusSwitch(memory) { memory = it } },
                )
                Hairline()
                SettingRow(
                    title = "Workspace tools",
                    subtitle = if (conversation.projectId == null) {
                        "Only project-scoped chats can use workspace tools."
                    } else {
                        "Let this chat read the project workspace."
                    },
                    trailing = {
                        NexusSwitch(toolsEnabled, onCheckedChange = { enabled -> toolsEnabled = enabled }, enabled = conversation.projectId != null)
                    },
                )
                if (toolsEnabled && conversation.projectId != null) {
                    SettingRow(
                        title = "Filesystem",
                        subtitle = "Read and search project files.",
                        trailing = { NexusSwitch(toolsFilesystem) { toolsFilesystem = it } },
                    )
                    SettingRow(
                        title = "Repo search",
                        subtitle = "Semantic search across the repository.",
                        trailing = { NexusSwitch(toolsRepoSearch) { toolsRepoSearch = it } },
                    )
                }
            }
            if (error.isNotBlank()) ErrorNote(error)
            PrimaryButton(
                text = "Save changes",
                onClick = {
                    saving = true
                    error = ""
                    scope.launch {
                        var updated: ChatConversation? = null
                        runCatching {
                            withContext(Dispatchers.IO) {
                                updated = api.updateMemory(conversation.id, memory)
                                updated = api.updateRoute(conversation.id, botId)
                                if (conversation.projectId != null) {
                                    updated = api.updateToolAccess(
                                        conversation.id,
                                        toolsEnabled,
                                        toolsFilesystem,
                                        toolsRepoSearch,
                                    )
                                }
                            }
                        }
                            .onSuccess { onSaved(updated ?: conversation) }
                            .onFailure {
                                error = it.message ?: "Could not save chat settings."
                                if (it.message?.contains("session", true) == true) onSessionExpired()
                            }
                        saving = false
                    }
                },
                enabled = !saving,
                loading = saving,
                modifier = Modifier.fillMaxWidth(),
            )
            Column {
                Overline("Conversation")
                Spacer(Modifier.height(Spacing.xs))
                TextAction(
                    "Rename chat", onRename, modifier = Modifier.fillMaxWidth(),
                    leadingIcon = Icons.Rounded.Edit, alignStart = true,
                )
                TextAction(
                    "Copy reference", onCopyReference, modifier = Modifier.fillMaxWidth(),
                    leadingIcon = Icons.Rounded.ContentCopy, alignStart = true,
                )
                TextAction(
                    "Archive chat", onArchive, modifier = Modifier.fillMaxWidth(),
                    leadingIcon = Icons.Rounded.Archive, alignStart = true,
                )
                TextAction(
                    "Delete chat", onDelete, destructive = true, modifier = Modifier.fillMaxWidth(),
                    leadingIcon = Icons.Rounded.DeleteOutline, alignStart = true,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextAction("Close", onDismiss)
            }
        }
    }
}

private fun friendlyStreamError(raw: String?): String {
    val message = raw?.trim().orEmpty()
    return when {
        message.isBlank() -> "Message failed."
        message.contains("end of stream", true) || message.contains("Connection closed", true) ->
            "The connection closed before the reply finished. Try again."
        message.contains("Failed to connect", true) || message.contains("timeout", true) ->
            "Could not reach your instance. Check the connection and try again."
        message.contains("session expired", true) -> "Your session expired. Sign in again."
        else -> message
    }
}

@Composable
private fun AttachmentPreviewSheet(attachment: ChatAttachment, onDismiss: () -> Unit) {    val colors = MaterialTheme.nexus
    NexusSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.xl)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                attachment.name,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOf(attachment.mimeType, formatBytes(attachment.sizeBytes)).filter { it.isNotBlank() }.joinToString(" · "),
                style = MonoMeta,
                color = colors.inkMuted,
            )
            val bitmap = remember(attachment.dataUrl) { decodeAttachmentImage(attachment.dataUrl, 1600) }
            when {
                bitmap != null -> Image(
                    bitmap = bitmap,
                    contentDescription = attachment.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                )
                else -> {
                    val text = remember(attachment.dataUrl) { attachmentTextPreview(attachment.dataUrl) }
                    if (text != null) {
                        Text(
                            text,
                            style = MonoCode,
                            color = colors.ink,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    } else {
                        Text(
                            "This attachment has no inline preview. Open the conversation on the web dashboard to download it.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkMuted,
                        )
                    }
                }
            }
            OutlineButton("Close", onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}
