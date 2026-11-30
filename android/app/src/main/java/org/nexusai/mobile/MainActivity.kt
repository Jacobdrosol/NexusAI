package org.nexusai.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.nexusai.mobile.ui.BrandMark
import org.nexusai.mobile.ui.Hairline
import org.nexusai.mobile.ui.Overline
import org.nexusai.mobile.ui.screens.AppSettingsScreen
import org.nexusai.mobile.ui.screens.ArchivedScreen
import org.nexusai.mobile.ui.screens.ChatsScreen
import org.nexusai.mobile.ui.screens.ConnectionScreen
import org.nexusai.mobile.ui.screens.ConversationScreen
import org.nexusai.mobile.ui.screens.ScopeMode
import org.nexusai.mobile.ui.screens.LoginScreen
import org.nexusai.mobile.ui.theme.MonoMeta
import org.nexusai.mobile.ui.theme.NexusTheme
import org.nexusai.mobile.ui.theme.Spacing
import org.nexusai.mobile.ui.theme.nexus

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = InstanceStore(applicationContext)
        setContent { NexusApp(store) }
    }
}

private sealed interface Route {
    data object Chats : Route
    data class Chat(val conversation: ChatConversation) : Route
    data object Archived : Route
    data object Settings : Route
}

@Composable
private fun NexusApp(store: InstanceStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var api by remember { mutableStateOf(NexusApiClient(store)) }
    var configured by remember { mutableStateOf(store.instanceUrl() != null) }
    var session by remember { mutableStateOf<MobileSession?>(null) }
    var restoring by remember { mutableStateOf(configured) }
    var authError by remember { mutableStateOf("") }
    var signingIn by remember { mutableStateOf(false) }
    var theme by remember { mutableStateOf(store.themePreference()) }
    var fontScale by remember { mutableStateOf(store.fontScale()) }
    var update by remember { mutableStateOf<AndroidUpdate?>(null) }
    var updateRequired by remember { mutableStateOf(false) }
    var route by remember { mutableStateOf<Route>(Route.Chats) }
    var reloadToken by remember { mutableStateOf(0) }
    var chatScopeMode by remember { mutableStateOf(ScopeMode.All) }
    var chatProjectId by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateMessage by remember { mutableStateOf("") }

    fun applyUpdate(row: AndroidUpdate?) {
        if (row == null) return
        val available = row.latestVersionCode > BuildConfig.VERSION_CODE && row.releaseUrl.isNotBlank()
        update = if (available) row else null
        updateRequired = row.minimumVersionCode > BuildConfig.VERSION_CODE
        if (available) {
            runCatching { UpdateInstaller(store.context).downloadAndPrompt(row.releaseUrl) }
        }
    }

    val installUpdate: () -> Unit = {
        update?.let { runCatching { UpdateInstaller(store.context).downloadAndPrompt(it.releaseUrl) } }
    }

    fun checkForUpdates() {
        if (checkingUpdate) return
        checkingUpdate = true
        updateMessage = ""
        scope.launch {
            val boot = withContext(Dispatchers.IO) {
                runCatching { api.fetchBootstrap() }.getOrNull()
            }
            if (boot == null) {
                updateMessage = "Could not reach your instance to check for updates."
            } else {
                val row = boot.androidUpdate
                val available = row.latestVersionCode > BuildConfig.VERSION_CODE && row.releaseUrl.isNotBlank()
                update = if (available) row else null
                updateRequired = row.minimumVersionCode > BuildConfig.VERSION_CODE
                updateMessage = when {
                    available -> "Version ${row.latestVersionCode} is ready to install."
                    row.releaseUrl.isBlank() && row.latestVersionCode > BuildConfig.VERSION_CODE ->
                        "A newer version is advertised, but no release URL is published."
                    else -> "You are up to date."
                }
            }
            checkingUpdate = false
        }
    }

    LaunchedEffect(Unit) {
        if (!configured) {
            restoring = false
            return@LaunchedEffect
        }
        val restored = withContext(Dispatchers.IO) { runCatching { api.restoreSession() }.getOrNull() }
        session = restored
        restoring = false
        if (restored != null) {
            val boot = withContext(Dispatchers.IO) { runCatching { api.fetchBootstrap() }.getOrNull() }
            applyUpdate(boot?.androidUpdate)
        }
    }

    val onSessionExpired: () -> Unit = {
        api.clearSession()
        session = null
        authError = "Your session expired. Sign in again."
        route = Route.Chats
        update = null
    }

    NexusTheme(theme = theme, fontScale = fontScale) {
        Surface(color = MaterialTheme.nexus.canvas, modifier = Modifier.fillMaxSize()) {
            when {
                restoring -> RestoringScreen()
                !configured -> ConnectionScreen(
                    status = authError,
                    onConnect = { raw ->
                        store.saveInstanceUrl(raw)
                            .onSuccess {
                                api = NexusApiClient(store)
                                configured = true
                                authError = ""
                            }
                            .onFailure { authError = it.message.orEmpty() }
                    },
                )
                session == null -> LoginScreen(
                    instanceUrl = store.instanceUrl()?.toString().orEmpty(),
                    status = authError,
                    loading = signingIn,
                    onSignIn = { email, password ->
                        signingIn = true
                        authError = ""
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { api.signIn(email, password) } }
                                .onSuccess { signed ->
                                    session = signed
                                    val boot = withContext(Dispatchers.IO) { runCatching { api.fetchBootstrap() }.getOrNull() }
                                    applyUpdate(boot?.androidUpdate)
                                }
                                .onFailure { authError = it.message ?: "Unable to sign in." }
                            signingIn = false
                        }
                    },
                    onChangeInstance = {
                        api.clearSession()
                        store.clear()
                        api = NexusApiClient(store)
                        configured = false
                        session = null
                        authError = ""
                    },
                )
                else -> {
                    when (val current = route) {
                        is Route.Chat -> ConversationScreen(
                            api = api,
                            initial = current.conversation,
                            onBack = {
                                route = Route.Chats
                                reloadToken++
                            },
                            onExit = {
                                route = Route.Chats
                                reloadToken++
                            },
                            onSessionExpired = onSessionExpired,
                        )
                        else -> {
                            BackHandler(enabled = route is Route.Archived || route is Route.Settings) {
                                route = Route.Chats
                                reloadToken++
                            }
                            Column(Modifier.fillMaxSize()) {
                                Box(Modifier.weight(1f)) {
                                    when (route) {
                                        Route.Chats -> ChatsScreen(
                                            api = api,
                                            update = update,
                                            updateRequired = updateRequired,
                                            onInstallUpdate = installUpdate,
                                            reloadToken = reloadToken,
                                            scopeMode = chatScopeMode,
                                            onScopeModeChange = { chatScopeMode = it },
                                            selectedProjectId = chatProjectId,
                                            onSelectedProjectIdChange = { chatProjectId = it },
                                            onOpenChat = { route = Route.Chat(it) },
                                            onSessionExpired = onSessionExpired,
                                        )
                                        Route.Archived -> ArchivedScreen(
                                            api = api,
                                            onSessionExpired = onSessionExpired,
                                            onChanged = { reloadToken++ },
                                        )
                                        Route.Settings -> AppSettingsScreen(
                                            email = session?.user?.email.orEmpty(),
                                            instanceUrl = store.instanceUrl()?.toString().orEmpty(),
                                            theme = theme,
                                            onThemeChange = {
                                                theme = it
                                                store.saveThemePreference(it)
                                            },
                                            fontScale = fontScale,
                                            onFontScaleChange = {
                                                fontScale = it.coerceIn(0.85f, 1.3f)
                                                store.saveFontScale(fontScale)
                                            },
                                            update = update,
                                            updateRequired = updateRequired,
                                            onInstallUpdate = installUpdate,
                                            checkingUpdate = checkingUpdate,
                                            updateMessage = updateMessage,
                                            onCheckForUpdates = { checkForUpdates() },
                                            onSignOut = {
                                                api.clearSession()
                                                session = null
                                                authError = "Signed out."
                                                route = Route.Chats
                                            },
                                            onChangeInstance = {
                                                api.clearSession()
                                                store.clear()
                                                api = NexusApiClient(store)
                                                configured = false
                                                session = null
                                                route = Route.Chats
                                                authError = ""
                                            },
                                        )
                                        else -> Unit
                                    }
                                }
                                BottomNavigation(
                                    current = route,
                                    onSelect = { target ->
                                        route = target
                                        if (target == Route.Chats) reloadToken++
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestoringScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandMark(size = 34.dp)
        Spacer(Modifier.height(Spacing.lg))
        Overline("NexusAI")
        Spacer(Modifier.height(Spacing.xs))
        Text("Restoring your session", style = MonoMeta, color = MaterialTheme.nexus.inkMuted)
    }
}

@Composable
private fun BottomNavigation(current: Route, onSelect: (Route) -> Unit) {
    val colors = MaterialTheme.nexus
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = colors.onSignal,
        selectedTextColor = colors.ink,
        indicatorColor = colors.signal,
        unselectedIconColor = colors.inkMuted,
        unselectedTextColor = colors.inkMuted,
    )
    Column {
        Hairline()
        NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
            NavigationBarItem(
                selected = current == Route.Chats,
                onClick = { onSelect(Route.Chats) },
                icon = { Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null) },
                label = { Text("Chats", style = MaterialTheme.typography.labelMedium) },
                colors = itemColors,
            )
            NavigationBarItem(
                selected = current == Route.Archived,
                onClick = { onSelect(Route.Archived) },
                icon = { Icon(Icons.Rounded.Inventory2, contentDescription = null) },
                label = { Text("Archived", style = MaterialTheme.typography.labelMedium) },
                colors = itemColors,
            )
            NavigationBarItem(
                selected = current == Route.Settings,
                onClick = { onSelect(Route.Settings) },
                icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                label = { Text("Settings", style = MaterialTheme.typography.labelMedium) },
                colors = itemColors,
            )
        }
    }
}