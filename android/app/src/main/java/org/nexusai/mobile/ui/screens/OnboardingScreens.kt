package org.nexusai.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.nexusai.mobile.ui.BrandMark
import org.nexusai.mobile.ui.ErrorNote
import org.nexusai.mobile.ui.NexusField
import org.nexusai.mobile.ui.Overline
import org.nexusai.mobile.ui.PrimaryButton
import org.nexusai.mobile.ui.TextAction
import org.nexusai.mobile.ui.theme.MonoMeta
import org.nexusai.mobile.ui.theme.Spacing
import org.nexusai.mobile.ui.theme.nexus

@Composable
fun ConnectionScreen(
    modifier: Modifier = Modifier,
    status: String,
    onConnect: (String) -> Unit,
) {
    val colors = MaterialTheme.nexus
    var url by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }
    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Spacer(Modifier.height(Spacing.xxl))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(size = 34.dp)
            Spacer(Modifier.width(Spacing.md))
            Text("NexusAI", style = MaterialTheme.typography.headlineLarge, color = colors.ink)
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(
            "Connect this phone to the NexusAI deployment you run.",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.ink,
        )
        Text(
            "Use the same HTTPS address you open in a browser. The app talks only to that instance.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(Spacing.sm))
        NexusField(
            value = url,
            onValueChange = { url = it; attempted = false },
            label = "Instance address",
            placeholder = "https://chat.example.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            supporting = "HTTPS required",
            modifier = Modifier.fillMaxWidth(),
        )
        if (status.isNotBlank() && attempted) {
            ErrorNote(status)
        }
        PrimaryButton(
            text = "Continue",
            onClick = { attempted = true; onConnect(url) },
            enabled = url.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.lg))
        Overline("Self-hosted")
        Spacer(Modifier.height(Spacing.xs))
        Text(
            "Sign-in uses the dashboard account for this instance. No shared NexusAI service is contacted.",
            style = MonoMeta,
            color = colors.inkMuted,
        )
    }
}

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    instanceUrl: String,
    status: String,
    loading: Boolean,
    onSignIn: (String, String) -> Unit,
    onChangeInstance: () -> Unit,
) {
    val colors = MaterialTheme.nexus
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Spacer(Modifier.height(Spacing.xxl))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(size = 26.dp)
            Spacer(Modifier.width(Spacing.sm))
            Text(
                instanceUrl.removePrefix("https://").removeSuffix("/"),
                style = MonoMeta,
                color = colors.inkMuted,
                maxLines = 1,
            )
        }
        Text("Sign in", style = MaterialTheme.typography.displayLarge, color = colors.ink)
        Text(
            "Use your dashboard account for this instance.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(Spacing.sm))
        NexusField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            placeholder = "you@example.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        NexusField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            placeholder = "Account password",
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        if (status.isNotBlank()) ErrorNote(status)
        PrimaryButton(
            text = if (loading) "Signing in" else "Sign in",
            onClick = { onSignIn(email, password) },
            enabled = !loading && email.isNotBlank() && password.isNotBlank(),
            loading = loading,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextAction("Use a different instance", onChangeInstance, enabled = !loading)
        }
    }
}
