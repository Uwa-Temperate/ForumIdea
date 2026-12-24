package org.forumidea.free.ui.screen

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.forumidea.free.R
import org.forumidea.free.data.Api
import org.forumidea.free.data.ApiException
import org.forumidea.free.data.AppState
import org.forumidea.free.data.Post
import org.forumidea.free.data.Stats
import org.forumidea.free.data.Tag
import org.forumidea.free.ui.component.AgeGateDialog
import org.forumidea.free.ui.component.EmptyState
import org.forumidea.free.ui.component.ErrorBox
import org.forumidea.free.ui.component.MarkdownText
import org.forumidea.free.ui.component.PostCard
import org.forumidea.free.ui.component.PostSkeleton
import org.forumidea.free.ui.component.Reveal
import org.forumidea.free.ui.component.StatGrid
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Community
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.Messages
import top.yukonga.miuix.kmp.icon.extended.Promotions
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Timer
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

private val SORT_KEYS = listOf("latest", "hot", "discuss")
private val SORT_LABELS = listOf("最新", "最热", "热议")

@Composable
fun HomeScreen(
    app: AppState,
    activeTag: String?,
    onClearTag: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onCreate: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAuth: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) } // 0 综合（全部），1 18+；默认始终停在综合
    var sort by remember { mutableStateOf(app.defaultSort.takeIf { it in SORT_KEYS } ?: "latest") }
    var showAgeGate by remember { mutableStateOf(false) }
    var showLoginGate by remember { mutableStateOf(false) }
    var recommend by rememberSaveable { mutableStateOf(false) }

    var queryInput by rememberSaveable { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var searchTick by remember { mutableIntStateOf(0) }

    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var stats by remember { mutableStateOf(Stats()) }
    var statsLoading by remember { mutableStateOf(true) }
    var tags by remember { mutableStateOf<List<Tag>>(emptyList()) }
    var localRefresh by remember { mutableIntStateOf(0) }
    // 已成功加载的筛选条件；与当前 feedKey 不一致时展示骨架屏
    var loadedKey by remember { mutableStateOf("") }

    // 公告
    var announcement by remember { mutableStateOf("") }
    var announcementMax by remember { mutableIntStateOf(200) }
    var showAnnEdit by remember { mutableStateOf(false) }
    var annDraft by remember { mutableStateOf("") }
    var annSaving by remember { mutableStateOf(false) }
    var annError by remember { mutableStateOf<String?>(null) }

    val loggedIn = app.me != null
    val canEditAnnouncement = app.me?.creator == true
    val zone = if (tab == 0) "general" else "adult18"
    val feedKey = "$zone|${activeTag.orEmpty()}|$query|$sort|$recommend|$loggedIn"
    val filtering = !activeTag.isNullOrEmpty() || query.isNotEmpty()

    // 退出登录后如果还停在 18+ 分区，退回综合
    LaunchedEffect(loggedIn) {
        if (!loggedIn && tab == 1) tab = 0
        if (!loggedIn) showAgeGate = false
    }

    LaunchedEffect(feedKey, searchTick, localRefresh, app.refreshTick, loggedIn) {
        loading = true
        error = null
        try {
            posts = Api.posts(zone = zone, tag = activeTag, q = query.ifEmpty { null }, sort = if (recommend) "recommend" else sort, limit = 30)
            loadedKey = feedKey
        } catch (e: ApiException) {
            if (e.status == 401 && tab == 1) {
                app.sessionExpired()
                tab = 0
                error = null
            } else if (e.status == 401 && e.code != "ADULT_AUTH") {
                app.sessionExpired()
                error = null
            } else {
                error = e.message ?: "加载失败"
            }
        } catch (e: Exception) {
            error = "加载失败：${e.message ?: "未知错误"}"
        }
        loading = false
        refreshing = false
    }

    LaunchedEffect(localRefresh, app.refreshTick, loggedIn) {
        coroutineScope {
            val statsJob = async { runCatching { Api.stats() } }
            val tagsJob = async { runCatching { Api.tags() } }
            val siteJob = async { runCatching { Api.site() } }
            statsJob.await().onSuccess {
                stats = it
                statsLoading = false
            }
            tagsJob.await().onSuccess { tags = it }
            siteJob.await().onSuccess {
                announcement = it.announcement
                announcementMax = it.announcementMax
            }
        }
    }

    // 刷新图标旋转动效
    val spinner = rememberInfiniteTransition(label = "refreshSpin")
    val spinAngle by spinner.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "refreshAngle",
    )

    fun requestAdultZone() {
        if (app.me == null) showLoginGate = true
        else if (app.adultConfirmed) { recommend = false; tab = 1 }
        else showAgeGate = true
    }

    fun submitSearch() {
        query = queryInput.trim()
        searchTick++
        keyboard?.hide()
    }

    fun clearSearch() {
        queryInput = ""
        if (query.isNotEmpty()) {
            query = ""
            searchTick++
        }
        keyboard?.hide()
    }

    fun saveAnnouncement() {
        if (annSaving) return
        val text = annDraft.trim()
        if (text.isEmpty()) {
            annError = "公告不能为空"
            return
        }
        if (text.length > announcementMax) {
            annError = "公告最多 $announcementMax 字"
            return
        }
        annSaving = true
        annError = null
        scope.launch {
            try {
                announcement = Api.updateAnnouncement(text)
                showAnnEdit = false
                Toast.makeText(ctx, "公告已更新", Toast.LENGTH_SHORT).show()
            } catch (e: ApiException) {
                annError = e.message ?: "保存失败"
            } catch (e: Exception) {
                annError = "保存失败：${e.message ?: "未知错误"}"
            }
            annSaving = false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (app.me == null) onOpenAuth() else onCreate() },
                shape = RoundedCornerShape(18.dp),
                containerColor = cs.primary,
                shadowElevation = 10.dp,
                minWidth = 54.dp,
                minHeight = 54.dp,
            ) {
                Icon(
                    imageVector = MiuixIcons.Add,
                    contentDescription = "发布新帖",
                    tint = cs.onPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            PullToRefresh(
                isRefreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    localRefresh++
                },
                modifier = Modifier.fillMaxSize().statusBarsPadding(),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .overScrollVertical(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 顶部：图标方块 + 论坛名 + 刷新
                    item(key = "header") {
                        Reveal(index = 0) {
                            HomeHeader(
                                spinning = loading || refreshing,
                                spinAngle = spinAngle,
                                onRefresh = { localRefresh++ },
                            )
                        }
                    }

                    // 标语 + 主按钮
                    item(key = "hero") {
                        Reveal(index = 1) {
                            HeroSection(
                                loggedIn = loggedIn,
                                onCreate = onCreate,
                                onOpenProfile = onOpenProfile,
                                onOpenAuth = onOpenAuth,
                            )
                        }
                    }

                    // 2×2 大数字统计
                    item(key = "stats") {
                        Reveal(index = 2) {
                            StatGrid(
                                rows = listOf(
                                    listOf("帖子总数" to stats.posts, "注册用户" to stats.users),
                                    listOf("评论总数" to stats.comments, "今日活跃" to stats.todayActive),
                                ),
                                loading = statsLoading,
                            )
                        }
                    }

                    // 18+ 分区提示 / 公告
                    if (tab == 1) {
                        item(key = "adult_banner") {
                            AdultZoneBanner(onExit = { tab = 0 })
                        }
                    } else if (announcement.isNotBlank() || canEditAnnouncement) {
                        item(key = "announce") {
                            Reveal(index = 3) {
                                AnnouncementBanner(
                                    text = announcement.ifBlank { "还没有公告，点击这里写一条。" },
                                    editable = canEditAnnouncement,
                                    onClick = {
                                        if (!canEditAnnouncement) return@AnnouncementBanner
                                        annDraft = announcement
                                        annError = null
                                        showAnnEdit = true
                                    },
                                )
                            }
                        }
                    }

                    // 胶囊搜索框（Miuix TextField）
                    item(key = "search") {
                        HomeSearchField(
                            value = queryInput,
                            onValueChange = { v ->
                                if (v.length <= 40) {
                                    queryInput = v
                                    if (v.isEmpty() && query.isNotEmpty()) {
                                        query = ""
                                        searchTick++
                                    }
                                }
                            },
                            onSubmit = { submitSearch() },
                            onClear = { clearSearch() },
                        )
                    }

                    // 排序：Miuix TabRow + 篇数
                    item(key = "sort") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.weight(1f)) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(50),
                                    color = cs.secondaryVariant,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        SORT_KEYS.forEachIndexed { i, key ->
                                            val selected = !recommend && SORT_KEYS.indexOf(sort) == i
                                            val icon = when (key) {
                                                "latest" -> MiuixIcons.Timer
                                                "hot" -> MiuixIcons.FavoritesFill
                                                else -> MiuixIcons.Messages
                                            }
                                            Surface(
                                                onClick = { recommend = false; sort = key },
                                                modifier = Modifier.weight(1f).height(34.dp),
                                                shape = RoundedCornerShape(50),
                                                color = if (selected) cs.tertiaryContainer else Color.Transparent,
                                                contentColor = if (selected) cs.primary else cs.onSurfaceVariantSummary,
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxSize(),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(icon, null, tint = if (selected) cs.primary else cs.onSurfaceVariantSummary, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = SORT_LABELS[i],
                                                        color = if (selected) cs.primary else cs.onSurfaceVariantSummary,
                                                        fontSize = 13.sp,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "共 ${posts.size} 篇",
                                color = cs.onSurfaceVariantSummary,
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        }
                    }

                    // 标签胶囊行（18+ 分区入口第一个，其余标签排在后面）
                    item(key = "tags") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                        ) {
                            item(key = "all") {
                                TagChip(
                                    text = "全部",
                                    selected = activeTag.isNullOrEmpty() && tab == 0 && !recommend,
                                    onClick = {
                                        recommend = false
                                        if (tab != 0) tab = 0
                                        if (!activeTag.isNullOrEmpty()) onClearTag()
                                    },
                                )
                            }
                            item(key = "adult") {
                                AdultZoneChip(
                                    selected = tab == 1,
                                    onClick = { if (tab == 1) tab = 0 else requestAdultZone() },
                                )
                            }
                            item(key = "recommend") {
                                RecommendChip(
                                    selected = recommend,
                                    onClick = {
                                        if (recommend) {
                                            recommend = false
                                        } else {
                                            recommend = true
                                            if (tab != 0) tab = 0
                                            if (!activeTag.isNullOrEmpty()) onClearTag()
                                        }
                                    },
                                )
                            }
                            items(tags.take(24), key = { it.id }) { tag ->
                                val selected = activeTag.equals(tag.name, ignoreCase = true)
                                TagChip(
                                    text = if (tag.postCount > 0) "#${tag.name} ${tag.postCount}" else "#${tag.name}",
                                    selected = selected,
                                    onClick = {
                                        recommend = false
                                        if (selected) onClearTag() else onOpenTag(tag.name)
                                    },
                                )
                            }
                        }
                    }

                    // 当前生效的筛选条件
                    if (filtering) {
                        item(key = "active_filters") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!activeTag.isNullOrEmpty()) {
                                    ActiveFilterChip(text = "标签 #$activeTag") { onClearTag() }
                                }
                                if (query.isNotEmpty()) {
                                    ActiveFilterChip(text = "搜索「$query」") { clearSearch() }
                                }
                            }
                        }
                    }

                    val showSkeleton = loading && (loadedKey != feedKey || posts.isEmpty())
                    when {
                        showSkeleton -> items(3, key = { "sk_$it" }) { PostSkeleton() }
                        error != null -> item(key = "error") {
                            ErrorBox(message = error ?: "加载失败", onRetry = { localRefresh++ })
                        }
                        posts.isEmpty() -> item(key = "empty") {
                            EmptyState(
                                icon = if (filtering) MiuixIcons.Search else MiuixIcons.Messages,
                                title = "空空如也",
                                subtitle = when {
                                    filtering -> "没有符合筛选的帖子，换个关键词或标签试试"
                                    recommend -> "暂时没有可推荐的帖子，先随便逛逛吧"
                                    tab == 1 -> "18+ 分区还没有帖子，来发第一帖吧"
                                    else -> "还没有帖子，来发第一帖吧"
                                },
                            )
                        }
                        else -> itemsIndexed(posts, key = { _, p -> p.id }) { index, post ->
                            PostCard(
                                post = post,
                                onClick = { onOpenPost(post.id) },
                                onOpenUser = onOpenUser,
                                onOpenTag = onOpenTag,
                                modifier = Modifier.animateItem(),
                                appearDelayMs = (index.coerceAtMost(7)) * 36,
                            )
                        }
                    }
                }
            }

            AgeGateDialog(
                show = showAgeGate,
                onDismiss = { showAgeGate = false },
                onConfirm = {
                    showAgeGate = false
                    app.confirmAdult()
                    tab = 1
                },
            )

            // 修改公告（仅论坛制作者）
            OverlayDialog(
                show = showAnnEdit,
                title = "修改公告",
                summary = "公告会显示在首页顶部，保存后所有访客都能看到。",
                onDismissRequest = { if (!annSaving) showAnnEdit = false },
            ) {
                Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                    TextField(
                        value = annDraft,
                        onValueChange = {
                            if (it.length <= announcementMax) {
                                annDraft = it
                                annError = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "公告内容（最多 $announcementMax 字）",
                        useLabelAsPlaceholder = true,
                        minLines = 2,
                        maxLines = 4,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${annDraft.length} / $announcementMax",
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                    if (annError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(text = annError ?: "", color = cs.error, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextButton(
                            text = "取消",
                            onClick = { if (!annSaving) showAnnEdit = false },
                            enabled = !annSaving,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColors(
                                color = cs.secondaryContainer,
                                textColor = cs.onSurface,
                            ),
                        )
                        Button(
                            onClick = { saveAnnouncement() },
                            enabled = !annSaving,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            if (annSaving) {
                                CircularProgressIndicator(
                                    size = 16.dp,
                                    strokeWidth = 2.dp,
                                    colors = ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = cs.onPrimary),
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (annSaving) "保存中…" else "保存", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            OverlayDialog(
                show = showLoginGate,
                title = "18+ 分区仅登录用户可见",
                summary = "游客无法查看 18+ 分区。请先登录或注册账号后再进入。",
                onDismissRequest = { showLoginGate = false },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        text = "取消",
                        onClick = { showLoginGate = false },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColors(color = cs.secondaryContainer, textColor = cs.onSurface),
                    )
                    Button(
                        onClick = { showLoginGate = false; onOpenAuth() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) { Text("去登录") }
                }
            }
        }
    }
}

// ── 顶部品牌行 ──────────────────────────────────────────────────────

@Composable
private fun HomeHeader(
    spinning: Boolean,
    spinAngle: Float,
    onRefresh: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.tertiaryContainer,
            contentColor = cs.primary,
        ) {
            Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher),
                    contentDescription = "浑水摸鱼论坛",
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "浑水摸鱼论坛",
            color = cs.onSurface,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = MiuixIcons.Refresh,
                contentDescription = "刷新",
                tint = cs.onSurface,
                modifier = Modifier.graphicsLayer { rotationZ = if (spinning) spinAngle else 0f },
            )
        }
    }
}

