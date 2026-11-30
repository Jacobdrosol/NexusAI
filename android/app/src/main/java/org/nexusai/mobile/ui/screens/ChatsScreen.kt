package org.nexusai.mobile.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.nexusai.mobile.AndroidUpdate
import org.nexusai.mobile.ChatConversation
import org.nexusai.mobile.ChatProject
import org.nexusai.mobile.ChatRouteOption
import org.nexusai.mobile.NexusApiClient
import org.nexusai.mobile.ui.BrandMark
import org.nexusai.mobile.ui.EmptyState
import org.nexusai.mobile.ui.ErrorNote
import org.nexusai.mobile.ui.FilterChip
import org.nexusai.mobile.ui.Hairline
import org.nexusai.mobile.ui.IconAction
import org.nexusai.mobile.ui.LoadingRows
import org.nexusai.mobile.ui.NexusField
import org.nexusai.mobile.ui.NexusSheet
import org.nexusai.mobile.ui.NexusSwitch
import org.nexusai.mobile.ui.Overline
import org.nexusai.mobile.ui.PrimaryButton
import org.nexusai.mobile.ui.ProjectTag
import org.nexusai.mobile.ui.SettingRow
import org.nexusai.mobile.ui.TextAction
import org.nexusai.mobile.ui.conversationStamp
import org.nexusai.mobile.ui.dayKey
import org.nexusai.mobile.ui.dayLabel
import org.nexusai.mobile.ui.theme.Bitter
import org.nexusai.mobile.ui.theme.MonoMeta
import org.nexusai.mobile.ui.theme.Spacing
import org.nexusai.mobile.ui.theme.nexus

enum class ScopeMode(val label: String) {
    All("All"),
    Unscoped("Unscoped"),
    Project("Project"),
    Bridged("Bridged"),
}

private enum class NewChatScope(val label: String) {
    Unscoped("Unscoped"),
    Project("Project"),
    Bridged("Bridged"),
}

