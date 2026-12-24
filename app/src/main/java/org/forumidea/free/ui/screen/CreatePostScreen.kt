package org.forumidea.free.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.forumidea.free.data.Api
import org.forumidea.free.data.ApiException
import org.forumidea.free.data.AppState
import org.forumidea.free.data.Attachment
import org.forumidea.free.data.Post
import org.forumidea.free.data.Tag
import org.forumidea.free.ui.component.ActionChip
import org.forumidea.free.ui.component.AgeGateDialog
import org.forumidea.free.ui.component.DataUrlImage
import org.forumidea.free.ui.component.TagPill
import org.forumidea.free.util.AudioRecorder
import org.forumidea.free.util.MAX_ATTACHMENTS
import org.forumidea.free.util.MAX_AUDIOS
import org.forumidea.free.util.MAX_IMAGES
import org.forumidea.free.util.RECORD_MAX_SECONDS
import org.forumidea.free.util.TOTAL_ATTACH_MAX_CHARS
import org.forumidea.free.util.audioAttachmentFromFile
import org.forumidea.free.util.compressImageAttachment
import org.forumidea.free.util.readAudioAttachment
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Image
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.Mic
import top.yukonga.miuix.kmp.icon.extended.Music
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.icon.extended.Tasks
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePostScreen(
    app: AppState,
    onPosted: (Post) -> Unit,
    onOpenAuth: () -> Unit,
    quoteId: String = "",
    quoteLabel: String = "",
    relayRootId: String = "",
    relayLabel: String = "",
    onClearPrefill: () -> Unit = {},
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var zone by remember { mutableStateOf("general") }
    var showAgeGate by remember { mutableStateOf(false) }
    var selectedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var tagInput by remember { mutableStateOf("") }
    var allTags by remember { mutableStateOf<List<Tag>>(emptyList()) }
    var attachments by remember { mutableStateOf<List<Attachment>>(emptyList()) }
    var processing by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // 2.0：私密 / 投票 / 接龙 / 表情包
    var isPrivate by remember { mutableStateOf(false) }
    var pollEnabled by remember { mutableStateOf(false) }
    var pollOptions by remember { mutableStateOf(listOf("", "")) }
    var relayStarter by remember { mutableStateOf(false) }
    var showStickers by remember { mutableStateOf(false) }

    // 录音状态
    val recorder = remember { AudioRecorder(ctx) }
    var recording by remember { mutableStateOf(false) }
    var recElapsed by remember { mutableIntStateOf(0) }
    var recCount by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose { recorder.cancel() }
    }

    fun toast(msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    fun usedChars(list: List<Attachment>): Int = list.sumOf { it.data.length + it.thumb.length }

    LaunchedEffect(Unit) {
        runCatching { Api.tags() }.onSuccess { allTags = it }
    }

    fun addTag(raw: String) {
        val t = raw.trim().removePrefix("#").trim()
        if (t.isEmpty()) return
        if (t.length > 20) {
            toast("标签最多 20 个字符")
            return
        }
        if (selectedTags.size >= 5) {
            toast("标签最多 5 个")
            return
        }
        if (selectedTags.any { it.equals(t, ignoreCase = true) }) {
            tagInput = ""
            return
        }
        selectedTags = selectedTags + t
        tagInput = ""
    }

    // 图片选择
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            processing = true
            var list = attachments
            var err: String? = null
            for (uri in uris) {
                if (list.count { it.isImage } >= MAX_IMAGES) {
                    err = "图片最多 $MAX_IMAGES 张"
                    break
                }
                if (list.size >= MAX_ATTACHMENTS) {
                    err = "附件最多 $MAX_ATTACHMENTS 个"
                    break
                }
                val res = withContext(Dispatchers.IO) { runCatching { compressImageAttachment(ctx, uri) } }
                res.onSuccess { a ->
                    if (usedChars(list) + a.data.length + a.thumb.length > TOTAL_ATTACH_MAX_CHARS) {
                        err = "附件总大小超出限制，请减少或换更小的图片"
                    } else {
                        list = list + a
                    }
                }.onFailure { err = it.message ?: "图片处理失败" }
            }
            attachments = list
            processing = false
            if (err != null) toast(err!!)
        }
    }

    // 音频文件选择
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            processing = true
            var err: String? = null
            val res = withContext(Dispatchers.IO) { runCatching { readAudioAttachment(ctx, uri) } }
            res.onSuccess { a ->
                if (attachments.count { it.isAudio } >= MAX_AUDIOS) {
                    err = "音频最多 $MAX_AUDIOS 个"
                } else if (attachments.size >= MAX_ATTACHMENTS) {
                    err = "附件最多 $MAX_ATTACHMENTS 个"
                } else if (usedChars(attachments) + a.data.length > TOTAL_ATTACH_MAX_CHARS) {
                    err = "附件总大小超出限制"
                } else {
                    attachments = attachments + a
                }
            }.onFailure { err = it.message ?: "音频读取失败" }
            processing = false
            if (err != null) toast(err!!)
        }
    }

    fun startRecording() {
        if (recording || processing) return
        if (attachments.count { it.isAudio } >= MAX_AUDIOS) {
            toast("音频最多 $MAX_AUDIOS 个")
            return
        }
        if (attachments.size >= MAX_ATTACHMENTS) {
            toast("附件最多 $MAX_ATTACHMENTS 个")
            return
        }
        try {
            recorder.start()
            recElapsed = 0
            recording = true
        } catch (e: Exception) {
            recorder.cancel()
            toast("无法开始录音，请检查麦克风是否被占用")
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
        val seconds = recElapsed
        if (file == null || seconds < 1) {
            file?.delete()
            toast("录音太短了")
            return
        }
        scope.launch {
            processing = true
            var err: String? = null
            val stamp = java.text.SimpleDateFormat("MMdd_HHmmss", Locale.CHINA).format(java.util.Date())
            val res = withContext(Dispatchers.IO) { runCatching { audioAttachmentFromFile(ctx, file, "录音_$stamp.m4a", "audio/mp4") } }
            res.onSuccess { a ->
                if (usedChars(attachments) + a.data.length > TOTAL_ATTACH_MAX_CHARS) {
                    err = "附件总大小超出限制"
                } else {
                    attachments = attachments + a
                    recCount++
                }
            }.onFailure { err = it.message ?: "录音保存失败" }
            runCatching { file.delete() }
            processing = false
            if (err != null) toast(err!!)
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording() else toast("需要麦克风权限才能录音")
    }

    LaunchedEffect(recording) {
        if (recording) {
            while (recording && recElapsed < RECORD_MAX_SECONDS) {
                delay(1000)
                recElapsed++
            }
            if (recording && recElapsed >= RECORD_MAX_SECONDS) {
                finishRecording(true)
                toast("已达到最长录音时间（2 分钟）")
            }
        }
    }

    fun publish() {
        if (publishing || processing || recording) return
        if (app.me == null) {
            onOpenAuth()
            return
        }
        val t = title.trim()
        val c = content.trim()
        val pollTexts = if (pollEnabled) pollOptions.map { it.trim() }.filter { it.isNotEmpty() } else emptyList()
        if (relayRootId.isNotBlank()) {
            if (t.isEmpty() && c.isEmpty()) {
                toast("写点接龙内容吧")
                return
            }
        } else if (t.isEmpty() && c.isEmpty() && attachments.isEmpty() && pollTexts.isEmpty()) {
            toast("写点什么，或者添加图片 / 音频再发布吧")
            return
        }
        if (pollEnabled && pollTexts.size < 2) {
            toast("投票至少填 2 个选项")
            return
        }
        publishing = true
        error = null
        scope.launch {
            try {
                val post = Api.createPost(
                    title = t,
                    content = c,
                    zone = zone,
                    tags = selectedTags,
                    attachments = attachments,
                    visibility = if (isPrivate) "private" else "public",
                    quoteId = quoteId,
                    poll = if (pollEnabled) pollTexts else null,
                    relay = relayStarter && relayRootId.isBlank(),
                    relayRootId = relayRootId,
                )
                app.bumpRefresh()
                title = ""
                content = ""
                zone = "general"
                selectedTags = emptyList()
                tagInput = ""
                attachments = emptyList()
                isPrivate = false
                pollEnabled = false
                pollOptions = listOf("", "")
                relayStarter = false
                publishing = false
                onClearPrefill()
                toast("发布成功")
                onPosted(post)
            } catch (e: ApiException) {
                if (e.status == 401 && e.code != "LOGIN_REQUIRED") app.sessionExpired()
                error = e.message ?: "发布失败"
                publishing = false
            } catch (e: Exception) {
                error = "发布失败：${e.message ?: "未知错误"}"
                publishing = false
            }
        }
    }

    val fieldColors = TextFieldDefaults.textFieldColors(
        backgroundColor = cs.secondaryVariant,
        labelColor = cs.onSurfaceVariantSummary,
        borderColor = cs.primary,
    )

    if (app.me == null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { TopAppBar(title = "发布新帖", largeTitle = "发布新帖") },
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("登录后才能发帖", color = cs.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "注册一个账号，就可以发文字、图片和音频。",
                    color = cs.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onOpenAuth,
                    cornerRadius = 23.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) { Text("去登录 / 注册", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        return
    }

    val imageCount = attachments.count { it.isImage }
    val audioCount = attachments.count { it.isAudio }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "发布新帖",
                largeTitle = "发布新帖",
                subtitle = "文字 · 图片 · 音频（不支持视频）",
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .overScrollVertical(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // ── 正文卡：标题 + 正文 + 分区 ──
                item(key = "composer") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 26.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "写点什么",
                                    color = cs.onSurface,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${content.length} / 5000",
                                    color = cs.onSurfaceVariantSummary,
                                    fontSize = 11.sp,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            TextField(
                                value = title,
                                onValueChange = { if (it.length <= 80) title = it; error = null },
                                modifier = Modifier.fillMaxWidth(),
                                colors = fieldColors,
                                cornerRadius = 16.dp,
                                label = "标题",
                                useLabelAsPlaceholder = true,
                                singleLine = true,
                            )
                            Spacer(Modifier.height(10.dp))
                            TextField(
                                value = content,
                                onValueChange = { if (it.length <= 5000) content = it; error = null },
                                modifier = Modifier.fillMaxWidth(),
                                colors = fieldColors,
                                cornerRadius = 16.dp,
                                label = "正文",
                                useLabelAsPlaceholder = true,
                                minLines = 5,
                                maxLines = 10,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(cs.tertiaryContainer)
                                        .clickable(enabled = !processing && !recording && attachments.size < MAX_ATTACHMENTS) { showStickers = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    StickerGlyph(Modifier.size(20.dp), cs.primary)
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "发布到",
                                color = cs.onSurfaceVariantSummary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(8.dp))
                            TabRow(
                                tabs = listOf("综合", "18+ 禁区"),
                                selectedTabIndex = if (zone == "adult18") 1 else 0,
                                onTabSelected = { idx ->
                                    if (idx == 1) {
                                        if (zone != "adult18") {
                                            if (app.adultConfirmed) zone = "adult18" else showAgeGate = true
                                        }
                                    } else {
                                        zone = "general"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = TabRowDefaults.tabRowColors(
                                    backgroundColor = cs.secondaryVariant,
                                    contentColor = cs.onSurfaceVariantSummary,
                                    selectedBackgroundColor = cs.primary,
                                    selectedContentColor = cs.onPrimary,
                                ),
                                minWidth = 90.dp,
                                height = 38.dp,
                                cornerRadius = 19.dp,
                                itemSpacing = 4.dp,
                            )
                            if (zone == "adult18") {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = cs.errorContainer,
                                    contentColor = cs.error,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(MiuixIcons.Lock, null, tint = cs.error, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "本帖将发布到 18+ 分区（仅登录用户可见）",
                                            color = cs.error,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                            // 2.0：私密 / 接龙 / 投票 / 引用
                            Spacer(Modifier.height(16.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ActionChip(
                                    text = "仅自己可见",
                                    icon = MiuixIcons.Lock,
                                    selected = isPrivate,
                                ) { isPrivate = !isPrivate }
                                if (relayRootId.isBlank()) {
                                    ActionChip(
                                        text = "发起接龙",
                                        icon = MiuixIcons.Share,
                                        selected = relayStarter,
                                    ) {
                                        relayStarter = !relayStarter
                                        if (relayStarter) pollEnabled = false
                                    }
                                }
                                ActionChip(
                                    text = "发起投票",
                                    icon = MiuixIcons.Tasks,
                                    selected = pollEnabled,
                                ) {
                                    pollEnabled = !pollEnabled
                                    if (pollEnabled) {
                                        relayStarter = false
                                        if (pollOptions.size < 2) pollOptions = listOf("", "")
                                    }
                                }
                            }
                            if (quoteId.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = cs.tertiaryContainer, contentColor = cs.primary) {
                                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("引用 @$quoteLabel", color = cs.primary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        TextButton(text = "取消", onClick = onClearPrefill, colors = ButtonDefaults.textButtonColors(color = Color.Transparent, textColor = cs.primary))
                                    }
                                }
                            }
                            if (relayRootId.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = cs.tertiaryContainer, contentColor = cs.primary) {
                                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("参与接龙 @$relayLabel", color = cs.primary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        TextButton(text = "取消", onClick = onClearPrefill, colors = ButtonDefaults.textButtonColors(color = Color.Transparent, textColor = cs.primary))
                                    }
                                }
                            }
                            if (pollEnabled) {
                                Spacer(Modifier.height(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pollOptions.forEachIndexed { i, v ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(12.dp).clip(CircleShape).background(pollOptColor(i)))
                                            Spacer(Modifier.width(8.dp))
                                            TextField(
                                                value = v,
                                                onValueChange = { nv -> if (nv.length <= 60) pollOptions = pollOptions.toMutableList().also { it[i] = nv } },
                                                modifier = Modifier.weight(1f),
                                                colors = fieldColors,
                                                cornerRadius = 14.dp,
                                                label = "选项 ${i + 1}",
                                                useLabelAsPlaceholder = true,
                                                singleLine = true,
                                            )
                                            if (pollOptions.size > 2) {
                                                Spacer(Modifier.width(4.dp))
                                                IconButton(onClick = { pollOptions = pollOptions.filterIndexed { idx, _ -> idx != i } }, modifier = Modifier.size(34.dp)) {
                                                    Icon(MiuixIcons.Close, "删除选项", tint = cs.onSurfaceVariantSummary, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                    if (pollOptions.size < 8) {
                                        TextButton(
                                            text = "＋ 添加选项",
                                            onClick = { pollOptions = pollOptions + "" },
                                            colors = ButtonDefaults.textButtonColors(color = cs.secondaryContainer, textColor = cs.primary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── 标签卡 ──
                item(key = "tags") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "标签",
                                    color = cs.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${selectedTags.size} / 5",
                                    color = cs.onSurfaceVariantSummary,
                                    fontSize = 11.sp,
                                )
                            }
                            if (selectedTags.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    selectedTags.forEach { t ->
                                        TagPill(text = t, selected = true, onRemove = { selectedTags = selectedTags - t })
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextField(
                                    value = tagInput,
                                    onValueChange = { if (it.length <= 24) tagInput = it },
                                    modifier = Modifier.weight(1f),
                                    colors = fieldColors,
                                    cornerRadius = 16.dp,
                                    label = "输入标签，如 日常",
                                    useLabelAsPlaceholder = true,
                                    singleLine = true,
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { addTag(tagInput) },
                                    enabled = tagInput.isNotBlank() && selectedTags.size < 5,
                                    cornerRadius = 16.dp,
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                ) { Text("添加", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                            }
                            val suggestions = allTags.filter { tag -> selectedTags.none { it.equals(tag.name, true) } }.take(14)
                            if (suggestions.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                Text("已有标签 · 点一下添加", color = cs.onSurfaceVariantSummary, fontSize = 11.5.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    suggestions.forEach { tag ->
                                        TagPill(text = tag.name, onClick = { addTag(tag.name) })
                                    }
                                }
                            }
                        }
                    }
                }

                // ── 附件卡 ──
                item(key = "attachments") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = cs.surfaceContainer),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "附件",
                                    color = cs.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "图片 $imageCount/$MAX_IMAGES · 音频 $audioCount/$MAX_AUDIOS",
                                    color = cs.onSurfaceVariantSummary,
                                    fontSize = 11.sp,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AttachButton(
                                    icon = MiuixIcons.Image,
                                    label = "图片",
                                    enabled = !processing && !recording && imageCount < MAX_IMAGES && attachments.size < MAX_ATTACHMENTS,
                                    onClick = { imagePicker.launch("image/*") },
                                    modifier = Modifier.weight(1f),
                                )
                                AttachButton(
                                    icon = MiuixIcons.Music,
                                    label = "音频",
                                    enabled = !processing && !recording && audioCount < MAX_AUDIOS && attachments.size < MAX_ATTACHMENTS,
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                    modifier = Modifier.weight(1f),
                                )
                                AttachButton(
                                    icon = MiuixIcons.Mic,
                                    label = if (recording) "停止" else "录音",
                                    enabled = !processing && (recording || (audioCount < MAX_AUDIOS && attachments.size < MAX_ATTACHMENTS)),
                                    danger = recording,
                                    onClick = {
                                        if (recording) {
                                            finishRecording(true)
                                        } else {
                                            val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (ok) startRecording() else recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "支持图片与音频，不支持视频；单个音频约不超过 900KB。",
                                color = cs.onSurfaceVariantSummary,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                            )
                            if (recording) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = cs.errorContainer,
                                    contentColor = cs.error,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(cs.error))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "正在录音 ${formatElapsed(recElapsed)} / ${formatElapsed(RECORD_MAX_SECONDS)}",
                                            color = cs.error,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            text = "取消",
                                            onClick = { finishRecording(false) },
                                            colors = ButtonDefaults.textButtonColors(color = Color.Transparent, textColor = cs.error),
                                        )
                                    }
                                }
                            }

                            if (processing) {
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("正在处理附件…", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                                }
                            }

                            // 图片缩略图网格
                            if (imageCount > 0) {
                                Spacer(Modifier.height(12.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    attachments.forEachIndexed { index, att ->
                                        if (att.isImage) {
                                            Box(Modifier.size(84.dp).clip(RoundedCornerShape(16.dp))) {
                                                DataUrlImage(
                                                    dataUrl = att.thumb.ifEmpty { att.data },
                                                    modifier = Modifier.fillMaxSize(),
                                                    cornerRadius = 0.dp,
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.55f))
                                                        .clickable { attachments = attachments.filterIndexed { i, _ -> i != index } },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = MiuixIcons.Close,
                                                        contentDescription = "移除图片",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 音频条目
                            if (audioCount > 0) {
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    attachments.forEachIndexed { index, att ->
                                        if (att.isAudio) {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(16.dp),
                                                color = cs.secondaryVariant,
                                                contentColor = cs.onSurface,
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .background(cs.tertiaryContainer),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            imageVector = MiuixIcons.Music,
                                                            contentDescription = null,
                                                            tint = cs.primary,
                                                            modifier = Modifier.size(17.dp),
                                                        )
                                                    }
                                                    Spacer(Modifier.width(10.dp))
                                                    Column(Modifier.weight(1f)) {
                                                        Text(
                                                            text = att.name.ifEmpty { "音频" },
                                                            color = cs.onSurface,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = "音频 · " + org.forumidea.free.util.formatSize(att.size),
                                                            color = cs.onSurfaceVariantSummary,
                                                            fontSize = 11.sp,
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { attachments = attachments.filterIndexed { i, _ -> i != index } },
                                                        modifier = Modifier.size(34.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = MiuixIcons.Close,
                                                            contentDescription = "移除音频",
                                                            tint = cs.onSurfaceVariantSummary,
                                                            modifier = Modifier.size(16.dp),
                                                        )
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

                if (error != null) {
                    item(key = "error") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cs.errorContainer,
                            contentColor = cs.error,
                        ) {
                            Text(
                                text = error ?: "",
                                color = cs.error,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                // ── 发布按钮 ──
                item(key = "submit") {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Button(
                            onClick = { publish() },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            enabled = !publishing && !processing && !recording,
                            cornerRadius = 24.dp,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            if (publishing) {
                                CircularProgressIndicator(
                                    size = 16.dp,
                                    strokeWidth = 2.dp,
                                    colors = ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = cs.onPrimary),
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = if (publishing) "发布中…" else "发布帖子",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (recCount > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "本次已录制 $recCount 段音频",
                                color = cs.onSurfaceVariantSummary,
                                fontSize = 11.sp,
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
                    zone = "adult18"
                },
            )

            StickerManagerDialog(
                app = app,
                show = showStickers,
                onDismiss = { showStickers = false },
                onPick = { st ->
                    if (attachments.size >= MAX_ATTACHMENTS) {
                        toast("附件最多 $MAX_ATTACHMENTS 个")
                    } else if (usedChars(attachments) + st.data.length > TOTAL_ATTACH_MAX_CHARS) {
                        toast("附件总大小超出限制")
                    } else {
                        attachments = attachments + Attachment(
                            kind = "sticker",
                            name = st.name.ifBlank { "表情包" },
                            mime = "image/jpeg",
                            size = (st.data.length * 3L / 4L),
                            data = st.data,
                        )
                        showStickers = false
                    }
                },
            )
        }
    }
}

@Composable
private fun AttachButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
) {
    val cs = MiuixTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        enabled = enabled,
        cornerRadius = 14.dp,
        colors = if (danger) {
            ButtonDefaults.buttonColors(
                color = cs.error,
                disabledColor = cs.error.copy(alpha = 0.4f),
                contentColor = cs.onError,
                disabledContentColor = cs.onError.copy(alpha = 0.8f),
            )
        } else {
            ButtonDefaults.buttonColors(color = cs.secondaryVariant, contentColor = cs.primary)
        },
        insideMargin = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
    ) {
        Icon(icon, null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private fun formatElapsed(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

private fun pollOptColor(i: Int): Color = when (i) {
    0 -> Color(0xFFE53935)
    1 -> Color(0xFF1E88E5)
    else -> listOf(Color(0xFF43A047), Color(0xFFFB8C00), Color(0xFF8E24AA), Color(0xFF00ACC1), Color(0xFFF4511E), Color(0xFF3949AB))[(i - 2) % 6]
}
