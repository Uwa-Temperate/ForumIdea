package org.forumidea.free.ui.component

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.forumidea.free.data.Api
import org.forumidea.free.data.AppVersionInfo
import org.forumidea.free.data.Poll
import org.forumidea.free.data.QuoteInfo
import org.forumidea.free.data.RelayInfo
import org.forumidea.free.util.decodeDataUrl
import org.forumidea.free.util.downloadApk
import org.forumidea.free.util.installApk
import org.forumidea.free.util.saveImageWithWatermark
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.icon.extended.Update
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File

fun hexColor(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

/** 全屏图片查看器：双指缩放 / 拖动；allowSave 时保存图片并在右下角烧录作者 UID 水印。 */
@Composable
fun ImageViewer(
    dataUrl: String,
    watermark: String,
    allowSave: Boolean = true,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MiuixTheme.colorScheme
    val bmp by produceState<ImageBitmap?>(initialValue = null, key1 = dataUrl) {
        value = withContext(Dispatchers.IO) { decodeDataUrl(dataUrl) }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var saving by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            val img = bmp
            if (img != null) {
                Image(
                    bitmap = img,
                    contentDescription = "图片",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                offset = if (scale > 1f) offset + pan else Offset.Zero
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                )
            } else {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopStart).padding(top = 28.dp, start = 8.dp),
            ) {
                Icon(MiuixIcons.Back, "关闭", tint = Color.White)
            }
            if (allowSave) {
                if (saving) {
                    CircularProgressIndicator(
                        size = 22.dp,
                        strokeWidth = 2.dp,
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 38.dp, end = 22.dp),
                    )
                } else {
                    Button(
                        onClick = {
                            if (saving) return@Button
                            saving = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) { runCatching { saveImageWithWatermark(ctx, dataUrl, watermark) } }
                                saving = false
                                Toast.makeText(
                                    ctx,
                                    res.fold({ "已保存到相册（水印 @${watermark.ifBlank { "forum" }}）" }, { it.message ?: "保存失败" }),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 12.dp),
                        cornerRadius = 18.dp,
                        colors = ButtonDefaults.buttonColors(color = Color.Black.copy(alpha = 0.55f), contentColor = Color.White),
                    ) { Text("保存") }
                }
            }
            Text(
                text = if (allowSave) "@${watermark.ifBlank { "anonymous" }}" else "",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
            )
        }
    }
}

/** 应用内更新：下载 APK 后调起系统安装器。直接画在根浮层上（不依赖弹窗宿主），保证一定能弹出。 */
@Composable
fun AppUpdateDialog(
    info: AppVersionInfo,
    currentCode: Int,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val cs = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
            .background(cs.windowDimming)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { if (!busy) onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(cs.background)
                // 拦截卡片内点击，避免误触背景关闭
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {}
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "发现新版本 ${info.versionName}",
                color = cs.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (info.note.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = info.note,
                    color = cs.onSurfaceSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (busy) {
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(cs.secondaryVariant)) {
                    Box(Modifier.fillMaxWidth(progress / 100f).fillMaxHeight().background(cs.primary))
                }
                Spacer(Modifier.height(6.dp))
                Text("正在下载 $progress%", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
            }
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error ?: "", color = cs.error, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(text = "稍后", onClick = onDismiss, enabled = !busy, modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        if (busy) return@Button
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                val url = info.apkUrl.ifBlank { Api.BASE + "/apk/forumidea.apk" }
                                val f = downloadApk(url, File(ctx.cacheDir, "update.apk")) { progress = it }
                                busy = false
                                installApk(ctx, f)
                            } catch (e: Exception) {
                                busy = false
                                error = e.message ?: "下载失败"
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) { Text(if (busy) "下载中…" else "立即更新") }
            }
        }
    }
}