// ── 标语与主按钮 ────────────────────────────────────────────────────

@Composable
private fun HeroSection(
    loggedIn: Boolean,
    onCreate: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAuth: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
        Surface(
            shape = RoundedCornerShape(50),
            color = cs.tertiaryContainer,
            contentColor = cs.primary,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(MiuixIcons.Community, null, tint = cs.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "全自由社区平台",
                    color = cs.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = cs.onSurface)) { append("发现 · 分享 · ") }
                withStyle(SpanStyle(color = cs.primary)) { append("讨论") }
            },
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 36.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "在这里聊天，想说什么就说什么。",
            color = cs.onSurfaceVariantSummary,
            fontSize = 13.5.sp,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 主操作：实心蓝胶囊
            Button(
                onClick = onCreate,
                modifier = Modifier.weight(1.25f).height(46.dp),
                cornerRadius = 23.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
                insideMargin = PaddingValues(0.dp),
            ) {
                Icon(MiuixIcons.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("发布帖子", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            // 次操作：白底蓝字胶囊
            Button(
                onClick = { if (loggedIn) onOpenProfile() else onOpenAuth() },
                modifier = Modifier.weight(1f).height(46.dp),
                cornerRadius = 23.dp,
                colors = ButtonDefaults.buttonColors(color = cs.surfaceContainer, contentColor = cs.primary),
                insideMargin = PaddingValues(0.dp),
            ) {
                Icon(MiuixIcons.Community, null, tint = cs.primary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (loggedIn) "我的" else "登录 / 注册",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

// ── 公告 / 18+ 提示 ─────────────────────────────────────────────────

@Composable
private fun AnnouncementBanner(
    text: String,
    editable: Boolean,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = editable,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = cs.tertiaryContainer,
        contentColor = cs.primary,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(cs.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MiuixIcons.Promotions, null, tint = cs.onPrimary, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "公告", color = cs.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    if (editable) {
                        Spacer(Modifier.width(6.dp))
                        Text(text = "点击修改", color = cs.primary.copy(alpha = 0.65f), fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(2.dp))
                MarkdownText(
                    text = text,
                    color = cs.onSurface,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp,
                    maxLines = 2,
                )
            }
            if (editable) {
                Spacer(Modifier.width(8.dp))
                Icon(MiuixIcons.Edit, null, tint = cs.primary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun AdultZoneBanner(onExit: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = cs.errorContainer,
        contentColor = cs.error,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(cs.error),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MiuixIcons.Lock, null, tint = cs.onError, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(text = "18+ 分区", color = cs.error, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "仅限已满 18 岁的登录用户浏览",
                    color = cs.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                text = "返回综合",
                onClick = onExit,
                colors = ButtonDefaults.textButtonColors(color = Color.Transparent, textColor = cs.error),
                insideMargin = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}

// ── 搜索框（Miuix TextField）────────────────────────────────────────

@Composable
private fun HomeSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = androidx.compose.ui.unit.DpSize(16.dp, 13.dp),
        colors = TextFieldDefaults.textFieldColors(
            backgroundColor = cs.surfaceContainer,
            labelColor = cs.onSurfaceVariantSummary,
            borderColor = cs.primary,
        ),
        cornerRadius = 24.dp,
        label = "搜索帖子标题、内容…",
        useLabelAsPlaceholder = true,
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = MiuixIcons.Search,
                contentDescription = null,
                tint = cs.onSurfaceVariantSummary,
                modifier = Modifier.size(18.dp),
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(onClick = onClear, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = MiuixIcons.Close,
                        contentDescription = "清空搜索",
                        tint = cs.onSurfaceVariantSummary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
    )
}

// ── 标签 / 筛选胶囊（Miuix Surface）─────────────────────────────────

@Composable
private fun TagChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.surfaceContainer,
        animationSpec = tween(200),
        label = "tagBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) cs.onPrimary else cs.onSurface,
        animationSpec = tween(200),
        label = "tagFg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) Color.Transparent else cs.outline,
        animationSpec = tween(200),
        label = "tagBorder",
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg,
        border = BorderStroke(1.dp, border),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                color = fg,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun RecommendChip(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val orange = Color(0xFFFF8A00)
    val bg by animateColorAsState(
        targetValue = if (selected) orange else cs.surfaceContainer,
        animationSpec = tween(200),
        label = "recChipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else orange,
        animationSpec = tween(200),
        label = "recChipFg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) Color.Transparent else orange.copy(alpha = 0.5f),
        animationSpec = tween(200),
        label = "recChipBorder",
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg,
        border = BorderStroke(1.dp, border),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "推荐",
                color = fg,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AdultZoneChip(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) cs.error else cs.surfaceContainer,
        animationSpec = tween(200),
        label = "adultChipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) cs.onError else cs.error,
        animationSpec = tween(200),
        label = "adultChipFg",
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg,
        border = BorderStroke(1.dp, if (selected) Color.Transparent else cs.error.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(MiuixIcons.Lock, null, tint = fg, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(text = "18+ 禁区", color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun ActiveFilterChip(
    text: String,
    onRemove: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    Surface(
        onClick = onRemove,
        shape = RoundedCornerShape(50),
        color = cs.tertiaryContainer,
        contentColor = cs.primary,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                color = cs.primary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp),
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = MiuixIcons.Close,
                contentDescription = "移除筛选",
                tint = cs.primary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
