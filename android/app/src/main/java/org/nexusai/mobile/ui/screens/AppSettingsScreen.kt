package org.nexusai.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.nexusai.mobile.AndroidUpdate
import org.nexusai.mobile.AppTheme
import org.nexusai.mobile.BuildConfig
import org.nexusai.mobile.ui.Hairline
import org.nexusai.mobile.ui.NexusDialog
import org.nexusai.mobile.ui.OutlineButton
import org.nexusai.mobile.ui.Overline
import org.nexusai.mobile.ui.PrimaryButton
import org.nexusai.mobile.ui.SettingRow
import org.nexusai.mobile.ui.TextAction
import org.nexusai.mobile.ui.TopBar
import org.nexusai.mobile.ui.theme.MonoMeta
import org.nexusai.mobile.ui.theme.Spacing
import org.nexusai.mobile.ui.theme.nexus

@Composable
fun AppSettingsScreen(
    email: String,
    instanceUrl: String,
    theme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    update: AndroidUpdate?,
    updateRequired: Boolean,
    onInstallUpdate: () -> Unit,
    checkingUpdate: Boolean,
    updateMessage: String,
    onCheckForUpdates: () -> Unit,
    onSignOut: () -> Unit,
    onChangeInstance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nexus
    var confirmSignOut by remember { mutableStateOf(false) }
    var confirmChangeInstance by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        TopBar(title = "Settings")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xxl),
        ) {
            Spacer(Modifier.padding(top = Spacing.sm))
            Overline("Account")
            SettingRow(title = email.ifBlank { "Signed in" }, subtitle = "Dashboard account")
            SettingRow(
                title = instanceUrl.removePrefix("https://").removeSuffix("/"),
                subtitle = "Connected instance",
            )
            Spacer(Modifier.padding(top = Spacing.sm))
            Hairline()
            Spacer(Modifier.padding(top = Spacing.lg))

            Overline("Appearance")
            AppTheme.entries.forEach { option ->
                ThemeRow(
                    label = when (option) {
                        AppTheme.SYSTEM -> "Match system"
                        AppTheme.LIGHT -> "Light"
                        AppTheme.DARK -> "Dark"
                    },
                    selected = theme == option,
                    onClick = { onThemeChange(option) },
                )
            }
            Spacer(Modifier.padding(top = Spacing.sm))
            Row(
                Modifier.fillMaxWidth().padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Text size", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                    Text(
                        "${(fontScale * 100).toInt()}% of system size",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                    )
                }
                TextAction("A−", { onFontScaleChange(fontScale - 0.05f) }, enabled = fontScale > 0.85f)
                TextAction("Reset", { onFontScaleChange(1f) })
                TextAction("A+", { onFontScaleChange(fontScale + 0.05f) }, enabled = fontScale < 1.3f)
            }
            Spacer(Modifier.padding(top = Spacing.sm))
            Hairline()
            Spacer(Modifier.padding(top = Spacing.lg))

            Overline("About")
            SettingRow(title = "Version", subtitle = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            SettingRow(title = "Build", subtitle = BuildConfig.BUILD_COMMIT)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Overline("App updates")
                    Text(
                        when {
                            update != null && updateRequired -> "Update required"
                            update != null -> "Update available"
                            else -> "No update pending"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink,
                    )
                }
                TextAction(
                    text = if (checkingUpdate) "Checking..." else "Check",
                    onClick = onCheckForUpdates,
                    enabled = !checkingUpdate,
                )
            }
            Text(
                "Updates are published by your NexusAI instance, not an app store.",
                style = MonoMeta,
                color = colors.inkMuted,
            )
            if (update != null) {
                Spacer(Modifier.padding(top = Spacing.sm))
                Text(
                    "Version ${update.latestVersionCode} is ready from your instance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink,
                )
                Spacer(Modifier.padding(top = Spacing.sm))
                PrimaryButton("Install update", onInstallUpdate, modifier = Modifier.fillMaxWidth())
            } else if (updateMessage.isNotBlank()) {
                Spacer(Modifier.padding(top = Spacing.xs))
                Text(
                    updateMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
            Spacer(Modifier.padding(top = Spacing.xl))
            Hairline()
            Spacer(Modifier.padding(top = Spacing.lg))
            OutlineButton("Sign out", { confirmSignOut = true }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.padding(top = Spacing.sm))
            OutlineButton(
                "Change instance",
                { confirmChangeInstance = true },
                destructive = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.padding(top = Spacing.md))
            Text(
                "Changing the instance clears this session and returns to onboarding.",
                style = MonoMeta,
                color = colors.inkMuted,
            )
            Spacer(Modifier.padding(top = Spacing.xxl))
        }
    }

    if (confirmSignOut) {
        NexusDialog(
            title = "Sign out?",
            onDismiss = { confirmSignOut = false },
            confirmText = "Sign out",
            destructive = true,
            onConfirm = {
                confirmSignOut = false
                onSignOut()
            },
        ) {
            Text(
                "The stored session cookie is removed from this phone. Your instance and appearance settings stay.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted,
            )
        }
    }

    if (confirmChangeInstance) {
        NexusDialog(
            title = "Change instance?",
            onDismiss = { confirmChangeInstance = false },
            confirmText = "Change",
            destructive = true,
            onConfirm = {
                confirmChangeInstance = false
                onChangeInstance()
            },
        ) {
            Text(
                "This signs out and clears the saved instance address so you can connect somewhere else.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted,
            )
        }
    }
}

@Composable
private fun ThemeRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.nexus
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(if (selected) 2.dp else 1.dp, if (selected) colors.ink else colors.ruleStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(colors.signal))
            }
        }
    }
}