@Composable
fun PollCard(
    poll: Poll,
    canVote: Boolean,
    onVote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MiuixTheme.colorScheme
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "投票 · ${poll.total} 人参与",
                color = cs.onSurfaceVariantSummary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            poll.options.forEach { opt ->
                val col = hexColor(opt.color, cs.primary)
                val frac = if (poll.total > 0) opt.votes.toFloat() / poll.total else 0f
                val mine = poll.votedOptionId == opt.id
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.secondaryVariant)
                        .clickable(enabled = canVote) { onVote(opt.id) },
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(frac.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(col.copy(alpha = 0.22f)),
                    )
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(col))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = opt.text + if (mine) " · 已投" else "",
                            color = if (mine) col else cs.onSurface,
                            fontSize = 14.sp,
                            fontWeight = if (mine) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("${opt.votes}", color = col, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun QuoteCard(
    quote: QuoteInfo,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val cs = MiuixTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        enabled = !quote.deleted,
        shape = RoundedCornerShape(14.dp),
        color = cs.secondaryVariant,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            if (quote.deleted) {
                Text("引用的帖子已删除", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
            } else {
                Text(
                    text = "引用 @${quote.authorUid.ifBlank { quote.authorName.ifBlank { "用户" } }}",
                    color = cs.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (quote.title.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(quote.title, color = cs.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (quote.content.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(quote.content, color = cs.onSurfaceSecondary, fontSize = 13.sp, lineHeight = 19.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun RelayCard(
    relay: RelayInfo,
    modifier: Modifier = Modifier,
    onOpenPost: (String) -> Unit = {},
) {
    val cs = MiuixTheme.colorScheme
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.secondaryVariant) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(MiuixIcons.Share, null, tint = cs.primary, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("接龙名单", color = cs.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${relay.roster.size} 人", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
            relay.roster.forEach { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenPost(m.postId) }
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (m.mine) cs.primary else cs.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${m.index}", color = if (m.mine) cs.onPrimary else cs.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = m.authorName.ifBlank { "@${m.authorUid}" } + if (m.mine) "（我）" else "",
                            color = cs.onSurface,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (m.content.isNotBlank()) {
                            Text(m.content, color = cs.onSurfaceVariantSummary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/** 通用单输入框弹窗。 */
@Composable
fun InputDialog(
    show: Boolean,
    title: String,
    label: String,
    initial: String = "",
    hint: String = "",
    confirmText: String = "确定",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    if (!show) return
    var text by remember { mutableStateOf(initial) }
    OverlayDialog(show = true, title = title, summary = hint, onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                label = label,
                useLabelAsPlaceholder = true,
                minLines = 3,
                maxLines = 6,
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                Button(
                    onClick = { onConfirm(text.trim()) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) { Text(confirmText) }
            }
        }
    }
}

/** 小胶囊按钮（筛选 / 开关用）。 */
@Composable
fun ActionChip(
    text: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    danger: Boolean = false,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val bg = when {
        !enabled -> cs.surfaceContainerHigh.copy(alpha = 0.5f)
        danger -> cs.errorContainer
        selected -> cs.primary
        else -> cs.surfaceContainerHigh
    }
    val fg = when {
        !enabled -> cs.onSurfaceVariantSummary.copy(alpha = 0.5f)
        danger -> cs.error
        selected -> cs.onPrimary
        else -> cs.onSurface
    }
    Surface(onClick = onClick, enabled = enabled, modifier = modifier, shape = RoundedCornerShape(50), color = bg, contentColor = fg) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
            }
            Text(text, color = fg, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
        }
    }
}

/** 收藏星标（Miuix 扩展图标里没有星形，这里自绘）。 */
val StarIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Star",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 2.2f)
            lineTo(15.09f, 8.46f)
            lineTo(22f, 9.47f)
            lineTo(17f, 14.34f)
            lineTo(18.18f, 21.22f)
            lineTo(12f, 17.97f)
            lineTo(5.82f, 21.22f)
            lineTo(7f, 14.34f)
            lineTo(2f, 9.47f)
            lineTo(8.91f, 8.46f)
            close()
        }
    }.build()
}
