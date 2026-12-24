package org.forumidea.free.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 轻量 Markdown 渲染，用于 UI 装饰 / 公告 / 彩蛋（帖子正文与聊天消息仍按纯文本渲染）。
 * 支持：标题 #、加粗 **x** / __x__、斜体 *x* / _x_、删除线 ~~x~~、高亮 ==x==、行内代码 `x`、
 * 链接 [文字](https://...)、引用 >、无序/有序列表、分割线 ---、代码块 ```。
 */
@Composable
fun MarkdownText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 14.sp,
    lineHeight: TextUnit = 21.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    val cs = MiuixTheme.colorScheme
    val accent = cs.primary
    val codeBg = cs.secondaryVariant
    if (maxLines != Int.MAX_VALUE) {
        val inline = remember(text, color, accent, codeBg) { buildMdInline(text, accent, codeBg) }
        Text(
            text = inline,
            color = color,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow,
            modifier = modifier,
        )
        return
    }
    val blocks = remember(text) { parseMdBlocks(text) }
    Column(modifier = modifier) {
        blocks.forEachIndexed { index, block ->
            if (index > 0) Spacer(Modifier.height(6.dp))
            when (block) {
                is MdBlock.Heading -> {
                    val scale = when (block.level) {
                        1 -> 1.55f
                        2 -> 1.35f
                        else -> 1.18f
                    }
                    Text(
                        text = buildMdInline(block.text, accent, codeBg),
                        color = color,
                        fontSize = (fontSize.value * scale).sp,
                        lineHeight = (lineHeight.value * scale).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                is MdBlock.Paragraph -> Text(
                    text = buildMdInline(block.text, accent, codeBg),
                    color = color,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    fontWeight = fontWeight,
                    textAlign = textAlign,
                )
                is MdBlock.Quote -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .padding(top = 2.dp, bottom = 2.dp)
                            .width(3.dp)
                            .height((lineHeight.value * block.text.lines().size.coerceAtLeast(1)).dp.coerceAtLeast(18.dp))
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent.copy(alpha = 0.55f)),
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = buildMdInline(block.text, accent, codeBg),
                        color = color.copy(alpha = 0.78f),
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        modifier = Modifier.weight(1f),
                    )
                }
                is MdBlock.Bullet -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text("•", color = accent, fontSize = fontSize, lineHeight = lineHeight, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = buildMdInline(block.text, accent, codeBg),
                        color = color,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        modifier = Modifier.weight(1f),
                    )
                }
                is MdBlock.Ordered -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text("${block.number}.", color = accent, fontSize = fontSize, lineHeight = lineHeight, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = buildMdInline(block.text, accent, codeBg),
                        color = color,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        modifier = Modifier.weight(1f),
                    )
                }
                is MdBlock.Code -> Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(codeBg)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = block.text,
                        color = color,
                        fontSize = (fontSize.value - 1f).coerceAtLeast(10f).sp,
                        lineHeight = (lineHeight.value - 2f).coerceAtLeast(14f).sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                MdBlock.Rule -> Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .height(1.dp)
                        .background(color.copy(alpha = 0.18f)),
                )
            }
        }
    }
}

/** @ 提及高亮色：淡蓝色（抖音风格）。 */
val MentionBlue: Color = Color(0xFF5BB0FF)
val MentionBlueOnPrimary: Color = Color(0xFFD3ECFF)

/** 纯文本 + @UID 高亮（帖子正文 / 评论 / 消息气泡用，不做 Markdown 解析）。 */
@Composable
fun MentionText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 15.sp,
    lineHeight: TextUnit = 22.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    mentionColor: Color = MentionBlue,
) {
    val annotated = remember(text, color, mentionColor) { buildMentionString(text, mentionColor) }
    Text(
        text = annotated,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier,
    )
}

fun buildMentionString(text: String, accent: Color): AnnotatedString {
    val re = Regex("@[A-Za-z0-9_]{2,24}")
    return buildAnnotatedString {
        var cursor = 0
        for (m in re.findAll(text)) {
            if (m.range.first > cursor) append(text.substring(cursor, m.range.first))
            withStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold)) { append(m.value) }
            cursor = m.range.last + 1
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
}

private sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
    data class Quote(val text: String) : MdBlock()
    data class Bullet(val text: String) : MdBlock()
    data class Ordered(val number: Int, val text: String) : MdBlock()
    data class Code(val text: String) : MdBlock()
    data object Rule : MdBlock()
}

private val HEADING_RE = Regex("^(#{1,6})\\s+(.*)$")
private val QUOTE_RE = Regex("^>\\s?(.*)$")
private val BULLET_RE = Regex("^\\s*[-*+]\\s+(.*)$")
private val ORDERED_RE = Regex("^\\s*(\\d+)[.)]\\s+(.*)$")
private val RULE_RE = Regex("^\\s*(-{3,}|\\*{3,}|_{3,})\\s*$")

