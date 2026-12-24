package org.forumidea.free.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.forumidea.free.R
import org.forumidea.free.data.Api
import org.forumidea.free.data.ApiException
import org.forumidea.free.data.AppState
import org.forumidea.free.data.DeviceCode
import org.forumidea.free.ui.component.CreatorBadge
import org.forumidea.free.ui.component.ForumAvatar
import org.forumidea.free.util.DeviceFile
import org.forumidea.free.util.compressAvatar
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AuthScreen(
    app: AppState,
    initialRegister: Boolean = false,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val cs = MiuixTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableIntStateOf(if (initialRegister) 1 else 0) }

    // 登录
    var loginKey by remember { mutableStateOf("") }
    var loginPwd by remember { mutableStateOf("") }

    // 注册
    var avatar by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var uid by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var pwd by remember { mutableStateOf("") }
    var pwd2 by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(false) }
    var avatarBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun toast(msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    // 本机快捷登录：读取 Download/ForumIdea 下的设备码文件
    val appCtx = ctx.applicationContext
    var device by remember { mutableStateOf<DeviceCode?>(null) }
    var deviceBusy by remember { mutableStateOf(false) }
    val storagePermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        scope.launch { device = withContext(Dispatchers.IO) { DeviceFile.read(appCtx) } }
    }
    LaunchedEffect(Unit) {
        device = withContext(Dispatchers.IO) { DeviceFile.read(appCtx) }
        if (Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(appCtx, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            storagePermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    fun newDeviceCode(): DeviceCode {
        val rnd = java.security.SecureRandom()
        val idBytes = ByteArray(16).also { rnd.nextBytes(it) }
        val secBytes = ByteArray(32).also { rnd.nextBytes(it) }
        fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
        return DeviceCode("fi" + hex(idBytes), hex(secBytes))
    }

    fun doDeviceLogin() {
        val d = device ?: return
        if (loading || deviceBusy) return
        loading = true
        error = null
        scope.launch {
            try {
                val o = Api.deviceLogin(d.deviceId, d.secret)
                val token = o.optString("token")
                val user = org.forumidea.free.data.User.from(o.optJSONObject("user"))
                if (token.isEmpty() || user == null) {
                    error = "快捷登录返回数据异常"
                } else {
                    app.onAuth(token, user)
                    toast("已登录：${user.name}")
                    onDone()
                }
            } catch (e: ApiException) {
                error = e.message ?: "快捷登录失败"
                if (e.code == "DEVICE_INVALID") device = null
            } catch (e: Exception) {
                error = "快捷登录失败：${e.message ?: "未知错误"}"
            }
            loading = false
        }
    }

    fun doDeviceRegister() {
        if (loading || deviceBusy) return
        deviceBusy = true
        error = null
        scope.launch {
            try {
                val dc = newDeviceCode()
                val o = Api.deviceQuickRegister(dc.deviceId, dc.secret, "")
                val token = o.optString("token")
                val user = org.forumidea.free.data.User.from(o.optJSONObject("user"))
                if (token.isEmpty() || user == null) {
                    error = "快捷注册返回数据异常"
                    deviceBusy = false
                    return@launch
                }
                app.onAuth(token, user)
                val saved = withContext(Dispatchers.IO) {
                    DeviceFile.save(appCtx, DeviceCode(dc.deviceId, dc.secret, user.uid, user.name))
                }
                if (saved) {
                    toast("已注册并登录：${user.name}，设备码已保存到 Download/ForumIdea")
                } else {
                    if (Build.VERSION.SDK_INT < 29) storagePermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    toast("已注册：${user.name}（设备码保存失败，请检查存储权限）")
                }
                onDone()
            } catch (e: ApiException) {
                error = e.message ?: "快捷注册失败"
            } catch (e: Exception) {
                error = "快捷注册失败：${e.message ?: "未知错误"}"
            }
            deviceBusy = false
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            avatarBusy = true
            val res = withContext(Dispatchers.IO) { compressAvatar(ctx, uri) }
            if (res != null) {
                avatar = res
                error = null
            } else {
                toast("头像处理失败，请换一张图片试试")
            }
            avatarBusy = false
        }
    }

    LaunchedEffect(mode) { error = null }

    fun doLogin() {
        if (loading) return
        val key = loginKey.trim()
        if (key.isEmpty() || loginPwd.isEmpty()) {
            error = "请输入账号与密码"
            return
        }
        loading = true
        error = null
        scope.launch {
            try {
                val o = Api.login(key, loginPwd)
                val token = o.optString("token")
                val user = org.forumidea.free.data.User.from(o.optJSONObject("user"))
                if (token.isEmpty() || user == null) {
                    error = "登录返回数据异常"
                } else {
                    app.onAuth(token, user)
                    toast("已登录：${user.name}")
                    onDone()
                }
            } catch (e: ApiException) {
                error = e.message ?: "登录失败"
            } catch (e: Exception) {
                error = "登录失败：${e.message ?: "未知错误"}"
            }
            loading = false
        }
    }

    fun doRegister() {
        if (loading || avatarBusy) return
        val uidV = uid.trim()
        val nameV = name.trim()
        val bioV = bio.trim()
        if (nameV.isEmpty()) {
            error = "请填写昵称"
            return
        }
        if (nameV.length > 24) {
            error = "昵称最多 24 个字符"
            return
        }
        if (!Regex("^[A-Za-z0-9_]{3,20}$").matches(uidV)) {
            error = "UID 需为 3–20 位字母、数字或下划线"
            return
        }
        if (bioV.length > 200) {
            error = "个人简介最多 200 字"
            return
        }
        if (pwd.length < 6 || pwd.length > 72) {
            error = "密码长度需为 6–72 位"
            return
        }
        if (pwd != pwd2) {
            error = "两次输入的密码不一致"
            return
        }
        loading = true
        error = null
        scope.launch {
            try {
                val o = Api.register(uidV, nameV, pwd, bioV, avatar)
                val token = o.optString("token")
                val user = org.forumidea.free.data.User.from(o.optJSONObject("user"))
                if (token.isEmpty() || user == null) {
                    error = "注册返回数据异常"
                } else {
                    app.onAuth(token, user)
                    toast(if (user.creator) "注册成功，已点亮蓝标「论坛制作」" else "注册成功，欢迎加入浑水摸鱼论坛")
                    onDone()
                }
            } catch (e: ApiException) {
                error = e.message ?: "注册失败"
            } catch (e: Exception) {
                error = "注册失败：${e.message ?: "未知错误"}"
            }
            loading = false
        }
    }

    val pageTitle = if (mode == 0) "登录" else "注册"

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = pageTitle,
                largeTitle = pageTitle,
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(MiuixIcons.Back, "返回", tint = cs.onSurface) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 品牌头图：让登录 / 注册页不那么空
            item(key = "brand") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(R.mipmap.ic_launcher),
                        contentDescription = "浑水摸鱼论坛",
                        modifier = Modifier.size(68.dp).clip(RoundedCornerShape(18.dp)),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "浑水摸鱼论坛",
                        color = cs.onSurface,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "没有管理员，也没有版主",
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            item(key = "tabs") {
                TabRow(
                    tabs = listOf("登录", "注册"),
                    selectedTabIndex = mode,
                    onTabSelected = { mode = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (mode == 0) {
                item(key = "login_key") {
                    TextField(
                        value = loginKey,
                        onValueChange = { loginKey = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = "UID 或昵称",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                    )
                }
                item(key = "login_pwd") {
                    TextField(
                        value = loginPwd,
                        onValueChange = { loginPwd = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = "密码",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    )
                }
                if (error != null) {
                    item(key = "login_err") { Text(error ?: "", color = cs.error, fontSize = 13.sp) }
                }
                if (device != null) {
                    item(key = "quick_login_btn") {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Button(
                                onClick = { doDeviceLogin() },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !loading && !deviceBusy,
                                colors = ButtonDefaults.buttonColors(color = cs.secondaryContainer, contentColor = cs.primary),
                            ) {
                                if (loading) {
                                    CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp, colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = cs.primary))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text("本机快捷登录")
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "读取本机设备码，免密码登录",
                                color = cs.onSurfaceVariantSummary,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
                item(key = "login_btn") {
                    Button(
                        onClick = { doLogin() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !loading,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        if (loading) {
                            CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp, colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = cs.onPrimary))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (loading) "登录中…" else "登录")
                    }
                }
                item(key = "login_hint") {
                    Text(
                        text = "游客只能浏览综合区；登录后可以发帖、评论、点赞并进入 18+ 分区。",
                        color = cs.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    )
                }
            } else {
                item(key = "quick_register_btn") {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { doDeviceRegister() },
                                modifier = Modifier.weight(1f),
                                enabled = !loading && !avatarBusy && !deviceBusy,
                                colors = ButtonDefaults.buttonColors(color = cs.primary, contentColor = cs.onPrimary),
                            ) {
                                if (deviceBusy) {
                                    CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp, colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = cs.onPrimary))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text("本机快捷注册")
                            }
                            if (device != null) {
                                Button(
                                    onClick = { doDeviceLogin() },
                                    modifier = Modifier.weight(1f),
                                    enabled = !loading && !deviceBusy,
                                    colors = ButtonDefaults.buttonColors(color = cs.secondaryContainer, contentColor = cs.primary),
                                ) { Text("本机快捷登录") }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "自动生成账号，设备码保存在 Download/ForumIdea，卸载后仍可凭它登录",
                            color = cs.onSurfaceVariantSummary,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                item(key = "avatar") {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            ForumAvatar(
                                avatar = avatar,
                                name = name.ifBlank { "鱼" },
                                size = 88.dp,
                                modifier = Modifier.clickable(enabled = !avatarBusy) { avatarPicker.launch("image/*") },
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !avatarBusy) { avatarPicker.launch("image/*") },
                            ) {
                                EditBadge(24.dp)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (avatarBusy) "头像处理中…" else if (avatar.isEmpty()) "点击选择头像（可选）" else "点击更换头像",
                            color = cs.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                        )
                    }
                }
                item(key = "name") {
                    TextField(
                        value = name,
                        onValueChange = { if (it.length <= 24) { name = it; error = null } },
                        modifier = Modifier.fillMaxWidth(),
                        label = "昵称（1–24 字符）",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                    )
                }
                item(key = "uid") {
                    TextField(
                        value = uid,
                        onValueChange = { if (it.length <= 20) { uid = it; error = null } },
                        modifier = Modifier.fillMaxWidth(),
                        label = "UID（3–20 位字母 / 数字 / 下划线，登录用）",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                    )
                }
                item(key = "bio") {
                    TextField(
                        value = bio,
                        onValueChange = { if (it.length <= 200) { bio = it; error = null } },
                        modifier = Modifier.fillMaxWidth(),
                        label = "个人简介（最多 200 字）",
                        useLabelAsPlaceholder = true,
                        minLines = 3,
                        maxLines = 5,
                    )
                }
                item(key = "pwd") {
                    TextField(
                        value = pwd,
                        onValueChange = { pwd = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = "密码（6–72 位）",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                    )
                }
                item(key = "pwd2") {
                    TextField(
                        value = pwd2,
                        onValueChange = { pwd2 = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = "确认密码",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    )
                }
                if (error != null) {
                    item(key = "reg_err") { Text(error ?: "", color = cs.error, fontSize = 13.sp) }
                }
                item(key = "reg_btn") {
                    Button(
                        onClick = { doRegister() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !loading && !avatarBusy,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        if (loading) {
                            CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp, colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = cs.onPrimary))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (loading) "注册中…" else "注册并登录")
                    }
                }
                item(key = "reg_note") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CreatorBadge(14.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "第一个注册的账号名字旁会带蓝色 V 标，个人主页下方标注「论坛制作者」，并可以修改首页公告。",
                            color = cs.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
        }
    }
}

/** 头像右下角的小编辑角标。 */
@Composable
private fun EditBadge(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MiuixIcons.Edit,
            contentDescription = "更换头像",
            tint = MiuixTheme.colorScheme.onPrimary,
            modifier = Modifier.size(size * 0.6f),
        )
    }
}
