package org.forumidea.free.ui.screen

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.forumidea.free.data.Announcement
import org.forumidea.free.data.Api
import org.forumidea.free.data.ApiException
import org.forumidea.free.data.AppState
import org.forumidea.free.data.Attachment
import org.forumidea.free.data.ChatMessage
import org.forumidea.free.data.ConversationSummary
import org.forumidea.free.data.NotificationItem
import org.forumidea.free.data.PersonItem
import org.forumidea.free.data.Sticker
import org.forumidea.free.data.User
import org.forumidea.free.ui.component.AudioPlayerCard
import org.forumidea.free.ui.component.ConfirmDialog
import org.forumidea.free.ui.component.CreatorBadge
import org.forumidea.free.ui.component.DataUrlImage
import org.forumidea.free.ui.component.EmptyState
import org.forumidea.free.ui.component.ErrorBox
import org.forumidea.free.ui.component.ForumAvatar
import org.forumidea.free.ui.component.ImageViewer
import org.forumidea.free.ui.component.LoadingBox
import org.forumidea.free.ui.component.MarkdownText
import org.forumidea.free.ui.component.MentionBlue
import org.forumidea.free.ui.component.MentionBlueOnPrimary
import org.forumidea.free.ui.component.MentionCandidateList
import org.forumidea.free.ui.component.Reveal
import org.forumidea.free.ui.component.applyMentionAt
import org.forumidea.free.ui.component.filterMentionCandidates
import org.forumidea.free.ui.component.pressScale
import org.forumidea.free.ui.component.trailingMentionQuery
import org.forumidea.free.ui.component.MentionText
import org.forumidea.free.util.AudioRecorder
import org.forumidea.free.util.RECORD_MAX_SECONDS
import org.forumidea.free.util.audioAttachmentFromFile
import org.forumidea.free.util.compressAvatar
import org.forumidea.free.util.compressImageAttachment
import org.forumidea.free.util.compressSticker
import org.forumidea.free.util.formatDate
import org.forumidea.free.util.formatSize
import org.forumidea.free.util.readFileAsDataUrl
import org.forumidea.free.util.saveDataToDownloads
import org.forumidea.free.util.timeAgo
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.icon.extended.ContactsCircle
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.File
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.Messages
import top.yukonga.miuix.kmp.icon.extended.MicSlash
import top.yukonga.miuix.kmp.icon.extended.Pin
import top.yukonga.miuix.kmp.icon.extended.Unpin
import top.yukonga.miuix.kmp.icon.extended.VolumeOff
import top.yukonga.miuix.kmp.icon.extended.Mic
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.icon.extended.Promotions
import top.yukonga.miuix.kmp.icon.extended.RemoveContact
import top.yukonga.miuix.kmp.icon.extended.Rename
import top.yukonga.miuix.kmp.icon.extended.Reply
import top.yukonga.miuix.kmp.icon.extended.ReplyAll
import top.yukonga.miuix.kmp.icon.extended.Report
import top.yukonga.miuix.kmp.icon.extended.SelectAll
import top.yukonga.miuix.kmp.icon.extended.Send
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.icon.extended.Undo
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

// ── 小图标：表情（Canvas 画的笑脸，风格跟随系统线条图标）─────────────────

