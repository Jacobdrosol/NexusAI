package org.nexusai.mobile.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.nexusai.mobile.ChatConversation
import org.nexusai.mobile.NexusApiClient
import org.nexusai.mobile.ui.EmptyState
import org.nexusai.mobile.ui.ErrorNote
import org.nexusai.mobile.ui.Hairline
import org.nexusai.mobile.ui.IconAction
import org.nexusai.mobile.ui.LoadingRows
import org.nexusai.mobile.ui.NexusDialog
import org.nexusai.mobile.ui.ProjectTag
import org.nexusai.mobile.ui.TextAction
import org.nexusai.mobile.ui.TopBar
import org.nexusai.mobile.ui.conversationStamp
import org.nexusai.mobile.ui.theme.MonoMeta
import org.nexusai.mobile.ui.theme.Spacing
import org.nexusai.mobile.ui.theme.nexus

@Composable
fun ArchivedScreen(
    api: NexusApiClient,
    onSessionExpired: () -> Unit,
    onChanged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nexus
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var conversations by remember { mutableStateOf<List<ChatConversation>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var busyId by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<ChatConversation?>(null) }

    suspend fun load() {
        loading = true
        error = ""
        runCatching { withContext(Dispatchers.IO) { api.listConversations(archived = true) } }
            .onSuccess { conversations = it }
            .onFailure {
                error = it.message ?: "Could not load archived chats."
                if (it.message?.contains("session", true) == true) onSessionExpired()
            }
        loading = false
    }

    LaunchedEffect(Unit) { load() }

    Column(modifier.fillMaxSize()) {
        TopBar(title = "Archived")
        if (error.isNotBlank()) {
            Box(Modifier.padding(Spacing.lg)) {
                ErrorNote(error, onRetry = { scope.launch { load() } }, onDismiss = { error = "" })
            }
        }
        when {
            loading -> LoadingRows(4, Modifier.padding(horizontal = Spacing.lg))
            conversations.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Nothing archived",
                    body = "Chats you archive from the conversation menu appear here, ready to restore.",
                )
            }
            else -> LazyColumn(Modifier.fillMaxWidth()) {
                items(conversations, key = { it.id }) { conversation ->
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    conversation.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink,
                                )
                                Spacer(Modifier.padding(top = 2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (conversation.projectName != null) {
                                        ProjectTag(conversation.projectName)
                                        Spacer(Modifier.width(Spacing.sm))
                                    } else {
                                        ProjectTag("Unscoped")
                                        Spacer(Modifier.width(Spacing.sm))
                                    }
                                    Text(
                                        conversationStamp(conversation.updatedAt),
                                        style = MonoMeta,
                                        color = colors.inkMuted,
                                    )
                                    if (conversation.isBridged) {
                                        Spacer(Modifier.width(Spacing.sm))
                                        Text("BRIDGED", style = MonoMeta, color = colors.danger)
                                    }
                                }
                            }
                            TextAction(
                                text = if (busyId == conversation.id) "Restoring" else "Restore",
                                onClick = {
                                    busyId = conversation.id
                                    scope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) { api.restoreConversation(conversation.id) }
                                        }
                                            .onSuccess {
                                                conversations = conversations.filter { it.id != conversation.id }
                                                onChanged()
                                            }
                                            .onFailure { error = it.message ?: "Could not restore chat." }
                                        busyId = null
                                    }
                                },
                                enabled = busyId == null,
                            )
                            IconAction(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete ${conversation.title}",
                                onClick = { deleteTarget = conversation },
                                tint = colors.inkMuted,
                            )
                        }
                        Hairline(Modifier.padding(horizontal = Spacing.lg))
                    }
                }
            }
        }
    }

    val target = deleteTarget
    if (target != null) {
        NexusDialog(
            title = "Delete this chat?",
            onDismiss = { deleteTarget = null },
            confirmText = "Delete chat",
            destructive = true,
            onConfirm = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                deleteTarget = null
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { api.deleteConversation(target.id) } }
                        .onSuccess {
                            conversations = conversations.filter { it.id != target.id }
                            onChanged()
                        }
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
}
