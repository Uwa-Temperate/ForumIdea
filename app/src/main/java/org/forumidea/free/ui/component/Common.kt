package org.forumidea.free.ui.component

import android.media.MediaPlayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.forumidea.free.data.Attachment
import org.forumidea.free.util.decodeDataUrl
import org.forumidea.free.util.formatCount
import org.forumidea.free.util.formatDuration
import org.forumidea.free.util.writeAudioToCache
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Pause
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 蓝标颜色：直接取 Miuix 主题的 primary（明暗模式下都是蓝色）。 */
private val CreatorBlue: Color
    @Composable get() = MiuixTheme.colorScheme.primary

// ── 头像 ────────────────────────────────────────────────────────────

@Composable
fun ForumAvatar(
    avatar: String,
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val bmp by produceState<ImageBitmap?>(initialValue = null, key1 = avatar) {
        value = withContext(Dispatchers.IO) { decodeDataUrl(avatar) }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val image = bmp
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "头像",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = name.trim().take(1).ifEmpty { "鱼" },
                color = MiuixTheme.colorScheme.onSecondaryContainer,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// ── 蓝标 / 用户名 ────────────────────────────────────────────────────

/** 蓝色认证标：纯蓝圆底 + 白色 V，只跟在「论坛制作」账号的名字旁边。 */
@Composable
fun CreatorBadge(size: Dp = 16.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(CreatorBlue),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "V",
            color = MiuixTheme.colorScheme.onPrimary,
            fontSize = (size.value * 0.66f).sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = (size.value * 0.72f).sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** 用户名 + 蓝标（名字旁只放蓝标，不再重复写文字标签）。 */
@Composable
fun NameWithBadge(
    name: String,
    creator: Boolean,
    modifier: Modifier = Modifier,
    fontSize: Int? = null,
    bold: Boolean = true,
    badgeSize: Dp = 15.dp,
    maxLines: Int = 1,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = name,
            color = MiuixTheme.colorScheme.onSurface,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = fontSize?.sp ?: androidx.compose.ui.unit.TextUnit.Unspecified,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (creator) {
            Spacer(Modifier.width(4.dp))
            CreatorBadge(badgeSize)
        }
    }
}

// ── 标签 / 分区小胶囊 ────────────────────────────────────────────────

@Composable
fun TagPill(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val cs = MiuixTheme.colorScheme
    val bg = if (selected) cs.primary else cs.secondaryContainer.copy(alpha = 0.9f)
    val fg = if (selected) cs.onPrimary else cs.onSurfaceVariantSummary
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "#$text", color = fg, fontSize = 12.sp, maxLines = 1)
        if (onRemove != null) {
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = MiuixIcons.Close,
                contentDescription = "移除",
                tint = fg,
                modifier = Modifier.size(12.dp).clickable { onRemove() },
            )
        }
    }
}

@Composable
fun ZoneBadge(adult: Boolean, modifier: Modifier = Modifier) {
    if (!adult) return
    val cs = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(cs.error.copy(alpha = 0.12f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(text = "18+", color = cs.error, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ── 图片加载（data URL）────────────────────────────────────────────

@Composable
fun DataUrlImage(
    dataUrl: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val bmp by produceState<ImageBitmap?>(initialValue = null, key1 = dataUrl) {
        value = withContext(Dispatchers.IO) { decodeDataUrl(dataUrl) }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        val image = bmp
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "图片",
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CircularProgressIndicator(size = 22.dp, strokeWidth = 2.dp)
        }
    }
}

// ── 状态占位 ────────────────────────────────────────────────────────

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun EmptyBox(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Text(text = text, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 14.sp)
    }
}

@Composable
fun ErrorBox(message: String, onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, color = MiuixTheme.colorScheme.error, fontSize = 14.sp)
        if (onRetry != null) {
            Spacer(Modifier.height(12.dp))
            TextButton(text = "重新加载", onClick = onRetry)
        }
    }
}

// ── 骨架屏（首屏加载时的呼吸占位）──────────────────────────────────

@Composable
fun PostSkeleton(modifier: Modifier = Modifier) {
    val cs = MiuixTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "skeleton")
    val breathe by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeletonBreathe",
    )
    val barColor = cs.surfaceContainerHigh.copy(alpha = breathe)

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(barColor))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth(0.30f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(barColor))
                    Spacer(Modifier.height(7.dp))
                    Box(Modifier.fillMaxWidth(0.20f).height(9.dp).clip(RoundedCornerShape(5.dp)).background(barColor))
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth(0.74f).height(15.dp).clip(RoundedCornerShape(6.dp)).background(barColor))
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(11.dp).clip(RoundedCornerShape(5.dp)).background(barColor))
            Spacer(Modifier.height(7.dp))
            Box(Modifier.fillMaxWidth(0.58f).height(11.dp).clip(RoundedCornerShape(5.dp)).background(barColor))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(Modifier.width(42.dp).height(11.dp).clip(RoundedCornerShape(5.dp)).background(barColor))
                Box(Modifier.width(42.dp).height(11.dp).clip(RoundedCornerShape(5.dp)).background(barColor))
                Box(Modifier.width(42.dp).height(11.dp).clip(RoundedCornerShape(5.dp)).background(barColor))
            }
        }
    }
}

// ── 空状态（带图标）────────────────────────────────────────────────