@Composable
fun ChatsScreen(
    api: NexusApiClient,
    update: AndroidUpdate?,
    updateRequired: Boolean,
    onInstallUpdate: () -> Unit,
    reloadToken: Int,
    scopeMode: ScopeMode,
    onScopeModeChange: (ScopeMode) -> Unit,
    selectedProjectId: String?,
    onSelectedProjectIdChange: (String?) -> Unit,
    onOpenChat: (ChatConversation) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nexus
    val scope = rememberCoroutineScope()
    var projects by remember { mutableStateOf<List<ChatProject>>(emptyList()) }
    var conversations by remember { mutableStateOf<List<ChatConversation>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var projectMenuOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var newChatOpen by remember { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }

    suspend fun load() {
        loading = true
        error = ""
        runCatching { withContext(Dispatchers.IO) { api.listProjects() } }
            .onSuccess { projects = it }
        if (scopeMode == ScopeMode.Project && selectedProjectId == null) {
            conversations = emptyList()
            loading = false
            return
        }
        runCatching {
            withContext(Dispatchers.IO) {
                when (scopeMode) {
                    ScopeMode.All -> api.listConversations()
                    ScopeMode.Unscoped -> api.listConversations(unscoped = true)
                    ScopeMode.Project -> api.listConversations(projectId = selectedProjectId)
                    ScopeMode.Bridged -> api.listConversations().filter { it.isBridged }
                }
            }
        }
            .onSuccess { conversations = it }
            .onFailure {
                error = it.message ?: "Could not load chats."
                if (it.message?.contains("session", true) == true) onSessionExpired()
            }
        loading = false
    }

    LaunchedEffect(reloadToken, scopeMode, selectedProjectId) { load() }
    LaunchedEffect(searchOpen) { if (searchOpen) runCatching { searchFocus.requestFocus() } }

    val selectedProject = projects.firstOrNull { it.id == selectedProjectId }
    val visible = conversations.filter { conversation ->
        search.isBlank() ||
            conversation.title.contains(search, ignoreCase = true) ||
            conversation.projectName?.contains(search, ignoreCase = true) == true
    }
    val grouped = visible.groupBy { dayKey(it.updatedAt) }.toList()
    val waitingForProject = scopeMode == ScopeMode.Project && selectedProjectId == null

    Column(modifier.fillMaxSize().background(colors.canvas)) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 60.dp)
                .padding(start = Spacing.lg, end = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandMark(size = 30.dp)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text("Chats", style = MaterialTheme.typography.titleLarge.copy(fontFamily = Bitter), color = colors.ink)
                Text(
                    "${visible.size} active",
                    style = MonoMeta,
                    color = colors.inkMuted,
                )
            }
            IconAction(
                icon = Icons.Rounded.Search,
                contentDescription = if (searchOpen) "Close search" else "Search chats",
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) search = ""
                },
            )
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.signal)
                    .border(1.dp, colors.ruleStrong, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { newChatOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "New chat",
                    tint = colors.onSignal,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Hairline()

        if (searchOpen) {
            Box(Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)) {
                NexusField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Search titles and projects",
                    modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Search,
                    ),
                    trailing = {
                        IconAction(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            onClick = { search = "" },
                            tint = colors.inkMuted,
                        )
                    },
                )
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            ScopeMode.entries.forEach { mode ->
                FilterChip(mode.label, scopeMode == mode) {
                    onScopeModeChange(mode)
                    projectMenuOpen = false
                }
            }
            Spacer(Modifier.width(Spacing.sm))
        }

        if (scopeMode == ScopeMode.Project) {
            Box(Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs)) {
                SelectorRow(
                    label = "Project",
                    value = selectedProject?.name ?: "Select a project",
                    onClick = { projectMenuOpen = true },
                )
                DropdownMenu(expanded = projectMenuOpen, onDismissRequest = { projectMenuOpen = false }) {
                    if (projects.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No projects on this instance") },
                            onClick = { projectMenuOpen = false },
                        )
                    }
                    projects.forEach { project ->
                        DropdownMenuItem(
                            text = { Text(project.name) },
                            onClick = {
                                onSelectedProjectIdChange(project.id)
                                projectMenuOpen = false
                            },
                            leadingIcon = {
                                if (project.id == selectedProjectId) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                }
                            },
                        )
                    }
                }
            }
        }

        if (update != null) {
            UpdateBanner(update, updateRequired, onInstallUpdate)
        }
        if (error.isNotBlank()) {
            Box(Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)) {
                ErrorNote(error, onRetry = { scope.launch { load() } }, onDismiss = { error = "" })
            }
        }

        when {
            waitingForProject -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Choose a project",
                    body = "Pick a project above to show its chats.",
                )
            }
            loading && conversations.isEmpty() -> LoadingRows(6, Modifier.padding(horizontal = Spacing.lg))
            visible.isEmpty() -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val emptyTitle = when {
                    search.isNotBlank() -> "No matches"
                    scopeMode == ScopeMode.Bridged -> "No bridged chats"
                    scopeMode == ScopeMode.Unscoped -> "No unscoped chats"
                    scopeMode == ScopeMode.Project -> "No chats here"
                    else -> "No chats yet"
                }
                val emptyBody = when {
                    search.isNotBlank() -> "Nothing in this scope matches \"$search\"."
                    scopeMode == ScopeMode.Bridged -> "Bridged chats combine context from more than one project. Create one from New chat."
                    scopeMode == ScopeMode.Unscoped -> "Unscoped chats are not tied to a project. Start one, or switch scope."
                    scopeMode == ScopeMode.Project -> "This project has no active chats."
                    else -> "Start a conversation with your instance. Chats stay on your server."
                }
                EmptyState(
                    title = emptyTitle,
                    body = emptyBody,
                    actionText = if (scopeMode == ScopeMode.Bridged) "New bridged chat" else "New chat",
                    onAction = { newChatOpen = true },
                )
            }
            else -> LazyColumn(Modifier.weight(1f)) {
                for ((key, rows) in grouped) {
                    item(key = "header-$key") {
                        Column(Modifier.padding(horizontal = Spacing.lg)) {
                            Spacer(Modifier.height(Spacing.md))
                            Text(dayLabel(key).uppercase(), style = MonoMeta, color = colors.inkMuted)
                            Spacer(Modifier.height(Spacing.xs))
                        }
                    }
                    items(rows, key = { it.id }) { conversation ->
                        ConversationRow(conversation) { onOpenChat(conversation) }
                    }
                }
                item(key = "tail") { Spacer(Modifier.height(Spacing.xl)) }
            }
        }
    }

    if (newChatOpen) {
        NewChatSheet(
            api = api,
            projects = projects,
            initialScope = when (scopeMode) {
                ScopeMode.Unscoped -> NewChatScope.Unscoped
                ScopeMode.Project -> NewChatScope.Project
                ScopeMode.Bridged -> NewChatScope.Bridged
                ScopeMode.All -> NewChatScope.Unscoped
            },
            initialProjectId = if (scopeMode == ScopeMode.Project || scopeMode == ScopeMode.Bridged) selectedProjectId else null,
            onDismiss = { newChatOpen = false },
            onCreated = { created ->
                newChatOpen = false
                onOpenChat(created)
            },
            onSessionExpired = onSessionExpired,
        )
    }
}

