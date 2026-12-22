package org.forumidea.free.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.forumidea.free.data.DeviceCode
import java.io.File

/**
 * 本机快捷登录文件：保存在公共下载目录 Download/ForumIdea/ 下，
 * 卸载 App 不会删除，凭文件里的设备码 + 密钥即可快捷登录。
 */
object DeviceFile {
    private const val SUB = "ForumIdea"
    private const val PREFIX = "forumidea_"
    private const val SUFFIX = ".txt"

    private fun encode(dc: DeviceCode) = "v1|${dc.deviceId}|${dc.secret}|${dc.uid}|${dc.name.replace("|", " ")}"

    private fun decode(text: String?): DeviceCode? {
        val p = text?.trim()?.split("|") ?: return null
        if (p.size < 5 || p[0] != "v1" || p[1].isBlank() || p[2].isBlank()) return null
        return DeviceCode(p[1], p[2], p[3], p[4])
    }

    fun save(ctx: Context, dc: DeviceCode): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val resolver = ctx.contentResolver
                val name = PREFIX + dc.deviceId.take(16) + SUFFIX
                // 覆盖同名的旧文件
                runCatching {
                    resolver.delete(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?",
                        arrayOf(name, "%$SUB%"),
                    )
                }
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + SUB)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                resolver.openOutputStream(uri)?.use { it.write(encode(dc).toByteArray()) } ?: return false
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), SUB)
                if (!dir.exists()) dir.mkdirs()
                File(dir, PREFIX + dc.deviceId.take(16) + SUFFIX).writeText(encode(dc))
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun read(ctx: Context): DeviceCode? {
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val resolver = ctx.contentResolver
                val proj = arrayOf(MediaStore.Downloads._ID)
                val sel = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ? AND ${MediaStore.Downloads.DISPLAY_NAME} LIKE ?"
                val args = arrayOf("%$SUB%", "$PREFIX%$SUFFIX")
                var uri: Uri? = null
                resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, proj, sel, args,
                    "${MediaStore.Downloads.DATE_ADDED} DESC",
                )?.use { c ->
                    if (c.moveToFirst()) {
                        uri = Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, c.getLong(0).toString())
                    }
                }
                val u = uri ?: return null
                resolver.openInputStream(u)?.bufferedReader()?.use { decode(it.readText()) }
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), SUB)
                val f = dir.listFiles { file -> file.name.startsWith(PREFIX) && file.name.endsWith(SUFFIX) }
                    ?.maxByOrNull { it.lastModified() } ?: return null
                decode(f.readText())
            }
        } catch (_: Throwable) {
            null
        }
    }
}
