package org.forumidea.free.ui.screen

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.forumidea.free.R
import org.forumidea.free.data.AppState
import org.forumidea.free.ui.component.ConfirmDialog
import org.forumidea.free.ui.component.ForumAvatar
import org.forumidea.free.ui.component.NameWithBadge
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.io.File
import java.util.Locale

private val THEME_MODES = listOf("system", "light", "dark")
private val THEME_LABELS = listOf("跟随系统", "浅色", "深色")
private val SORT_MODES = listOf("latest", "hot", "discuss")
private val SORT_LABELS = listOf("最新", "最热", "热议")
private const val FORUM_URL = "https://forumidea.pages.dev"

/** 设置页：账号、外观、浏览偏好、缓存清理与关于。 */
@Composable
fun SettingsScreen(
    app: AppState,
    onBack: (() -> Unit)? = null,
    onEditProfile: () -> Unit,
    onChangePassword: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenLicense: () -> Unit = {},
    onOpenDonate: () -> Unit = {},
    onOpenFeedback: (String) -> Unit = {},
    onOpenAdmin: () -> Unit = {},
    onCheckUpdate: () -> Unit = {},
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var showLogout by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableLongStateOf(dirSize(ctx.cacheDir)) }
    val me = app.me

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "设置",
                navigationIcon = if (onBack != null) {
                    {
                        IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) }
                    }
                } else {
                    {}
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).overScrollVertical(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // ── 账号 ──
            item(key = "account_title") { SmallTitle(text = "账号") }

            if (me != null) {
                item(key = "account") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ForumAvatar(avatar = me.avatar, name = me.name, size = 46.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                NameWithBadge(name = me.name, creator = me.creator, fontSize = 16, badgeSize = 14.dp)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "@${me.uid}",
                                    color = cs.onSurfaceVariantSummary,
                                    fontSize = 12.5.sp,
                                )
                            }
                        }
                    }
                }
                item(key = "ops") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            BasicComponent(
                                title = "编辑资料",
                                summary = "头像、昵称与个人简介",
                                onClick = onEditProfile,
                                endActions = {
                                    Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary)
                                },
                            )
                            HorizontalDivider(color = cs.dividerLine.copy(alpha = 0.6f))
                            BasicComponent(
                                title = "修改密码",
                                summary = "修改后其它设备需要重新登录",
                                onClick = onChangePassword,
                                endActions = {
                                    Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary)
                                },
                            )
                            HorizontalDivider(color = cs.dividerLine.copy(alpha = 0.6f))
                            BasicComponent(
                                title = "退出登录",
                                titleColor = BasicComponentDefaults.titleColor(color = cs.error),
                                onClick = { showLogout = true },
                                endActions = {
                                    Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary)
                                },
                            )
                        }
                    }
                }
            } else {
                item(key = "account_guest") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(MiuixIcons.Contacts, null, tint = cs.primary, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("还没有登录", color = cs.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "登录后可以发帖、评论、点赞并进入 18+ 分区",
                                        color = cs.onSurfaceVariantSummary,
                                        fontSize = 12.5.sp,
                                    )
                                }
                            }
                            HorizontalDivider(color = cs.dividerLine.copy(alpha = 0.6f))
                            BasicComponent(
                                title = "登录 / 注册",
                                titleColor = BasicComponentDefaults.titleColor(color = cs.primary),
                                onClick = onOpenAuth,
                                endActions = {
                                    Icon(MiuixIcons.ChevronForward, null, tint = cs.primary)
                                },
                            )
                        }
                    }
                }
            }

            // ── 外观 ──
            item(key = "appearance_title") { SmallTitle(text = "外观") }
            item(key = "appearance") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    insideMargin = PaddingValues(0.dp),
                    colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("主题模式", color = cs.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "默认使用 Miuix 官方配色，切换后立即生效并记住选择",
                            color = cs.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                        )
                        Spacer(Modifier.height(12.dp))
                        PreferenceTabRow(
                            tabs = THEME_LABELS,
                            selectedIndex = THEME_MODES.indexOf(app.themeMode).coerceAtLeast(0),
                            onSelect = { app.changeThemeMode(THEME_MODES[it]) },
                        )
                    }
                }
            }

            // ── 浏览偏好 ──
            item(key = "browse_title") { SmallTitle(text = "浏览偏好") }
            item(key = "browse") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    insideMargin = PaddingValues(0.dp),
                    colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("首页默认排序", color = cs.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "每次打开首页时默认使用的排序方式",
                            color = cs.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                        )
                        Spacer(Modifier.height(12.dp))
                        PreferenceTabRow(
                            tabs = SORT_LABELS,
                            selectedIndex = SORT_MODES.indexOf(app.defaultSort).coerceAtLeast(0),
                            onSelect = { app.changeDefaultSort(SORT_MODES[it]) },
                        )
                    }
                }
            }

            // ── 存储 ──
            item(key = "storage_title") { SmallTitle(text = "存储") }
            item(key = "storage") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    insideMargin = PaddingValues(0.dp),
                    colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        BasicComponent(
                            title = "清除本地缓存",
                            summary = "清理已播放的音频与临时文件，当前占用 ${formatBytes(cacheBytes)}",
                            onClick = {
                                val freed = clearCache(ctx)
                                cacheBytes = dirSize(ctx.cacheDir)
                                toast(if (freed > 0) "已清理 ${formatBytes(freed)}" else "缓存已经是空的")
                            },
                            endActions = {
                                Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary)
                            },
                        )
                        HorizontalDivider(color = cs.dividerLine.copy(alpha = 0.6f))
                        BasicComponent(
                            title = "刷新站点数据",
                            summary = "重新拉取公告、标签与帖子统计",
                            onClick = {
                                app.bumpRefresh()
                                toast("已刷新")
                            },
                            endActions = {
                                Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary)
                            },
                        )
                    }
                }
            }

            // ── 支持与开源 ──
            item(key = "support_title") { SmallTitle(text = "支持与开源") }
            item(key = "support") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    insideMargin = PaddingValues(0.dp),
                    colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        BasicComponent(
                            title = "反馈问题",
                            onClick = { onOpenFeedback("feedback") },
                            endActions = { Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary) },
                        )
                        HorizontalDivider(color = cs.dividerLine.copy(alpha = 0.6f))
                        BasicComponent(
                            title = "功能投稿",
                            onClick = { onOpenFeedback("suggestion") },
                            endActions = { Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary) },
                        )
                        HorizontalDivider(color = cs.dividerLine.copy(alpha = 0.6f))
                        BasicComponent(
                            title = "开源协议",
                            summary = "MIT",
                            onClick = onOpenLicense,
                            endActions = { Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary) },
                        )
                        HorizontalDivider(color = cs.dividerLine.copy(alpha = 0.6f))
                        BasicComponent(
                            title = "自愿捐赠",
                            onClick = onOpenDonate,
                            endActions = { Icon(MiuixIcons.ChevronForward, null, tint = cs.onSurfaceVariantSummary) },
                        )
                        if (me?.creator == true) {
                            HorizontalDivider(color = cs.dividerLine.copy(alpha = 0.6f))
                            BasicComponent(
                                title = "管理后台",
                                titleColor = BasicComponentDefaults.titleColor(color = cs.primary),
                                onClick = onOpenAdmin,
                                endActions = { Icon(MiuixIcons.ChevronForward, null, tint = cs.primary) },
                            )
                        }
                    }
                }
            }

            // ── 关于 ──
            item(key = "about_title") { SmallTitle(text = "关于") }
            item(key = "about") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    insideMargin = PaddingValues(0.dp),
                    colors = CardDefaults.defaultColors(color = cs.tertiaryContainer),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(R.mipmap.ic_launcher),
                                    contentDescription = "浑水摸鱼论坛",
                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "浑水摸鱼论坛",
                                        color = cs.onSurface,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "版本 ChristmasSnapshot",
                                        color = cs.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "全自由论坛，没有管理员，也没有版主。支持文字、图片和音频，不支持视频。",
                                color = cs.onSurfaceSecondary,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                            )
                        }
                        HorizontalDivider(color = cs.primary.copy(alpha = 0.12f))
                        BasicComponent(
                            title = "复制论坛地址",
                            summary = FORUM_URL,
                            titleColor = BasicComponentDefaults.titleColor(color = cs.primary),
                            onClick = {
                                clipboard.setText(AnnotatedString(FORUM_URL))
                                toast("论坛地址已复制")
                            },
                            endActions = {
                                Icon(MiuixIcons.ChevronForward, null, tint = cs.primary)
                            },
                        )
                        HorizontalDivider(color = cs.primary.copy(alpha = 0.12f))
                        BasicComponent(
                            title = "检查更新",
                            summary = "当前版本 ChristmasSnapshot",
                            titleColor = BasicComponentDefaults.titleColor(color = cs.primary),
                            onClick = onCheckUpdate,
                            endActions = {
                                Icon(MiuixIcons.ChevronForward, null, tint = cs.primary)
                            },
                        )
                    }
                }
            }
        }

        ConfirmDialog(
            show = showLogout,
            title = "退出登录",
            summary = "退出后将以游客身份继续浏览，需要重新登录才能发帖和评论。",
            confirmText = "退出登录",
            danger = true,
            onDismiss = { showLogout = false },
            onConfirm = {
                showLogout = false
                app.logout(scope)
                toast("已退出登录")
            },
        )
    }
}

@Composable
private fun PreferenceTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    TabRow(
        tabs = tabs,
        selectedTabIndex = selectedIndex,
        onTabSelected = onSelect,
        modifier = Modifier.fillMaxWidth(),
        colors = TabRowDefaults.tabRowColors(
            backgroundColor = cs.secondaryVariant,
            contentColor = cs.onSurfaceVariantSummary,
            selectedBackgroundColor = cs.primary,
            selectedContentColor = cs.onPrimary,
        ),
        minWidth = 58.dp,
        height = 38.dp,
        cornerRadius = 19.dp,
        itemSpacing = 4.dp,
    )
}

private fun dirSize(dir: File): Long =
    if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

private fun clearCache(ctx: Context): Long {
    val dir = ctx.cacheDir
    val before = dirSize(dir)
    dir.listFiles()?.forEach { f ->
        runCatching { if (f.isDirectory) f.deleteRecursively() else f.delete() }
    }
    return before
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.CHINA, "%.1f MB", bytes / 1048576.0)
    bytes >= 1024 -> String.format(Locale.CHINA, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}
