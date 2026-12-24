package org.forumidea.free.ui.screen

import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.forumidea.free.data.Api
import org.forumidea.free.data.ApiException
import org.forumidea.free.data.AppState
import org.forumidea.free.data.Attachment
import org.forumidea.free.data.Comment
import org.forumidea.free.data.Poll
import org.forumidea.free.data.Post
import org.forumidea.free.data.QuoteInfo
import org.forumidea.free.data.RelayInfo
import org.forumidea.free.ui.component.AudioPlayerCard
import org.forumidea.free.ui.component.AgeGateDialog
import org.forumidea.free.ui.component.ConfirmDialog
import org.forumidea.free.ui.component.DataUrlImage
import org.forumidea.free.ui.component.EmptyBox
import org.forumidea.free.ui.component.ErrorBox
import org.forumidea.free.ui.component.ForumAvatar
import org.forumidea.free.ui.component.ImageViewer
import org.forumidea.free.ui.component.InputDialog
import org.forumidea.free.ui.component.LoadingBox
import org.forumidea.free.ui.component.MarkdownText
import org.forumidea.free.ui.component.MentionText
import org.forumidea.free.ui.component.NameWithBadge
import org.forumidea.free.ui.component.PollCard
import org.forumidea.free.ui.component.QuoteCard
import org.forumidea.free.ui.component.RelayCard
import org.forumidea.free.ui.component.StarIcon
import org.forumidea.free.ui.component.TagPill
import org.forumidea.free.ui.component.ZoneBadge
import org.forumidea.free.util.decodeDataUrl
import org.forumidea.free.util.formatCount
import org.forumidea.free.util.formatDate
import org.forumidea.free.util.timeAgo
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Messages
import top.yukonga.miuix.kmp.icon.extended.Reply
import top.yukonga.miuix.kmp.icon.extended.Report
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.icon.extended.Unlock
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostDetailScreen(
    app: AppState,
    postId: String,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenAuth: () -> Unit,
    onQuote: (Post) -> Unit = {},
    onRelay: (Post) -> Unit = {},
    onOpenPost: (String) -> Unit = {},
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var post by remember { mutableStateOf<Post?>(null) }
    var comments by remember { mutableStateOf<List<Comment>>(emptyList()) }
    var poll by remember { mutableStateOf<Poll?>(null) }
    var relay by remember { mutableStateOf<RelayInfo?>(null) }
    var quote by remember { mutableStateOf<QuoteInfo?>(null) }
    var favorited by remember { mutableStateOf(false) }
    var favBusy by remember { mutableStateOf(false) }
    var privateBusy by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var liking by remember { mutableStateOf(false) }
    var commentInput by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<Comment?>(null) }
    val inputFocus = remember { FocusRequester() }
    var showDeletePost by remember { mutableStateOf(false) }
    var commentToDelete by remember { mutableStateOf<Comment?>(null) }
    var preview by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var showMention by remember { mutableStateOf(false) }
    var mentionUid by remember { mutableStateOf("") }

    LaunchedEffect(postId, reload) {
        loading = post == null
        error = null
        try {
            coroutineScope {
                val detailJob = async { Api.postDetailV2(postId) }
                val commentsJob = async { Api.comments(postId) }
                val d = detailJob.await()
                post = d.post
                poll = d.poll
                relay = d.relay
                quote = d.quote
                favorited = d.post.favorited
                comments = commentsJob.await()
            }
        } catch (e: ApiException) {
            error = e.message ?: "加载失败"
        } catch (e: Exception) {
            error = "加载失败：${e.message ?: "未知错误"}"
        }
        loading = false
    }

    fun toast(msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    fun requireLogin(): Boolean {
        if (app.me == null) {
            toast("请先登录")
            onOpenAuth()
            return false
        }
        return true
    }

    fun toggleLike() {
        val p = post ?: return
        if (liking || !requireLogin()) return
        liking = true
        scope.launch {
            try {
                val (liked, likes) = Api.togglePostLike(p.id)
                post = post?.copy(likedByMe = liked, likes = likes)
            } catch (e: ApiException) {
                if (e.status == 401 && e.code != "LOGIN_REQUIRED") app.sessionExpired()
                toast(e.message ?: "操作失败")
            } catch (e: Exception) {
                toast("操作失败")
            }
            liking = false
        }
    }

    fun toggleFavorite() {
        if (favBusy) return
        if (!requireLogin()) return
        favBusy = true
        scope.launch {
            try {
                val (f, n) = Api.toggleFavorite(postId)
                favorited = f
                post = post?.copy(favorited = f, favorites = n)
            } catch (e: Exception) {
                toast(e.message ?: "操作失败")
            }
            favBusy = false
        }
    }

    fun vote(optionId: String) {
        val p = poll ?: return
        if (!requireLogin()) return
        scope.launch {
            try {
                poll = Api.votePoll(p.id, optionId) ?: poll
            } catch (e: Exception) {
                toast(e.message ?: "投票失败")
            }
        }
    }

    fun submitReport(content: String) {
        val target = reportTarget ?: return
        if (content.isEmpty()) {
            toast("请填写举报原因")
            return
        }
        scope.launch {
            try {
                val isComment = target.startsWith("comment:")
                Api.submitFeedback("report", if (isComment) "comment" else "post", target.removePrefix("comment:"), "", content)
                reportTarget = null
                toast("已提交举报")
            } catch (e: Exception) {
                toast(e.message ?: "提交失败")
            }
        }
    }

    fun sendComment() {
        val content = commentInput.trim()
        if (content.isEmpty()) return
        if (sending || !requireLogin()) return
        sending = true
        scope.launch {
            try {
                val c = Api.addComment(postId, content, replyTarget?.id.orEmpty())
                comments = comments + c
                post = post?.copy(commentsCount = (post?.commentsCount ?: 0) + 1)
                commentInput = ""
                replyTarget = null
                app.bumpRefresh()
            } catch (e: ApiException) {
                if (e.status == 401 && e.code != "LOGIN_REQUIRED") app.sessionExpired()
                toast(e.message ?: "评论失败")
            } catch (e: Exception) {
                toast("评论失败")
            }
            sending = false
        }
    }

    fun toggleVisibility() {
        val p = post ?: return
        if (privateBusy || !requireLogin()) return
        privateBusy = true
        scope.launch {
            try {
                val to = !p.isPrivate
                val vis = Api.setPostVisibility(p.id, to)
                post = post?.copy(visibility = vis)
                app.bumpRefresh()
                toast(if (vis == "private") "已设为仅自己可见" else "已设为公开")
            } catch (e: Exception) {
                toast(e.message ?: "操作失败")
            }
            privateBusy = false
        }
    }

    fun toggleCommentLike(c: Comment) {
        if (!requireLogin()) return
        scope.launch {
            try {
                val (liked, likes) = Api.toggleCommentLike(c.id)
                comments = comments.map { if (it.id == c.id) it.copy(likedByMe = liked, likes = likes) else it }
            } catch (e: ApiException) {
                toast(e.message ?: "操作失败")
            } catch (_: Exception) {
                toast("操作失败")
            }
        }
    }

    fun deletePost() {
        scope.launch {
            try {
                Api.deletePost(postId)
                app.bumpRefresh()
                toast("已删除")
                onBack()
            } catch (e: ApiException) {
                toast(e.message ?: "删除失败")
            } catch (_: Exception) {
                toast("删除失败")
            }
        }
    }

    fun deleteComment(c: Comment) {
        scope.launch {
            try {
                Api.deleteComment(c.id)
                val before = comments
                val after = before.filterNot { it.id == c.id || it.parentId == c.id }
                comments = after
                val removed = before.size - after.size
                post = post?.let { p -> p.copy(commentsCount = (p.commentsCount - removed).coerceAtLeast(0)) }
                if (replyTarget?.id == c.id || (replyTarget?.parentId == c.id)) replyTarget = null
                app.bumpRefresh()
                toast("评论已删除")
            } catch (e: ApiException) {
                toast(e.message ?: "删除失败")
            } catch (_: Exception) {
                toast("删除失败")
            }
        }
    }

    val isOwner = app.me != null && post?.authorUUID == app.me?.uuid
    val replyMap = remember(comments) { comments.filter { it.isReply }.groupBy { it.parentId } }
    val rootComments = remember(comments) {
        val ids = comments.mapTo(HashSet()) { it.id }
        comments.filter { !it.isReply || it.parentId !in ids }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "帖子详情",
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) }
                },
                actions = {
                    if (isOwner) {
                        IconButton(onClick = { showDeletePost = true }) {
                            Icon(MiuixIcons.Delete, "删除帖子", tint = cs.error)
                        }
                    }
                },
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(cs.surface)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(cs.dividerLine)) {}
                if (app.me != null) {
                    val rt = replyTarget
                    if (rt != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(MiuixIcons.Reply, null, tint = cs.primary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "回复 @${rt.authorName.ifBlank { "用户" }}：${rt.content}",
                                color = cs.onSurfaceVariantSummary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { replyTarget = null },
                                modifier = Modifier.size(30.dp),
                            ) { Icon(MiuixIcons.Close, "取消回复", tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(14.dp)) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextField(
                            value = commentInput,
                            onValueChange = { if (it.length <= 1000) commentInput = it },
                            modifier = Modifier.weight(1f).focusRequester(inputFocus),
                            label = if (rt != null) "回复 @${rt.authorName.ifBlank { "用户" }}…" else "写下你的评论…",
                            useLabelAsPlaceholder = true,
                            maxLines = 4,
                        )
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(cs.secondaryContainer)
                                .clickable { mentionUid = ""; showMention = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("@", color = cs.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = { sendComment() },
                            enabled = !sending && commentInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) { Text(if (sending) "发送中" else if (rt != null) "回复" else "发送") }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "登录后即可评论、点赞",
                            color = cs.onSurfaceVariantSummary,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = onOpenAuth, colors = ButtonDefaults.buttonColorsPrimary()) { Text("去登录") }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> LoadingBox(Modifier.padding(top = 60.dp))
                error != null -> ErrorBox(message = error ?: "加载失败", onRetry = { reload++ }, modifier = Modifier.padding(top = 40.dp))
                post == null -> EmptyBox("帖子不存在")
                else -> {
                    val p = post!!
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // 主内容白色大卡片
                        item(key = "post_body") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 24.dp,
                                insideMargin = PaddingValues(0.dp),
                                colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                            ) {
                                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                    Column(Modifier.fillMaxWidth()) {
                                    // 作者信息
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ForumAvatar(
                                            avatar = p.authorAvatar,
                                            name = p.authorName,
                                            size = 44.dp,
                                            modifier = Modifier.clickable { onOpenUser(p.authorUUID) },
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                NameWithBadge(
                                                    name = p.authorName,
                                                    creator = p.authorCreator,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                    fontSize = 16,
                                                    badgeSize = 15.dp,
                                                )
                                                if (p.isAdult) {
                                                    Spacer(Modifier.width(6.dp))
                                                    ZoneBadge(true)
                                                }
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "@${p.authorUid} · ${timeAgo(p.createdAt)}" + if (p.isPrivate) " · 仅自己可见" else "",
                                                color = cs.onSurfaceVariantSummary,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(14.dp))

                                    // 标题 / 正文：仅这两部分支持长按选中、复制、全选
                                    SelectionContainer(modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.fillMaxWidth()) {
                                            if (p.title.isNotBlank()) {
                                                Text(
                                                    text = p.title,
                                                    color = cs.onSurface,
                                                    fontSize = 21.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 29.sp,
                                                )
                                                Spacer(Modifier.height(10.dp))
                                            }
                                            if (p.content.isNotBlank()) {
                                                MentionText(
                                                    text = p.content,
                                                    color = cs.onSurface,
                                                    fontSize = 16.sp,
                                                    lineHeight = 26.sp,
                                                )
                                            }
                                        }
                                    }
                                    if (p.tags.isNotEmpty()) {
                                        Spacer(Modifier.height(12.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            p.tags.forEach { t -> TagPill(text = t, onClick = { onOpenTag(t) }) }
                                        }
                                    }
                                    }

                                    // 引用 / 投票 / 接龙
                                    quote?.let { q ->
                                        Spacer(Modifier.height(12.dp))
                                        QuoteCard(quote = q, onClick = { if (!q.deleted) onOpenPost(q.id) })
                                    }
                                    poll?.let { pl ->
                                        Spacer(Modifier.height(12.dp))
                                        PollCard(poll = pl, canVote = app.me != null, onVote = { vote(it) })
                                    }

                                    // 图片附件（含表情包）
                                    val images = p.attachments.filter { (it.kind == "image" || it.kind == "sticker") && it.data.isNotBlank() }
                                    val audios = p.attachments.filter { it.kind == "audio" && it.data.isNotBlank() }
                                    images.forEach { att ->
                                        Spacer(Modifier.height(12.dp))
                                        DetailImage(dataUrl = att.data) { preview = Triple(att.data, p.authorUid, att.kind == "image") }
                                    }
                                    audios.forEach { att ->
                                        Spacer(Modifier.height(12.dp))
                                        AudioPlayerCard(att)
                                    }
                                    relay?.let { rl ->
                                        Spacer(Modifier.height(12.dp))
                                        RelayCard(relay = rl, onOpenPost = onOpenPost)
                                    }

                                    Spacer(Modifier.height(14.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(MiuixIcons.Show, null, tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(formatCount(p.views) + " 次浏览", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                                        }
                                        Text(formatDate(p.createdAt), color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                                    }

                                    Spacer(Modifier.height(12.dp))
                                    HorizontalDivider(color = cs.dividerLine)
                                    Spacer(Modifier.height(12.dp))
                                    PostActionSegments(
                                        liked = p.likedByMe,
                                        likes = p.likes,
                                        favorited = favorited,
                                        favorites = p.favorites,
                                        canRelay = relay != null && relay?.roster?.none { it.mine } == true && app.me != null,
                                        isOwner = isOwner,
                                        isPrivate = p.isPrivate,
                                        busy = favBusy || privateBusy,
                                        onLike = { toggleLike() },
                                        onFavorite = { toggleFavorite() },
                                        onRelay = { onRelay(p) },
                                        onQuote = { onQuote(p) },
                                        onReport = { if (requireLogin()) reportTarget = "post" },
                                        onVisibility = { toggleVisibility() },
                                    )
                                }
                            }
                        }

                        // 评论区：整块垫一张白色卡片
                        item(key = "comments_card") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 24.dp,
                                insideMargin = PaddingValues(0.dp),
                                colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                            ) {
                                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                    // 评论区标题
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "评论",
                                            color = cs.onSurface,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Surface(shape = CircleShape, color = cs.tertiaryContainer) {
                                            Text(
                                                text = "${comments.size}",
                                                color = cs.primary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }

                                    if (comments.isEmpty()) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Icon(MiuixIcons.Messages, null, tint = cs.onSurfaceVariantSummary.copy(alpha = 0.45f), modifier = Modifier.size(30.dp))
                                            Spacer(Modifier.height(8.dp))
                                            Text("还没有评论，来抢沙发吧", color = cs.onSurfaceVariantSummary, fontSize = 13.sp)
                                        }
                                    } else {
                                        rootComments.forEachIndexed { index, c ->
                                            val replies = replyMap[c.id].orEmpty()
                                            Column(Modifier.fillMaxWidth()) {
                                                CommentItem(
                                                    comment = c,
                                                    isOwn = app.me?.uuid == c.authorUUID,
                                                    onOpenUser = { onOpenUser(c.authorUUID) },
                                                    onLike = { toggleCommentLike(c) },
                                                    onReply = {
                                                        if (requireLogin()) {
                                                            replyTarget = c
                                                            inputFocus.requestFocus()
                                                        }
                                                    },
                                                    onDelete = { commentToDelete = c },
                                                    onReport = { if (app.me?.uuid != c.authorUUID) { if (requireLogin()) reportTarget = "comment:${c.id}" } },
                                                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                                                )
                                                if (replies.isNotEmpty()) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(start = 46.dp, top = 8.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(cs.surface)
                                                            .padding(horizontal = 10.dp, vertical = 2.dp),
                                                    ) {
                                                        replies.forEachIndexed { ri, r ->
                                                            key(r.id) {
                                                                CommentItem(
                                                                    comment = r,
                                                                    compact = true,
                                                                    isOwn = app.me?.uuid == r.authorUUID,
                                                                    onOpenUser = { onOpenUser(r.authorUUID) },
                                                                    onLike = { toggleCommentLike(r) },
                                                                    onReply = {
                                                                        if (requireLogin()) {
                                                                            replyTarget = r
                                                                            inputFocus.requestFocus()
                                                                        }
                                                                    },
                                                                    onDelete = { commentToDelete = r },
                                                                    onReport = { if (app.me?.uuid != r.authorUUID) { if (requireLogin()) reportTarget = "comment:${r.id}" } },
                                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                                                )
                                                                if (ri != replies.lastIndex) {
                                                                    HorizontalDivider(color = cs.dividerLine.copy(alpha = 0.5f))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                if (index != rootComments.lastIndex) {
                                                    HorizontalDivider(
                                                        color = cs.dividerLine.copy(alpha = 0.6f),
                                                        modifier = Modifier.padding(start = 46.dp, top = 14.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "bottom_space") { Spacer(Modifier.height(8.dp)) }
                    }
                }
            }

            // 图片查看器（双指缩放；保存时自动加水印）
            preview?.let { (data, wm, allowSave) ->
                ImageViewer(dataUrl = data, watermark = wm, allowSave = allowSave) { preview = null }
            }

            if (showMention) {
                OverlayDialog(
                    show = true,
                    title = "艾特用户",
                    summary = "输入对方 UID，将在评论中 @ 对方",
                    onDismissRequest = { showMention = false },
                ) {
                    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        TextField(
                            value = mentionUid,
                            onValueChange = { mentionUid = it.trim().take(20) },
                            modifier = Modifier.fillMaxWidth(),
                            label = "对方 UID",
                            useLabelAsPlaceholder = true,
                            singleLine = true,
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(text = "取消", onClick = { showMention = false }, modifier = Modifier.weight(1f))
                            Button(
                                onClick = {
                                    val u = mentionUid.trim().removePrefix("@")
                                    if (u.isEmpty()) return@Button
                                    commentInput = (commentInput.trimEnd() + " @" + u + " ").trimStart()
                                    showMention = false
                                    mentionUid = ""
                                },
                                enabled = mentionUid.isNotBlank(),
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColorsPrimary(),
                            ) { Text("艾特") }
                        }
                    }
                }
            }

            InputDialog(
                show = reportTarget != null,
                title = if (reportTarget?.startsWith("comment:") == true) "举报评论" else "举报帖子",
                label = "举报原因",
                confirmText = "提交",
                onDismiss = { reportTarget = null },
                onConfirm = { submitReport(it) },
            )

            ConfirmDialog(
                show = showDeletePost,
                title = "删除帖子",
                summary = "删除后帖子、评论与附件都无法恢复，确定要删除吗？",
                confirmText = "删除",
                danger = true,
                onDismiss = { showDeletePost = false },
                onConfirm = {
                    showDeletePost = false
                    deletePost()
                },
            )

            val cDel = commentToDelete
            ConfirmDialog(
                show = cDel != null,
                title = if (cDel?.isReply == true) "删除回复" else "删除评论",
                summary = if (cDel?.isReply == true) "确定要删除这条回复吗？" else "删除后这条评论下的回复也会一起删除，确定吗？",
                confirmText = "删除",
                danger = true,
                onDismiss = { commentToDelete = null },
                onConfirm = {
                    commentToDelete = null
                    if (cDel != null) deleteComment(cDel)
                },
            )
        }
    }
}

@Composable
private fun DetailImage(dataUrl: String, onClick: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    val bmp by produceState<ImageBitmap?>(initialValue = null, key1 = dataUrl) {
        value = withContext(Dispatchers.IO) { decodeDataUrl(dataUrl) }
    }
    val image = bmp
    if (image != null) {
        val ratio = (image.width.toFloat() / image.height.coerceAtLeast(1)).coerceIn(0.55f, 2.2f)
        Image(
            bitmap = image,
            contentDescription = "帖子图片",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(14.dp))
                .background(cs.surfaceContainer)
                .clickable { onClick() },
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(cs.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(size = 24.dp, strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun CommentItem(
    comment: Comment,
    isOwn: Boolean,
    onOpenUser: () -> Unit,
    onLike: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onReport: (() -> Unit)? = null,
) {
    val cs = MiuixTheme.colorScheme
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        ForumAvatar(
            avatar = comment.authorAvatar,
            name = comment.authorName,
            size = if (compact) 26.dp else 36.dp,
            modifier = Modifier.clickable { onOpenUser() },
        )
        Spacer(Modifier.width(if (compact) 8.dp else 10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NameWithBadge(
                    name = comment.authorName,
                    creator = comment.authorCreator,
                    modifier = Modifier.weight(1f, fill = false),
                    fontSize = if (compact) 13 else 14,
                    bold = true,
                    badgeSize = if (compact) 12.dp else 13.dp,
                )
                Spacer(Modifier.width(6.dp))
                Text(timeAgo(comment.createdAt), color = cs.onSurfaceVariantSummary, fontSize = 11.sp)
            }
            Spacer(Modifier.height(3.dp))
            if (compact) {
                Text(
                    text = buildAnnotatedString {
                        if (comment.replyToName.isNotBlank()) {
                            withStyle(SpanStyle(color = cs.primary, fontWeight = FontWeight.SemiBold)) {
                                append("回复 @${comment.replyToName} ")
                            }
                        }
                        append(comment.content)
                    },
                    color = cs.onSurface,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                )
            } else {
                MentionText(
                    text = comment.content,
                    color = cs.onSurface,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 点赞：胶囊底，已赞高亮
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (comment.likedByMe) cs.primary.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { onLike() }
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = if (comment.likedByMe) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                        contentDescription = "赞",
                        tint = if (comment.likedByMe) cs.primary else cs.onSurfaceVariantSummary,
                        modifier = Modifier.size(if (compact) 13.dp else 15.dp),
                    )
                    if (comment.likes > 0) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatCount(comment.likes),
                            color = if (comment.likedByMe) cs.primary else cs.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                            fontWeight = if (comment.likedByMe) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
                Spacer(Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onReply() }
                        .padding(7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Reply,
                        contentDescription = "回复",
                        tint = cs.onSurfaceVariantSummary,
                        modifier = Modifier.size(if (compact) 13.dp else 15.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (isOwn) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onDelete() }
                            .padding(7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Delete,
                            contentDescription = "删除",
                            tint = cs.onSurfaceVariantSummary,
                            modifier = Modifier.size(if (compact) 13.dp else 15.dp),
                        )
                    }
                } else if (onReport != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onReport() }
                            .padding(7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Report,
                            contentDescription = "举报",
                            tint = cs.onSurfaceVariantSummary,
                            modifier = Modifier.size(if (compact) 13.dp else 15.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostActionSegments(
    liked: Boolean,
    likes: Int,
    favorited: Boolean,
    favorites: Int,
    canRelay: Boolean,
    isOwner: Boolean,
    isPrivate: Boolean,
    busy: Boolean,
    onLike: () -> Unit,
    onFavorite: () -> Unit,
    onRelay: () -> Unit,
    onQuote: () -> Unit,
    onReport: () -> Unit,
    onVisibility: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = cs.secondaryVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionSegment(
                icon = if (liked) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                label = if (liked) "已赞" else "赞 ${formatCount(likes)}",
                active = liked,
                modifier = Modifier.weight(1f),
                onClick = onLike,
            )
            SegmentDivider()
            ActionSegment(
                icon = StarIcon,
                label = if (favorited) "已收藏" else "收藏 ${formatCount(favorites)}",
                active = favorited,
                activeTint = Color(0xFFE59A00),
                modifier = Modifier.weight(1f),
                onClick = onFavorite,
            )
            if (canRelay) {
                SegmentDivider()
                ActionSegment(
                    icon = MiuixIcons.Share,
                    label = "接龙",
                    active = false,
                    modifier = Modifier.weight(1f),
                    onClick = onRelay,
                )
            }
            SegmentDivider()
            ActionSegment(
                icon = MiuixIcons.Reply,
                label = "引用",
                active = false,
                modifier = Modifier.weight(1f),
                onClick = onQuote,
            )
            SegmentDivider()
            if (isOwner) {
                ActionSegment(
                    icon = if (isPrivate) MiuixIcons.Unlock else MiuixIcons.Lock,
                    label = if (isPrivate) "设为公开" else "设为私密",
                    active = isPrivate,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    onClick = onVisibility,
                )
            } else {
                ActionSegment(
                    icon = MiuixIcons.Report,
                    label = "举报",
                    active = false,
                    modifier = Modifier.weight(1f),
                    onClick = onReport,
                )
            }
        }
    }
}

@Composable
private fun SegmentDivider() {
    val cs = MiuixTheme.colorScheme
    Box(Modifier.width(1.dp).height(22.dp).clip(RoundedCornerShape(1.dp)).background(cs.dividerLine))
}

@Composable
private fun ActionSegment(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    activeTint: Color = MiuixTheme.colorScheme.primary,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val tint = when {
        !enabled -> cs.onSurfaceVariantSummary.copy(alpha = 0.45f)
        active -> activeTint
        else -> cs.onSurfaceVariantSummary
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}