private fun parseMdBlocks(text: String): List<MdBlock> {
    val lines = text.replace("\r\n", "\n").split("\n")
    val out = ArrayList<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        if (trimmed.startsWith("```")) {
            val buf = StringBuilder()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                if (buf.isNotEmpty()) buf.append('\n')
                buf.append(lines[i])
                i++
            }
            if (i < lines.size) i++
            out.add(MdBlock.Code(buf.toString().ifEmpty { " " }))
            continue
        }
        if (trimmed.isEmpty()) {
            i++
            continue
        }
        if (RULE_RE.matches(line)) {
            out.add(MdBlock.Rule)
            i++
            continue
        }
        val h = HEADING_RE.matchEntire(trimmed)
        if (h != null) {
            out.add(MdBlock.Heading(h.groupValues[1].length, h.groupValues[2].trim()))
            i++
            continue
        }
        if (trimmed.startsWith(">")) {
            val buf = ArrayList<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                QUOTE_RE.matchEntire(lines[i].trim())?.let { buf.add(it.groupValues[1]) }
                i++
            }
            out.add(MdBlock.Quote(buf.joinToString("\n")))
            continue
        }
        val bm = BULLET_RE.matchEntire(line)
        if (bm != null) {
            out.add(MdBlock.Bullet(bm.groupValues[1]))
            i++
            continue
        }
        val om = ORDERED_RE.matchEntire(line)
        if (om != null) {
            out.add(MdBlock.Ordered(om.groupValues[1].toIntOrNull() ?: 1, om.groupValues[2]))
            i++
            continue
        }
        // 普通段落：连续非空、非特殊行合并
        val buf = ArrayList<String>()
        while (i < lines.size) {
            val l = lines[i]
            val t = l.trim()
            if (t.isEmpty() || t.startsWith("```") || t.startsWith(">") || RULE_RE.matches(l) ||
                HEADING_RE.matches(t) || BULLET_RE.matches(l) || ORDERED_RE.matches(l)
            ) break
            buf.add(l)
            i++
        }
        out.add(MdBlock.Paragraph(buf.joinToString("\n")))
    }
    return out
}

private fun buildMdInline(src: String, accent: Color, codeBg: Color): AnnotatedString {
    return buildAnnotatedString { appendMd(this, src, accent, codeBg, null) }
}

private fun appendMd(b: AnnotatedString.Builder, src: String, accent: Color, codeBg: Color, style: SpanStyle?) {
    fun plain(s: String) {
        if (s.isEmpty()) return
        if (style != null) b.withStyle(style) { b.append(s) } else b.append(s)
    }
    fun styled(span: SpanStyle, s: String) {
        val merged = style?.merge(span) ?: span
        b.withStyle(merged) { b.append(s) }
    }
    fun nested(span: SpanStyle, s: String) {
        val merged = style?.merge(span) ?: span
        appendMd(b, s, accent, codeBg, merged)
    }
    var i = 0
    val n = src.length
    while (i < n) {
        val c = src[i]
        // 转义
        if (c == '\\' && i + 1 < n) {
            plain(src[i + 1].toString())
            i += 2
            continue
        }
        // 行内代码
        if (c == '`') {
            val end = src.indexOf('`', i + 1)
            if (end > i + 1) {
                styled(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg, color = accent), src.substring(i + 1, end))
                i = end + 1
                continue
            }
        }
        // 链接 [label](url)
        if (c == '[') {
            val close = src.indexOf(']', i + 1)
            if (close > i && close + 1 < n && src[close + 1] == '(') {
                val end = src.indexOf(')', close + 2)
                if (end > close + 2) {
                    val label = src.substring(i + 1, close)
                    val url = src.substring(close + 2, end).trim()
                    if (url.startsWith("http://") || url.startsWith("https://")) {
                        val linkStyle = TextLinkStyles(style = SpanStyle(color = accent, textDecoration = TextDecoration.Underline))
                        b.withLink(LinkAnnotation.Url(url, linkStyle)) { append(label) }
                    } else {
                        plain(label)
                    }
                    i = end + 1
                    continue
                }
            }
        }
        // 高亮 ==x==
        if (src.startsWith("==", i)) {
            val end = src.indexOf("==", i + 2)
            if (end > i + 2) {
                styled(SpanStyle(background = accent.copy(alpha = 0.18f), color = accent), src.substring(i + 2, end))
                i = end + 2
                continue
            }
        }
        // 删除线 ~~x~~
        if (src.startsWith("~~", i)) {
            val end = src.indexOf("~~", i + 2)
            if (end > i + 2) {
                styled(SpanStyle(textDecoration = TextDecoration.LineThrough), src.substring(i + 2, end))
                i = end + 2
                continue
            }
        }
        // 粗斜体 ***x***
        if (src.startsWith("***", i)) {
            val end = src.indexOf("***", i + 3)
            if (end > i + 3) {
                nested(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic), src.substring(i + 3, end))
                i = end + 3
                continue
            }
        }
        // 粗体 **x** / __x__
        if (src.startsWith("**", i) || src.startsWith("__", i)) {
            val mark = src.substring(i, i + 2)
            val end = src.indexOf(mark, i + 2)
            if (end > i + 2) {
                nested(SpanStyle(fontWeight = FontWeight.Bold), src.substring(i + 2, end))
                i = end + 2
                continue
            }
        }
        // 斜体 *x* / _x_
        if ((c == '*' || c == '_') && i + 1 < n && src[i + 1] != ' ') {
            val end = src.indexOf(c, i + 1)
            if (end > i + 1 && src[end - 1] != ' ') {
                nested(SpanStyle(fontStyle = FontStyle.Italic), src.substring(i + 1, end))
                i = end + 1
                continue
            }
        }
        plain(c.toString())
        i++
    }
}
