package org.forumidea.free.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.forumidea.free.R
import org.forumidea.free.data.Api
import org.forumidea.free.data.AppState
import org.forumidea.free.data.AppVersionInfo
import org.forumidea.free.data.Injection
import org.forumidea.free.data.Post
import org.forumidea.free.service.NotifyService
import org.forumidea.free.ui.component.AppUpdateDialog
import org.forumidea.free.ui.component.InjectHost
import org.forumidea.free.ui.screen.AdminScreen
import org.forumidea.free.ui.screen.AuthScreen
import org.forumidea.free.ui.screen.BanScreen
import org.forumidea.free.ui.screen.ChangePasswordScreen
import org.forumidea.free.ui.screen.ChatScreen
import org.forumidea.free.ui.screen.CreatePostScreen
import org.forumidea.free.ui.screen.DonateScreen
import org.forumidea.free.ui.screen.EditProfileScreen
import org.forumidea.free.ui.screen.FeedbackScreen
import org.forumidea.free.ui.screen.GroupEditScreen
import org.forumidea.free.ui.screen.HomeScreen
import org.forumidea.free.ui.screen.LicenseScreen
import org.forumidea.free.ui.screen.MessagesScreen
import org.forumidea.free.ui.screen.PostDetailScreen
import org.forumidea.free.ui.screen.ProfileScreen
import org.forumidea.free.ui.screen.SettingsScreen
import org.forumidea.free.ui.screen.TagPostsScreen
import org.forumidea.free.ui.screen.TagsScreen
import org.forumidea.free.ui.screen.UserProfileScreen
import org.forumidea.free.util.localVersionCode
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Messages
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class RootTab(val label: String, val icon: ImageVector) {
    HOME("首页", MiuixIcons.Home),
    TAGS("标签", MiuixIcons.GridView),
    CREATE("发布", MiuixIcons.AddCircle),
    MESSAGES("消息", MiuixIcons.Messages),
    ME("我的", MiuixIcons.Contacts),
    SETTINGS("设置", MiuixIcons.Settings),
}

// ── 导航路由（miuix-nav）──────────────────────────────────────────
private object RootKey : NavKey
private data class PostDetailKey(val id: String) : NavKey
private data class UserProfileKey(val uuid: String) : NavKey
private data class TagPostsKey(val tag: String) : NavKey
private data class AuthKey(val register: Boolean = false) : NavKey
private data object EditProfileKey : NavKey
private data object ChangePasswordKey : NavKey
private data class ChatKey(val convId: String) : NavKey
private data class GroupEditKey(val convId: String) : NavKey
private data class FeedbackKey(val kind: String) : NavKey
private data object LicenseKey : NavKey
private data object DonateKey : NavKey
private data object AdminKey : NavKey

/** 启动页：图标轻微呼吸 + 标题淡入上浮。 */
@Composable
private fun BootSplash() {
    val cs = MiuixTheme.colorScheme
    var shown by remember { mutableStateOf(false) }
    val appear by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "splashAppear",
    )
    val rise by animateFloatAsState(
        targetValue = if (shown) 0f else 22f,
        animationSpec = tween(560, easing = FastOutSlowInEasing),
        label = "splashRise",
    )
    val breathe = rememberInfiniteTransition(label = "splashBreathe")
    val scale by breathe.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "splashScale",
    )
    LaunchedEffect(Unit) { shown = true }

    Box(modifier = Modifier.fillMaxSize().background(cs.surface), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(
                painter = painterResource(R.mipmap.ic_launcher),
                contentDescription = "浑水摸鱼论坛",
                modifier = Modifier
                    .size(88.dp)
                    .graphicsLayer {
                        alpha = appear
                        scaleX = scale
                        scaleY = scale
                        translationY = rise
                    },
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "浑水摸鱼论坛",
                color = cs.onSurface,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer {
                    alpha = appear
                    translationY = rise
                },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "全自由论坛 · 想说什么就说什么",
                color = cs.onSurfaceVariantSummary,
                fontSize = 13.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = appear
                    translationY = rise
                },
            )
            Spacer(Modifier.height(22.dp))
            CircularProgressIndicator(
                modifier = Modifier.graphicsLayer { alpha = appear },
            )
        }
    }
}

