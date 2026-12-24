package org.forumidea.free.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.forumidea.free.data.Api
import org.forumidea.free.data.AppState
import org.forumidea.free.data.DonationInfo
import org.forumidea.free.ui.component.DataUrlImage
import org.forumidea.free.ui.component.LoadingBox
import org.forumidea.free.ui.component.MarkdownText
import org.forumidea.free.util.formatDate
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
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val MIT_LICENSE = """MIT License

Copyright (c) 2026 浑水摸鱼论坛

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE."""

@Composable
private fun SimpleTopBar(title: String, onBack: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    TopAppBar(
        title = title,
        navigationIcon = { IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) } },
    )
}

// ── 开源协议 ──────────────────────────────────────────────────────────

@Composable
fun LicenseScreen(onBack: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    Scaffold(modifier = Modifier.fillMaxSize(), topBar = { SimpleTopBar("开源协议", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, insideMargin = PaddingValues(0.dp), colors = CardDefaults.defaultColors(color = cs.surfaceContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("客户端开源协议", color = cs.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "本应用（客户端）的功能与界面以 MIT 协议开源，可自由使用、修改与分发；后端服务、数据与配置不在开源范围内。",
                        color = cs.onSurfaceSecondary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    )
                }
            }
            Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, insideMargin = PaddingValues(0.dp), colors = CardDefaults.defaultColors(color = cs.surfaceContainer)) {
                Text(
                    text = MIT_LICENSE,
                    color = cs.onSurface,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

// ── 自愿捐赠 ──────────────────────────────────────────────────────────

@Composable
fun DonateScreen(onBack: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    var info by remember { mutableStateOf<DonationInfo?>(null) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        runCatching { Api.v2Site() }.onSuccess { info = it }
        loading = false
    }
    Scaffold(modifier = Modifier.fillMaxSize(), topBar = { SimpleTopBar("自愿捐赠", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when {
                loading -> LoadingBox()
                info == null || (info?.qr.isNullOrBlank() && info?.text.isNullOrBlank()) -> Text("暂未配置", color = cs.onSurfaceVariantSummary, fontSize = 14.sp)
                else -> {
                    if (!info?.text.isNullOrBlank()) {
                        Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, insideMargin = PaddingValues(0.dp), colors = CardDefaults.defaultColors(color = cs.surfaceContainer)) {
                            MarkdownText(text = info?.text ?: "", color = cs.onSurface, fontSize = 14.sp, lineHeight = 22.sp, modifier = Modifier.padding(16.dp))
                        }
                    }
                    if (!info?.qr.isNullOrBlank()) {
                        Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, insideMargin = PaddingValues(0.dp), colors = CardDefaults.defaultColors(color = cs.surfaceContainer)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                DataUrlImage(
                                    dataUrl = info?.qr ?: "",
                                    modifier = Modifier.fillMaxWidth(0.72f).aspectRatio(1f),
                                    cornerRadius = 16.dp,
                                    contentScale = ContentScale.Fit,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text("微信扫码 · 自愿捐赠", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 反馈 / 投稿 ───────────────────────────────────────────────────────

@Composable
fun FeedbackScreen(app: AppState, kind: String, onBack: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val isSuggestion = kind == "suggestion"
    var content by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { SimpleTopBar(if (isSuggestion) "功能投稿" else "反馈问题", onBack) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextField(
                value = content,
                onValueChange = { if (it.length <= 1000) { content = it; error = null } },
                modifier = Modifier.fillMaxWidth(),
                label = if (isSuggestion) "想加什么功能？" else "遇到了什么问题？",
                useLabelAsPlaceholder = true,
                minLines = 6,
                maxLines = 10,
            )
            if (error != null) Text(error ?: "", color = cs.error, fontSize = 13.sp)
            Button(
                onClick = {
                    if (busy) return@Button
                    if (app.me == null) {
                        Toast.makeText(ctx, "请先登录", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val c = content.trim()
                    if (c.length < 5) {
                        error = "请把内容写清楚一点（至少 5 个字）"
                        return@Button
                    }
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            Api.submitFeedback(if (isSuggestion) "suggestion" else "feedback", "", "", "", c)
                            Toast.makeText(ctx, "已提交", Toast.LENGTH_SHORT).show()
                            onBack()
                        } catch (e: Exception) {
                            error = e.message ?: "提交失败"
                        }
                        busy = false
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text(if (busy) "提交中…" else "提交") }
        }
    }
}

// ── 封禁页（被封后登录可见）──────────────────────────────────────────

@Composable
fun BanScreen(app: AppState, onLogout: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = app.me ?: return
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        runCatching { Api.me() }.onSuccess { if (it != null) app.updateMe(it) }
    }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(cs.errorContainer), contentAlignment = Alignment.Center) {
            Icon(MiuixIcons.Lock, null, tint = cs.error, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("账号已被封禁", color = cs.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("@${me.uid} · ${me.name}", color = cs.onSurfaceVariantSummary, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))

        Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, insideMargin = PaddingValues(0.dp), colors = CardDefaults.defaultColors(color = cs.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text("封禁原因", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                    Spacer(Modifier.height(3.dp))
                    Text(me.banReason.ifBlank { "违反论坛规则" }, color = cs.onSurface, fontSize = 15.sp, lineHeight = 22.sp)
                }
                Column {
                    Text("封禁期限", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                    Spacer(Modifier.height(3.dp))
                    Text(if (me.bannedUntil == 0L) "永久封禁" else "解封时间 ${formatDate(me.bannedUntil)}", color = cs.onSurface, fontSize = 15.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        when (me.appealStatus) {
            "pending" -> Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, insideMargin = PaddingValues(0.dp), colors = CardDefaults.defaultColors(color = cs.tertiaryContainer)) {
                Text("申诉处理中，请耐心等待", color = cs.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center)
            }
            "rejected" -> Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, insideMargin = PaddingValues(0.dp), colors = CardDefaults.defaultColors(color = cs.errorContainer)) {
                Text("申诉未通过，无法再次申诉", color = cs.error, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center)
            }
            "approved" -> {
                Button(
                    onClick = { reload++ },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) { Text("申诉已通过，刷新") }
            }
            else -> {
                Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, insideMargin = PaddingValues(0.dp), colors = CardDefaults.defaultColors(color = cs.surfaceContainer)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("认为误封？提交申诉", color = cs.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        TextField(
                            value = text,
                            onValueChange = { if (it.length <= 1000) { text = it; error = null } },
                            modifier = Modifier.fillMaxWidth(),
                            label = "申诉理由",
                            useLabelAsPlaceholder = true,
                            minLines = 4,
                            maxLines = 8,
                        )
                        if (error != null) Text(error ?: "", color = cs.error, fontSize = 12.sp)
                        Button(
                            onClick = {
                                if (busy) return@Button
                                val c = text.trim()
                                if (c.length < 5) {
                                    error = "请把申诉理由写清楚一点（至少 5 个字）"
                                    return@Button
                                }
                                busy = true
                                error = null
                                scope.launch {
                                    try {
                                        Api.appeal(c)
                                        toast("申诉已提交")
                                        reload++
                                    } catch (e: Exception) {
                                        error = e.message ?: "提交失败"
                                    }
                                    busy = false
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) { Text(if (busy) "提交中…" else "提交申诉") }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        TextButton(text = "退出登录", onClick = onLogout, colors = ButtonDefaults.textButtonColors(color = cs.secondaryContainer, textColor = cs.onSurfaceVariantSummary))
    }
}
