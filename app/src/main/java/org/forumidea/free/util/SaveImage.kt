package org.forumidea.free.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val SUB_DIR = "ForumIdea"

private fun decodeBase64Bytes(dataUrl: String): ByteArray? {
    val idx = dataUrl.indexOf(',')
    if (idx < 0) return null
    return try {
        Base64.decode(dataUrl.substring(idx + 1), Base64.DEFAULT)
    } catch (_: Throwable) {
        null
    }
}

/** 保存图片到相册，并在右下角烧录水印（作者 UID）。返回保存的文件名。 */
fun saveImageWithWatermark(ctx: Context, dataUrl: String, watermark: String): String {
    val bytes = decodeBase64Bytes(dataUrl) ?: throw IllegalStateException("图片数据不正确")
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: throw IllegalStateException("图片解析失败")
    val src = decoded.copy(Bitmap.Config.ARGB_8888, true)
    val w = src.width
    val h = src.height
    val canvas = Canvas(src)
    val text = if (watermark.isBlank()) "浑水摸鱼论坛" else "@" + watermark.trim().removePrefix("@")
    val size = (minOf(w, h) / 20f).coerceAtLeast(16f).coerceAtMost(160f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = size
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(size * 0.10f, 0f, 0f, Color.BLACK)
    }
    val tw = paint.measureText(text)
    val margin = size * 0.9f
    val x = (w - tw - margin).coerceAtLeast(margin)
    val y = (h - margin).coerceAtLeast(size + margin)
    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(105, 0, 0, 0) }
    canvas.drawRoundRect(RectF(x - margin * 0.5f, y - size * 1.05f, x + tw + margin * 0.5f, y + size * 0.35f), size * 0.4f, size * 0.4f, bg)
    canvas.drawText(text, x, y, paint)

    val bos = ByteArrayOutputStream()
    src.compress(Bitmap.CompressFormat.JPEG, 92, bos)
    val outBytes = bos.toByteArray()
    val name = "FI_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date()) + ".jpg"

    if (Build.VERSION.SDK_INT >= 29) {
        val resolver = ctx.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + SUB_DIR)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: throw IllegalStateException("无法写入相册")
        resolver.openOutputStream(uri)?.use { it.write(outBytes) } ?: throw IllegalStateException("无法写入相册")
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    } else {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), SUB_DIR)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, name)
        file.writeBytes(outBytes)
        MediaScannerConnection.scanFile(ctx, arrayOf(file.absolutePath), arrayOf("image/jpeg"), null)
    }
    return name
}

/** 保存聊天文件 / 图片到 Download/ForumIdea，返回文件名。 */
fun saveDataToDownloads(ctx: Context, dataUrl: String, fileName: String, mime: String): String {
    val bytes = decodeBase64Bytes(dataUrl) ?: throw IllegalStateException("文件数据不正确")
    val safeName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "file_${System.currentTimeMillis()}" }
    if (Build.VERSION.SDK_INT >= 29) {
        val resolver = ctx.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, safeName)
            put(MediaStore.Downloads.MIME_TYPE, mime.ifBlank { "application/octet-stream" })
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + SUB_DIR)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: throw IllegalStateException("无法写入下载目录")
        resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw IllegalStateException("无法写入下载目录")
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    } else {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), SUB_DIR)
        if (!dir.exists()) dir.mkdirs()
        File(dir, safeName).writeBytes(bytes)
    }
    return safeName
}

fun dataUrlToUri(ctx: Context, dataUrl: String, fileName: String, mime: String): Uri? {
    return try {
        val bytes = decodeBase64Bytes(dataUrl) ?: return null
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_"))
        f.writeBytes(bytes)
        Uri.fromFile(f)
    } catch (_: Throwable) {
        null
    }
}