@Composable
private fun SelectorRow(label: String, value: String, onClick: () -> Unit) {
    val colors = MaterialTheme.nexus
    Column {
        Overline(label)
        Spacer(Modifier.height(Spacing.xs))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.rule, RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun UpdateBanner(update: AndroidUpdate, required: Boolean, onInstall: () -> Unit) {
    val colors = MaterialTheme.nexus
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
            .background(colors.accentSoft, RoundedCornerShape(14.dp))
            .border(1.dp, colors.ruleStrong, RoundedCornerShape(14.dp))
            .padding(horizontal = Spacing.md, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Overline(if (required) "Update required" else "Update available", color = colors.accent)
            Text(
                "Version ${update.latestVersionCode} is published on your instance.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink,
            )
        }
        TextAction("Install", onInstall)
    }
}

@Composable
private fun ConversationRow(conversation: ChatConversation, onClick: () -> Unit) {
    val colors = MaterialTheme.nexus
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        conversation.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        conversationStamp(conversation.updatedAt),
                        style = MonoMeta,
                        color = colors.inkMuted,
                    )
                }
                Spacer(Modifier.height(Spacing.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProjectTag(conversation.projectName ?: "Unscoped")
                    if (conversation.isBridged) {
                        Spacer(Modifier.width(Spacing.sm))
                        Text("BRIDGED", style = MonoMeta, color = colors.danger)
                    }
                    if (conversation.toolAccessEnabled) {
                        Spacer(Modifier.width(Spacing.sm))
                        Text("TOOLS", style = MonoMeta, color = colors.danger)
                    }
                }
            }
        }
        Hairline(Modifier.padding(horizontal = Spacing.lg))
    }
}

