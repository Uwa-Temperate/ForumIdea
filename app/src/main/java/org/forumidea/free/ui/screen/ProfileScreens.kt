package org.forumidea.free.ui.screen

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.forumidea.free.R
import org.forumidea.free.data.Api
import org.forumidea.free.data.ApiException
import org.forumidea.free.data.AppState
import org.forumidea.free.data.GroupInfo
import org.forumidea.free.data.GroupPreview
import org.forumidea.free.data.Post
import org.forumidea.free.data.User
import org.forumidea.free.data.UserComment
import org.forumidea.free.data.UserPage
import org.forumidea.free.ui.component.ConfirmDialog
import org.forumidea.free.ui.component.CreatorBadge
import org.forumidea.free.ui.component.EmptyState
import org.forumidea.free.ui.component.ErrorBox
import org.forumidea.free.ui.component.ForumAvatar
import org.forumidea.free.ui.component.LoadingBox
import org.forumidea.free.ui.component.MarkdownText
import org.forumidea.free.ui.component.NameWithBadge
import org.forumidea.free.ui.component.PostCard
import org.forumidea.free.ui.component.PostSkeleton
import org.forumidea.free.ui.component.StarIcon
import org.forumidea.free.ui.component.StatGrid
import org.forumidea.free.util.compressAvatar
import org.forumidea.free.util.daysSince
import org.forumidea.free.util.formatDate
import org.forumidea.free.util.formatCount
import org.forumidea.free.util.timeAgo
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Blocklist
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.Messages
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Timer
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical

