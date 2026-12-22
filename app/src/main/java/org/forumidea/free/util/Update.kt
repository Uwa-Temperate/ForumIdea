package org.forumidea.free.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

fun localVersionCode(ctx: Context): Int {
    val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
    return if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode.toInt() else @Suppress("DEPRECATION") pi.versionCode
}

fun localVersionName(ctx: Context): String {
    val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
    return pi.versionName ?: ""
}

/** 下载更新包到 cacheDir/update.apk。 */
suspend fun downloadApk(url: String, dest: File, onProgress: (Int) -> Unit): File = withContext(Dispatchers.IO) {
    val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()
    val req = Request.Builder().url(url).build()
    client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) throw IllegalStateException("下载失败（${resp.code}）")
        val body = resp.body ?: throw IllegalStateException("下载失败")
        val total = body.contentLength()
        val tmp = File(dest.parentFile, dest.name + ".part")
        body.byteStream().use { input ->
            FileOutputStream(tmp).use { output ->
                val buf = ByteArray(16 * 1024)
                var done = 0L
                var lastPercent = -1
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    done += n
                    if (total > 0) {
                        val p = ((done * 100) / total).toInt().coerceIn(0, 100)
                        if (p != lastPercent) {
                            lastPercent = p
                            onProgress(p)
                        }
                    }
                }
            }
        }
        if (tmp.length() < 1024) {
            tmp.delete()
            throw IllegalStateException("安装包下载不完整")
        }
        if (dest.exists()) dest.delete()
        tmp.renameTo(dest)
        onProgress(100)
        dest
    }
}

fun installApk(ctx: Context, file: File) {
    // Android 8+ 安装外部 APK 需要“安装未知应用”权限，未授权时先跳到授权页
    if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
        Toast.makeText(ctx, "请允许安装未知应用后再点一次更新", Toast.LENGTH_LONG).show()
        ctx.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return
    }
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    ctx.startActivity(intent)
}
