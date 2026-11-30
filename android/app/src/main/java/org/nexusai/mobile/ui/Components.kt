package org.nexusai.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.nexusai.mobile.ui.theme.MonoLabel
import org.nexusai.mobile.ui.theme.MonoMeta
import org.nexusai.mobile.ui.theme.Bitter
import org.nexusai.mobile.ui.theme.Spacing
import org.nexusai.mobile.ui.theme.nexus

@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = MaterialTheme.nexus.rule, thickness: Dp = 1.dp) {
    Box(modifier.fillMaxWidth().height(thickness).background(color))
}

@Composable
fun Overline(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.nexus.inkMuted) {
    Text(
        text = text.uppercase(),
        style = MonoLabel,
        color = color,
        modifier = modifier,
    )
}

/**
 * NexusAI mark: an N cut in ink on a teal molded key.
 * Geometry is defined on a 32-unit grid; see android/BRAND.md.
 */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 26.dp, monochrome: Boolean = false) {
    val colors = MaterialTheme.nexus
    val nInk = if (monochrome) colors.ink else Color(0xFF04231F)
    val tileColor = if (monochrome) Color.Transparent else Color(0xFF2DD4BF)
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 32f
        if (!monochrome) {
            drawRoundRect(tileColor, cornerRadius = CornerRadius(this.size.minDimension * 0.22f))
        }
        val diagonal = androidx.compose.ui.graphics.Path().apply {
            moveTo(8f * u, 5f * u)
            lineTo(12.5f * u, 5f * u)
            lineTo(24f * u, 27f * u)
            lineTo(19.5f * u, 27f * u)
            close()
        }
        drawPath(diagonal, nInk)
        drawRect(nInk, Offset(8f * u, 5f * u), Size(4.5f * u, 22f * u))
        drawRect(nInk, Offset(19.5f * u, 5f * u), Size(4.5f * u, 22f * u))
    }
}

@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    alignStart: Boolean = false,
) {
    val colors = MaterialTheme.nexus
    val color = when {
        !enabled -> colors.inkFaint
        destructive -> colors.danger
        else -> colors.ink
    }
    Box(
        modifier
            .then(if (alignStart) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm)
            .semantics { role = Role.Button },
        contentAlignment = if (alignStart) Alignment.CenterStart else Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) color else colors.inkFaint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(Spacing.sm))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, color = color)
        }
    }
}

@Composable
fun IconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.nexus.ink,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        enabled = enabled,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else MaterialTheme.nexus.inkFaint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = MaterialTheme.nexus
    val background = if (enabled) colors.signal else colors.surfaceSunk
    val content = if (enabled) colors.onSignal else colors.inkFaint
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .shadow(1.dp, shape, clip = false)
            .clip(shape)
            .background(background)
            .border(1.dp, colors.ruleStrong, shape)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = content,
            )
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val colors = MaterialTheme.nexus
    val content = when {
        !enabled -> colors.inkFaint
        destructive -> colors.danger
        else -> colors.ink
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, if (destructive) colors.danger else colors.ruleStrong, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

@Composable
fun NexusField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    trailing: (@Composable () -> Unit)? = null,
    supporting: String? = null,
) {
    val colors = MaterialTheme.nexus
    Column(modifier) {
        if (label != null) {
            Overline(label)
            Spacer(Modifier.height(Spacing.xs))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.ruleStrong, RoundedCornerShape(12.dp))
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                textStyle = textStyle.copy(color = if (enabled) colors.ink else colors.inkFaint),
                cursorBrush = SolidColor(colors.signal),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                visualTransformation = visualTransformation,
                decorationBox = { inner ->
                    Box(Modifier.heightIn(min = 26.dp), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(placeholder, style = textStyle, color = colors.inkFaint)
                        }
                        inner()
                    }
                },
            )
            if (trailing != null) {
                Spacer(Modifier.width(Spacing.xs))
                trailing()
            }
        }
        if (supporting != null) {
            Spacer(Modifier.height(Spacing.xs))
            Text(supporting, style = MonoMeta, color = colors.inkMuted)
        }
    }
}