@Composable
private fun NewChatSheet(
    api: NexusApiClient,
    projects: List<ChatProject>,
    initialScope: NewChatScope,
    initialProjectId: String?,
    onDismiss: () -> Unit,
    onCreated: (ChatConversation) -> Unit,
    onSessionExpired: () -> Unit,
) {
    val colors = MaterialTheme.nexus
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var chatScope by remember { mutableStateOf(initialScope) }
    var primaryProjectId by remember { mutableStateOf(initialProjectId) }
    var bridgeIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var primaryMenuOpen by remember { mutableStateOf(false) }
    var bridgeMenuOpen by remember { mutableStateOf(false) }
    var bots by remember { mutableStateOf<List<ChatRouteOption>>(emptyList()) }
    var botId by remember { mutableStateOf<String?>(null) }
    var botMenuOpen by remember { mutableStateOf(false) }
    var memory by remember { mutableStateOf(true) }
    var toolsEnabled by remember { mutableStateOf(false) }
    var toolsFilesystem by remember { mutableStateOf(true) }
    var toolsRepoSearch by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        runCatching { withContext(Dispatchers.IO) { api.chatBootstrap() } }
            .onSuccess { bots = it.bots }
    }

    val primaryProject = projects.firstOrNull { it.id == primaryProjectId }
    val bridgeCandidates = projects.filter { it.id != primaryProjectId }
    val selectedBridgeNames = projects.filter { it.id in bridgeIds }.map { it.name }
    val scoped = chatScope != NewChatScope.Unscoped
    val needsBridge = chatScope == NewChatScope.Bridged
    val validSelection = when (chatScope) {
        NewChatScope.Unscoped -> true
        NewChatScope.Project -> primaryProjectId != null
        NewChatScope.Bridged -> primaryProjectId != null && bridgeIds.isNotEmpty()
    }

    NexusSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text("New chat", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            NexusField(
                value = title,
                onValueChange = { title = it },
                label = "Title",
                placeholder = "What is this chat about?",
                modifier = Modifier.fillMaxWidth(),
            )
            Column {
                Overline("Scope")
                Spacer(Modifier.height(Spacing.xs))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    NewChatScope.entries.forEach { option ->
                        FilterChip(option.label, chatScope == option) {
                            chatScope = option
                            primaryMenuOpen = false
                            bridgeMenuOpen = false
                        }
                    }
                    Spacer(Modifier.width(Spacing.sm))
                }
            }
            if (scoped) {
                Box {
                    SelectorRow(
                        label = if (chatScope == NewChatScope.Bridged) "Primary project" else "Project",
                        value = primaryProject?.name ?: "Select a project",
                        onClick = { primaryMenuOpen = true },
                    )
                    DropdownMenu(expanded = primaryMenuOpen, onDismissRequest = { primaryMenuOpen = false }) {
                        projects.forEach { project ->
                            DropdownMenuItem(
                                text = { Text(project.name) },
                                leadingIcon = {
                                    if (project.id == primaryProjectId) {
                                        Icon(Icons.Rounded.Check, contentDescription = null)
                                    }
                                },
                                onClick = {
                                    primaryProjectId = project.id
                                    bridgeIds = bridgeIds - project.id
                                    primaryMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }
            if (needsBridge) {
                Box {
                    SelectorRow(
                        label = "Bridge projects",
                        value = when {
                            selectedBridgeNames.isEmpty() -> "Select one or more projects"
                            selectedBridgeNames.size == 1 -> selectedBridgeNames.first()
                            else -> "${selectedBridgeNames.size} projects selected"
                        },
                        onClick = { bridgeMenuOpen = true },
                    )
                    DropdownMenu(expanded = bridgeMenuOpen, onDismissRequest = { bridgeMenuOpen = false }) {
                        if (bridgeCandidates.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Choose a primary project first") },
                                onClick = { bridgeMenuOpen = false },
                            )
                        }
                        bridgeCandidates.forEach { project ->
                            val checked = project.id in bridgeIds
                            DropdownMenuItem(
                                text = { Text(project.name) },
                                leadingIcon = {
                                    if (checked) Icon(Icons.Rounded.Check, contentDescription = null)
                                },
                                onClick = {
                                    bridgeIds = if (checked) bridgeIds - project.id else bridgeIds + project.id
                                },
                            )
                        }
                    }
                }
                Text(
                    "Bridged chats combine context from the primary project and the selected projects.",
                    style = MonoMeta,
                    color = colors.inkMuted,
                )
            }
            Column {
                Overline("Default bot")
                Spacer(Modifier.height(Spacing.xs))
                Box {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .background(colors.surface, RoundedCornerShape(14.dp))
                            .border(1.dp, colors.rule, RoundedCornerShape(14.dp))
                            .clickable { botMenuOpen = true }
                            .padding(horizontal = Spacing.md, vertical = Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            bots.firstOrNull { it.id == botId }?.name ?: "Instance default",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text("Change", style = MaterialTheme.typography.labelMedium, color = colors.danger)
                    }
                    DropdownMenu(expanded = botMenuOpen, onDismissRequest = { botMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Instance default") },
                            onClick = { botId = null; botMenuOpen = false },
                        )
                        bots.forEach { bot ->
                            DropdownMenuItem(
                                text = { Text(bot.name) },
                                onClick = { botId = bot.id; botMenuOpen = false },
                            )
                        }
                    }
                }
            }
            Column {
                SettingRow(
                    title = "Memory",
                    subtitle = "Let this chat use instance memory profiles.",
                    trailing = { NexusSwitch(memory) { memory = it } },
                )
                if (scoped) {
                    Hairline()
                    SettingRow(
                        title = "Workspace tools",
                        subtitle = "Allow this chat to read the project workspace.",
                        trailing = { NexusSwitch(toolsEnabled) { enabled -> toolsEnabled = enabled } },
                    )
                    if (toolsEnabled) {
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
                } else {
                    Text(
                        "Workspace tools need a scoped chat.",
                        style = MonoMeta,
                        color = colors.inkMuted,
                    )
                }
            }
            if (error.isNotBlank()) ErrorNote(error)
            PrimaryButton(
                text = "Start chat",
                onClick = {
                    creating = true
                    error = ""
                    scope.launch {
                        val payloadScope = when (chatScope) {
                            NewChatScope.Unscoped -> "global"
                            NewChatScope.Project -> "project"
                            NewChatScope.Bridged -> "bridged"
                        }
                        runCatching {
                            withContext(Dispatchers.IO) {
                                api.createConversation(
                                    title = title.trim(),
                                    projectId = if (scoped) primaryProjectId else null,
                                    botId = botId,
                                    memoryEnabled = memory,
                                    toolAccessEnabled = toolsEnabled,
                                    toolAccessFilesystem = toolsFilesystem,
                                    toolAccessRepoSearch = toolsRepoSearch,
                                    scope = payloadScope,
                                    bridgeProjectIds = if (needsBridge) bridgeIds.toList() else emptyList(),
                                )
                            }
                        }
                            .onSuccess { onCreated(it) }
                            .onFailure {
                                error = it.message ?: "Could not create the chat."
                                if (it.message?.contains("session", true) == true) onSessionExpired()
                            }
                        creating = false
                    }
                },
                enabled = title.isNotBlank() && validSelection && !creating,
                loading = creating,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextAction("Cancel", onDismiss)
            }
        }
    }
}
