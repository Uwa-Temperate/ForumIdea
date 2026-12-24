package org.forumidea.free.ui.screen

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.forumidea.free.data.AdminInjection
import org.forumidea.free.data.PersonItem
import org.forumidea.free.data.Api
import org.forumidea.free.data.AppState
import org.forumidea.free.data.ReportItem
import org.forumidea.free.ui.component.ActionChip
import org.forumidea.free.ui.component.CreatorBadge
import org.forumidea.free.ui.component.DataUrlImage
import org.forumidea.free.ui.component.ForumAvatar
import org.forumidea.free.ui.component.EmptyState
import org.forumidea.free.ui.component.ErrorBox
import org.forumidea.free.ui.component.LoadingBox
import org.forumidea.free.ui.component.pressScale
import org.forumidea.free.util.formatDate
import org.forumidea.free.util.readFileAsDataUrl
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.icon.extended.Promotions
import top.yukonga.miuix.kmp.icon.extended.Report
import top.yukonga.miuix.kmp.icon.extended.Unlock
import top.yukonga.miuix.kmp.icon.extended.Update
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class AdminTabItem(val label: String, val icon: ImageVector)

private val ADMIN_TABS = listOf(
    AdminTabItem("受理", MiuixIcons.Report),
    AdminTabItem("封禁", MiuixIcons.Lock),
    AdminTabItem("用户", MiuixIcons.Contacts),
    AdminTabItem("热注入", MiuixIcons.Promotions),
    AdminTabItem("版本", MiuixIcons.Update),
    AdminTabItem("捐赠", MiuixIcons.Favorites),
)
private val KIND_LABEL = mapOf("report" to "举报", "feedback" to "反馈", "suggestion" to "投稿", "appeal" to "申诉")
private val STATUS_LABEL = mapOf("open" to "待处理", "accepted" to "已受理", "rejected" to "已拒绝")

@Composable
fun AdminScreen(app: AppState, onBack: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "管理后台",
                navigationIcon = { IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) } },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(ADMIN_TABS) { i, item ->
                    val selected = tab == i
                    Surface(
                        onClick = { tab = i },
                        shape = RoundedCornerShape(50),
                        color = if (selected) cs.primary else cs.surfaceContainer,
                        contentColor = if (selected) cs.onPrimary else cs.onSurfaceVariantSummary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(item.icon, null, tint = if (selected) cs.onPrimary else cs.onSurfaceVariantSummary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = item.label,
                                color = if (selected) cs.onPrimary else cs.onSurfaceVariantSummary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
            when (tab) {
                0 -> ReportsTab(app)
                1 -> BanTab()
                2 -> UsersTab()
                3 -> InjectionsTab()
                4 -> VersionTab()
                else -> DonationTab()
            }
        }
    }
}