@Composable
fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MiuixTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(64.dp).clip(CircleShape).background(cs.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.onSurfaceVariantSummary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(text = title, color = cs.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = cs.onSurfaceVariantSummary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

// ── 通用对话框 ──────────────────────────────────────────────────────

/**
 * 18+ 年龄确认门：标题「请确认你已满 18 岁」，确认按钮 3 秒后才可点击。
 */
@Composable
fun AgeGateDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var left by remember { mutableIntStateOf(3) }
    LaunchedEffect(show) {
        if (show) {
            left = 3
            while (left > 0) {
                delay(1000)
                left--
            }
        }
    }
    OverlayDialog(
        show = show,
        title = "请确认你已满 18 岁",
        summary = "18+ 分区仅面向已满 18 周岁的登录用户开放，内容可能不适合未成年人。请确认你已年满 18 岁后继续。",
        onDismissRequest = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
            Button(onClick = onConfirm, enabled = left <= 0, modifier = Modifier.weight(1f)) {
                Text(if (left > 0) "确定（${left}s）" else "确定")
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    show: Boolean,
    title: String,
    summary: String,
    confirmText: String = "确定",
    danger: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                colors = if (danger) ButtonDefaultsDanger() else top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(confirmText)
            }
        }
    }
}

@Composable
private fun ButtonDefaultsDanger() = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
    color = MiuixTheme.colorScheme.error,
    contentColor = MiuixTheme.colorScheme.onError,
)

// ── 数据统计卡 ──────────────────────────────────────────────────────

/**
 * 2×2 大数字统计卡：数字用主题蓝粗体，变化时数字上下滚动切换。
 * rows 每项是一行的 2 个（标签, 数值）对。
 */
@Composable
fun StatGrid(
    rows: List<List<Pair<String, Int>>>,
    modifier: Modifier = Modifier,
    cardColor: Color = MiuixTheme.colorScheme.surfaceContainer,
    loading: Boolean = false,
) {
    val cs = MiuixTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = cardColor),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { (label, value) ->
                        Column(Modifier.weight(1f).padding(start = 4.dp)) {
                            if (loading) {
                                Box(Modifier.height(36.dp), contentAlignment = Alignment.CenterStart) {
                                    Text(
                                        text = "Loading",
                                        color = cs.onSurfaceVariantSummary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                AnimatedCount(value = value, fontSize = 27)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(text = label, color = cs.onSurfaceVariantSummary, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
    }
}

/** 数字滚动切换：变大时新数字自下而上顶入。 */
@Composable
fun AnimatedCount(
    value: Int,
    modifier: Modifier = Modifier,
    fontSize: Int = 27,
    color: Color = MiuixTheme.colorScheme.primary,
) {
    AnimatedContent(
        targetState = formatCount(value),
        modifier = modifier,
        transitionSpec = {
            (slideInVertically(tween(240)) { it } + fadeIn(tween(200))) togetherWith
                (slideOutVertically(tween(180)) { -it } + fadeOut(tween(140)))
        },
        contentAlignment = Alignment.CenterStart,
        label = "animatedCount",
    ) { v ->
        Text(
            text = v,
            color = color,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

// ── 音频播放卡片 ────────────────────────────────────────────────────

@Composable
fun AudioPlayerCard(att: Attachment, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var prepared by remember(att.id, att.data.length) { mutableStateOf(false) }
    var failed by remember(att.id, att.data.length) { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var duration by remember { mutableIntStateOf(0) }
    var position by remember { mutableIntStateOf(0) }
    val player = remember { MediaPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.release() }
        }
    }

    LaunchedEffect(att.id, att.data) {
        try {
            val file = withContext(Dispatchers.IO) { writeAudioToCache(ctx, att) }
            withContext(Dispatchers.IO) {
                player.setDataSource(file.absolutePath)
                player.prepare()
            }
            duration = runCatching { player.duration }.getOrDefault(0).coerceAtLeast(0)
            player.setOnCompletionListener {
                playing = false
                position = 0
                runCatching { player.seekTo(0) }
            }
            prepared = true
        } catch (_: Throwable) {
            failed = true
        }
    }

    LaunchedEffect(playing) {
        while (playing) {
            position = runCatching { player.currentPosition }.getOrDefault(0)
            if (duration > 0 && position >= duration) playing = false
            delay(200)
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (!prepared) return@IconButton
                        if (playing) {
                            runCatching { player.pause() }
                            playing = false
                        } else {
                            runCatching { player.start() }
                            playing = true
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (playing) MiuixIcons.Pause else MiuixIcons.Play,
                        contentDescription = if (playing) "暂停" else "播放",
                        tint = MiuixTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(
                        text = att.name.ifEmpty { "音频" },
                        color = MiuixTheme.colorScheme.onSecondaryContainer,
                        style = MiuixTheme.textStyles.body2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            failed -> "音频加载失败"
                            !prepared -> "正在准备音频…"
                            else -> "${formatDuration(position)} / ${formatDuration(duration)}"
                        },
                        color = MiuixTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                        style = MiuixTheme.textStyles.footnote2,
                    )
                }
            }
            if (prepared && !failed) {
                Slider(
                    value = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                    onValueChange = { frac ->
                        position = (frac * duration).toInt()
                        runCatching { player.seekTo(position) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
