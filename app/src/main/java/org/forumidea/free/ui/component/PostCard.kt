package org.forumidea.free.ui.component

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.forumidea.free.data.Api
import org.forumidea.free.data.Post
import org.forumidea.free.util.formatCount
import org.forumidea.free.util.timeAgo
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Image
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.Messages
import top.yukonga.miuix.kmp.icon.extended.Music
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(
    post: Post,
    onClick: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    modifier: Modifier = Modifier,
    appearDelayMs: Int = 0,
) {
    val cs = MiuixTheme.colorScheme

    // 首次出现时上浮淡入（同一条帖子只播一次，滚动回来不重播）
    var appeared by rememberSaveable(post.id) { mutableStateOf(false) }
    LaunchedEffect(post.id) { appeared = true }
    val alpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(300, delayMillis = appearDelayMs, easing = FastOutSlowInEasing),
        label = "postAlpha",
    )
    val rise by animateFloatAsState(
        targetValue = if (appeared) 0f else 28f,
        animationSpec = tween(360, delayMillis = appearDelayMs, easing = FastOutSlowInEasing),
        label = "postRise",
    )

    val imageCount = post.attachments.count { it.kind == "image" }
    val audioCount = post.attachments.count { it.kind == "audio" }
    val hasCover = post.cover.isNotBlank()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var fav by remember(post.id, post.favorited) { mutableStateOf(post.favorited) }
    var favCount by remember(post.id, post.favorites) { mutableIntStateOf(post.favorites) }
    var favBusy by remember { mutableStateOf(false) }

    fun toggleFav() {
        if (favBusy) return
        if (Api.tokenProvider() == null) {
            Toast.makeText(ctx, "请先登录", Toast.LENGTH_SHORT).show()
            return
        }
        favBusy = true
        scope.launch {
            try {
                val (f, n) = Api.toggleFavorite(post.id)
                fav = f
                favCount = n
            } catch (e: Exception) {
                Toast.makeText(ctx, e.message ?: "操作失败", Toast.LENGTH_SHORT).show()
            }
            favBusy = false
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha
                translationY = rise
            },
        cornerRadius = 22.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        // 有封面：图片置顶满宽，信息压在图片下方
        if (hasCover) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
            ) {
                DataUrlImage(
                    dataUrl = post.cover,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 0.dp,
                )
                if (post.isAdult) {
                    Box(Modifier.align(Alignment.TopStart).padding(10.dp)) { ZoneBadge(true) }
                }
                if (imageCount > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Image,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(text = "共 $imageCount 张", color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 15.dp, end = 15.dp, top = if (hasCover) 12.dp else 15.dp, bottom = 12.dp),
        ) {
            // 作者行
            Row(verticalAlignment = Alignment.CenterVertically) {
                ForumAvatar(
                    avatar = post.authorAvatar,
                    name = post.authorName,
                    size = 36.dp,
                    modifier = Modifier.clickable { onOpenUser(post.authorUUID) },
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NameWithBadge(
                            name = post.authorName,
                            creator = post.authorCreator,
                            modifier = Modifier.weight(1f, fill = false),
                            fontSize = 14,
                            badgeSize = 14.dp,
                        )
                        if (post.isAdult && !hasCover) {
                            Spacer(Modifier.width(6.dp))
                            ZoneBadge(true)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${timeAgo(post.createdAt)} · @${post.authorUid}",
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (post.title.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (post.isPrivate) {
                        Icon(MiuixIcons.Lock, null, tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = post.title,
                            color = cs.onSurface,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 24.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Text(
                            text = post.title,
                            color = cs.onSurface,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 24.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (post.content.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = post.content,
                    color = cs.onSurfaceSecondary,
                    fontSize = 14.5.sp,
                    lineHeight = 23.sp,
                    maxLines = if (post.title.isBlank()) 4 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 2.0 标记：私密 / 投票 / 接龙 / 引用
            if (post.isPrivate || post.pollId.isNotBlank() || post.isRelay || post.quoteId.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (post.isPrivate) BadgeChip("仅自己可见", cs.onSurfaceVariantSummary, cs.surfaceContainerHigh)
                    if (post.pollId.isNotBlank()) BadgeChip("投票", cs.primary, cs.tertiaryContainer)
                    if (post.pollId.isBlank() && post.isRelay) BadgeChip("接龙 #${post.relayIndex}", cs.primary, cs.tertiaryContainer)
                    if (post.quoteId.isNotBlank()) BadgeChip("引用", cs.onSurfaceVariantSummary, cs.surfaceContainerHigh)
                }
            }

            // 未展示封面时的图片 / 音频数量提示
            val showImageChip = imageCount > 0 && !hasCover
            if (showImageChip || audioCount > 0) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showImageChip) MediaChip(MiuixIcons.Image, "图片 $imageCount 张")
                    if (audioCount > 0) MediaChip(MiuixIcons.Music, "音频 $audioCount 段")
                }
            }

            if (post.tags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    post.tags.take(3).forEach { tag ->
                        TagPill(text = tag, onClick = { onOpenTag(tag) })
                    }
                    if (post.tags.size > 3) {
                        Text(
                            text = "+${post.tags.size - 3}",
                            color = cs.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MetaItem(MiuixIcons.Show, formatCount(post.views))
                Spacer(Modifier.width(16.dp))
                MetaItem(
                    icon = if (post.likedByMe) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                    text = formatCount(post.likes),
                    highlight = post.likedByMe,
                )
                Spacer(Modifier.width(16.dp))
                MetaItem(MiuixIcons.Messages, formatCount(post.commentsCount))
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { toggleFav() }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = StarIcon,
                        contentDescription = "收藏",
                        tint = if (fav) Color(0xFFFFB300) else cs.onSurfaceVariantSummary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = formatCount(favCount),
                        color = if (fav) Color(0xFFE59A00) else cs.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                        fontWeight = if (fav) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(text: String, fg: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text = text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun MediaChip(icon: ImageVector, text: String) {
    val cs = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(cs.tertiaryContainer)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = cs.primary,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(text = text, color = cs.primary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MetaItem(icon: ImageVector, text: String, highlight: Boolean = false) {
    val cs = MiuixTheme.colorScheme
    val tint = if (highlight) cs.primary else cs.onSurfaceVariantSummary
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            color = tint,
            fontSize = 12.sp,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}
