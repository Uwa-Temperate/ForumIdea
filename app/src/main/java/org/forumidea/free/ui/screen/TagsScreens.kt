package org.forumidea.free.ui.screen

import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.forumidea.free.data.Api
import org.forumidea.free.data.ApiException
import org.forumidea.free.data.AppState
import org.forumidea.free.data.Post
import org.forumidea.free.data.Tag
import org.forumidea.free.ui.component.ConfirmDialog
import org.forumidea.free.ui.component.EmptyBox
import org.forumidea.free.ui.component.ErrorBox
import org.forumidea.free.ui.component.LoadingBox
import org.forumidea.free.ui.component.PostCard
import org.forumidea.free.util.formatCount
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun TagsScreen(
    app: AppState,
    onOpenTag: (String) -> Unit,
    onOpenAuth: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    var tags by remember { mutableStateOf<List<Tag>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var tagToDelete by remember { mutableStateOf<Tag?>(null) }

    fun toast(msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(reload, app.refreshTick, app.me?.uuid) {
        loading = tags.isEmpty()
        error = null
        try {
            tags = Api.tags()
        } catch (e: ApiException) {
            error = e.message ?: "加载失败"
        } catch (e: Exception) {
            error = "加载失败：${e.message ?: "未知错误"}"
        }
        loading = false
    }

    fun createTag() {
        val n = newName.trim().removePrefix("#").trim()
        if (n.isEmpty()) return
        if (n.length > 20) {
            toast("标签名最多 20 个字符")
            return
        }
        if (creating) return
        creating = true
        scope.launch {
            try {
                val tag = Api.createTag(n)
                newName = ""
                showCreate = false
                toast("标签 #${tag.name} 已就绪")
                reload++
            } catch (e: ApiException) {
                toast(e.message ?: "创建失败")
            } catch (_: Exception) {
                toast("创建失败")
            }
            creating = false
        }
    }

    fun deleteTag(t: Tag) {
        scope.launch {
            try {
                Api.deleteTag(t.id)
                tags = tags.filter { it.id != t.id }
                app.bumpRefresh()
                toast("标签已删除")
            } catch (e: ApiException) {
                toast(e.message ?: "删除失败")
            } catch (_: Exception) {
                toast("删除失败")
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "标签",
                largeTitle = "标签",
                subtitle = "点击标签，看看大家都在聊什么",
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = { if (app.me == null) onOpenAuth() else showCreate = true }) {
                        Icon(MiuixIcons.Add, "新建标签", tint = cs.onSurface)
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> LoadingBox(Modifier.padding(top = 40.dp))
                error != null -> ErrorBox(message = error ?: "加载失败", onRetry = { reload++ }, modifier = Modifier.padding(top = 30.dp))
                tags.isEmpty() -> EmptyBox("还没有标签，点右上角「+」创建第一个吧")
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .overScrollVertical(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(tags, key = { it.id }) { tag ->
                        Card(
                            modifier = Modifier.fillMaxWidth().animateItem(),
                            cornerRadius = 16.dp,
                            colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                            pressFeedbackType = PressFeedbackType.Sink,
                            onClick = { onOpenTag(tag.name) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "#${tag.name}",
                                        color = cs.onSurface,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "${formatCount(tag.postCount)} 篇帖子",
                                        color = cs.onSurfaceVariantSummary,
                                        fontSize = 12.sp,
                                    )
                                }
                                if (app.me != null && (tag.creatorUUID == app.me?.uuid || app.me?.creator == true)) {
                                    IconButton(onClick = { tagToDelete = tag }) {
                                        Icon(MiuixIcons.Delete, "删除标签", tint = cs.onSurfaceVariantSummary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OverlayDialog(
                show = showCreate,
                title = "新建标签",
                summary = "标签由所有用户共同创建，最多 20 个字符。",
                onDismissRequest = { if (!creating) showCreate = false },
            ) {
                Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                    TextField(
                        value = newName,
                        onValueChange = { if (it.length <= 24) newName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = "标签名",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(text = "取消", onClick = { if (!creating) showCreate = false }, modifier = Modifier.weight(1f))
                        Button(
                            onClick = { createTag() },
                            enabled = !creating && newName.isNotBlank(),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) { Text(if (creating) "创建中…" else "创建") }
                    }
                }
            }

            ConfirmDialog(
                show = tagToDelete != null,
                title = "删除标签",
                summary = "删除标签「#${tagToDelete?.name ?: ""}」后，该标签下的所有帖子、评论与附件都会被一并删除，无法恢复。",
                confirmText = "删除",
                danger = true,
                onDismiss = { tagToDelete = null },
                onConfirm = {
                    val t = tagToDelete
                    tagToDelete = null
                    if (t != null) deleteTag(t)
                },
            )
        }
    }
}

@Composable
fun TagPostsScreen(
    app: AppState,
    tag: String,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenTag: (String) -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(tag, reload, app.refreshTick, app.me?.uuid) {
        loading = posts.isEmpty()
        error = null
        try {
            posts = Api.posts(zone = "general", tag = tag, limit = 30)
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
                title = "标签 · #$tag",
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
                posts.isEmpty() -> EmptyBox("这个标签下还没有帖子")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().overScrollVertical(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(posts, key = { _, post -> post.id }) { index, post ->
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
    }
}
