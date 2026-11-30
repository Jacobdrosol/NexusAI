package org.nexusai.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.nexusai.mobile.ui.theme.MonoCode
import org.nexusai.mobile.ui.theme.MonoMeta
import org.nexusai.mobile.ui.theme.SpaceMono
import org.nexusai.mobile.ui.theme.Spacing
import org.nexusai.mobile.ui.theme.nexus

sealed interface MdBlock {
    data class Paragraph(val text: AnnotatedString) : MdBlock
    data class Heading(val level: Int, val text: AnnotatedString) : MdBlock
    data class Bullet(val text: AnnotatedString) : MdBlock
    data class Numbered(val marker: String, val text: AnnotatedString) : MdBlock
    data class Quote(val text: AnnotatedString) : MdBlock
    data class Code(val language: String, val code: String) : MdBlock
    data object Rule : MdBlock
}

private val bulletPattern = Regex("""^\s*[-*+]\s+(.*)$""")
private val numberedPattern = Regex("""^\s*(\d+[.)])\s+(.*)$""")
private val fencePattern = Regex("""^\s*```\s*([A-Za-z0-9_+#.-]*)\s*$""")
private val headingPattern = Regex("""^(#{1,6})\s+(.*)$""")
private val rulePattern = Regex("""^(-{3,}|\*{3,}|_{3,})$""")

fun parseMarkdown(source: String): List<MdBlock> {
    val lines = source.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val blocks = mutableListOf<MdBlock>()
    val paragraph = StringBuilder()
    var codeBuffer: StringBuilder? = null
    var codeLanguage = ""

    fun flushParagraph() {
        if (paragraph.isNotBlank()) {
            blocks += MdBlock.Paragraph(inlineMarkdown(paragraph.toString().trim()))
        }
        paragraph.setLength(0)
    }

    for (rawLine in lines) {
        val fence = fencePattern.matchEntire(rawLine)
        if (codeBuffer != null) {
            if (fence != null) {
                blocks += MdBlock.Code(codeLanguage, codeBuffer.toString().trimEnd('\n'))
                codeBuffer = null
                codeLanguage = ""
            } else {
                codeBuffer.append(rawLine).append('\n')
            }
            continue
        }
        if (fence != null) {
            flushParagraph()
            codeBuffer = StringBuilder()
            codeLanguage = fence.groupValues[1]
            continue
        }
        val trimmed = rawLine.trim()
        when {
            trimmed.isEmpty() -> flushParagraph()
            rulePattern.matches(trimmed) -> {
                flushParagraph()
                blocks += MdBlock.Rule
            }
            headingPattern.matches(trimmed) -> {
                val match = headingPattern.matchEntire(trimmed)!!
                flushParagraph()
                blocks += MdBlock.Heading(match.groupValues[1].length, inlineMarkdown(match.groupValues[2]))
            }
            trimmed.startsWith(">") -> {
                flushParagraph()
                blocks += MdBlock.Quote(inlineMarkdown(trimmed.trimStart('>').trim()))
            }
            else -> {
                val bullet = bulletPattern.matchEntire(rawLine)
                val numbered = numberedPattern.matchEntire(rawLine)
                when {
                    bullet != null -> {
                        flushParagraph()
                        blocks += MdBlock.Bullet(inlineMarkdown(bullet.groupValues[1]))
                    }
                    numbered != null -> {
                        flushParagraph()
                        blocks += MdBlock.Numbered(numbered.groupValues[1], inlineMarkdown(numbered.groupValues[2]))
                    }
                    else -> {
                        if (paragraph.isNotEmpty()) paragraph.append(' ')
                        paragraph.append(trimmed)
                    }
                }
            }
        }
    }
    if (codeBuffer != null) blocks += MdBlock.Code(codeLanguage, codeBuffer.toString().trimEnd('\n'))
    flushParagraph()
    return blocks
}