@Composable
private fun Tile(icon: ImageVector, tint: Color, bg: Color) {
    Box(
        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun SoftButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        cornerRadius = 50.dp,
        insideMargin = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            color = cs.secondaryContainer,
            disabledColor = cs.secondaryContainer,
            contentColor = cs.onSurface,
            disabledContentColor = cs.onSurfaceVariantSummary,
        ),
    ) {
        if (icon != null) {
            Icon(icon, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PrimaryButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        cornerRadius = 50.dp,
        insideMargin = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColorsPrimary(),
    ) {
        if (icon != null) {
            Icon(icon, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ── 受理：举报 / 反馈 / 投稿 / 申诉 ───────────────────────────────────

@Composable
private fun ReportsTab(app: AppState) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    var list by remember { mutableStateOf<List<ReportItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var target by remember { mutableStateOf<Pair<ReportItem, String>?>(null) }

    LaunchedEffect(reload) {
        loading = list.isEmpty()
        error = null
        try {
            list = Api.adminReports()
        } catch (e: Exception) {
            error = e.message ?: "加载失败"
        }
        loading = false
    }

    Box(Modifier.fillMaxSize()) {
        when {
            loading -> LoadingBox(Modifier.padding(top = 30.dp))
            error != null -> ErrorBox(message = error ?: "加载失败", onRetry = { reload++ })
            list.isEmpty() -> EmptyState(icon = MiuixIcons.Info, title = "暂无记录")
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(list, key = { it.id }) { r ->
                    val (tint, bg, icon) = when (r.kind) {
                        "report" -> Triple(cs.error, cs.errorContainer, MiuixIcons.Report)
                        "appeal" -> Triple(cs.error, cs.errorContainer, MiuixIcons.Unlock)
                        "suggestion" -> Triple(cs.primary, cs.tertiaryContainer, MiuixIcons.Promotions)
                        else -> Triple(cs.primary, cs.tertiaryContainer, MiuixIcons.Favorites)
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Tile(icon = icon, tint = tint, bg = bg)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = KIND_LABEL[r.kind] ?: r.kind,
                                            color = cs.onSurface,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        val open = r.status == "open"
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (open) cs.errorContainer else cs.secondaryContainer)
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = STATUS_LABEL[r.status] ?: r.status,
                                                color = if (open) cs.error else cs.onSurfaceVariantSummary,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = (if (r.reporterName.isNotBlank()) "来自 ${r.reporterName} · " else "") + formatDate(r.createdAt),
                                        color = cs.onSurfaceVariantSummary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (r.targetExcerpt.isNotBlank() || r.targetName.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = cs.secondaryVariant,
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        if (r.targetName.isNotBlank()) {
                                            Text(
                                                text = "对象 · ${r.targetName}",
                                                color = cs.primary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                        if (r.targetExcerpt.isNotBlank()) {
                                            if (r.targetName.isNotBlank()) Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = r.targetExcerpt,
                                                color = cs.onSurfaceSecondary,
                                                fontSize = 12.5.sp,
                                                lineHeight = 18.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = r.content.ifBlank { "（无内容）" },
                                color = cs.onSurface,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                            )
                            if (r.reply.isNotBlank()) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Text("回复", color = cs.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.width(6.dp))
                                    Text(r.reply, color = cs.onSurfaceSecondary, fontSize = 12.5.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f))
                                }
                            }
                            if (r.status == "open") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                                ) {
                                    SoftButton(text = "拒绝", icon = MiuixIcons.Close, modifier = Modifier.width(104.dp)) { target = r to "reject" }
                                    PrimaryButton(text = "受理", icon = MiuixIcons.Ok, modifier = Modifier.width(104.dp)) { target = r to "accept" }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    target?.let { (r, action) ->
        HandleReportDialog(
            app = app,
            item = r,
            action = action,
            onDismiss = { target = null },
            onDone = {
                target = null
                reload++
                Toast.makeText(ctx, "已处理", Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun HandleReportDialog(
    app: AppState,
    item: ReportItem,
    action: String,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var reply by remember { mutableStateOf("") }
    var banDays by remember { mutableStateOf("") }
    var banReason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val accept = action == "accept"
    val canBan = accept && item.kind == "report" && item.targetUuid.isNotBlank() && item.targetUuid != app.me?.uuid

    OverlayDialog(
        show = true,
        title = if (accept) "受理${KIND_LABEL[item.kind] ?: ""}" else "拒绝${KIND_LABEL[item.kind] ?: ""}",
        summary = if (item.kind == "appeal") (if (accept) "接受申诉，账号解封" else "拒绝后该用户不能再申诉") else null,
        onDismissRequest = { if (!busy) onDismiss() },
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextField(
                value = reply,
                onValueChange = { if (it.length <= 500) { reply = it; error = null } },
                modifier = Modifier.fillMaxWidth(),
                label = "回复（可选）",
                useLabelAsPlaceholder = true,
                minLines = 2,
                maxLines = 4,
            )
            if (canBan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(MiuixIcons.Lock, null, tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("同时封禁（留空不封，0 为永久）", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                }
                TextField(
                    value = banDays,
                    onValueChange = { if (it.length <= 5 && it.all { c -> c.isDigit() }) banDays = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "封禁天数",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                if (banDays.isNotBlank()) {
                    TextField(
                        value = banReason,
                        onValueChange = { if (it.length <= 300) banReason = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = "封禁原因",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                    )
                }
            }
            if (error != null) Text(error ?: "", color = cs.error, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftButton(text = "取消", enabled = !busy, modifier = Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton(
                    text = if (busy) "处理中…" else "确定",
                    icon = if (accept) MiuixIcons.Ok else MiuixIcons.Close,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (busy) return@PrimaryButton
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                val days = if (canBan && banDays.isNotBlank()) banDays.toIntOrNull() ?: 0 else null
                                Api.adminHandleReport(item.id, action, reply.trim(), days, banReason.trim())
                                onDone()
                            } catch (e: Exception) {
                                error = e.message ?: "操作失败"
                            }
                            busy = false
                        }
                    },
                )
            }
        }
    }
}

// ── 封禁 / 解封 ──────────────────────────────────────────────────────

@Composable
private fun BanTab() {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var uid by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "form") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tile(icon = MiuixIcons.Lock, tint = cs.error, bg = cs.errorContainer)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("封禁 / 解封", color = cs.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text("天数留空或填 0 为永久封禁；被封用户可申诉一次", color = cs.onSurfaceVariantSummary, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    TextField(value = uid, onValueChange = { uid = it.trim(); error = null }, modifier = Modifier.fillMaxWidth(), label = "用户 UID 或 UUID", useLabelAsPlaceholder = true, singleLine = true)
                    TextField(value = reason, onValueChange = { if (it.length <= 300) reason = it }, modifier = Modifier.fillMaxWidth(), label = "封禁原因", useLabelAsPlaceholder = true, singleLine = true)
                    TextField(
                        value = days,
                        onValueChange = { if (it.length <= 5 && it.all { c -> c.isDigit() }) days = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = "封禁天数（0 或留空 = 永久）",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                    )
                    if (error != null) Text(error ?: "", color = cs.error, fontSize = 12.5.sp)
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SoftButton(
                            text = "解封",
                            icon = MiuixIcons.Unlock,
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (busy) return@SoftButton
                                val u = uid.trim()
                                if (u.isEmpty()) { error = "请填写用户"; return@SoftButton }
                                busy = true
                                error = null
                                scope.launch {
                                    try {
                                        Api.adminUnban(u)
                                        Toast.makeText(ctx, "已解封", Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        error = e.message ?: "操作失败"
                                    }
                                    busy = false
                                }
                            },
                        )
                        PrimaryButton(
                            text = if (busy) "处理中…" else "封禁",
                            icon = MiuixIcons.Lock,
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (busy) return@PrimaryButton
                                val u = uid.trim()
                                if (u.isEmpty()) { error = "请填写用户"; return@PrimaryButton }
                                busy = true
                                error = null
                                scope.launch {
                                    try {
                                        Api.adminBan(u, reason.trim(), days.toIntOrNull() ?: 0)
                                        Toast.makeText(ctx, "已封禁", Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        error = e.message ?: "操作失败"
                                    }
                                    busy = false
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

// ── 用户列表 ─────────────────────────────────────────────────────────

@Composable
private fun UsersTab() {
    val cs = MiuixTheme.colorScheme
    var list by remember { mutableStateOf<List<PersonItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(reload) {
        loading = list.isEmpty()
        error = null
        try {
            list = Api.people()
        } catch (e: Exception) {
            error = e.message ?: "加载失败"
        }
        loading = false
    }

    Box(Modifier.fillMaxSize()) {
        when {
            loading -> LoadingBox(Modifier.padding(top = 30.dp))
            error != null -> ErrorBox(message = error ?: "加载失败", onRetry = { reload++ })
            else -> {
                val q = query.trim()
                val filtered = list.filter { q.isBlank() || it.user.name.contains(q, true) || it.user.uid.contains(q, true) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "search") {
                        TextField(
                            value = query,
                            onValueChange = { if (it.length <= 30) query = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = "搜索昵称 / UID",
                            useLabelAsPlaceholder = true,
                            singleLine = true,
                        )
                    }
                    item(key = "count") {
                        Text("共 ${filtered.size} 位用户", color = cs.onSurfaceVariantSummary, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                    if (filtered.isEmpty()) {
                        item(key = "empty") { EmptyState(icon = MiuixIcons.Contacts, title = "没有找到用户") }
                    } else {
                        items(filtered, key = { it.user.uuid }) { p ->
                            val u = p.user
                            Card(
                                modifier = Modifier.fillMaxWidth().pressScale(0.985f).animateItem(),
                                cornerRadius = 20.dp,
                                insideMargin = PaddingValues(0.dp),
                                colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ForumAvatar(avatar = u.avatar, name = u.name, size = 42.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = u.name.ifBlank { "用户" },
                                                color = cs.onSurface,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (u.creator) {
                                                Spacer(Modifier.width(4.dp))
                                                CreatorBadge(14.dp)
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "@${u.uid} · 注册于 ${formatDate(u.createdAt).take(10)}",
                                            color = cs.onSurfaceVariantSummary,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (u.banned) {
                                        Box(
                                            modifier = Modifier.clip(RoundedCornerShape(50)).background(cs.errorContainer).padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Text("已封禁", color = cs.error, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    } else if (!u.creator && p.mutual) {
                                        Box(
                                            modifier = Modifier.clip(RoundedCornerShape(50)).background(cs.tertiaryContainer).padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Text("互关", color = cs.primary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 热注入 ───────────────────────────────────────────────────────────

private const val INJECT_SAMPLE = """{"container":"dialog","title":"标题","content":[{"type":"text","text":"内容"}],"buttons":[{"text":"知道了","style":"primary","action":{"type":"close"}}]}"""

@Composable
private fun InjectionsTab() {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<AdminInjection>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var showNew by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var targetUid by remember { mutableStateOf("") }
    var payload by remember { mutableStateOf(INJECT_SAMPLE) }
    var busy by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reload) {
        loading = list.isEmpty()
        error = null
        try {
            list = Api.adminInjections()
        } catch (e: Exception) {
            error = e.message ?: "加载失败"
        }
        loading = false
    }

    Box(Modifier.fillMaxSize()) {
        when {
            loading -> LoadingBox(Modifier.padding(top = 30.dp))
            error != null -> ErrorBox(message = error ?: "加载失败", onRetry = { reload++ })
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "new") {
                    PrimaryButton(
                        text = "新建弹窗",
                        icon = MiuixIcons.Add,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showNew = true; formError = null },
                    )
                }
                if (list.isEmpty()) {
                    item(key = "empty") { EmptyState(icon = MiuixIcons.Promotions, title = "暂无弹窗") }
                } else {
                    items(list, key = { it.id }) { i ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            insideMargin = PaddingValues(0.dp),
                            colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Tile(icon = MiuixIcons.Promotions, tint = cs.primary, bg = cs.tertiaryContainer)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = i.name.ifBlank { "弹窗" },
                                            color = cs.onSurface,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = (if (i.targetUuid.isBlank()) "全员可见" else "指定用户") + " · " + formatDate(i.createdAt),
                                            color = if (i.targetUuid.isBlank()) cs.primary else cs.onSurfaceVariantSummary,
                                            fontSize = 11.5.sp,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching { Api.adminDeleteInjection(i.id) }
                                                    .onSuccess { reload++ }
                                                    .onFailure { Toast.makeText(ctx, it.message ?: "删除失败", Toast.LENGTH_SHORT).show() }
                                            }
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(MiuixIcons.Delete, "删除弹窗", tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(19.dp))
                                    }
                                }
                                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = cs.secondaryVariant) {
                                    Text(
                                        text = i.raw,
                                        color = cs.onSurfaceSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNew) {
        OverlayDialog(
            show = true,
            title = "新建弹窗",
            summary = "目标用户留空则全员可见",
            onDismissRequest = { if (!busy) showNew = false },
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(value = name, onValueChange = { if (it.length <= 60) name = it }, modifier = Modifier.fillMaxWidth(), label = "名称", useLabelAsPlaceholder = true, singleLine = true)
                TextField(value = targetUid, onValueChange = { targetUid = it.trim() }, modifier = Modifier.fillMaxWidth(), label = "目标用户 UID（可选）", useLabelAsPlaceholder = true, singleLine = true)
                TextField(
                    value = payload,
                    onValueChange = { if (it.length <= 40000) { payload = it; formError = null } },
                    modifier = Modifier.fillMaxWidth(),
                    label = "界面描述 JSON",
                    useLabelAsPlaceholder = true,
                    minLines = 6,
                    maxLines = 12,
                )
                if (formError != null) Text(formError ?: "", color = cs.error, fontSize = 12.sp)
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SoftButton(text = "取消", enabled = !busy, modifier = Modifier.weight(1f), onClick = { showNew = false })
                    PrimaryButton(
                        text = if (busy) "发布中…" else "发布",
                        icon = MiuixIcons.Promotions,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (busy) return@PrimaryButton
                            busy = true
                            formError = null
                            scope.launch {
                                try {
                                    Api.adminCreateInjection(name.trim().ifBlank { "弹窗" }, targetUid.trim(), payload.trim())
                                    showNew = false
                                    reload++
                                } catch (e: Exception) {
                                    formError = e.message ?: "发布失败"
                                }
                                busy = false
                            }
                        },
                    )
                }
            }
        }
    }
}

// ── 版本发布 ─────────────────────────────────────────────────────────

@Composable
private fun VersionTab() {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "form") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tile(icon = MiuixIcons.Update, tint = cs.primary, bg = cs.tertiaryContainer)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("发布新版本", color = cs.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text("客户端发现更高的版本号时会提示更新，并在应用内下载安装", color = cs.onSurfaceVariantSummary, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    TextField(value = code, onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) code = it }, modifier = Modifier.fillMaxWidth(), label = "versionCode（整数）", useLabelAsPlaceholder = true, singleLine = true)
                    TextField(value = name, onValueChange = { if (it.length <= 40) name = it }, modifier = Modifier.fillMaxWidth(), label = "versionName（如 2.0.2）", useLabelAsPlaceholder = true, singleLine = true)
                    TextField(value = url, onValueChange = { if (it.length <= 300) url = it }, modifier = Modifier.fillMaxWidth(), label = "APK 地址（可留空）", useLabelAsPlaceholder = true, singleLine = true)
                    TextField(value = note, onValueChange = { if (it.length <= 500) note = it }, modifier = Modifier.fillMaxWidth(), label = "更新说明（可选）", useLabelAsPlaceholder = true, minLines = 2, maxLines = 4)
                    if (error != null) Text(error ?: "", color = cs.error, fontSize = 12.5.sp)
                    PrimaryButton(
                        text = if (busy) "发布中…" else "发布版本",
                        icon = MiuixIcons.Update,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        onClick = {
                            if (busy) return@PrimaryButton
                            val c = code.toIntOrNull()
                            if (c == null || c < 1) { error = "请填写正确的 versionCode"; return@PrimaryButton }
                            if (name.trim().isEmpty()) { error = "请填写 versionName"; return@PrimaryButton }
                            busy = true
                            error = null
                            scope.launch {
                                try {
                                    Api.adminPublishVersion(c, name.trim(), url.trim(), note.trim())
                                    Toast.makeText(ctx, "已发布", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    error = e.message ?: "发布失败"
                                }
                                busy = false
                            }
                        },
                    )
                }
            }
        }
    }
}

// ── 捐赠配置 ─────────────────────────────────────────────────────────

@Composable
private fun DonationTab() {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var qr by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val d = runCatching { readFileAsDataUrl(ctx, uri) }.getOrNull()
            if (d != null) qr = d.first else error = "图片读取失败"
        }
    }

    LaunchedEffect(Unit) {
        if (!loaded) {
            runCatching { Api.v2Site() }.onSuccess { text = it.text; qr = it.qr }
            loaded = true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "form") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tile(icon = MiuixIcons.Favorites, tint = cs.primary, bg = cs.tertiaryContainer)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("自愿捐赠", color = cs.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text("捐赠页展示的说明文字与微信收款码", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    TextField(value = text, onValueChange = { if (it.length <= 300) text = it }, modifier = Modifier.fillMaxWidth(), label = "捐赠说明", useLabelAsPlaceholder = true, minLines = 2, maxLines = 4)
                    if (qr.isNotBlank()) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            DataUrlImage(
                                dataUrl = qr,
                                modifier = Modifier.size(168.dp).aspectRatio(1f).clip(RoundedCornerShape(16.dp)),
                                cornerRadius = 16.dp,
                                contentScale = ContentScale.Fit,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(cs.secondaryVariant)
                                .border(1.dp, cs.dividerLine, RoundedCornerShape(16.dp))
                                .clickable { runCatching { pick.launch("image/*") } },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(MiuixIcons.Photos, null, tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.height(6.dp))
                                Text("未设置收款码，点击选择", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionChip(
                            text = if (qr.isBlank()) "选择收款码" else "更换收款码",
                            icon = MiuixIcons.Photos,
                            selected = qr.isBlank(),
                            onClick = { runCatching { pick.launch("image/*") } },
                        )
                        if (qr.isNotBlank()) {
                            ActionChip(
                                text = "移除",
                                icon = MiuixIcons.Close,
                                danger = true,
                                onClick = { qr = "" },
                            )
                        }
                    }
                    if (error != null) Text(error ?: "", color = cs.error, fontSize = 12.5.sp)
                    PrimaryButton(
                        text = if (busy) "保存中…" else "保存",
                        icon = MiuixIcons.Ok,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        onClick = {
                            if (busy) return@PrimaryButton
                            busy = true
                            error = null
                            scope.launch {
                                try {
                                    Api.adminSaveDonation(text.trim(), qr)
                                    Toast.makeText(ctx, "已保存", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    error = e.message ?: "保存失败"
                                }
                                busy = false
                            }
                        },
                    )
                }
            }
        }
    }
}