@Composable
fun StickerGlyph(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier) {
        val w = size.minDimension
        val c = Offset(size.width / 2f, size.height / 2f)
        val sw = w * 0.085f
        drawCircle(color = tint, radius = w * 0.46f, center = c, style = Stroke(width = sw))
        drawCircle(color = tint, radius = w * 0.048f, center = Offset(c.x - w * 0.15f, c.y - w * 0.08f))
        drawCircle(color = tint, radius = w * 0.048f, center = Offset(c.x + w * 0.15f, c.y - w * 0.08f))
        drawArc(
            color = tint,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(c.x - w * 0.20f, c.y - w * 0.01f),
            size = Size(w * 0.40f, w * 0.30f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
    }
}

// ── 表情包管理 / 选择弹窗 ─────────────────────────────────────────────

@Composable
fun StickerManagerDialog(
    app: AppState,
    show: Boolean,
    onDismiss: () -> Unit,
    onPick: ((Sticker) -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val cs = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<Sticker>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(show, reload) {
        if (!show) return@LaunchedEffect
        loading = list.isEmpty()
        runCatching { Api.stickers() }.onSuccess { list = it }.onFailure { Toast.makeText(ctx, it.message ?: "加载失败", Toast.LENGTH_SHORT).show() }
        loading = false
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val url = withContext(Dispatchers.IO) { compressSticker(ctx, uri) }
            if (url == null) {
                Toast.makeText(ctx, "表情处理失败或过大", Toast.LENGTH_SHORT).show()
            } else {
                runCatching { Api.addSticker("表情", url) }.onSuccess { reload++ }
                    .onFailure { Toast.makeText(ctx, it.message ?: "添加失败", Toast.LENGTH_SHORT).show() }
            }
            busy = false
        }
    }

    OverlayBottomSheet(
        show = show,
        title = if (onPick != null) "选择表情" else "表情包",
        endAction = {
            IconButton(onClick = { if (!busy) picker.launch("image/*") }, enabled = !busy) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(MiuixIcons.AddCircle, "添加表情", tint = cs.primary)
                }
            }
        },
        onDismissRequest = { if (!busy) onDismiss() },
        backgroundColor = cs.surface,
    ) {
        Box(Modifier.fillMaxWidth().height(380.dp)) {
            when {
                loading -> LoadingBox(Modifier.fillMaxSize())
                list.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    StickerGlyph(Modifier.size(38.dp), cs.onSurfaceVariantSummary.copy(alpha = 0.45f))
                    Spacer(Modifier.height(8.dp))
                    Text("还没有表情", color = cs.onSurfaceVariantSummary, fontSize = 13.sp)
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    gridItems(list, key = { it.id }) { st ->
                        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                            DataUrlImage(
                                dataUrl = st.data,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .then(if (onPick != null) Modifier.clickable { onPick(st) } else Modifier),
                                cornerRadius = 14.dp,
                                contentScale = ContentScale.Fit,
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .clickable {
                                        scope.launch {
                                            runCatching { Api.deleteSticker(st.id) }
                                                .onSuccess { list = list.filter { it.id != st.id } }
                                                .onFailure { Toast.makeText(ctx, it.message ?: "删除失败", Toast.LENGTH_SHORT).show() }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(MiuixIcons.Close, "删除表情", tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 消息页（会话 / 通知 / 公告）────────────────────────────────────────

@Composable
fun MessagesScreen(
    app: AppState,
    onOpenChat: (String) -> Unit,
    onOpenGroupEdit: (String) -> Unit = {},
    onOpenPost: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenCreator: () -> Unit,
    onOpenAuth: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var convs by remember { mutableStateOf<List<ConversationSummary>>(emptyList()) }
    var notifs by remember { mutableStateOf<List<NotificationItem>>(emptyList()) }
    var announcements by remember { mutableStateOf<List<Announcement>>(emptyList()) }
    var showStickers by remember { mutableStateOf(false) }
    var showNewGroup by remember { mutableStateOf(false) }
    var gName by remember { mutableStateOf("") }
    var gBio by remember { mutableStateOf("") }
    var gAvatar by remember { mutableStateOf("") }
    var gBusy by remember { mutableStateOf(false) }
    var convMenu by remember { mutableStateOf<ConversationSummary?>(null) }
    var convMenuAnchor by remember { mutableStateOf(Rect.Zero) }
    val loggedIn = app.me != null

    LaunchedEffect(loggedIn, reload, app.refreshTick) {
        loading = convs.isEmpty() && notifs.isEmpty() && announcements.isEmpty()
        error = null
        try {
            announcements = Api.announcements()
            if (loggedIn) {
                convs = Api.conversations().second
                notifs = Api.notifications().second
            } else {
                convs = emptyList()
                notifs = emptyList()
            }
        } catch (e: ApiException) {
            if (e.status == 401) app.sessionExpired() else error = e.message ?: "加载失败"
        } catch (e: Exception) {
            error = "加载失败：${e.message ?: "未知错误"}"
        }
        loading = false
    }

    LaunchedEffect(tab, notifs) {
        if (tab == 1) {
            val unreadIds = notifs.filter { !it.read }.map { it.id }
            if (unreadIds.isNotEmpty()) {
                notifs = notifs.map { if (it.read) it else it.copy(read = true) }
                runCatching { Api.markNotificationsRead(unreadIds) }.onSuccess { app.bumpRefresh() }
            }
        }
    }

    val gAvatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            gBusy = true
            val res = withContext(Dispatchers.IO) { runCatching { compressAvatar(ctx, uri) }.getOrNull() }
            if (res != null) gAvatar = res else Toast.makeText(ctx, "头像处理失败", Toast.LENGTH_SHORT).show()
            gBusy = false
        }
    }

    fun openNewGroup() {
        gName = ""
        gBio = ""
        gAvatar = ""
        showNewGroup = true
    }

    fun togglePinConv(c: ConversationSummary) {
        convMenu = null
        scope.launch {
            runCatching { Api.togglePinConversation(c.id) }
                .onSuccess { reload++ }
                .onFailure { Toast.makeText(ctx, it.message ?: "操作失败", Toast.LENGTH_SHORT).show() }
        }
    }

    fun deleteConv(c: ConversationSummary) {
        convMenu = null
        scope.launch {
            try {
                Api.deleteConversation(c.id)
                convs = convs.filter { it.id != c.id }
                app.bumpRefresh()
                Toast.makeText(ctx, "已删除会话", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(ctx, e.message ?: "删除失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = "消息",
                largeTitle = "消息",
                scrollBehavior = scrollBehavior,
                actions = {
                    if (loggedIn) {
                        IconButton(onClick = { openNewGroup() }) { Icon(MiuixIcons.AddCircle, "新建群聊", tint = cs.onSurface) }
                        IconButton(onClick = { showStickers = true }) { StickerGlyph(Modifier.size(22.dp), cs.onSurface) }
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).overScrollVertical(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "tabs") {
                MessageTabBar(
                    tab = tab,
                    onSelect = { tab = it },
                    convUnread = loggedIn && convs.any { it.unread > 0 },
                    notifUnread = loggedIn && notifs.any { !it.read },
                )
            }

            if (loading) {
                item(key = "loading") { LoadingBox() }
            } else if (error != null) {
                item(key = "error") { ErrorBox(error ?: "加载失败", onRetry = { reload++ }) }
            } else when (tab) {
                0 -> {
                    if (!loggedIn) {
                        item(key = "guest") {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                EmptyState(icon = MiuixIcons.Messages, title = "登录后查看消息")
                                Button(onClick = onOpenAuth, colors = ButtonDefaults.buttonColorsPrimary()) { Text("登录") }
                            }
                        }
                    } else if (convs.isEmpty()) {
                        item(key = "conv_empty") {
                            EmptyState(icon = MiuixIcons.Messages, title = "还没有消息")
                        }
                    } else {
                        item(key = "conv_list") {
                            Card(
                                modifier = Modifier.fillMaxWidth().animateContentSize(),
                                cornerRadius = 24.dp,
                                insideMargin = PaddingValues(0.dp),
                                colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    convs.forEachIndexed { i, c ->
                                        key(c.id) {
                                            Reveal(index = i) {
                                                ConversationRow(
                                                    c = c,
                                                    onClick = { onOpenChat(c.id) },
                                                    onLongPress = { rect ->
                                                        convMenu = c
                                                        convMenuAnchor = rect
                                                    },
                                                )
                                            }
                                        }
                                        if (i != convs.lastIndex) RowDivider(start = 76.dp)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (!loggedIn) {
                        item(key = "guest_n") { EmptyState(icon = MiuixIcons.Messages, title = "登录后查看通知") }
                    } else if (notifs.isEmpty()) {
                        item(key = "notif_empty") { EmptyState(icon = MiuixIcons.Messages, title = "暂无通知") }
                    } else {
                        item(key = "notif_list") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 24.dp,
                                insideMargin = PaddingValues(0.dp),
                                colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    notifs.forEachIndexed { i, n ->
                                        Reveal(index = i) {
                                        NotificationRow(n = n) {
                                            if (!n.read) {
                                                notifs = notifs.map { if (it.id == n.id) it.copy(read = true) else it }
                                                scope.launch { runCatching { Api.markNotificationsRead(listOf(n.id)) }.onSuccess { app.bumpRefresh() } }
                                            }
                                            when (n.linkType) {
                                                "post" -> if (n.linkId.isNotBlank()) onOpenPost(n.linkId)
                                                "user" -> if (n.linkId.isNotBlank()) onOpenUser(n.linkId)
                                                "group" -> if (n.linkId.isNotBlank()) onOpenChat(n.linkId)
                                                "group_join" -> if (n.linkId.isNotBlank()) onOpenGroupEdit(n.linkId)
                                                "chat" -> if (n.linkId.isNotBlank()) onOpenChat(n.linkId)
                                                "admin" -> onOpenCreator()
                                                else -> if (n.actorUuid.isNotBlank()) onOpenUser(n.actorUuid)
                                            }
                                        }
                                        }
                                        if (i != notifs.lastIndex) RowDivider(start = 72.dp)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (announcements.isEmpty()) {
                        item(key = "ann_empty") { EmptyState(icon = MiuixIcons.Promotions, title = "暂无公告") }
                    } else {
                        item(key = "ann_list") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 24.dp,
                                insideMargin = PaddingValues(0.dp),
                                colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    announcements.forEachIndexed { i, a ->
                                        Reveal(index = i) { AnnouncementRow(a = a) }
                                        if (i != announcements.lastIndex) RowDivider(start = 68.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    StickerManagerDialog(app = app, show = showStickers, onDismiss = { showStickers = false })

    convMenu?.let { c ->
        ConversationMenuPopup(
            anchor = convMenuAnchor,
            pinned = c.pinned,
            onDismiss = { convMenu = null },
            onTogglePin = { togglePinConv(c) },
            onDelete = { deleteConv(c) },
        )
    }

    if (showNewGroup) {
        OverlayDialog(
            show = true,
            title = "新建群聊",
            onDismissRequest = { if (!gBusy) showNewGroup = false },
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(4.dp)) {
                    Box(
                        modifier = Modifier.clip(CircleShape).clickable(enabled = !gBusy) { gAvatarPicker.launch("image/*") },
                    ) {
                        ForumAvatar(avatar = gAvatar, name = gName.ifBlank { "群" }, size = 68.dp)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 2.dp, y = 2.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(cs.primary)
                            .border(2.dp, cs.surface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (gBusy) CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp)
                        else Icon(MiuixIcons.Add, "更换群头像", tint = cs.onPrimary, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                TextField(value = gName, onValueChange = { if (it.length <= 30) gName = it }, modifier = Modifier.fillMaxWidth(), label = "群名称", useLabelAsPlaceholder = true, singleLine = true)
                Spacer(Modifier.height(10.dp))
                TextField(value = gBio, onValueChange = { if (it.length <= 200) gBio = it }, modifier = Modifier.fillMaxWidth(), label = "群简介（选填）", useLabelAsPlaceholder = true, minLines = 2, maxLines = 4)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (gBusy) return@Button
                        val n = gName.trim()
                        if (n.isEmpty()) {
                            Toast.makeText(ctx, "请填写群名称", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        gBusy = true
                        scope.launch {
                            try {
                                val c = Api.createGroup(n, gBio.trim(), gAvatar)
                                showNewGroup = false
                                reload++
                                onOpenChat(c.id)
                            } catch (e: Exception) {
                                Toast.makeText(ctx, e.message ?: "创建失败", Toast.LENGTH_SHORT).show()
                            }
                            gBusy = false
                        }
                    },
                    enabled = !gBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    if (gBusy) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(MiuixIcons.Add, null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (gBusy) "创建中…" else "创建")
                }
            }
        }
    }
}

@Composable
private fun MessageTabBar(tab: Int, onSelect: (Int) -> Unit, convUnread: Boolean, notifUnread: Boolean) {
    val cs = MiuixTheme.colorScheme
    val items = listOf(Triple("消息", 0, convUnread), Triple("通知", 1, notifUnread), Triple("公告", 2, false))
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        items.forEach { (label, idx, dot) ->
            val selected = tab == idx
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        color = if (selected) cs.onSurface else cs.onSurfaceVariantSummary,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                    if (dot) {
                        Spacer(Modifier.width(5.dp))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(cs.error))
                    }
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .width(18.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (selected) cs.primary else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun RowDivider(start: Dp = 0.dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = start, end = 14.dp)
            .height(0.5.dp)
            .background(MiuixTheme.colorScheme.dividerLine),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(c: ConversationSummary, onClick: () -> Unit, onLongPress: (Rect) -> Unit = {}) {
    val cs = MiuixTheme.colorScheme
    val displayName = c.name.ifBlank { c.peer?.name ?: if (c.isGroup) "群聊" else "用户" }
    var rowRect by remember { mutableStateOf(Rect.Zero) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowRect = it.boundsInRoot() }
            .pressScale(0.985f)
            .combinedClickable(onClick = onClick, onLongClick = { onLongPress(rowRect) })
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            ForumAvatar(avatar = c.avatar.ifBlank { c.peer?.avatar.orEmpty() }, name = displayName, size = 50.dp)
            if (c.isGroup) {
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape).background(cs.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MiuixIcons.Contacts, null, tint = cs.onPrimary, modifier = Modifier.size(10.dp))
                }
            }
            if (c.unread > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-5).dp)
                        .heightIn(min = 18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(cs.error)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (c.unread > 99) "99+" else "${c.unread}", color = cs.onError, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = displayName,
                    color = cs.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (c.pinned) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier.heightIn(min = 16.dp).clip(RoundedCornerShape(8.dp)).background(cs.tertiaryContainer).padding(horizontal = 5.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("置顶", color = cs.primary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold) }
                }
                if (c.lastTime > 0) {
                    Spacer(Modifier.width(8.dp))
                    Text(timeAgo(c.lastTime), color = cs.onSurfaceVariantSummary, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = c.lastPreview.ifBlank { "暂无消息" },
                color = cs.onSurfaceVariantSummary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun NotificationRow(n: NotificationItem, onClick: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().pressScale(0.985f).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.padding(top = 2.dp)) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(cs.tertiaryContainer), contentAlignment = Alignment.Center) {
                val icon: ImageVector = when (n.type) {
                    "follow" -> MiuixIcons.Contacts
                    "favorite" -> if (n.read) MiuixIcons.Favorites else MiuixIcons.FavoritesFill
                    "comment" -> MiuixIcons.Reply
                    "relay" -> MiuixIcons.ReplyAll
                    "group" -> MiuixIcons.ContactsCircle
                    "admin" -> MiuixIcons.Report
                    "mention" -> MiuixIcons.Messages
                    "system" -> MiuixIcons.Info
                    else -> MiuixIcons.Messages
                }
                Icon(icon, null, tint = cs.primary, modifier = Modifier.size(18.dp))
            }
            if (!n.read) {
                Box(Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(cs.error))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = n.title.ifBlank { "通知" },
                    color = cs.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(timeAgo(n.createdAt), color = cs.onSurfaceVariantSummary, fontSize = 11.sp)
            }
            if (n.body.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(n.body, color = cs.onSurfaceSecondary, fontSize = 13.sp, lineHeight = 19.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AnnouncementRow(a: Announcement) {
    val cs = MiuixTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 1.dp).size(30.dp).clip(CircleShape).background(cs.tertiaryContainer), contentAlignment = Alignment.Center) {
            Icon(MiuixIcons.Promotions, null, tint = cs.primary, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            MarkdownText(text = a.content, color = cs.onSurface, fontSize = 14.sp, lineHeight = 21.sp)
            Spacer(Modifier.height(4.dp))
            Text(formatDate(a.createdAt), color = cs.onSurfaceVariantSummary, fontSize = 11.sp)
        }
    }
}

// ── 彩蛋：私信「圣诞快乐」触发飘落 Emoji ──────────────────────────────

private object XmasEffectSeen {
    private val shown = HashSet<String>()
    fun mark(id: String): Boolean = shown.add(id)
}

private data class XmasDrop(
    val emoji: String,
    val x: Float,
    val delayMs: Int,
    val durationMs: Int,
    val sizeSp: Int,
    val drift: Float,
    val spin: Float,
    val startY: Float,
)

@Composable
private fun XmasEmojiRain(onFinished: () -> Unit) {
    val drops = remember {
        val pool = listOf("❄️", "🎁", "🎄")
        val rnd = kotlin.random.Random(1225)
        List(60) {
            XmasDrop(
                emoji = pool[rnd.nextInt(pool.size)],
                x = rnd.nextFloat(),
                delayMs = rnd.nextInt(800),
                durationMs = 1100 + rnd.nextInt(800),
                sizeSp = 16 + rnd.nextInt(22),
                drift = (rnd.nextFloat() - 0.5f) * 140f,
                spin = (rnd.nextFloat() - 0.5f) * 320f,
                startY = -0.2f - rnd.nextFloat() * 1.3f,
            )
        }
    }
    LaunchedEffect(Unit) {
        delay(2000)
        onFinished()
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        drops.forEach { d ->
            val progress = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                progress.animateTo(1f, tween(durationMillis = d.durationMs, delayMillis = d.delayMs, easing = LinearEasing))
            }
            val p = progress.value
            Text(
                text = d.emoji,
                fontSize = d.sizeSp.sp,
                modifier = Modifier.graphicsLayer {
                    translationX = d.x * w + d.drift * p
                    translationY = (d.startY + p * 1.6f) * h
                    rotationZ = d.spin * p
                },
            )
        }
    }
}

// ── 聊天页（私信 / 群聊）──────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    app: AppState,
    convId: String,
    onBack: () -> Unit,
    onOpenGroupEdit: (String) -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val recorder = remember { AudioRecorder(ctx) }
    val myUuid = app.me?.uuid ?: ""

    var conv by remember { mutableStateOf<ConversationSummary?>(null) }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var groupMembers by remember { mutableStateOf<List<User>>(emptyList()) }
    var peerMutual by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var recElapsed by remember { mutableIntStateOf(0) }
    var showStickers by remember { mutableStateOf(false) }
    var readBumped by remember(convId) { mutableStateOf(false) }
    var showPanel by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var stickers by remember { mutableStateOf<List<Sticker>>(emptyList()) }
    var chatTab by rememberSaveable(convId) { mutableIntStateOf(0) }
    // 长按菜单 / 引用 / 多选
    var quoteMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var quoteSender by remember { mutableStateOf("") }
    var menuMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var menuAnchor by remember { mutableStateOf(Rect.Zero) }
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var actionBusy by remember { mutableStateOf(false) }
    var xmasRain by remember { mutableStateOf(false) }
    var freshIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var mentionAll by remember { mutableStateOf<List<PersonItem>>(emptyList()) }

    // 彩蛋：消息里出现「圣诞快乐」时，飘落 ❄️🎁🎄 持续 2 秒（每条消息只触发一次）
    LaunchedEffect(messages) {
        val hit = messages.firstOrNull { it.kind == "text" && !it.recalled && it.content.contains("圣诞快乐") && XmasEffectSeen.mark(it.id) }
        if (hit != null) xmasRain = true
    }

    DisposableEffect(Unit) { onDispose { recorder.cancel() } }

    LaunchedEffect(convId) {
        selecting = false
        selectedIds = emptySet()
        quoteMsg = null
        quoteSender = ""
        menuMsg = null
        menuAnchor = Rect.Zero
    }

    LaunchedEffect(convId, reload, app.refreshTick) {
        loading = conv == null
        error = null
        try {
            val d = Api.chat(convId)
            conv = d.conversation
            messages = d.messages
            peerMutual = d.peerMutual
            if (!readBumped) {
                readBumped = true
                app.bumpRefresh()
            }
        } catch (e: ApiException) {
            if (e.status == 401) app.sessionExpired()
            error = e.message ?: "加载失败"
        } catch (e: Exception) {
            error = "加载失败：${e.message ?: "未知错误"}"
        }
        loading = false
    }

    LaunchedEffect(conv?.isGroup, convId, reload) {
        if (conv?.isGroup == true) {
            runCatching { Api.groupMembers(convId) }.onSuccess { (_, list) -> groupMembers = list }
        }
    }

    LaunchedEffect(showStickers) {
        if (!showStickers) runCatching { Api.stickers() }.onSuccess { stickers = it }
    }

    LaunchedEffect(Unit) {
        runCatching { Api.people() }.onSuccess { mentionAll = it }
    }

    LaunchedEffect(messages.size, chatTab) {
        if ((conv?.isGroup != true || chatTab == 0) && messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(messages.size - 1) }
        }
    }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    fun send(kind: String, content: String, meta: JSONObject = JSONObject(), onSuccess: () -> Unit = {}) {
        if (sending) return
        sending = true
        val outMeta = JSONObject(meta.toString())
        val q = quoteMsg
        if (q != null) {
            outMeta.put("quoteId", q.id)
            outMeta.put("quoteSender", quoteSender)
            outMeta.put("quotePreview", when (q.kind) {
                "text" -> q.content
                "image" -> "[图片]"
                "sticker" -> "[表情]"
                "audio" -> "[语音]"
                "file" -> "[文件] " + q.metaName.ifBlank { "文件" }
                else -> ""
            })
        }
        scope.launch {
            try {
                val m = Api.sendMessage(convId, kind, content, outMeta)
                freshIds = freshIds + m.id
                messages = messages + m
                if (q != null) {
                    quoteMsg = null
                    quoteSender = ""
                }
                onSuccess()
            } catch (e: ApiException) {
                if (e.status == 401) app.sessionExpired()
                toast(e.message ?: "发送失败")
            } catch (e: Exception) {
                toast("发送失败")
            }
            sending = false
        }
    }

    fun startRec() {
        if (recording || sending) return
        try {
            recorder.start()
            recElapsed = 0
            recording = true
            showPanel = false
        } catch (e: Exception) {
            recorder.cancel()
            toast("无法开始录音，请检查麦克风")
        }
    }

    fun finishRecording(save: Boolean) {
        if (!recording) return
        recording = false
        if (!save) {
            recorder.cancel()
            return
        }
        val file = recorder.stop()
        if (file == null || file.length() == 0L) {
            file?.delete()
            toast("录音太短了")
            return
        }
        scope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { audioAttachmentFromFile(ctx, file, "voice_${System.currentTimeMillis()}.m4a", "audio/mp4") } }
            runCatching { file.delete() }
            res.onSuccess { a -> send("audio", a.data, JSONObject().put("name", a.name).put("mime", a.mime).put("size", a.size)) }
                .onFailure { toast(it.message ?: "录音保存失败") }
        }
    }

    LaunchedEffect(recording) {
        if (recording) {
            while (recording && recElapsed < RECORD_MAX_SECONDS) {
                delay(1000)
                recElapsed++
            }
            if (recording && recElapsed >= RECORD_MAX_SECONDS) finishRecording(true)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val att = withContext(Dispatchers.IO) { runCatching { compressImageAttachment(ctx, uri) }.getOrNull() }
            if (att == null) {
                toast("图片处理失败")
            } else {
                send("image", att.data, JSONObject().put("name", att.name).put("mime", att.mime).put("size", att.size))
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { readFileAsDataUrl(ctx, uri) } }
            res.onSuccess { pair ->
                val data = pair.first
                val name = pair.second.first
                val mime = pair.second.second
                val size = pair.second.third
                send("file", data, JSONObject().put("name", name).put("mime", mime).put("size", size))
            }.onFailure { toast(it.message ?: "文件读取失败") }
        }
    }

    val recPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRec() else toast("需要麦克风权限才能发语音")
    }

    fun beginVoice() {
        if (recording) return
        val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (ok) startRec() else recPerm.launch(Manifest.permission.RECORD_AUDIO)
    }

    val isGroup = conv?.isGroup == true
    val isChatView = !isGroup || chatTab == 0
    val memberMap = remember(groupMembers) { groupMembers.associateBy { it.uuid } }
    val memberCount = if (groupMembers.isNotEmpty()) groupMembers.size else conv?.memberCount ?: 0
    val mentionQuery = trailingMentionQuery(text)
    val mentionOpen = mentionQuery != null && !sending
    val mentionSource = remember(mentionOpen, isGroup, groupMembers, conv?.peer, mentionAll) {
        val map = LinkedHashMap<String, PersonItem>()
        if (isGroup) groupMembers.forEach { map[it.uuid] = PersonItem(it) }
        conv?.peer?.let { map[it.uuid] = PersonItem(it) }
        mentionAll.forEach { if (it.user.uuid !in map) map[it.user.uuid] = it }
        map.values.filter { it.user.uuid != myUuid && !it.user.banned }
    }
    val mentionCandidates = remember(mentionSource, mentionQuery) {
        filterMentionCandidates(mentionSource, mentionQuery).take(30)
    }

    fun senderLabel(m: ChatMessage): String = when {
        m.senderUuid == myUuid -> app.me?.name ?: "我"
        isGroup -> m.senderName.ifBlank { memberMap[m.senderUuid]?.name ?: "成员" }
        else -> m.senderName.ifBlank { conv?.peer?.name ?: "对方" }
    }

    fun previewText(m: ChatMessage): String = when (m.kind) {
        "text" -> m.content
        "image" -> "[图片]"
        "sticker" -> "[表情]"
        "audio" -> "[语音]"
        "file" -> "[文件] " + m.metaName.ifBlank { "文件" }
        else -> ""
    }

    fun toggleSelect(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun exitSelect() {
        selecting = false
        selectedIds = emptySet()
    }

    fun copyText(t: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching { cm?.setPrimaryClip(ClipData.newPlainText("message", t)) }
        toast("已复制")
    }

    fun saveFile(m: ChatMessage) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { saveDataToDownloads(ctx, m.content, m.metaName.ifBlank { "file.bin" }, m.metaMime) }
            }
            Toast.makeText(
                ctx,
                res.fold({ "已保存到 Download/ForumIdea/$it" }, { it.message ?: "保存失败" }),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun deleteOne(m: ChatMessage) {
        if (actionBusy) return
        actionBusy = true
        scope.launch {
            try {
                Api.deleteMessage(m.id)
                messages = messages.filter { it.id != m.id }
                selectedIds = selectedIds - m.id
                menuMsg = null
            } catch (e: Exception) {
                toast(e.message ?: "删除失败")
            }
            actionBusy = false
        }
    }

    fun recallOne(m: ChatMessage) {
        if (actionBusy) return
        actionBusy = true
        scope.launch {
            try {
                Api.recallMessage(m.id)
                messages = messages.map {
                    if (it.id == m.id) it.copy(
                        content = "",
                        metaName = "",
                        metaMime = "",
                        metaSize = 0,
                        metaStickerId = "",
                        metaQuoteId = "",
                        metaQuoteSender = "",
                        metaQuotePreview = "",
                        recalled = true,
                        recalledAt = System.currentTimeMillis(),
                    ) else it
                }
                menuMsg = null
            } catch (e: Exception) {
                toast(e.message ?: "撤回失败")
            }
            actionBusy = false
        }
    }

    fun addStickerFromMessage(m: ChatMessage) {
        if (actionBusy) return
        actionBusy = true
        val data = m.content
        val nm = m.metaName.ifBlank { "表情" }
        scope.launch {
            try {
                val st = Api.addSticker(nm, data)
                if (stickers.none { it.id == st.id || it.data == st.data }) stickers = listOf(st) + stickers
                toast("已添加到表情包")
            } catch (e: Exception) {
                toast(e.message ?: "添加失败")
            }
            actionBusy = false
            menuMsg = null
        }
    }

    fun deleteSelected() {
        val ids = selectedIds.toList()
        if (ids.isEmpty() || actionBusy) return
        actionBusy = true
        scope.launch {
            try {
                Api.deleteMessages(ids)
                messages = messages.filter { it.id !in selectedIds }
                exitSelect()
            } catch (e: Exception) {
                toast(e.message ?: "删除失败")
            }
            actionBusy = false
        }
    }

    fun copySelected() {
        val list = messages.filter { it.id in selectedIds }
        if (list.isEmpty()) return
        copyText(list.joinToString("\n") { senderLabel(it) + "：" + previewText(it) })
        exitSelect()
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(Modifier.fillMaxWidth().background(cs.surface).statusBarsPadding()) {
                if (selecting) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { exitSelect() }) { Icon(MiuixIcons.Close, "取消多选", tint = cs.onSurface) }
                        Text(
                            text = "已选 ${selectedIds.size} 项",
                            color = cs.onSurface,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "全选",
                            onClick = { selectedIds = messages.filter { it.kind != "system" }.map { it.id }.toSet() },
                            colors = ButtonDefaults.textButtonColors(color = Color.Transparent, textColor = cs.primary),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) }
                        if (isGroup) {
                            ForumAvatar(
                                avatar = conv?.avatar.orEmpty(),
                                name = conv?.name.orEmpty(),
                                size = 34.dp,
                                modifier = Modifier.clickable { onOpenGroupEdit(convId) },
                            )
                            Spacer(Modifier.width(8.dp))
                            Row(
                                modifier = Modifier.weight(1f).clickable { onOpenGroupEdit(convId) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = conv?.name?.ifBlank { "群聊" } ?: "群聊",
                                    color = cs.onSurface,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("($memberCount)", color = cs.onSurfaceVariantSummary, fontSize = 13.sp)
                            }
                            IconButton(onClick = { onOpenGroupEdit(convId) }) {
                                Icon(MiuixIcons.More, "群资料", tint = cs.onSurface)
                            }
                        } else {
                            val peer = conv?.peer
                            val peerName = conv?.name?.ifBlank { peer?.name ?: "私信" } ?: "私信"
                            val openPeer = { if (!peer?.uuid.isNullOrBlank()) onOpenUser(peer!!.uuid) }
                            ForumAvatar(
                                avatar = peer?.avatar.orEmpty(),
                                name = peerName,
                                size = 34.dp,
                                modifier = Modifier.clickable(enabled = !peer?.uuid.isNullOrBlank()) { openPeer() },
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f).clickable(enabled = !peer?.uuid.isNullOrBlank()) { openPeer() }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = peerName,
                                        color = cs.onSurface,
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (peer?.creator == true) {
                                        Spacer(Modifier.width(4.dp))
                                        CreatorBadge(15.dp)
                                    }
                                }
                                if (peer?.banned == true) {
                                    Text("已封禁", color = cs.error, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    if (isGroup) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ChatTabPill(MiuixIcons.Messages, "聊天", chatTab == 0) { chatTab = 0 }
                            ChatTabPill(MiuixIcons.Promotions, "公告", chatTab == 1, dot = !conv?.announcement.isNullOrBlank()) { chatTab = 1 }
                            ChatTabPill(MiuixIcons.Contacts, "成员", chatTab == 2) { chatTab = 2 }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (isChatView) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(cs.surface)
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(cs.dividerLine))
                    if (selecting) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SelectAction(MiuixIcons.Copy, "复制", enabled = selectedIds.isNotEmpty(), onClick = { copySelected() })
                            SelectAction(MiuixIcons.Delete, "删除", danger = true, enabled = selectedIds.isNotEmpty() && !actionBusy, onClick = { deleteSelected() })
                        }
                    } else {
                        if (!recording) {
                            if (!isGroup && !peerMutual) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(MiuixIcons.Lock, null, tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(11.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("未互关 · 可先发一条", color = cs.onSurfaceVariantSummary, fontSize = 10.5.sp)
                                }
                            }
                            AnimatedVisibility(
                                visible = showPanel && !sending,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    IconTile(label = "图片", onClick = {
                                        showPanel = false
                                        imagePicker.launch("image/*")
                                    }) { Icon(MiuixIcons.Photos, null, tint = cs.primary, modifier = Modifier.size(23.dp)) }
                                    IconTile(label = "文件", onClick = {
                                        showPanel = false
                                        filePicker.launch(arrayOf("*/*"))
                                    }) { Icon(MiuixIcons.File, null, tint = cs.primary, modifier = Modifier.size(23.dp)) }
                                    IconTile(label = "语音", onClick = {
                                        showPanel = false
                                        beginVoice()
                                    }) { Icon(MiuixIcons.Mic, null, tint = cs.primary, modifier = Modifier.size(23.dp)) }
                                    IconTile(label = "艾特", onClick = {
                                        showPanel = false
                                        text = text + "@"
                                    }) { Text("@", color = cs.primary, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                            AnimatedVisibility(
                                visible = mentionOpen,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                MentionCandidateList(
                                    candidates = mentionCandidates,
                                    query = mentionQuery.orEmpty(),
                                    onPick = { p -> text = applyMentionAt(text, p.user.uid) },
                                )
                            }
                            quoteMsg?.let { q ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(cs.surfaceContainer).padding(start = 10.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(MiuixIcons.Reply, null, tint = cs.primary, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "引用 ${if (isGroup) "@" else ""}$quoteSender：${previewText(q)}",
                                            color = cs.onSurfaceVariantSummary,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = { quoteMsg = null; quoteSender = "" }, modifier = Modifier.size(28.dp)) {
                                            Icon(MiuixIcons.Close, "取消引用", tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                        }
                        if (recording) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(38.dp).clip(CircleShape).background(cs.errorContainer).clickable { finishRecording(false) },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(MiuixIcons.Close, "取消录音", tint = cs.error, modifier = Modifier.size(19.dp)) }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(22.dp),
                                    color = cs.surfaceContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(cs.error))
                                        Spacer(Modifier.width(8.dp))
                                        Text("${recElapsed}s", color = cs.error, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            text = if (recElapsed >= RECORD_MAX_SECONDS - 5) "即将结束" else "录音中",
                                            color = cs.onSurfaceVariantSummary,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier.size(38.dp).clip(CircleShape).background(cs.primary).clickable { finishRecording(true) },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(MiuixIcons.Ok, "发送语音", tint = cs.onPrimary, modifier = Modifier.size(19.dp)) }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(cs.surfaceContainer)
                                        .clickable(enabled = !sending) {
                                            showPanel = !showPanel
                                            if (showPanel) showStickers = false
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (showPanel) MiuixIcons.Close else MiuixIcons.Add,
                                        contentDescription = if (showPanel) "收起" else "更多",
                                        tint = cs.onSurface,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(22.dp),
                                    color = cs.surfaceContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(start = 14.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.weight(1f).padding(vertical = 9.dp)) {
                                            if (text.isEmpty()) {
                                                Text("发消息", color = cs.onSurfaceVariantSummary, fontSize = 14.sp)
                                            }
                                            BasicTextField(
                                                value = text,
                                                onValueChange = { if (it.length <= 2000) text = it },
                                                textStyle = TextStyle(color = cs.onSurface, fontSize = 14.5.sp, lineHeight = 20.sp),
                                                cursorBrush = SolidColor(cs.primary),
                                                maxLines = 4,
                                                enabled = !sending,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(if (text.isNotBlank()) cs.primary else Color.Transparent)
                                                .clickable(enabled = !sending) {
                                                    if (text.isNotBlank()) {
                                                        val t = text.trim()
                                                        if (t.isNotEmpty()) send("text", t) { text = "" }
                                                    } else {
                                                        beginVoice()
                                                    }
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (text.isNotBlank()) {
                                                Icon(MiuixIcons.Send, "发送", tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                                            } else {
                                                Icon(MiuixIcons.Mic, "语音", tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(19.dp))
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(cs.surfaceContainer)
                                        .clickable(enabled = !sending) {
                                            showStickers = true
                                            showPanel = false
                                        },
                                    contentAlignment = Alignment.Center,
                                ) { StickerGlyph(Modifier.size(21.dp), cs.onSurface) }
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(if (isChatView) cs.surfaceContainer else cs.surface),
        ) {
            when {
                loading -> LoadingBox(Modifier.padding(top = 40.dp))
                error != null -> ErrorBox(error ?: "加载失败", onRetry = { reload++ }, modifier = Modifier.padding(top = 30.dp))
                conv == null -> Unit
                isGroup && chatTab == 1 -> GroupAnnouncementTab(
                    conv = conv!!,
                    isOwner = conv?.ownerUuid == myUuid,
                    onOpenGroupEdit = { onOpenGroupEdit(convId) },
                )
                isGroup && chatTab == 2 -> GroupMembersTab(
                    members = groupMembers,
                    ownerUuid = conv?.ownerUuid.orEmpty(),
                    onOpenUser = onOpenUser,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(messages, key = { _, m -> m.id }) { idx, m ->
                        val prev = messages.getOrNull(idx - 1)
                        val showTime = prev == null || m.createdAt - prev.createdAt > 5 * 60 * 1000
                        if (showTime && m.createdAt > 0) ChatTimeChip(m.createdAt)
                        val mine = m.senderUuid == myUuid
                        if (m.kind == "system") {
                            Box(Modifier.fillMaxWidth().padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = m.content,
                                    color = cs.onSurfaceVariantSummary,
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(cs.surface.copy(alpha = 0.75f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        } else if (m.recalled) {
                            val mineRecalled = m.senderUuid == myUuid
                            val who = when {
                                mineRecalled -> "你"
                                isGroup -> m.senderName.ifBlank { memberMap[m.senderUuid]?.name ?: "成员" }
                                else -> "对方"
                            }
                            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$who 撤回了一条消息",
                                    color = cs.onSurfaceVariantSummary,
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(cs.surface.copy(alpha = 0.75f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        } else {
                            val sameRun = prev != null && prev.kind != "system" && prev.senderUuid == m.senderUuid && !showTime
                            val avatar = when {
                                mine -> app.me?.avatar.orEmpty()
                                isGroup -> memberMap[m.senderUuid]?.avatar.orEmpty()
                                else -> conv?.peer?.avatar.orEmpty()
                            }
                            val name = when {
                                mine -> app.me?.name ?: m.senderName
                                isGroup -> m.senderName.ifBlank { memberMap[m.senderUuid]?.name ?: "成员" }
                                else -> m.senderName.ifBlank { conv?.peer?.name.orEmpty() }
                            }
                            val creator = when {
                                mine -> app.me?.creator == true
                                isGroup -> m.senderCreator || memberMap[m.senderUuid]?.creator == true
                                else -> conv?.peer?.creator == true
                            }
                            Box(Modifier.fillMaxWidth().animateItem()) {
                                MessageBubble(
                                    m = m,
                                    mine = mine,
                                    isGroup = isGroup,
                                    showAvatar = !sameRun,
                                    showName = isGroup && !sameRun,
                                    avatar = avatar,
                                    name = name,
                                    creator = creator,
                                    selecting = selecting,
                                    selected = m.id in selectedIds,
                                    animateIn = m.id in freshIds,
                                    onAnimated = { freshIds = freshIds - m.id },
                                    onTap = {
                                        if (selecting) {
                                            toggleSelect(m.id)
                                        } else {
                                            when (m.kind) {
                                                "image" -> preview = Triple(m.content, m.senderUid, true)
                                                "sticker" -> preview = Triple(m.content, m.senderUid, false)
                                                "file" -> saveFile(m)
                                                else -> {}
                                            }
                                        }
                                    },
                                    onLongPress = { rect ->
                                        if (selecting) toggleSelect(m.id) else {
                                            menuMsg = m
                                            menuAnchor = rect
                                        }
                                    },
                                    onAvatarClick = if (!selecting && isGroup && !mine) ({ onOpenUser(m.senderUuid) }) else null,
                                )
                            }
                        }
                    }
                }
            }
            preview?.let { (data, wm, allow) ->
                ImageViewer(dataUrl = data, watermark = wm, allowSave = allow) { preview = null }
            }
        }
    }
        if (xmasRain) {
            XmasEmojiRain { xmasRain = false }
        }
    }

    menuMsg?.let { m ->
        val canCopy = m.kind == "text" || m.kind == "file"
        val canRecall = m.senderUuid == myUuid && !m.recalled && m.kind != "system" &&
            System.currentTimeMillis() - m.createdAt <= 10 * 60 * 1000L
        val canAddSticker = m.kind == "sticker" && !m.recalled && m.senderUuid != myUuid &&
            stickers.none { it.data == m.content }
        MessageContextMenu(
            anchor = menuAnchor,
            canCopy = canCopy,
            canRecall = canRecall,
            canAddSticker = canAddSticker,
            busy = actionBusy,
            onDismiss = { if (!actionBusy) menuMsg = null },
            onCopy = {
                copyText(if (m.kind == "text") m.content else m.metaName.ifBlank { previewText(m) })
                menuMsg = null
            },
            onQuote = {
                quoteMsg = m
                quoteSender = senderLabel(m)
                menuMsg = null
            },
            onAddSticker = { addStickerFromMessage(m) },
            onRecall = { recallOne(m) },
            onSelect = {
                menuMsg = null
                selecting = true
                selectedIds = setOf(m.id)
            },
            onDelete = { deleteOne(m) },
        )
    }

    StickerManagerDialog(
        app = app,
        show = showStickers,
        onDismiss = { showStickers = false },
        onPick = { st ->
            showStickers = false
            send("sticker", st.data, JSONObject().put("name", st.name).put("stickerId", st.id))
        },
    )

}

@Composable
private fun SelectAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val fg = when {
        !enabled -> cs.onSurfaceVariantSummary.copy(alpha = 0.4f)
        danger -> cs.error
        else -> cs.primary
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(if (danger) cs.errorContainer else cs.tertiaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = fg, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(6.dp))
        Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MessageContextMenu(
    anchor: Rect,
    canCopy: Boolean,
    canRecall: Boolean,
    canAddSticker: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onQuote: () -> Unit,
    onAddSticker: () -> Unit,
    onRecall: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val density = LocalDensity.current
    val provider = remember(anchor, density) {
        ContextMenuPositionProvider(anchor, with(density) { 10.dp.roundToPx() })
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Row(
            modifier = Modifier
                .shadow(12.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(cs.surface)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ContextMenuItem(MiuixIcons.Copy, "复制", enabled = canCopy && !busy, onClick = onCopy)
            ContextMenuItem(MiuixIcons.Reply, "引用", enabled = !busy, onClick = onQuote)
            if (canAddSticker) ContextMenuItem(MiuixIcons.AddCircle, "添加", enabled = !busy, onClick = onAddSticker)
            if (canRecall) ContextMenuItem(MiuixIcons.Undo, "撤回", enabled = !busy, onClick = onRecall)
            ContextMenuItem(MiuixIcons.SelectAll, "多选", enabled = !busy, onClick = onSelect)
            ContextMenuItem(MiuixIcons.Delete, "删除", enabled = !busy, danger = true, onClick = onDelete)
        }
    }
}

@Composable
private fun ContextMenuItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val fg = when {
        !enabled -> cs.onSurfaceVariantSummary.copy(alpha = 0.4f)
        danger -> cs.error
        else -> cs.onSurface
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, label, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = fg, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun ConversationMenuPopup(
    anchor: Rect,
    pinned: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val density = LocalDensity.current
    val provider = remember(anchor, density) {
        ContextMenuPositionProvider(anchor, with(density) { 10.dp.roundToPx() })
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            modifier = Modifier
                .width(164.dp)
                .shadow(14.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(cs.surface)
                .padding(vertical = 6.dp),
        ) {
            MenuActionRow(
                icon = if (pinned) MiuixIcons.Unpin else MiuixIcons.Pin,
                label = if (pinned) "取消置顶" else "置顶会话",
                tint = cs.primary,
                onClick = onTogglePin,
            )
            MenuActionRow(
                icon = MiuixIcons.Delete,
                label = "删除会话",
                tint = cs.error,
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(0.97f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = if (tint == cs.error) cs.error else cs.onSurface, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

private class ContextMenuPositionProvider(
    private val bubble: Rect,
    private val gap: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val margin = gap
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        val x = (bubble.center.x - popupContentSize.width / 2f).toInt().coerceIn(margin, maxX)
        val above = bubble.top.toInt() - popupContentSize.height - gap
        val y = if (above >= gap) above else {
            val below = bubble.bottom.toInt() + gap
            val maxY = (windowSize.height - popupContentSize.height - gap).coerceAtLeast(gap)
            below.coerceIn(gap, maxY)
        }
        return IntOffset(x, y)
    }
}

@Composable
private fun SelectDot(checked: Boolean) {
    val cs = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(if (checked) cs.primary else Color.Transparent)
            .border(1.5.dp, if (checked) cs.primary else cs.onSurfaceVariantSummary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(MiuixIcons.Ok, null, tint = cs.onPrimary, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun ChatTabPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    dot: Boolean = false,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val bg = if (selected) cs.primary else cs.surfaceContainer
    val fg = if (selected) cs.onPrimary else cs.onSurfaceVariantSummary
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (dot) {
            Spacer(Modifier.width(5.dp))
            Box(Modifier.size(5.dp).clip(CircleShape).background(if (selected) cs.onPrimary else cs.primary))
        }
    }
}

@Composable
private fun ChatTimeChip(ts: Long) {
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Text(chatTimeLabel(ts), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 11.sp)
    }
}

private fun chatTimeLabel(ts: Long): String {
    if (ts <= 0) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ts }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val fmt = SimpleDateFormat(if (sameDay) "HH:mm" else "M月d日 HH:mm", Locale.getDefault())
    return fmt.format(Date(ts))
}


// 发送气泡弹出动效：按参考视频逐帧测量得到的 30fps 采样曲线（35 帧 ≈ 1133ms）。
// sx：宽度从 0.39 弹簧式放大到 1，先过冲至 1.30 再回落到 1.0；
// dx：右下角水平回摆（相对气泡宽度）；dy：右下角垂直位移（相对气泡高度），
// 气泡从下方 0.95 个自身高度处上浮，越过终点 0.44 个高度后回落。
private val BUBBLE_POP_SX = floatArrayOf(
    0.388f, 0.391f, 0.444f, 0.509f, 0.593f, 0.693f, 0.798f, 0.919f, 1.025f, 1.127f,
    1.214f, 1.270f, 1.298f, 1.295f, 1.270f, 1.230f, 1.183f, 1.130f, 1.084f, 1.040f,
    1.003f, 0.978f, 0.963f, 0.957f, 0.963f, 0.978f, 0.994f, 1.006f, 1.000f, 1.000f,
    1.006f, 1.003f, 1.006f, 1.003f, 1.000f,
)
private val BUBBLE_POP_DX = floatArrayOf(
    -0.043f, -0.047f, -0.037f, -0.022f, -0.006f, 0.016f, 0.037f, 0.062f, 0.078f, 0.090f,
    0.096f, 0.090f, 0.075f, 0.050f, 0.022f, -0.006f, -0.031f, -0.050f, -0.062f, -0.068f,
    -0.071f, -0.068f, -0.059f, -0.047f, -0.028f, -0.009f, 0.006f, 0.019f, 0.019f, 0.019f,
    0.019f, 0.012f, 0.009f, 0.003f, 0.000f,
)
private val BUBBLE_POP_DY = floatArrayOf(
    0.952f, 0.873f, 0.841f, 0.810f, 0.714f, 0.603f, 0.492f, 0.365f, 0.238f, 0.111f,
    -0.016f, -0.143f, -0.254f, -0.333f, -0.397f, -0.429f, -0.444f, -0.413f, -0.365f, -0.317f,
    -0.270f, -0.206f, -0.143f, -0.095f, -0.048f, 0.000f, 0.032f, 0.048f, 0.063f, 0.063f,
    0.048f, 0.048f, 0.032f, 0.000f, 0.000f,
)
private const val BUBBLE_POP_MS = 760
// 幅度收敛系数：整体观感更克制（过冲与位移按比例缩小）
private const val BUBBLE_POP_GAIN = 0.55f

private fun sampleBubblePop(arr: FloatArray, t: Float): Float {
    if (t <= 0f) return arr[0]
    if (t >= 1f) return arr[arr.lastIndex]
    val pos = t * arr.lastIndex
    val i = pos.toInt().coerceAtMost(arr.lastIndex - 1)
    val f = pos - i
    return arr[i] + (arr[i + 1] - arr[i]) * f
}

/** 消息气泡内的引用块：竖条 + 发送者 + 摘要；standalone 用于图片/语音等无气泡底色的消息。 */
@Composable
private fun BubbleQuoteBlock(
    mine: Boolean,
    sender: String,
    preview: String,
    standalone: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val cs = MiuixTheme.colorScheme
    val fg = if (mine) cs.onPrimary else cs.onSurface
    val bg = when {
        standalone && mine -> cs.primary
        standalone -> cs.surface
        mine -> cs.onPrimary.copy(alpha = 0.16f)
        else -> cs.surfaceContainer
    }
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Box(
            Modifier
                .width(2.5.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(if (mine) fg.copy(alpha = 0.85f) else cs.primary),
        )
        Spacer(Modifier.width(7.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = sender.ifBlank { "引用" },
                color = if (mine) fg else cs.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preview,
                color = if (mine) fg.copy(alpha = 0.82f) else cs.onSurfaceSecondary,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    m: ChatMessage,
    mine: Boolean,
    isGroup: Boolean,
    showAvatar: Boolean,
    showName: Boolean,
    avatar: String,
    name: String,
    creator: Boolean,
    selecting: Boolean,
    selected: Boolean,
    animateIn: Boolean = false,
    onAnimated: () -> Unit = {},
    onTap: () -> Unit,
    onLongPress: (Rect) -> Unit,
    onAvatarClick: (() -> Unit)?,
) {
    var bubbleRect by remember { mutableStateOf(Rect.Zero) }
    val cs = MiuixTheme.colorScheme
    val appear = remember { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(animateIn) {
        if (animateIn) {
            // 发送后的气泡弹出：自右下角弹出，宽度弹簧式放大并回摆，整体上浮越过终点后落定
            appear.animateTo(1f, tween(BUBBLE_POP_MS, easing = LinearEasing))
            onAnimated()
        }
    }
    // 四个圆角保持一致
    val shape = RoundedCornerShape(18.dp)
    val fg = if (mine) cs.onPrimary else cs.onSurface
    val bg = if (mine) cs.primary else cs.surface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { bubbleRect = it.boundsInRoot() }
            .background(
                if (selected) cs.primary.copy(alpha = 0.10f) else Color.Transparent,
                RoundedCornerShape(14.dp),
            )
            .combinedClickable(onClick = onTap, onLongClick = { onLongPress(bubbleRect) })
            .padding(vertical = 3.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!mine) {
            if (selecting) {
                SelectDot(selected)
                Spacer(Modifier.width(6.dp))
            }
            if (showAvatar) {
                ForumAvatar(
                    avatar = avatar,
                    name = name.ifBlank { "成员" },
                    size = 34.dp,
                    modifier = if (onAvatarClick != null) Modifier.clickable { onAvatarClick() } else Modifier,
                )
            } else {
                Spacer(Modifier.size(34.dp))
            }
            Spacer(Modifier.width(6.dp))
        }
        Column(
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            modifier = Modifier
                .widthIn(max = 278.dp)
                .graphicsLayer {
                    if (animateIn) {
                        val t = appear.value
                        val fade = (t / 0.55f).coerceIn(0f, 1f)
                        alpha = 1f - (1f - fade) * (1f - fade) * (1f - fade)
                        scaleX = 1f + (sampleBubblePop(BUBBLE_POP_SX, t) - 1f) * BUBBLE_POP_GAIN
                        scaleY = 1f
                        val dx = sampleBubblePop(BUBBLE_POP_DX, t) * size.width * BUBBLE_POP_GAIN
                        translationX = if (mine) dx else -dx
                        translationY = sampleBubblePop(BUBBLE_POP_DY, t) * size.height * BUBBLE_POP_GAIN
                        transformOrigin = TransformOrigin(if (mine) 1f else 0f, 1f)
                    } else {
                        alpha = 1f
                        scaleX = 1f
                        scaleY = 1f
                        translationX = 0f
                        translationY = 0f
                    }
                }
                .then(
                    // 弹出瞬间带由虚到实的模糊，随回弹衰减到 0（Android 12 以下自动忽略）
                    if (animateIn) {
                        val bt = (1f - appear.value / 0.42f).coerceIn(0f, 1f)
                        val r = 5f * bt * bt
                        Modifier.blur(r.dp, r.dp, BlurredEdgeTreatment.Unbounded)
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (showName) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name.ifBlank { "成员" },
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (creator) {
                        Spacer(Modifier.width(3.dp))
                        CreatorBadge(12.dp)
                    }
                }
                Spacer(Modifier.height(3.dp))
            }
            val hasQuote = m.metaQuoteId.isNotBlank()
            if (hasQuote && m.kind != "text" && m.kind != "file") {
                // 图片 / 表情 / 语音没有气泡底色，引用单独用气泡色块承载，保证对比度
                BubbleQuoteBlock(
                    mine = mine,
                    sender = m.metaQuoteSender,
                    preview = m.metaQuotePreview,
                    standalone = true,
                    modifier = Modifier.widthIn(max = 250.dp),
                )
                Spacer(Modifier.height(4.dp))
            }
            when (m.kind) {
                "image" -> DataUrlImage(
                    dataUrl = m.content,
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    cornerRadius = 16.dp,
                    contentScale = ContentScale.Crop,
                )
                "sticker" -> DataUrlImage(
                    dataUrl = m.content,
                    modifier = Modifier.size(116.dp),
                    cornerRadius = 12.dp,
                    contentScale = ContentScale.Fit,
                )
                "audio" -> Box(Modifier.width(232.dp)) {
                    AudioPlayerCard(
                        att = Attachment(
                            id = m.id,
                            kind = "audio",
                            name = m.metaName.ifBlank { "语音" },
                            mime = m.metaMime.ifBlank { "audio/mp4" },
                            size = m.metaSize,
                            data = m.content,
                        ),
                    )
                }
                "file" -> Column(
                    modifier = Modifier
                        .widthIn(max = 240.dp)
                        .clip(shape)
                        .background(bg)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (hasQuote) {
                        BubbleQuoteBlock(
                            mine = mine,
                            sender = m.metaQuoteSender,
                            preview = m.metaQuotePreview,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(MiuixIcons.File, null, tint = fg, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(m.metaName.ifBlank { "文件" }, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatSize(m.metaSize), color = fg.copy(alpha = 0.72f), fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
                else -> Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(bg)
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                ) {
                    Column {
                        if (hasQuote) {
                            BubbleQuoteBlock(
                                mine = mine,
                                sender = m.metaQuoteSender,
                                preview = m.metaQuotePreview,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                        MentionText(
                            text = m.content,
                            color = fg,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            mentionColor = if (mine) MentionBlueOnPrimary else MentionBlue,
                        )
                    }
                }
            }
        }
        if (mine) {
            Spacer(Modifier.width(6.dp))
            if (showAvatar) {
                ForumAvatar(avatar = avatar, name = name.ifBlank { "我" }, size = 34.dp)
            } else {
                Spacer(Modifier.size(34.dp))
            }
            if (selecting) {
                Spacer(Modifier.width(6.dp))
                SelectDot(selected)
            }
        }
    }
}

@Composable
private fun GroupAnnouncementTab(conv: ConversationSummary, isOwner: Boolean, onOpenGroupEdit: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    if (conv.announcement.isBlank()) {
        EmptyState(icon = MiuixIcons.Promotions, title = "暂无公告")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(color = cs.surface),
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(cs.tertiaryContainer), contentAlignment = Alignment.Center) {
                            Icon(MiuixIcons.Promotions, null, tint = cs.primary, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("群公告", color = cs.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = onOpenGroupEdit, modifier = Modifier.size(32.dp)) {
                            Icon(if (isOwner) MiuixIcons.Edit else MiuixIcons.Info, if (isOwner) "编辑公告" else "群资料", tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    MarkdownText(text = conv.announcement, color = cs.onSurface, fontSize = 15.sp, lineHeight = 23.sp)
                }
            }
        }
    }
}

@Composable
private fun GroupMembersTab(
    members: List<User>,
    ownerUuid: String,
    onOpenUser: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MiuixTheme.colorScheme
    if (members.isEmpty()) {
        LoadingBox(modifier.padding(top = 40.dp))
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        gridItems(members, key = { it.uuid }) { u ->
            val isOwner = u.uuid == ownerUuid
            Column(
                modifier = Modifier.pressScale(0.94f).clickable { onOpenUser(u.uuid) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ForumAvatar(
                    avatar = u.avatar,
                    name = u.name,
                    size = 48.dp,
                    modifier = if (isOwner) Modifier.border(2.dp, cs.primary, CircleShape) else Modifier,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = u.name,
                    color = if (isOwner) cs.primary else cs.onSurface,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun IconTile(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(50.dp).clip(CircleShape).background(cs.surfaceContainer), contentAlignment = Alignment.Center) {
            icon()
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = if (enabled) cs.onSurfaceVariantSummary else cs.onSurfaceVariantSummary.copy(alpha = 0.4f),
            fontSize = 11.5.sp,
        )
    }
}

// ── 群聊信息 / 资料（QQ 的成员宫格 + 资料行，抖音式图标化）────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GroupEditScreen(
    app: AppState,
    convId: String,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onOpenUser: (String) -> Unit,
    onDissolved: () -> Unit = onDone,
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = app.me

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var announcement by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf("") }
    var ownerUuid by remember { mutableStateOf("") }
    var members by remember { mutableStateOf<List<User>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var editField by remember { mutableStateOf<GroupField?>(null) }
    var pendingRemove by remember { mutableStateOf<User?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var addBusy by remember { mutableStateOf(false) }
    var addPeople by remember { mutableStateOf<List<PersonItem>>(emptyList()) }
    var addPeopleLoading by remember { mutableStateOf(false) }
    var addPeopleQuery by remember { mutableStateOf("") }
    var inviteAllBusy by remember { mutableStateOf(false) }
    var mutes by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var memberMenu by remember { mutableStateOf<User?>(null) }
    var muteTarget by remember { mutableStateOf<User?>(null) }
    var confirmDissolve by remember { mutableStateOf(false) }
    var dissolving by remember { mutableStateOf(false) }
    var viewText by remember { mutableStateOf<Pair<String, String>?>(null) }
    var mediaMode by remember { mutableIntStateOf(-1) }
    var mediaLoading by remember { mutableStateOf(false) }
    var chatMessages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var preview by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var showOnProfile by remember { mutableStateOf(false) }
    var joinApproval by remember { mutableStateOf(false) }
    var settingBusy by remember { mutableStateOf(false) }
    var joinRequests by remember { mutableStateOf<List<org.forumidea.free.data.JoinRequest>>(emptyList()) }
    var reqBusy by remember { mutableStateOf("") }

    LaunchedEffect(convId, reload) {
        loading = members.isEmpty()
        error = null
        try {
            val c = Api.conversations().second.find { it.id == convId }
            if (c != null) {
                name = c.name
                bio = c.bio
                announcement = c.announcement
                avatar = c.avatar
                ownerUuid = c.ownerUuid
                showOnProfile = c.showOnProfile
                joinApproval = c.joinApproval
            }
            val (owner, list) = Api.groupMembers(convId)
            ownerUuid = owner
            members = list
            runCatching { Api.groupMutes(convId) }.onSuccess { mutes = it }
        } catch (e: Exception) {
            error = e.message ?: "加载失败"
        }
        loading = false
    }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    val isOwner = me != null && ownerUuid == me.uuid
    val ownerName = members.firstOrNull { it.uuid == ownerUuid }?.name.orEmpty()

    LaunchedEffect(isOwner, convId, reload) {
        if (isOwner) {
            runCatching { Api.groupJoinRequests(convId) }.onSuccess { joinRequests = it }
        } else {
            joinRequests = emptyList()
        }
    }

    fun setGroupSwitch(show: Boolean? = null, approval: Boolean? = null) {
        if (settingBusy) return
        settingBusy = true
        scope.launch {
            try {
                val c = Api.updateGroup(convId, showOnProfile = show, joinApproval = approval)
                showOnProfile = c.showOnProfile
                joinApproval = c.joinApproval
            } catch (e: Exception) {
                toast(e.message ?: "保存失败")
            }
            settingBusy = false
        }
    }

    fun handleRequest(r: org.forumidea.free.data.JoinRequest, accept: Boolean) {
        if (reqBusy.isNotBlank()) return
        reqBusy = r.id
        scope.launch {
            try {
                Api.handleJoinRequest(convId, r.id, accept)
                joinRequests = joinRequests.filter { it.id != r.id }
                if (accept) reload++
            } catch (e: Exception) {
                toast(e.message ?: "操作失败")
            }
            reqBusy = ""
        }
    }

    fun saveField(f: GroupField, value: String) {
        if (saving) return
        if (f.key == "name" && value.isEmpty()) {
            toast("请填写群名称")
            return
        }
        saving = true
        scope.launch {
            try {
                val newName = if (f.key == "name") value else name
                val newBio = if (f.key == "bio") value else bio
                val newAnn = if (f.key == "announcement") value else announcement
                Api.updateGroup(convId, name = newName, bio = newBio, avatar = avatar, announcement = newAnn)
                name = newName
                bio = newBio
                announcement = newAnn
                editField = null
                app.bumpRefresh()
            } catch (e: Exception) {
                toast(e.message ?: "保存失败")
            }
            saving = false
        }
    }

    fun removeMember(u: User) {
        scope.launch {
                runCatching { Api.removeGroupMember(convId, u.uuid) }
                .onSuccess {
                    members = members.filter { it.uuid != u.uuid }
                    mutes = mutes - u.uuid
                    pendingRemove = null
                    app.bumpRefresh()
                }
                .onFailure { toast(it.message ?: "移出失败") }
        }
    }

    fun isMuted(u: User): Boolean {
        if (!mutes.containsKey(u.uuid)) return false
        val until = mutes[u.uuid] ?: 0L
        return until == 0L || until > System.currentTimeMillis()
    }

    fun muteMember(u: User, minutes: Int) {
        scope.launch {
            try {
                Api.muteGroupMember(convId, u.uuid, minutes)
                val until = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
                mutes = mutes + (u.uuid to until)
                muteTarget = null
                toast(if (minutes > 0) "已禁言 ${u.name}" else "已永久禁言 ${u.name}")
            } catch (e: Exception) {
                toast(e.message ?: "禁言失败")
            }
        }
    }

    fun unmuteMember(u: User) {
        scope.launch {
            try {
                Api.unmuteGroupMember(convId, u.uuid)
                mutes = mutes - u.uuid
                muteTarget = null
                memberMenu = null
                toast("已解除禁言")
            } catch (e: Exception) {
                toast(e.message ?: "操作失败")
            }
        }
    }

    LaunchedEffect(showAdd) {
        if (showAdd) {
            addPeopleQuery = ""
            addPeopleLoading = true
            runCatching { Api.people() }.onSuccess { addPeople = it }
            addPeopleLoading = false
        }
    }

    fun loadMedia(mode: Int) {
        if (mediaLoading) return
        if (chatMessages.isEmpty()) {
            mediaLoading = true
            mediaMode = mode
            scope.launch {
                runCatching { Api.chat(convId).messages }
                    .onSuccess { chatMessages = it }
                    .onFailure { toast(it.message ?: "加载失败") }
                mediaLoading = false
            }
        } else {
            mediaMode = mode
        }
    }

    fun saveMessageFile(m: ChatMessage) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { saveDataToDownloads(ctx, m.content, m.metaName.ifBlank { "file.bin" }, m.metaMime) }
            }
            Toast.makeText(ctx, res.fold({ "已保存到 Download/ForumIdea/$it" }, { it.message ?: "保存失败" }), Toast.LENGTH_SHORT).show()
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val res = withContext(Dispatchers.IO) { runCatching { compressAvatar(ctx, uri) }.getOrNull() }
            if (res != null) {
                runCatching { Api.updateGroup(convId, name = name, bio = bio, avatar = res, announcement = announcement) }
                    .onSuccess { avatar = res; app.bumpRefresh() }
                    .onFailure { toast(it.message ?: "头像更新失败") }
            } else {
                toast("头像处理失败")
            }
            busy = false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "群聊信息",
                navigationIcon = { IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) } },
            )
        },
    ) { padding ->
        when {
            loading -> LoadingBox(Modifier.padding(padding).padding(top = 40.dp))
            error != null -> ErrorBox(error ?: "加载失败", onRetry = { reload++ }, modifier = Modifier.padding(padding).padding(top = 30.dp))
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).overScrollVertical(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "hero") {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(4.dp)) {
                            Box(Modifier.clip(CircleShape).clickable(enabled = isOwner && !busy) { avatarPicker.launch("image/*") }) {
                                ForumAvatar(avatar = avatar, name = name.ifBlank { "群" }, size = 68.dp)
                            }
                            if (isOwner) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 2.dp, y = 2.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary)
                                        .border(2.dp, cs.surfaceContainer, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (busy) CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp)
                                    else Icon(MiuixIcons.Edit, "更换群头像", tint = cs.onPrimary, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = name.ifBlank { "群聊" },
                                color = cs.onSurface,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(5.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(MiuixIcons.Contacts, null, tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${members.size} 人", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                                if (ownerName.isNotBlank()) {
                                    Spacer(Modifier.width(10.dp))
                                    Text("群主 $ownerName", color = cs.onSurfaceVariantSummary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                item(key = "members") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 24.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 2.dp, bottom = 4.dp)) {
                                Text("群成员", color = cs.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Text("${members.size}", color = cs.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.weight(1f))
                                if (isOwner) {
                                    IconButton(onClick = { showAdd = true }, modifier = Modifier.size(32.dp)) {
                                        Icon(MiuixIcons.AddCircle, "邀请用户", tint = cs.primary, modifier = Modifier.size(21.dp))
                                    }
                                }
                            }
                            members.chunked(5).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    row.forEach { u ->
                                        Box(Modifier.weight(1f)) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().combinedClickable(
                                                    onClick = { onOpenUser(u.uuid) },
                                                    onLongClick = { if (isOwner && u.uuid != me?.uuid) memberMenu = u },
                                                ),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Box {
                                                    ForumAvatar(
                                                        avatar = u.avatar,
                                                        name = u.name,
                                                        size = 46.dp,
                                                        modifier = if (u.uuid == ownerUuid) Modifier.border(1.5.dp, cs.primary, CircleShape) else Modifier,
                                                    )
                                                    if (isMuted(u)) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopStart)
                                                                .offset(x = (-3).dp, y = (-3).dp)
                                                                .size(16.dp)
                                                                .clip(CircleShape)
                                                                .background(cs.error),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Icon(MiuixIcons.MicSlash, "已禁言", tint = cs.onError, modifier = Modifier.size(10.dp))
                                                        }
                                                    }
                                                    if (isOwner && u.uuid != me?.uuid) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .offset(x = 3.dp, y = (-3).dp)
                                                                .size(16.dp)
                                                                .clip(CircleShape)
                                                                .background(cs.error)
                                                                .clickable { pendingRemove = u },
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Icon(MiuixIcons.Close, "移出成员", tint = cs.onError, modifier = Modifier.size(10.dp))
                                                        }
                                                    }
                                                }
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = u.name,
                                                    color = if (u.uuid == ownerUuid) cs.primary else cs.onSurfaceSecondary,
                                                    fontSize = 10.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                    }
                                    repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }

                item(key = "info") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 24.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            GroupInfoRow(
                                icon = MiuixIcons.Rename,
                                title = "群名称",
                                value = name,
                                editable = isOwner,
                                onClick = if (isOwner) ({ editField = GroupField("name", "群名称", name, 30, false) }) else null,
                            )
                            RowDivider(start = 56.dp)
                            GroupInfoRow(
                                icon = MiuixIcons.Notes,
                                title = "群简介",
                                value = bio.ifBlank { "未设置" },
                                editable = isOwner,
                                onClick = {
                                    if (isOwner) editField = GroupField("bio", "群简介", bio, 200, true)
                                    else if (bio.isNotBlank()) viewText = "群简介" to bio
                                },
                            )
                            RowDivider(start = 56.dp)
                            GroupInfoRow(
                                icon = MiuixIcons.Promotions,
                                title = "群公告",
                                value = announcement.ifBlank { "未设置" },
                                editable = isOwner,
                                onClick = {
                                    if (isOwner) editField = GroupField("announcement", "群公告", announcement, 500, true)
                                    else if (announcement.isNotBlank()) viewText = "群公告" to announcement
                                },
                            )
                        }
                    }
                }

                if (isOwner) {
                    item(key = "group_settings") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 24.dp,
                            insideMargin = PaddingValues(0.dp),
                            colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(32.dp).clip(CircleShape).background(cs.surface), contentAlignment = Alignment.Center) {
                                        Icon(MiuixIcons.Show, null, tint = cs.primary, modifier = Modifier.size(17.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text("在主页展示", color = cs.onSurface, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    Switch(checked = showOnProfile, onCheckedChange = { setGroupSwitch(show = it) }, enabled = !settingBusy)
                                }
                                RowDivider(start = 56.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(32.dp).clip(CircleShape).background(cs.surface), contentAlignment = Alignment.Center) {
                                        Icon(MiuixIcons.Lock, null, tint = cs.primary, modifier = Modifier.size(17.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text("加群需要申请", color = cs.onSurface, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    Switch(checked = joinApproval, onCheckedChange = { setGroupSwitch(approval = it) }, enabled = !settingBusy)
                                }
                            }
                        }
                    }
                }

                if (isOwner && joinRequests.isNotEmpty()) {
                    item(key = "join_requests") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 24.dp,
                            insideMargin = PaddingValues(0.dp),
                            colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 2.dp, bottom = 6.dp)) {
                                    Text("入群申请", color = cs.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(6.dp))
                                    Text("${joinRequests.size}", color = cs.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                joinRequests.forEachIndexed { i, r ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        ForumAvatar(avatar = r.user.avatar, name = r.user.name, size = 38.dp, modifier = Modifier.clickable { onOpenUser(r.user.uuid) })
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(r.user.name.ifBlank { "用户" }, color = cs.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("@" + r.user.uid, color = cs.onSurfaceVariantSummary, fontSize = 11.5.sp, maxLines = 1)
                                        }
                                        Box(
                                            modifier = Modifier.size(34.dp).clip(CircleShape).background(cs.tertiaryContainer).clickable(enabled = reqBusy.isBlank()) { handleRequest(r, true) },
                                            contentAlignment = Alignment.Center,
                                        ) { Icon(MiuixIcons.Ok, "同意", tint = cs.primary, modifier = Modifier.size(17.dp)) }
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier.size(34.dp).clip(CircleShape).background(cs.errorContainer).clickable(enabled = reqBusy.isBlank()) { handleRequest(r, false) },
                                            contentAlignment = Alignment.Center,
                                        ) { Icon(MiuixIcons.Close, "拒绝", tint = cs.error, modifier = Modifier.size(16.dp)) }
                                    }
                                    if (i != joinRequests.lastIndex) RowDivider(start = 48.dp)
                                }
                            }
                        }
                    }
                }

                item(key = "apps") {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            text = "群应用",
                            color = cs.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconTile(label = "相册", modifier = Modifier.weight(1f), onClick = { loadMedia(0) }) {
                                Icon(MiuixIcons.Photos, null, tint = cs.primary, modifier = Modifier.size(22.dp))
                            }
                            IconTile(label = "文件", modifier = Modifier.weight(1f), onClick = { loadMedia(1) }) {
                                Icon(MiuixIcons.File, null, tint = cs.primary, modifier = Modifier.size(22.dp))
                            }
                            IconTile(
                                label = "公告",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (isOwner) editField = GroupField("announcement", "群公告", announcement, 500, true)
                                    else if (announcement.isNotBlank()) viewText = "群公告" to announcement
                                },
                            ) {
                                Icon(MiuixIcons.Promotions, null, tint = cs.primary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }

                if (!isOwner) {
                    item(key = "leave") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(cs.errorContainer)
                                .clickable(enabled = !leaving) {
                                    if (leaving) return@clickable
                                    leaving = true
                                    scope.launch {
                                        runCatching { Api.removeGroupMember(convId, "me") }
                                            .onSuccess { onDone() }
                                            .onFailure {
                                                leaving = false
                                                toast(it.message ?: "退出失败")
                                            }
                                    }
                                }
                                .padding(vertical = 13.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(MiuixIcons.RemoveContact, null, tint = cs.error, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("退出群聊", color = cs.error, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (isOwner) {
                    item(key = "dissolve") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(cs.errorContainer)
                                .clickable(enabled = !dissolving) { confirmDissolve = true }
                                .padding(vertical = 13.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(MiuixIcons.Delete, null, tint = cs.error, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("解散群聊", color = cs.error, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    editField?.let { f ->
        var draft by remember(f.key, f.value) { mutableStateOf(f.value) }
        OverlayDialog(
            show = true,
            title = f.title,
            onDismissRequest = { if (!saving) editField = null },
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                TextField(
                    value = draft,
                    onValueChange = { if (it.length <= f.max) draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = f.title,
                    useLabelAsPlaceholder = true,
                    singleLine = !f.multi,
                    minLines = if (f.multi) 2 else 1,
                    maxLines = if (f.multi) 5 else 1,
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { saveField(f, draft.trim()) },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    if (saving) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(MiuixIcons.Ok, null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("保存")
                }
            }
        }
    }

    if (showAdd) {
        val creator = app.me?.creator == true
        val query = addPeopleQuery.trim()
        val candidates = addPeople.filter { p ->
            val u = p.user
            !u.banned && members.none { it.uuid == u.uuid } &&
                (creator || p.mutual) &&
                (query.isBlank() || u.name.contains(query, true) || u.uid.contains(query, true))
        }
        OverlayDialog(
            show = true,
            title = "邀请用户",
            onDismissRequest = { if (!addBusy && !inviteAllBusy) showAdd = false },
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                if (creator) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.tertiaryContainer)
                            .clickable(enabled = !inviteAllBusy && !addBusy) {
                                inviteAllBusy = true
                                scope.launch {
                                    try {
                                        val n = Api.inviteAllToGroup(convId)
                                        toast(if (n > 0) "已邀请 $n 位用户" else "所有用户都已在群里")
                                        app.bumpRefresh()
                                        inviteAllBusy = false
                                        showAdd = false
                                        reload++
                                    } catch (e: Exception) {
                                        toast(e.message ?: "邀请失败")
                                        inviteAllBusy = false
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(MiuixIcons.Contacts, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("邀请全部用户", color = cs.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (inviteAllBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(MiuixIcons.AddCircle, "邀请全部", tint = cs.primary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                }
                TextField(
                    value = addPeopleQuery,
                    onValueChange = { if (it.length <= 30) addPeopleQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "搜索昵称 / UID",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                when {
                    addPeopleLoading -> LoadingBox(Modifier.padding(vertical = 24.dp))
                    candidates.isEmpty() -> Text(
                        text = if (creator) "没有可邀请的用户" else "没有可邀请的互关好友",
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                    else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                        items(candidates, key = { it.user.uuid }) { p ->
                            val u = p.user
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                ForumAvatar(avatar = u.avatar, name = u.name, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = u.name.ifBlank { "用户" },
                                            color = cs.onSurface,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (u.creator) {
                                            Spacer(Modifier.width(4.dp))
                                            CreatorBadge(13.dp)
                                        }
                                    }
                                    Text("@" + u.uid, color = cs.onSurfaceVariantSummary, fontSize = 11.5.sp, maxLines = 1)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(cs.tertiaryContainer)
                                        .pressScale(0.9f)
                                        .clickable(enabled = !addBusy) {
                                            if (addBusy) return@clickable
                                            addBusy = true
                                            scope.launch {
                                                try {
                                                    Api.addGroupMember(convId, u.uuid)
                                                    toast("已邀请 ${u.name}")
                                                    app.bumpRefresh()
                                                    reload++
                                                } catch (e: Exception) {
                                                    toast(e.message ?: "邀请失败")
                                                }
                                                addBusy = false
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(MiuixIcons.Add, "邀请", tint = cs.primary, modifier = Modifier.size(17.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    ConfirmDialog(
        show = pendingRemove != null,
        title = "移出 @${pendingRemove?.uid.orEmpty()}",
        summary = "",
        confirmText = "移出",
        danger = true,
        onDismiss = { pendingRemove = null },
        onConfirm = { pendingRemove?.let { removeMember(it) } },
    )

    ConfirmDialog(
        show = confirmDissolve,
        title = "解散群聊",
        summary = "解散后群聊、全部消息和成员关系都会被删除，无法恢复。确定要解散吗？",
        confirmText = "解散",
        danger = true,
        onDismiss = { if (!dissolving) confirmDissolve = false },
        onConfirm = {
            if (dissolving) return@ConfirmDialog
            dissolving = true
            scope.launch {
                try {
                    Api.dissolveGroup(convId)
                    dissolving = false
                    confirmDissolve = false
                    app.bumpRefresh()
                    toast("群聊已解散")
                    onDissolved()
                } catch (e: Exception) {
                    dissolving = false
                    toast(e.message ?: "解散失败")
                }
            }
        },
    )

    memberMenu?.let { u ->
        OverlayDialog(
            show = true,
            title = u.name.ifBlank { "成员" },
            summary = "@${u.uid}",
            onDismissRequest = { memberMenu = null },
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MemberActionRow(icon = MiuixIcons.MicSlash, label = "禁言", tint = cs.onSurface) {
                    memberMenu = null
                    muteTarget = u
                }
                if (isMuted(u)) {
                    MemberActionRow(icon = MiuixIcons.Mic, label = "解除禁言", tint = cs.primary) { unmuteMember(u) }
                }
                MemberActionRow(icon = MiuixIcons.RemoveContact, label = "移出群聊", tint = cs.error) {
                    memberMenu = null
                    pendingRemove = u
                }
                MemberActionRow(icon = MiuixIcons.Contacts, label = "查看主页", tint = cs.onSurface) {
                    memberMenu = null
                    onOpenUser(u.uuid)
                }
            }
        }
    }

    muteTarget?.let { u ->
        OverlayDialog(
            show = true,
            title = "禁言 ${u.name}",
            summary = "@${u.uid}",
            onDismissRequest = { muteTarget = null },
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MemberActionRow(icon = MiuixIcons.Mic, label = "10 分钟", tint = cs.onSurface) { muteMember(u, 10) }
                MemberActionRow(icon = MiuixIcons.Mic, label = "1 小时", tint = cs.onSurface) { muteMember(u, 60) }
                MemberActionRow(icon = MiuixIcons.Mic, label = "1 天", tint = cs.onSurface) { muteMember(u, 1440) }
                MemberActionRow(icon = MiuixIcons.VolumeOff, label = "永久禁言", tint = cs.error) { muteMember(u, 0) }
                if (isMuted(u)) {
                    MemberActionRow(icon = MiuixIcons.Mic, label = "解除禁言", tint = cs.primary) { unmuteMember(u) }
                }
            }
        }
    }

    viewText?.let { (title, content) ->
        OverlayDialog(show = true, title = title, onDismissRequest = { viewText = null }) {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                MarkdownText(text = content, color = cs.onSurface, fontSize = 14.5.sp, lineHeight = 22.sp)
            }
        }
    }

    if (mediaMode >= 0) {
        GroupMediaDialog(
            mode = mediaMode,
            messages = chatMessages,
            loading = mediaLoading,
            onDismiss = { mediaMode = -1 },
            onPreview = { preview = it },
            onSaveFile = { saveMessageFile(it) },
        )
    }

    preview?.let { (data, wm, allow) ->
        ImageViewer(dataUrl = data, watermark = wm, allowSave = allow) { preview = null }
    }
}

@Composable
private fun MemberActionRow(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cs.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = tint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

private data class GroupField(
    val key: String,
    val title: String,
    val value: String,
    val max: Int,
    val multi: Boolean,
)

@Composable
private fun GroupInfoRow(
    icon: ImageVector,
    title: String,
    value: String,
    editable: Boolean,
    onClick: (() -> Unit)?,
) {
    val cs = MiuixTheme.colorScheme
    val unset = value.isBlank() || value == "未设置"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(cs.surface), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = cs.primary, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(title, color = cs.onSurface, fontSize = 14.sp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            color = if (unset) cs.onSurfaceVariantSummary else cs.onSurfaceSecondary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        if (editable) {
            Spacer(Modifier.width(4.dp))
            Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun GroupMediaDialog(
    mode: Int,
    messages: List<ChatMessage>,
    loading: Boolean,
    onDismiss: () -> Unit,
    onPreview: (Triple<String, String, Boolean>) -> Unit,
    onSaveFile: (ChatMessage) -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val images = remember(messages) { messages.filter { it.kind == "image" || it.kind == "sticker" } }
    val files = remember(messages) { messages.filter { it.kind == "file" } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp).heightIn(max = 600.dp),
            shape = RoundedCornerShape(28.dp),
            color = cs.surface,
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(cs.tertiaryContainer), contentAlignment = Alignment.Center) {
                        Icon(if (mode == 0) MiuixIcons.Photos else MiuixIcons.File, null, tint = cs.primary, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (mode == 0) "群相册" else "群文件", color = cs.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(MiuixIcons.Close, "关闭", tint = cs.onSurfaceVariantSummary) }
                }
                Spacer(Modifier.height(10.dp))
                when {
                    loading -> LoadingBox(Modifier.padding(vertical = 28.dp))
                    mode == 0 && images.isEmpty() -> Text(
                        text = "暂无图片",
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    )
                    mode == 1 && files.isEmpty() -> Text(
                        text = "暂无文件",
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    )
                    mode == 0 -> LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        gridItems(images, key = { it.id }) { m ->
                            DataUrlImage(
                                dataUrl = m.content,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onPreview(Triple(m.content, m.senderUid, m.kind == "image")) },
                                cornerRadius = 14.dp,
                                contentScale = if (m.kind == "sticker") ContentScale.Fit else ContentScale.Crop,
                            )
                        }
                    }
                    else -> LazyColumn(Modifier.fillMaxWidth()) {
                        items(files, key = { it.id }) { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onSaveFile(m) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(36.dp).clip(CircleShape).background(cs.surfaceContainer), contentAlignment = Alignment.Center) {
                                    Icon(MiuixIcons.File, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(m.metaName.ifBlank { "文件" }, color = cs.onSurface, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatSize(m.metaSize), color = cs.onSurfaceVariantSummary, fontSize = 11.sp)
                                }
                                Icon(MiuixIcons.Download, "保存", tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