@Composable
fun ForumApp(app: AppState) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // 内存中的返回栈：RootKey 是常驻底部标签壳，其余是压在它上面的子页面
    val backStack = remember { navBackStackOf(RootKey) }
    var rootTab by rememberSaveable { mutableStateOf(RootTab.HOME) }
    var activeTag by remember { mutableStateOf<String?>(null) }
    var pendingCreate by remember { mutableStateOf(false) }
    var createQuote by remember { mutableStateOf<Pair<String, String>?>(null) }
    var createRelay by remember { mutableStateOf<Pair<String, String>?>(null) }
    var updateInfo by remember { mutableStateOf<AppVersionInfo?>(null) }
    var injection by remember { mutableStateOf<Injection?>(null) }
    var unreadCount by remember { mutableIntStateOf(0) }

    val notifyPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(Unit) { app.restore() }

    // 热更新检查：启动时、回到前台时，以及前台每 60 秒检查一次
    var updateTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) updateTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(60_000)
            updateTick++
        }
    }
    LaunchedEffect(app.booting, updateTick) {
        if (app.booting) return@LaunchedEffect
        val local = localVersionCode(ctx)
        runCatching { Api.appVersion() }.getOrNull()?.let { v ->
            if (v.versionCode > local && v.versionCode != app.dismissedVersion) updateInfo = v
        }
    }
    LaunchedEffect(app.booting, app.me?.uuid) {
        if (app.booting) return@LaunchedEffect
        runCatching { Api.injections(app.me?.uuid ?: "", localVersionCode(ctx)) }.getOrNull()?.let { list ->
            injection = list.firstOrNull { it.id != app.seenInjectionId }
        }
    }

    // 登录后启动消息通知服务
    LaunchedEffect(app.booting, app.token) {
        if (app.booting) return@LaunchedEffect
        if (app.token == null) {
            unreadCount = 0
            NotifyService.stop(ctx)
            return@LaunchedEffect
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            runCatching { notifyPerm.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
        runCatching { NotifyService.start(ctx) }
    }
    // 未读轮询：refreshTick 变化（读完消息/通知）时立即刷新角标
    LaunchedEffect(app.booting, app.token, app.refreshTick) {
        if (app.booting) return@LaunchedEffect
        if (app.token == null) {
            unreadCount = 0
            return@LaunchedEffect
        }
        while (isActive) {
            runCatching { Api.conversations().first + Api.notifications().first }.onSuccess { unreadCount = it }
            delay(20_000)
        }
    }

    fun navigate(key: NavKey) {
        val existing = backStack.indexOf(key)
        if (existing >= 0) {
            while (backStack.lastIndex > existing) backStack.removeAt(backStack.lastIndex)
            return
        }
        backStack.add(key)
    }

    fun pop() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun popToRoot() {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun selectTab(tab: RootTab) {
        if (tab == RootTab.CREATE && app.me == null) {
            pendingCreate = true
            navigate(AuthKey(register = false))
            return
        }
        if (tab != RootTab.CREATE) {
            createQuote = null
            createRelay = null
        }
        rootTab = tab
        if (tab != RootTab.HOME) activeTag = null
    }

    fun startQuote(post: Post) {
        createQuote = post.id to post.title
        createRelay = null
        if (app.me == null) {
            pendingCreate = true
            navigate(AuthKey(register = false))
        } else {
            popToRoot()
            rootTab = RootTab.CREATE
        }
    }

    fun startRelay(post: Post) {
        createRelay = post.id to post.title
        createQuote = null
        if (app.me == null) {
            pendingCreate = true
            navigate(AuthKey(register = false))
        } else {
            popToRoot()
            rootTab = RootTab.CREATE
        }
    }

    val manualCheckUpdate: () -> Unit = {
        scope.launch {
            try {
                val v = Api.appVersion()
                if (v != null && v.versionCode > localVersionCode(ctx)) {
                    updateInfo = v
                } else {
                    android.widget.Toast.makeText(ctx, "已是最新版本", android.widget.Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                android.widget.Toast.makeText(ctx, "检查更新失败，请检查网络", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openChat(convId: String) {
        if (app.me == null) {
            navigate(AuthKey(register = false))
        } else {
            navigate(ChatKey(convId))
        }
    }

    if (app.booting) {
        BootSplash()
        return
    }

    val systemCorner = rememberNavSystemCornerRadius()
    val cornerRadius = if (systemCorner > 0.dp) systemCorner else 28.dp
    val effects = remember(cornerRadius) {
        NavDisplayEffects(
            enableCornerClip = true,
            cornerClipRadius = cornerRadius,
            dimAmount = 0.36f,
        )
    }

    // 最外层 Scaffold 提供 Miuix 的根弹窗宿主：热更新弹窗 / 热注入等挂在根部的浮层才会显示
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) {
    Box(Modifier.fillMaxSize().background(cs.surface)) {
        if (app.me?.banned == true) {
            BanScreen(app = app, onLogout = { app.logout(scope) })
        } else {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                onBack = { pop() },
                transition = NavTransitions.MiuixDefault,
                effects = effects,
            ) {
                // 底部标签壳（常驻底层）
                entry<RootKey> {
                    RootShell(
                        app = app,
                        rootTab = rootTab,
                        activeTag = activeTag,
                        unreadCount = unreadCount,
                        createQuote = createQuote,
                        createRelay = createRelay,
                        onSelectTab = { selectTab(it) },
                        onClearTag = { activeTag = null },
                        onOpenTag = { activeTag = it },
                        onOpenPost = { navigate(PostDetailKey(it)) },
                        onOpenUser = { navigate(UserProfileKey(it)) },
                        onOpenAuth = { navigate(AuthKey(register = false)) },
                        onOpenTagPage = { navigate(TagPostsKey(it)) },
                        onOpenEditProfile = { navigate(EditProfileKey) },
                        onOpenChangePassword = { navigate(ChangePasswordKey) },
                        onOpenChat = { openChat(it) },
                        onOpenGroupEdit = { navigate(GroupEditKey(it)) },
                        onOpenAdmin = { navigate(AdminKey) },
                        onOpenLicense = { navigate(LicenseKey) },
                        onOpenDonate = { navigate(DonateKey) },
                        onOpenFeedback = { navigate(FeedbackKey(it)) },
                        onCheckUpdate = manualCheckUpdate,
                        onClearPrefill = {
                            createQuote = null
                            createRelay = null
                        },
                        onPosted = { post: Post ->
                            createQuote = null
                            createRelay = null
                            activeTag = null
                            rootTab = RootTab.HOME
                            app.bumpRefresh()
                            navigate(PostDetailKey(post.id))
                        },
                    )
                }

                // 帖子详情：右滑可返回
                entry<PostDetailKey>(swipeDismiss = NavSwipeDirection.LeftToRight) { key ->
                    PostDetailScreen(
                        app = app,
                        postId = key.id,
                        onBack = { pop() },
                        onOpenUser = { navigate(UserProfileKey(it)) },
                        onOpenTag = { navigate(TagPostsKey(it)) },
                        onOpenAuth = { navigate(AuthKey(register = false)) },
                        onQuote = { startQuote(it) },
                        onRelay = { startRelay(it) },
                        onOpenPost = { navigate(PostDetailKey(it)) },
                    )
                }

                // 用户主页
                entry<UserProfileKey>(swipeDismiss = NavSwipeDirection.LeftToRight) { key ->
                    UserProfileScreen(
                        app = app,
                        userUuid = key.uuid,
                        onBack = { pop() },
                        onOpenPost = { navigate(PostDetailKey(it)) },
                        onOpenTag = { navigate(TagPostsKey(it)) },
                        onOpenChat = { openChat(it) },
                    )
                }

                // 某个标签下的帖子
                entry<TagPostsKey>(swipeDismiss = NavSwipeDirection.LeftToRight) { key ->
                    TagPostsScreen(
                        app = app,
                        tag = key.tag,
                        onBack = { pop() },
                        onOpenPost = { navigate(PostDetailKey(it)) },
                        onOpenUser = { navigate(UserProfileKey(it)) },
                        onOpenTag = { tag ->
                            // 替换当前标签页，避免返回栈越叠越深
                            if (backStack.size > 1) {
                                backStack[backStack.lastIndex] = TagPostsKey(tag)
                            }
                        },
                    )
                }

                // 登录 / 注册：底部上滑的模态页，下滑可关闭
                entry<AuthKey>(
                    transition = NavTransitions.Modal,
                    swipeDismiss = NavSwipeDirection.TopToBottom,
                ) { key ->
                    AuthScreen(
                        app = app,
                        initialRegister = key.register,
                        onBack = {
                            pendingCreate = false
                            pop()
                        },
                        onDone = {
                            pop()
                            if (pendingCreate) {
                                pendingCreate = false
                                if (app.me != null) {
                                    if (createQuote != null || createRelay != null) {
                                        popToRoot()
                                        rootTab = RootTab.CREATE
                                    } else {
                                        rootTab = RootTab.CREATE
                                    }
                                }
                            }
                        },
                    )
                }

                entry<EditProfileKey>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                    EditProfileScreen(
                        app = app,
                        onBack = { pop() },
                        onDone = { pop() },
                    )
                }

                entry<ChangePasswordKey>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                    ChangePasswordScreen(
                        app = app,
                        onBack = { pop() },
                        onDone = { pop() },
                    )
                }

                // 私信 / 群聊
                entry<ChatKey>(swipeDismiss = NavSwipeDirection.LeftToRight) { key ->
                    ChatScreen(
                        app = app,
                        convId = key.convId,
                        onBack = { pop() },
                        onOpenGroupEdit = { navigate(GroupEditKey(it)) },
                        onOpenUser = { navigate(UserProfileKey(it)) },
                    )
                }

                // 群资料编辑
                entry<GroupEditKey>(swipeDismiss = NavSwipeDirection.LeftToRight) { key ->
                    GroupEditScreen(
                        app = app,
                        convId = key.convId,
                        onBack = { pop() },
                        onDone = { pop() },
                        onOpenUser = { navigate(UserProfileKey(it)) },
                        onDissolved = { pop(); pop() },
                    )
                }

                // 反馈 / 投稿
                entry<FeedbackKey>(swipeDismiss = NavSwipeDirection.LeftToRight) { key ->
                    FeedbackScreen(
                        app = app,
                        kind = key.kind,
                        onBack = { pop() },
                    )
                }

                // 开源协议
                entry<LicenseKey>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                    LicenseScreen(onBack = { pop() })
                }

                // 自愿捐赠
                entry<DonateKey>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                    DonateScreen(onBack = { pop() })
                }

                // 制作者后台
                entry<AdminKey>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                    AdminScreen(app = app, onBack = { pop() })
                }
            }

            // 热更新弹窗
            updateInfo?.let { info ->
                AppUpdateDialog(
                    info = info,
                    currentCode = localVersionCode(ctx),
                    onDismiss = {
                        app.dismissVersion(info.versionCode)
                        updateInfo = null
                    },
                )
            }

            // 热注入：云端下发的任意界面
            injection?.let { inj ->
                InjectHost(
                    injection = inj,
                    onDismiss = {
                        app.markInjectionSeen(inj.id)
                        injection = null
                    },
                    onOpenPost = { navigate(PostDetailKey(it)) },
                    onOpenUser = { navigate(UserProfileKey(it)) },
                    onCheckUpdate = {
                        scope.launch {
                            runCatching { Api.appVersion() }.getOrNull()?.let { v ->
                                if (v.versionCode > localVersionCode(ctx)) updateInfo = v
                            }
                        }
                    },
                    onFeedback = { navigate(FeedbackKey("feedback")) },
                )
            }
        }
    }
    }
}

/** 底部标签的壳：NavigationBar + 标签页切换动效。 */
@Composable
private fun RootShell(
    app: AppState,
    rootTab: RootTab,
    activeTag: String?,
    unreadCount: Int,
    createQuote: Pair<String, String>?,
    createRelay: Pair<String, String>?,
    onSelectTab: (RootTab) -> Unit,
    onClearTag: () -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenTagPage: (String) -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenGroupEdit: (String) -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenLicense: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenFeedback: (String) -> Unit,
    onCheckUpdate: () -> Unit,
    onClearPrefill: () -> Unit,
    onPosted: (Post) -> Unit,
) {
    // 返回键：在非首页标签时先回到首页标签（消息页内由消息页自己处理）
    BackHandler(enabled = rootTab != RootTab.HOME) { onSelectTab(RootTab.HOME) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                RootTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = rootTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = tab.icon,
                        label = if (tab == RootTab.MESSAGES && unreadCount > 0) "消息 ${unreadCount.coerceAtMost(99)}" else tab.label,
                    )
                }
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = rootTab,
            modifier = Modifier.fillMaxSize().padding(padding),
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                val enterSlide = slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { w -> if (forward) w / 7 else -w / 7 }
                val exitSlide = slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { w -> if (forward) -w / 10 else w / 10 }
                (enterSlide + fadeIn(tween(220)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.978f)) togetherWith
                    (exitSlide + fadeOut(tween(160)))
            },
            label = "rootTab",
        ) { tab ->
            when (tab) {
                RootTab.HOME -> HomeScreen(
                    app = app,
                    activeTag = activeTag,
                    onClearTag = onClearTag,
                    onOpenPost = onOpenPost,
                    onOpenUser = onOpenUser,
                    onOpenTag = onOpenTag,
                    onCreate = { onSelectTab(RootTab.CREATE) },
                    onOpenProfile = { onSelectTab(RootTab.ME) },
                    onOpenAuth = onOpenAuth,
                )

                RootTab.TAGS -> TagsScreen(
                    app = app,
                    onOpenTag = onOpenTagPage,
                    onOpenAuth = onOpenAuth,
                )

                RootTab.CREATE -> CreatePostScreen(
                    app = app,
                    onPosted = onPosted,
                    onOpenAuth = onOpenAuth,
                    quoteId = createQuote?.first ?: "",
                    quoteLabel = createQuote?.second ?: "",
                    relayRootId = createRelay?.first ?: "",
                    relayLabel = createRelay?.second ?: "",
                    onClearPrefill = onClearPrefill,
                )

                RootTab.MESSAGES -> MessagesScreen(
                    app = app,
                    onOpenChat = onOpenChat,
                    onOpenGroupEdit = onOpenGroupEdit,
                    onOpenPost = onOpenPost,
                    onOpenUser = onOpenUser,
                    onOpenCreator = onOpenAdmin,
                    onOpenAuth = onOpenAuth,
                )

                RootTab.ME -> ProfileScreen(
                    app = app,
                    onOpenAuth = onOpenAuth,
                    onOpenPost = onOpenPost,
                    onEditProfile = onOpenEditProfile,
                    onOpenChat = onOpenChat,
                )

                RootTab.SETTINGS -> SettingsScreen(
                    app = app,
                    onEditProfile = onOpenEditProfile,
                    onChangePassword = onOpenChangePassword,
                    onOpenAuth = onOpenAuth,
                    onOpenLicense = onOpenLicense,
                    onOpenDonate = onOpenDonate,
                    onOpenFeedback = onOpenFeedback,
                    onOpenAdmin = onOpenAdmin,
                    onCheckUpdate = onCheckUpdate,
                )
            }
        }
    }
}
