package org.forumidea.free.ui.component

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.forumidea.free.data.Api
import org.forumidea.free.data.Injection
import org.forumidea.free.util.downloadApk
import org.forumidea.free.util.installApk
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 云端下发的界面描述渲染器（热注入）：
 * { container: dialog|sheet|fullscreen|banner, title, summary, content: [...], buttons: [...] }
 */
@Composable
fun InjectHost(
    injection: Injection,
    onDismiss: () -> Unit,
    onOpenPost: (String) -> Unit = {},
    onOpenUser: (String) -> Unit = {},
    onCheckUpdate: () -> Unit = {},
    onFeedback: () -> Unit = {},
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val payload = injection.payload
    if (payload.optString("layout") == "xmas_update") {
        XmasUpdateDialog(payload = payload, onDismiss = onDismiss)
        return
    }
    val container = payload.optString("container", "dialog").ifBlank { "dialog" }
    val dismissible = payload.optBoolean("dismissible", true)
    val components = payload.optJSONArray("content") ?: payload.optJSONArray("components") ?: JSONArray()
    val buttons = payload.optJSONArray("buttons") ?: JSONArray()
    val inputs = remember { mutableStateMapOf<String, String>() }
    val toggles = remember { mutableStateMapOf<String, Boolean>() }

    fun runAction(a: JSONObject?) {
        val act = a ?: JSONObject().put("type", "close")
        when (act.optString("type", "close")) {
            "close" -> onDismiss()
            "openUrl" -> {
                val url = act.optString("url")
                if (url.isNotBlank()) runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
            "openPost" -> {
                val id = act.optString("id")
                if (id.isNotBlank()) {
                    onDismiss()
                    onOpenPost(id)
                }
            }
            "openUser" -> {
                val id = act.optString("id").ifBlank { act.optString("uuid") }
                if (id.isNotBlank()) {
                    onDismiss()
                    onOpenUser(id)
                }
            }
            "copy" -> {
                clipboard.setText(AnnotatedString(act.optString("text")))
                Toast.makeText(ctx, "已复制", Toast.LENGTH_SHORT).show()
            }
            "checkUpdate" -> {
                onDismiss()
                onCheckUpdate()
            }
            "feedback" -> {
                onDismiss()
                onFeedback()
            }
            else -> onDismiss()
        }
    }

    val scroll = rememberScrollState()
    val surfaceModifier = when (container) {
        "fullscreen" -> Modifier.fillMaxSize()
        "sheet" -> Modifier.fillMaxWidth().heightIn(max = 640.dp)
        "banner" -> Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 54.dp).heightIn(max = 460.dp)
        else -> Modifier.fillMaxWidth().padding(horizontal = 18.dp).heightIn(max = 560.dp)
    }
    val shape = when (container) {
        "fullscreen" -> RoundedCornerShape(0.dp)
        "sheet" -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        "banner" -> RoundedCornerShape(22.dp)
        else -> RoundedCornerShape(26.dp)
    }
    val align = when (container) {
        "sheet" -> Alignment.BottomCenter
        "banner" -> Alignment.TopCenter
        else -> Alignment.Center
    }

    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = dismissible, dismissOnBackPress = dismissible),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (container == "fullscreen") cs.surface else Color.Black.copy(alpha = 0.4f)),
            contentAlignment = align,
        ) {
            Surface(modifier = surfaceModifier, shape = shape, color = cs.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (container == "fullscreen") Modifier.fillMaxSize() else Modifier)
                        .verticalScroll(scroll)
                        .padding(20.dp),
                ) {
                    if (payload.optString("title").isNotBlank()) {
                        Text(payload.optString("title"), color = cs.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                    }
                    if (payload.optString("summary").isNotBlank()) {
                        Text(payload.optString("summary"), color = cs.onSurfaceVariantSummary, fontSize = 13.5.sp, lineHeight = 20.sp)
                        Spacer(Modifier.height(6.dp))
                    }
                    for (i in 0 until components.length()) {
                        val c = components.optJSONObject(i) ?: continue
                        when (c.optString("type")) {
                            "text" -> Text(
                                text = c.optString("text"),
                                color = if (c.has("color")) hexColor(c.optString("color"), cs.onSurface) else cs.onSurface,
                                fontSize = c.optInt("size", 14).coerceIn(10, 34).sp,
                                fontWeight = if (c.optBoolean("bold")) FontWeight.Bold else FontWeight.Normal,
                                lineHeight = 22.sp,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            )
                            "image" -> {
                                val url = c.optString("url").ifBlank { c.optString("data") }
                                DataUrlImage(
                                    dataUrl = url,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(c.optInt("height", 170).coerceIn(60, 460).dp),
                                    cornerRadius = 14.dp,
                                    contentScale = ContentScale.Fit,
                                )
                            }
                            "divider" -> HorizontalDivider(color = cs.dividerLine, modifier = Modifier.padding(vertical = 8.dp))
                            "avatar" -> Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                ForumAvatar(avatar = c.optString("url"), name = c.optString("name", "用户"), size = 44.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(c.optString("name", "用户"), color = cs.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    if (c.optString("text").isNotBlank()) Text(c.optString("text"), color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                                }
                            }
                            "card" -> Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = cs.secondaryVariant,
                            ) {
                                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                    if (c.optString("title").isNotBlank()) Text(c.optString("title"), color = cs.onSurface, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                    if (c.optString("text").isNotBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(c.optString("text"), color = cs.onSurfaceSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                    }
                                    val items = c.optJSONArray("items")
                                    if (items != null) {
                                        for (k in 0 until items.length()) {
                                            Spacer(Modifier.height(3.dp))
                                            Text("· " + items.optString(k), color = cs.onSurfaceSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                        }
                                    }
                                }
                            }
                            "input" -> {
                                val id = c.optString("id", "input$i")
                                TextField(
                                    value = inputs[id] ?: "",
                                    onValueChange = { inputs[id] = it },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    label = c.optString("label", "输入"),
                                    useLabelAsPlaceholder = true,
                                    singleLine = true,
                                )
                            }
                            "switch" -> {
                                val id = c.optString("id", "sw$i")
                                val on = toggles[id] ?: c.optBoolean("value", false)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { toggles[id] = !on }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(c.optString("label", "开关"), color = cs.onSurface, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    Text(if (on) "已开启" else "已关闭", color = if (on) cs.primary else cs.onSurfaceVariantSummary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            "countdown" -> {
                                val total = c.optInt("seconds", 3).coerceIn(1, 300)
                                var left by remember(injection.id, i) { mutableIntStateOf(total) }
                                LaunchedEffect(injection.id, i) {
                                    while (left > 0) {
                                        delay(1000)
                                        left--
                                    }
                                }
                                val tpl = c.optString("text").ifBlank { "{s} 秒" }
                                Text(
                                    text = tpl.replace("{s}", left.toString()),
                                    color = cs.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                )
                            }
                            "progress" -> {
                                val v = c.optDouble("value", 0.0).toFloat().coerceIn(0f, 1f)
                                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(cs.secondaryVariant)) {
                                    Box(Modifier.fillMaxWidth(v).height(8.dp).background(cs.primary))
                                }
                            }
                            "chip" -> Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.clip(RoundedCornerShape(50)).background(cs.tertiaryContainer).padding(horizontal = 10.dp, vertical = 4.dp)) {
                                    Text(c.optString("text"), color = cs.primary, fontSize = 12.sp)
                                }
                            }
                            "button" -> {
                                val style = c.optString("style", "primary")
                                val act = c.optJSONObject("action")
                                if (style == "text") {
                                    TextButton(text = c.optString("text", "按钮"), onClick = { runAction(act) })
                                } else {
                                    Button(onClick = { runAction(act) }, colors = ButtonDefaults.buttonColorsPrimary(), modifier = Modifier.padding(top = 6.dp)) {
                                        Text(c.optString("text", "按钮"))
                                    }
                                }
                            }
                        }
                    }
                    if (buttons.length() > 0) {
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (j in 0 until buttons.length()) {
                                val b = buttons.optJSONObject(j) ?: continue
                                val act = b.optJSONObject("action")
                                if (b.optString("style", "primary") == "text") {
                                    TextButton(text = b.optString("text", "关闭"), onClick = { runAction(act) }, modifier = Modifier.weight(1f))
                                } else {
                                    Button(onClick = { runAction(act) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColorsPrimary()) {
                                        Text(b.optString("text", "好"))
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

/**
 * ChristmasSnapshot 群内快照专属更新弹窗（热注入 payload.layout = "xmas_update"）。
 * payload：badge / version / title / summary / markdown / apkUrl / primaryText / secondaryText
 */
@Composable
private fun XmasUpdateDialog(payload: JSONObject, onDismiss: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    val badge = payload.optString("badge", "群内快照")
    val title = payload.optString("title", "ChristmasSnapshot")
    val summary = payload.optString("summary")
    val markdown = payload.optString("markdown").ifBlank { summary }
    val apkUrl = payload.optString("apkUrl").ifBlank { Api.BASE + "/apk/forumidea.apk" }
    val primaryText = payload.optString("primaryText", "立即更新")
    val secondaryText = payload.optString("secondaryText", "稍后再说")
    val scroll = rememberScrollState()

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = !busy, dismissOnBackPress = !busy),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = cs.surface) {
                Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.clip(RoundedCornerShape(50)).background(cs.tertiaryContainer).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(badge, color = cs.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.weight(1f))
                        Text("v" + payload.optString("version", "ChristmasSnapshot"), color = cs.onSurfaceVariantSummary, fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(title, color = cs.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    if (summary.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(summary, color = cs.onSurfaceVariantSummary, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surfaceContainer) {
                        MarkdownText(
                            text = markdown,
                            color = cs.onSurface,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                        )
                    }
                    if (busy) {
                        Spacer(Modifier.height(14.dp))
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(cs.secondaryVariant)) {
                            Box(Modifier.fillMaxWidth(progress / 100f).fillMaxHeight().background(cs.primary))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("正在下载 $progress%", color = cs.onSurfaceVariantSummary, fontSize = 12.sp)
                    }
                    if (error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(error ?: "", color = cs.error, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(text = secondaryText, onClick = onDismiss, enabled = !busy, modifier = Modifier.weight(1f))
                        Button(
                            onClick = {
                                if (busy) return@Button
                                busy = true
                                progress = 0
                                error = null
                                scope.launch {
                                    try {
                                        val f = downloadApk(apkUrl, File(ctx.cacheDir, "update.apk")) { progress = it }
                                        busy = false
                                        installApk(ctx, f)
                                    } catch (e: Exception) {
                                        busy = false
                                        error = e.message ?: "下载失败"
                                    }
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1.15f),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) { Text(if (busy) "下载中…" else primaryText, fontWeight = FontWeight.SemiBold) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("仅推送给 SnapshotAPP 群成员，安装包与正式版共用同一渠道", color = cs.onSurfaceVariantSummary, fontSize = 10.5.sp, lineHeight = 15.sp)
                }
            }
        }
    }
}