// ── 资料卡（“我的”与“TA 的主页”共用）─────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileHeroCard(
    user: User,
    postCount: Int = 0,
    modifier: Modifier = Modifier,
    showEdit: Boolean = false,
    onEdit: (() -> Unit)? = null,
    followers: Int? = null,
    following: Int? = null,
    statsLoading: Boolean = false,
    mutual: Boolean = false,
) {
    val cs = MiuixTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 外层 Box 不裁剪，编辑角标才能完整地压在头像右下角
                Box(modifier = Modifier.size(84.dp)) {
                    ForumAvatar(
                        avatar = user.avatar,
                        name = user.name,
                        size = 84.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .then(
                                if (showEdit && onEdit != null) Modifier.clickable { onEdit() } else Modifier,
                            ),
                    )
                    if (showEdit && onEdit != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 3.dp, y = 3.dp)
                                .size(27.dp)
                                .clip(CircleShape)
                                .background(cs.primary)
                                .border(2.dp, cs.surfaceContainer, CircleShape)
                                .clickable { onEdit() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Edit,
                                contentDescription = "编辑资料",
                                tint = cs.onPrimary,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NameWithBadge(
                            name = user.name,
                            creator = user.creator,
                            modifier = Modifier.weight(1f, fill = false),
                            fontSize = 20,
                            bold = true,
                            badgeSize = 17.dp,
                            maxLines = 1,
                        )
                        if (mutual) {
                            Spacer(Modifier.width(6.dp))
                            HeroTag(text = "互相关注", fg = cs.primary, bg = cs.tertiaryContainer)
                        }
                        if (user.banned) {
                            Spacer(Modifier.width(6.dp))
                            HeroTag(text = "已封禁", fg = cs.error, bg = cs.errorContainer)
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "@${user.uid}",
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (user.bio.isBlank()) {
                        Text(
                            text = "还没有写个人简介",
                            color = cs.onSurfaceVariantSummary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        MarkdownText(
                            text = user.bio,
                            color = cs.onSurfaceSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            maxLines = 3,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    MetaLine(MiuixIcons.Timer, "注册于 ${formatDate(user.createdAt).take(10)}")
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeroStat(value = following, label = "关注", loading = statsLoading, modifier = Modifier.weight(1f))
                HeroStat(value = followers, label = "粉丝", loading = statsLoading, modifier = Modifier.weight(1f))
            }
            if (showEdit && onEdit != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { onEdit() },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    cornerRadius = 50.dp,
                    colors = ButtonDefaults.buttonColors(
                        color = cs.primary,
                        disabledColor = cs.primary,
                        contentColor = cs.onPrimary,
                        disabledContentColor = cs.onPrimary,
                    ),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    Icon(MiuixIcons.Edit, null, tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("编辑资料", color = cs.onPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun HeroStat(value: Int?, label: String, loading: Boolean, modifier: Modifier = Modifier) {
    val cs = MiuixTheme.colorScheme
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (loading || value == null) {
            Box(Modifier.height(26.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "Loading",
                    color = cs.onSurfaceVariantSummary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        } else {
            Text(
                text = formatCount(value),
                color = cs.onSurface,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(text = label, color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
    }
}

@Composable
private fun HeroTag(text: String, fg: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text = text, color = fg, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun MetaLine(icon: ImageVector, text: String) {
    val cs = MiuixTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = text, color = cs.onSurfaceVariantSummary, fontSize = 12.sp, maxLines = 1)
    }
}

/** 我的 / TA 的 2×2 数据卡：发帖数 / 评论数 / 获赞数 / 注册天数。 */
@Composable
fun ProfileStatsGrid(page: UserPage, createdAt: Long, modifier: Modifier = Modifier, loading: Boolean = false) {
    StatGrid(
        rows = listOf(
            listOf("发帖数" to page.postCount, "评论数" to page.commentCount),
            listOf("获赞数" to page.likesReceived, "注册天数" to daysSince(createdAt)),
        ),
        modifier = modifier,
        loading = loading,
    )
}

// ── 分段控件（Miuix TabRow）────────────────────────────────────────

@Composable
private fun ProfileIconTabs(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MiuixTheme.colorScheme
    val icons = listOf(MiuixIcons.Notes, MiuixIcons.Messages, StarIcon, MiuixIcons.Favorites)
    val labels = listOf("我的帖子", "我的评论", "我的收藏", "我的点赞")
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        insideMargin = PaddingValues(4.dp),
        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icons.forEachIndexed { i, icon ->
                val active = selected == i
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (active) cs.primary else Color.Transparent)
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = labels[i],
                        tint = if (active) cs.onPrimary else cs.onSurfaceVariantSummary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

// ── 我的评论条目 ────────────────────────────────────────────────────

@Composable
private fun MyCommentCard(
    item: UserComment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MiuixTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(MiuixIcons.Messages, null, tint = cs.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "评论于《${item.postTitle.ifBlank { "无标题帖子" }}》",
                    color = cs.primary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(text = timeAgo(item.createdAt), color = cs.onSurfaceVariantSummary, fontSize = 11.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.content,
                color = cs.onSurface,
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(MiuixIcons.Favorites, null, tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(text = formatCount(item.likes), color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(text = "查看帖子 ›", color = cs.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ── 「我的」标签页 ──────────────────────────────────────────────────

@Composable
fun ProfileScreen(
    app: AppState,
    onOpenAuth: () -> Unit,
    onOpenPost: (String) -> Unit,
    onEditProfile: () -> Unit,
    onOpenChat: (String) -> Unit = {},
) {
    val cs = MiuixTheme.colorScheme
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val me = app.me

    if (me == null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = "我的",
                    largeTitle = "我的",
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher),
                    contentDescription = "浑水摸鱼论坛",
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)),
                )
                Spacer(Modifier.height(16.dp))
                Text("还没有登录", color = cs.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "游客只能浏览综合区。注册一个账号，就可以发帖、评论、点赞，还能进入 18+ 分区。",
                    color = cs.onSurfaceVariantSummary,
                    fontSize = 13.5.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    cornerRadius = 50.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(0.dp),
                ) { Text("登录 / 注册", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        return
    }

    var page by remember { mutableStateOf<UserPage?>(null) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var comments by remember { mutableStateOf<List<UserComment>>(emptyList()) }
    var favorites by remember { mutableStateOf<List<Post>>(emptyList()) }
    var liked by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var seg by rememberSaveable { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<GroupPreview?>(null) }
    var previewBusy by remember { mutableStateOf(false) }

    fun openGroup(g: GroupInfo) {
        scope.launch {
            runCatching { Api.groupPreview(g.id) }
                .onSuccess { pv -> if (pv.isMember) onOpenChat(g.id) else preview = pv }
                .onFailure { Toast.makeText(ctx, it.message ?: "加载失败", Toast.LENGTH_SHORT).show() }
        }
    }

    LaunchedEffect(me.uuid, reload, app.refreshTick) {
        loading = page == null
        error = null
        try {
            page = Api.userPage(me.uuid)
            posts = Api.posts(author = me.uuid, limit = 50)
            comments = Api.userComments(me.uuid)
            favorites = runCatching { Api.favorites() }.getOrDefault(emptyList())
            liked = runCatching { Api.likes() }.getOrDefault(emptyList())
        } catch (e: ApiException) {
            error = e.message ?: "加载失败"
        } catch (e: Exception) {
            error = "加载失败：${e.message ?: "未知错误"}"
        }
        loading = false
    }

    val user = page?.user ?: me
    val myGroups = page?.groups ?: emptyList()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "我的",
                largeTitle = "我的",
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .overScrollVertical(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "hero") {
                ProfileHeroCard(
                    user = user,
                    postCount = page?.postCount ?: posts.size,
                    showEdit = true,
                    onEdit = onEditProfile,
                    followers = page?.followers,
                    following = page?.following,
                    statsLoading = page == null,
                )
            }
            item(key = "stats") {
                ProfileStatsGrid(
                    page = page ?: UserPage(user = user, postCount = posts.size),
                    createdAt = user.createdAt,
                    loading = page == null,
                )
            }
            if (myGroups.isNotEmpty()) {
                item(key = "groups") {
                    GroupListCard(groups = myGroups, onOpenGroup = { g -> openGroup(g) })
                }
            }
            item(key = "segment") {
                ProfileIconTabs(selected = seg, onSelect = { seg = it })
            }
            when {
                loading -> items(2, key = { "sk_$it" }) { PostSkeleton() }
                error != null -> item(key = "error") {
                    ErrorBox(message = error ?: "加载失败", onRetry = { reload++ })
                }
                seg == 0 -> {
                    if (posts.isEmpty()) {
                        item(key = "posts_empty") {
                            EmptyState(
                                icon = MiuixIcons.Notes,
                                title = "还没有发过帖子",
                                subtitle = "去发布页写点什么吧，想说什么就说什么",
                            )
                        }
                    } else {
                        itemsIndexed(posts, key = { _, post -> post.id }) { index, post ->
                            PostCard(
                                post = post,
                                onClick = { onOpenPost(post.id) },
                                onOpenUser = {},
                                onOpenTag = {},
                                modifier = Modifier.animateItem(),
                                appearDelayMs = (index.coerceAtMost(7)) * 36,
                            )
                        }
                    }
                }
                seg == 1 -> {
                    if (comments.isEmpty()) {
                        item(key = "comments_empty") {
                            EmptyState(
                                icon = MiuixIcons.Messages,
                                title = "还没有评论过",
                                subtitle = "看到有意思的帖子，去聊两句吧",
                            )
                        }
                    } else {
                        items(comments, key = { it.id }) { c ->
                            MyCommentCard(
                                item = c,
                                onClick = { onOpenPost(c.postId) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
                seg == 2 -> {
                    if (favorites.isEmpty()) {
                        item(key = "fav_empty") {
                            EmptyState(icon = MiuixIcons.Favorites, title = "还没有收藏")
                        }
                    } else {
                        itemsIndexed(favorites, key = { _, post -> post.id }) { index, post ->
                            PostCard(
                                post = post,
                                onClick = { onOpenPost(post.id) },
                                onOpenUser = {},
                                onOpenTag = {},
                                modifier = Modifier.animateItem(),
                                appearDelayMs = (index.coerceAtMost(7)) * 36,
                            )
                        }
                    }
                }
                else -> {
                    if (liked.isEmpty()) {
                        item(key = "like_empty") {
                            EmptyState(icon = MiuixIcons.Favorites, title = "还没有点赞")
                        }
                    } else {
                        itemsIndexed(liked, key = { _, post -> post.id }) { index, post ->
                            PostCard(
                                post = post,
                                onClick = { onOpenPost(post.id) },
                                onOpenUser = {},
                                onOpenTag = {},
                                modifier = Modifier.animateItem(),
                                appearDelayMs = (index.coerceAtMost(7)) * 36,
                            )
                        }
                    }
                }
            }
        }
    }

    preview?.let { pv ->
        GroupPreviewDialog(
            preview = pv,
            busy = previewBusy,
            onDismiss = { preview = null },
            onJoin = {
                if (previewBusy) return@GroupPreviewDialog
                previewBusy = true
                scope.launch {
                    try {
                        val (joined, requested) = Api.joinGroup(pv.group.id)
                        if (joined) {
                            preview = null
                            reload++
                            onOpenChat(pv.group.id)
                        } else if (requested) {
                            preview = pv.copy(requested = true)
                        }
                    } catch (e: Exception) {
                        Toast.makeText(ctx, e.message ?: "操作失败", Toast.LENGTH_SHORT).show()
                    }
                    previewBusy = false
                }
            },
        )
    }
}

/** 群聊列表卡：我的 / TA 管理的群聊。 */
@Composable
private fun GroupListCard(
    groups: List<GroupInfo>,
    onOpenGroup: (GroupInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MiuixTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            groups.forEach { g ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenGroup(g) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ForumAvatar(avatar = g.avatar, name = g.name, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(g.name.ifBlank { "群聊" }, color = cs.onSurface, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (g.bio.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(g.bio, color = cs.onSurfaceVariantSummary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text("${g.memberCount} 人", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun GroupPreviewDialog(
    preview: GroupPreview,
    busy: Boolean,
    onDismiss: () -> Unit,
    onJoin: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val g = preview.group
    androidx.compose.ui.window.Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        top.yukonga.miuix.kmp.basic.Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = cs.surface,
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ForumAvatar(avatar = g.avatar, name = g.name.ifBlank { "群" }, size = 70.dp)
                Spacer(Modifier.height(10.dp))
                Text(g.name.ifBlank { "群聊" }, color = cs.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text("${g.memberCount} 人" + (if (preview.owner != null) " · 群主 ${preview.owner.name}" else ""), color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                if (g.bio.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(g.bio, color = cs.onSurfaceSecondary, fontSize = 13.5.sp, lineHeight = 20.sp, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                if (g.announcement.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("公告：" + g.announcement, color = cs.onSurfaceVariantSummary, fontSize = 12.sp, lineHeight = 18.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onJoin,
                    enabled = !busy && !preview.requested,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    cornerRadius = 50.dp,
                    insideMargin = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(color = if (preview.requested) cs.secondaryContainer else cs.primary, contentColor = if (preview.requested) cs.onSurface else cs.onPrimary),
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Icon(if (preview.requested) MiuixIcons.Timer else MiuixIcons.AddCircle, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(if (preview.requested) "申请已发送" else if (g.joinApproval) "申请加入" else "加入群聊", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    text = "关闭",
                    onClick = onDismiss,
                    enabled = !busy,
                    colors = ButtonDefaults.textButtonColors(color = Color.Transparent, textColor = cs.onSurfaceVariantSummary),
                )
            }
        }
    }
}

// ── 他人主页 ────────────────────────────────────────────────────────

@Composable
fun UserProfileScreen(
    app: AppState,
    userUuid: String,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenChat: (String) -> Unit = {},
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf<UserPage?>(null) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var following by remember { mutableStateOf(false) }
    var followers by remember { mutableIntStateOf(0) }
    var mutual by remember { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var blockBusy by remember { mutableStateOf(false) }
    var followBusy by remember { mutableStateOf(false) }
    var dmBusy by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var preview by remember { mutableStateOf<GroupPreview?>(null) }
    var previewBusy by remember { mutableStateOf(false) }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    fun openGroup(g: GroupInfo) {
        scope.launch {
            runCatching { Api.groupPreview(g.id) }
                .onSuccess { pv -> if (pv.isMember) onOpenChat(g.id) else preview = pv }
                .onFailure { toast(it.message ?: "加载失败") }
        }
    }

    LaunchedEffect(userUuid, reload, app.refreshTick, app.token) {
        loading = page == null
        error = null
        try {
            val p = Api.userPage(userUuid)
            page = p
            following = p.isFollowing
            followers = p.followers
            mutual = p.mutual
            blocked = p.isBlocked
            posts = if (p.user.banned) emptyList() else Api.posts(author = userUuid, limit = 50)
        } catch (e: ApiException) {
            error = e.message ?: "加载失败"
        } catch (e: Exception) {
            error = "加载失败：${e.message ?: "未知错误"}"
        }
        loading = false
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "用户主页",
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> LoadingBox(Modifier.padding(top = 40.dp))
                error != null -> ErrorBox(message = error ?: "加载失败", onRetry = { reload++ }, modifier = Modifier.padding(top = 30.dp))
                page == null -> EmptyState(icon = MiuixIcons.Notes, title = "用户不存在", subtitle = "这个账号可能已经离开了")
                else -> {
                    val p = page!!
                    val me = app.me
                    val isSelf = me?.uuid == p.user.uuid
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().overScrollVertical(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item(key = "hero") {
                            ProfileHeroCard(
                                user = p.user,
                                postCount = p.postCount,
                                showEdit = false,
                                followers = followers,
                                following = p.following,
                                mutual = mutual,
                            )
                        }
                        if (!isSelf && me != null && !p.user.banned) {
                            item(key = "actions") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            if (followBusy) return@Button
                                            followBusy = true
                                            scope.launch {
                                                try {
                                                    val (f, n, m) = Api.toggleFollow(p.user.uuid)
                                                    following = f
                                                    followers = n
                                                    mutual = m
                                                } catch (e: Exception) {
                                                    toast(e.message ?: "操作失败")
                                                }
                                                followBusy = false
                                            }
                                        },
                                        enabled = !followBusy,
                                        modifier = Modifier.weight(1f).height(42.dp),
                                        cornerRadius = 50.dp,
                                        insideMargin = PaddingValues(0.dp),
                                        colors = if (following) {
                                            ButtonDefaults.buttonColors(color = cs.secondaryContainer, contentColor = cs.onSurface)
                                        } else {
                                            ButtonDefaults.buttonColorsPrimary()
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (following) MiuixIcons.Ok else MiuixIcons.AddCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (following) (if (mutual) "互相关注" else "已关注") else "关注", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Button(
                                        onClick = {
                                            if (dmBusy) return@Button
                                            dmBusy = true
                                            scope.launch {
                                                try {
                                                    val (conv, _) = Api.openDm(p.user.uuid)
                                                    onOpenChat(conv.id)
                                                } catch (e: Exception) {
                                                    toast(e.message ?: "操作失败")
                                                }
                                                dmBusy = false
                                            }
                                        },
                                        enabled = !dmBusy && !blocked,
                                        modifier = Modifier.weight(1f).height(42.dp),
                                        cornerRadius = 50.dp,
                                        insideMargin = PaddingValues(0.dp),
                                        colors = ButtonDefaults.buttonColors(color = cs.tertiaryContainer, contentColor = cs.primary),
                                    ) {
                                        Icon(MiuixIcons.Messages, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("私信", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(if (blocked) cs.errorContainer else cs.secondaryContainer)
                                            .clickable(enabled = !blockBusy) {
                                                if (blocked) {
                                                    if (blockBusy) return@clickable
                                                    blockBusy = true
                                                    scope.launch {
                                                        try {
                                                            val b = Api.toggleBlock(p.user.uuid, false)
                                                            blocked = b
                                                            toast("已取消拉黑")
                                                            reload++
                                                        } catch (e: Exception) {
                                                            toast(e.message ?: "操作失败")
                                                        }
                                                        blockBusy = false
                                                    }
                                                } else {
                                                    showBlockConfirm = true
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = MiuixIcons.Blocklist,
                                            contentDescription = if (blocked) "取消拉黑" else "拉黑",
                                            tint = if (blocked) cs.error else cs.onSurfaceVariantSummary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }
                        }
                        item(key = "stats") {
                            ProfileStatsGrid(page = p, createdAt = p.user.createdAt)
                        }
                        if (!p.user.banned && p.groups.isNotEmpty()) {
                            item(key = "groups_title") {
                                Text(
                                    text = "TA 管理的群聊",
                                    color = cs.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 2.dp, start = 4.dp),
                                )
                            }
                            item(key = "groups") {
                                GroupListCard(groups = p.groups, onOpenGroup = { g -> openGroup(g) })
                            }
                        }
                        if (!p.user.banned) {
                            item(key = "title") {
                                Text(
                                    text = "TA 的帖子",
                                    color = cs.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 2.dp, start = 4.dp),
                                )
                            }
                            if (posts.isEmpty()) {
                                item(key = "empty") {
                                    EmptyState(
                                        icon = MiuixIcons.Notes,
                                        title = "还没有帖子",
                                        subtitle = "TA 还没有发过帖子",
                                    )
                                }
                            } else {
                                itemsIndexed(posts, key = { _, post -> post.id }) { index, post ->
                                    PostCard(
                                        post = post,
                                        onClick = { onOpenPost(post.id) },
                                        onOpenUser = {},
                                        onOpenTag = onOpenTag,
                                        modifier = Modifier.animateItem(),
                                        appearDelayMs = (index.coerceAtMost(7)) * 36,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val blockPage = page
    ConfirmDialog(
        show = showBlockConfirm && blockPage != null,
        title = "拉黑 @${blockPage?.user?.uid.orEmpty()}",
        summary = "拉黑后将解除互相关注，对方无法私信或关注你，你也无法私信对方。可随时取消拉黑。",
        confirmText = "拉黑",
        danger = true,
        onDismiss = { showBlockConfirm = false },
        onConfirm = {
            showBlockConfirm = false
            val target = blockPage ?: return@ConfirmDialog
            if (blockBusy) return@ConfirmDialog
            blockBusy = true
            scope.launch {
                try {
                    val b = Api.toggleBlock(target.user.uuid, true)
                    blocked = b
                    following = false
                    mutual = false
                    toast("已拉黑")
                    reload++
                } catch (e: Exception) {
                    toast(e.message ?: "操作失败")
                }
                blockBusy = false
            }
        },
    )

    preview?.let { pv ->
        GroupPreviewDialog(
            preview = pv,
            busy = previewBusy,
            onDismiss = { preview = null },
            onJoin = {
                if (previewBusy) return@GroupPreviewDialog
                previewBusy = true
                scope.launch {
                    try {
                        val (joined, requested) = Api.joinGroup(pv.group.id)
                        if (joined) {
                            preview = null
                            reload++
                            onOpenChat(pv.group.id)
                        } else if (requested) {
                            preview = pv.copy(requested = true)
                        }
                    } catch (e: Exception) {
                        toast(e.message ?: "操作失败")
                    }
                    previewBusy = false
                }
            },
        )
    }
}

// ── 编辑资料 ────────────────────────────────────────────────────────

@Composable
fun EditProfileScreen(
    app: AppState,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = app.me

    if (me == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    var avatar by remember { mutableStateOf(me.avatar) }
    var name by remember { mutableStateOf(me.name) }
    var bio by remember { mutableStateOf(me.bio) }
    var saving by remember { mutableStateOf(false) }
    var avatarBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            avatarBusy = true
            val res = withContext(Dispatchers.IO) { compressAvatar(ctx, uri) }
            if (res != null) {
                avatar = res
            } else {
                Toast.makeText(ctx, "头像处理失败，请换一张图片", Toast.LENGTH_SHORT).show()
            }
            avatarBusy = false
        }
    }

    fun save() {
        if (saving || avatarBusy) return
        val n = name.trim()
        val b = bio.trim()
        if (n.isEmpty() || n.length > 24) {
            error = "昵称长度需为 1–24 个字符"
            return
        }
        if (b.length > 200) {
            error = "个人简介最多 200 字"
            return
        }
        saving = true
        error = null
        scope.launch {
            try {
                val updated = Api.updateProfile(name = n, bio = b, avatar = avatar)
                if (updated != null) app.updateMe(updated)
                Toast.makeText(ctx, "资料已保存", Toast.LENGTH_SHORT).show()
                onDone()
            } catch (e: ApiException) {
                error = e.message ?: "保存失败"
            } catch (e: Exception) {
                error = "保存失败：${e.message ?: "未知错误"}"
            }
            saving = false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "编辑资料",
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "avatar") {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ForumAvatar(
                        avatar = avatar,
                        name = name.ifBlank { "鱼" },
                        size = 92.dp,
                        modifier = Modifier.clickable(enabled = !avatarBusy) { avatarPicker.launch("image/*") },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (avatarBusy) "头像处理中…" else "点击头像或按钮更换",
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        text = if (avatarBusy) "头像处理中…" else "更换头像",
                        onClick = { avatarPicker.launch("image/*") },
                        enabled = !avatarBusy,
                        colors = ButtonDefaults.textButtonColors(
                            color = cs.secondaryContainer,
                            textColor = cs.primary,
                        ),
                    )
                }
            }
            item(key = "name") {
                TextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) { name = it; error = null } },
                    modifier = Modifier.fillMaxWidth(),
                    label = "昵称（1–24 字符）",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
            }
            item(key = "uid") {
                TextField(
                    value = me.uid,
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                    label = "UID（不可修改）",
                    enabled = false,
                    singleLine = true,
                )
            }
            item(key = "bio") {
                TextField(
                    value = bio,
                    onValueChange = { if (it.length <= 200) { bio = it; error = null } },
                    modifier = Modifier.fillMaxWidth(),
                    label = "个人简介（最多 200 字）",
                    useLabelAsPlaceholder = true,
                    minLines = 4,
                    maxLines = 8,
                )
            }
            if (error != null) {
                item(key = "error") { Text(error ?: "", color = cs.error, fontSize = 13.sp) }
            }
            item(key = "save") {
                Button(
                    onClick = { save() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving && !avatarBusy,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    if (saving) {
                        CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (saving) "保存中…" else "保存")
                }
            }
        }
    }
}

// ── 修改密码 ────────────────────────────────────────────────────────

@Composable
fun ChangePasswordScreen(
    app: AppState,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var old by remember { mutableStateOf("") }
    var pwd by remember { mutableStateOf("") }
    var pwd2 by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun save() {
        if (saving) return
        if (old.isEmpty()) {
            error = "请输入原密码"
            return
        }
        if (pwd.length < 6 || pwd.length > 72) {
            error = "新密码长度需为 6–72 位"
            return
        }
        if (pwd != pwd2) {
            error = "两次输入的新密码不一致"
            return
        }
        saving = true
        error = null
        scope.launch {
            try {
                Api.changePassword(old, pwd)
                Toast.makeText(ctx, "密码已修改", Toast.LENGTH_SHORT).show()
                onDone()
            } catch (e: ApiException) {
                error = e.message ?: "修改失败"
            } catch (e: Exception) {
                error = "修改失败：${e.message ?: "未知错误"}"
            }
            saving = false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "修改密码",
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "old") {
                TextField(
                    value = old,
                    onValueChange = { old = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "原密码",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                )
            }
            item(key = "new") {
                TextField(
                    value = pwd,
                    onValueChange = { pwd = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "新密码（6–72 位）",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                )
            }
            item(key = "new2") {
                TextField(
                    value = pwd2,
                    onValueChange = { pwd2 = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "确认新密码",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                )
            }
            if (error != null) {
                item(key = "error") { Text(error ?: "", color = cs.error, fontSize = 13.sp) }
            }
            item(key = "save") {
                Button(
                    onClick = { save() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    if (saving) {
                        CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (saving) "提交中…" else "确认修改")
                }
            }
        }
    }
}