fun inlineMarkdown(source: String, linkColor: Color? = null): AnnotatedString = buildAnnotatedString {
    var index = 0
    val bold = SpanStyle(fontWeight = FontWeight.SemiBold)
    val italic = SpanStyle(fontStyle = FontStyle.Italic)
    val code = SpanStyle(fontFamily = SpaceMono, fontSize = 14.sp)
    val linkStyle = SpanStyle(
        color = linkColor ?: Color.Unspecified,
        textDecoration = TextDecoration.Underline,
    )

    fun appendStyled(end: Int, style: SpanStyle, markerLength: Int) {
        withStyle(style) { append(source.substring(index + markerLength, end)) }
        index = end + markerLength
    }

    while (index < source.length) {
        when {
            source.startsWith("**", index) -> {
                val end = source.indexOf("**", index + 2)
                if (end > index + 2) appendStyled(end, bold, 2) else { append(source[index]); index++ }
            }
            source.startsWith("__", index) -> {
                val end = source.indexOf("__", index + 2)
                if (end > index + 2) appendStyled(end, bold, 2) else { append(source[index]); index++ }
            }
            source[index] == '`' -> {
                val end = source.indexOf('`', index + 1)
                if (end > index + 1) appendStyled(end, code, 1) else { append(source[index]); index++ }
            }
            source[index] == '*' || source[index] == '_' -> {
                val marker = source[index]
                val end = source.indexOf(marker, index + 1)
                if (end > index + 1) appendStyled(end, italic, 1) else { append(marker); index++ }
            }
            source[index] == '[' -> {
                val labelEnd = source.indexOf("](", index + 1)
                val urlEnd = if (labelEnd >= 0) source.indexOf(')', labelEnd + 2) else -1
                if (labelEnd > index + 1 && urlEnd > labelEnd + 2) {
                    val label = source.substring(index + 1, labelEnd)
                    val url = source.substring(labelEnd + 2, urlEnd).trim()
                    withLink(LinkAnnotation.Url(url, TextLinkStyles(style = linkStyle))) { append(label) }
                    index = urlEnd + 1
                } else {
                    append(source[index])
                    index++
                }
            }
            else -> {
                append(source[index])
                index++
            }
        }
    }
}

@Composable
fun MarkdownBody(
    blocks: List<MdBlock>,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.nexus.ink,
) {
    val colors = MaterialTheme.nexus
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        blocks.forEachIndexed { position, block ->
            when (block) {
                is MdBlock.Paragraph -> Text(block.text, style = textStyle, color = color)
                is MdBlock.Heading -> {
                    if (position > 0) Spacer(Modifier.height(Spacing.sm))
                    Text(
                        text = block.text,
                        style = when (block.level) {
                            1 -> MaterialTheme.typography.headlineSmall
                            2 -> MaterialTheme.typography.titleLarge
                            else -> MaterialTheme.typography.titleLarge
                        },
                        color = color,
                    )
                }
                is MdBlock.Bullet -> Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text("—", style = textStyle.copy(fontFamily = SpaceMono), color = colors.signal)
                    Text(block.text, style = textStyle, color = color)
                }
                is MdBlock.Numbered -> Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(block.marker, style = textStyle.copy(fontFamily = SpaceMono), color = colors.inkMuted)
                    Text(block.text, style = textStyle, color = color)
                }
                is MdBlock.Quote -> Row(Modifier.height(IntrinsicSize.Min)) {
                    Box(
                        Modifier
                            .padding(end = Spacing.md)
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(colors.ruleStrong),
                    )
                    Text(block.text, style = textStyle.copy(fontStyle = FontStyle.Italic), color = colors.inkMuted)
                }
                is MdBlock.Code -> CodeBlock(language = block.language, code = block.code)
                MdBlock.Rule -> Hairline()
            }
        }
    }
}

@Composable
private fun CodeBlock(language: String, code: String) {
    val colors = MaterialTheme.nexus
    val clipboard = LocalClipboardManager.current
    var copied by remember(code) { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, colors.rule, RoundedCornerShape(10.dp))
            .background(colors.surface, RoundedCornerShape(10.dp)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = Spacing.md, end = Spacing.xs, top = Spacing.xxs, bottom = Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                (language.ifBlank { "code" }).uppercase(),
                style = MonoMeta,
                color = colors.inkMuted,
                modifier = Modifier.weight(1f),
            )
            TextAction(
                text = if (copied) "Copied" else "Copy",
                onClick = {
                    clipboard.setText(AnnotatedString(code))
                    copied = true
                },
            )
        }
        Hairline()
        Text(
            text = code,
            style = MonoCode,
            color = colors.ink,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(Spacing.md),
            softWrap = false,
        )
    }
}