@Composable
fun FilterChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.nexus
    val background = if (selected) colors.signal else Color.Transparent
    val content = if (selected) colors.onSignal else colors.inkMuted
    val border = if (selected) colors.signal else colors.rule
    Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.nexus
    Column(
        modifier.padding(horizontal = Spacing.xl, vertical = Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BrandMark(size = 30.dp)
        Spacer(Modifier.height(Spacing.lg))
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
        )
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(Spacing.xl))
            PrimaryButton(actionText, onAction, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ErrorNote(
    text: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.nexus
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.dangerSoft)
            .border(1.dp, colors.danger, RoundedCornerShape(12.dp))
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = colors.danger)
        if (onRetry != null || onDismiss != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                if (onRetry != null) TextAction("Try again", onRetry, destructive = true)
                if (onDismiss != null) TextAction("Dismiss", onDismiss)
            }
        }
    }
}

@Composable
fun LoadingRows(rows: Int = 5, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.nexus
    Column(modifier.semantics { contentDescription = "Loading" }) {
        repeat(rows) { index ->
            Column(Modifier.fillMaxWidth().padding(vertical = Spacing.md)) {
                Box(
                    Modifier
                        .fillMaxWidth(if (index % 3 == 0) 0.62f else 0.44f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.surfaceMuted),
                )
                Spacer(Modifier.height(Spacing.sm))
                Box(
                    Modifier
                        .fillMaxWidth(0.3f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.surfaceMuted),
                )
            }
            Hairline()
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Overline(text, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.nexus
    val rowModifier = if (onClick != null) {
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Row(
        rowModifier.padding(vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.ink)
            if (subtitle != null) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(Spacing.md))
            trailing()
        }
    }
}

@Composable
fun NexusSwitch(checked: Boolean, enabled: Boolean = true, onCheckedChange: ((Boolean) -> Unit)?) {
    val colors = MaterialTheme.nexus
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onSignal,
            checkedTrackColor = colors.signal,
            checkedBorderColor = colors.signal,
            uncheckedThumbColor = colors.inkMuted,
            uncheckedTrackColor = colors.surfaceMuted,
            uncheckedBorderColor = colors.ruleStrong,
            disabledCheckedTrackColor = colors.surfaceSunk,
            disabledUncheckedTrackColor = colors.surfaceMuted,
        ),
    )
}

@Composable
fun DrawerItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    trailingText: String? = null,
) {
    val colors = MaterialTheme.nexus
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.surfaceMuted else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.sm, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.md))
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        if (trailingText != null) {
            Text(trailingText, style = MonoMeta, color = colors.inkFaint)
        }
    }
}

@Composable
fun NexusDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String = "Cancel",
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    body: @Composable () -> Unit,
) {
    val colors = MaterialTheme.nexus
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = colors.ink)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) { body() }
        },
        confirmButton = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextAction(dismissText, onDismiss)
                Spacer(Modifier.width(Spacing.sm))
                TextAction(
                    text = confirmText,
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    destructive = destructive,
                )
            }
        },
        dismissButton = null,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexusSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.nexus
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.canvas,
        contentColor = colors.ink,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        scrimColor = Color.Black.copy(alpha = 0.38f),
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(vertical = Spacing.md), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.ruleStrong),
                )
            }
        },
    ) {
        content()
    }
}

@Composable
fun TopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.nexus
    Column(modifier.fillMaxWidth().statusBarsPadding().background(colors.canvas)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
            } else if (onMenu != null) {
                IconAction(
                    icon = Icons.Rounded.Menu,
                    contentDescription = "Open navigation",
                    onClick = onMenu,
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = Spacing.xs)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = Bitter),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MonoMeta,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            actions?.invoke()
        }
        Hairline()
    }
}

@Composable
fun ProjectTag(text: String) {
    val colors = MaterialTheme.nexus
    Box(
        Modifier
            .border(1.dp, colors.rule, RoundedCornerShape(4.dp))
            .padding(horizontal = Spacing.xs, vertical = 1.dp),
    ) {
        Text(text.uppercase(), style = MonoLabel, color = colors.inkMuted, maxLines = 1)
    }
}

@Composable
fun DividerLabel(text: String) {
    val colors = MaterialTheme.nexus
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = MonoLabel, color = colors.inkFaint)
        Spacer(Modifier.width(Spacing.sm))
        Box(Modifier.weight(1f).height(1.dp).background(colors.rule))
    }
}
