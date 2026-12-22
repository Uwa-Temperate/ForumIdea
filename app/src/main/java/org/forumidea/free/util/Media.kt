package org.forumidea.free.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.forumidea.free.data.Attachment
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.math.max

const val AVATAR_MAX_CHARS = 280_000
const val IMAGE_MAX_CHARS = 620_000
const val AUDIO_MAX_BYTES = 900_000
const val TOTAL_ATTACH_MAX_CHARS = 1_800_000
const val MAX_IMAGES = 9
const val MAX_AUDIOS = 3
const val MAX_ATTACHMENTS = 12
const val RECORD_MAX_SECONDS = 120

/** 把 data:image/...;base64,xxx 解码成 ImageBitmap（在 IO 线程调用更合适）。 */
fun decodeDataUrl(data: String?): ImageBitmap? {
    if (data.isNullOrBlank()) return null
    return try {
        val idx = data.indexOf(',')
        if (idx < 0) return null
        val bytes = Base64.decode(data.substring(idx + 1), Base64.DEFAULT)
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        bmp?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

private fun scaleToMax(src: Bitmap, maxEdge: Int): Bitmap {
    val w = src.width
    val h = src.height
    val edge = max(w, h)
    if (edge <= maxEdge) return src
    val scale = maxEdge.toFloat() / edge
    val nw = max(1, (w * scale).toInt())
    val nh = max(1, (h * scale).toInt())
    return Bitmap.createScaledBitmap(src, nw, nh, true)
}

private fun decodeSampled(ctx: Context, uri: Uri, maxEdge: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxEdge) sample *= 2

    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    var bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null

    // 处理 EXIF 旋转
    val orientation = try {
        ctx.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: Throwable) {
        ExifInterface.ORIENTATION_NORMAL
    }
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        else -> Unit
    }
    if (!matrix.isIdentity) {
        bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
    }
    return bmp
}

private fun jpegDataUrl(bmp: Bitmap, quality: Int): Pair<String, Int> {
    val bos = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.JPEG, quality, bos)
    val bytes = bos.toByteArray()
    return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP) to bytes.size
}

/** 头像：中心裁成正方形，256px，JPEG，data URL。失败返回 null。 */
fun compressAvatar(ctx: Context, uri: Uri): String? {
    return try {
        val bmp = decodeSampled(ctx, uri, 512) ?: return null
        val side = minOf(bmp.width, bmp.height)
        val square = Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
        var scaled = scaleToMax(square, 256)
        var quality = 86
        var dataUrl: String
        while (true) {
            val (url, _) = jpegDataUrl(scaled, quality)
            dataUrl = url
            if (dataUrl.length <= AVATAR_MAX_CHARS || quality <= 50) break
            quality -= 10
        }
        if (dataUrl.length > AVATAR_MAX_CHARS) {
            scaled = scaleToMax(scaled, 160)
            dataUrl = jpegDataUrl(scaled, 75).first
        }
        dataUrl
    } catch (_: Throwable) {
        null
    }
}

/** 帖子图片：最长边 1600px，自动压缩到预算内，附带 360px 缩略图。 */
fun compressImageAttachment(ctx: Context, uri: Uri): Attachment {
    val original = decodeSampled(ctx, uri, 1600) ?: throw IllegalStateException("无法读取这张图片")
    val bmp = scaleToMax(original, 1600)

    var quality = 82
    var edge = max(bmp.width, bmp.height).coerceAtMost(1600)
    var bytes: ByteArray
    var dataUrl: String
    var current = bmp
    while (true) {
        val bos = ByteArrayOutputStream()
        current.compress(Bitmap.CompressFormat.JPEG, quality, bos)
        bytes = bos.toByteArray()
        dataUrl = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        if (dataUrl.length <= IMAGE_MAX_CHARS) break
        if (quality > 58) {
            quality -= 8
        } else if (edge > 900) {
            edge = (edge * 0.8f).toInt()
            current = scaleToMax(bmp, edge)
            quality = 76
        } else {
            throw IllegalStateException("图片压缩后仍然过大，请换一张试试")
        }
    }

    val thumbUrl = jpegDataUrl(scaleToMax(current, 360), 60).first
    val name = uri.lastPathSegment?.substringAfterLast('/')?.take(80).orEmpty().ifEmpty { "image_${System.currentTimeMillis()}.jpg" }
    return Attachment(
        kind = "image",
        name = name,
        mime = "image/jpeg",
        size = bytes.size.toLong(),
        data = dataUrl,
        thumb = thumbUrl,
    )
}

private fun guessAudioMime(name: String): String {    val lower = name.lowercase(Locale.ROOT)
    return when {
        lower.endsWith(".mp3") -> "audio/mpeg"
        lower.endsWith(".m4a") || lower.endsWith(".mp4") || lower.endsWith(".aac") -> "audio/mp4"
        lower.endsWith(".wav") -> "audio/wav"
        lower.endsWith(".ogg") || lower.endsWith(".opus") -> "audio/ogg"
        lower.endsWith(".flac") -> "audio/flac"
        lower.endsWith(".amr") -> "audio/amr"
        else -> "audio/mpeg"
    }
}

/** 表情包图片：最长边 360px，压到 300000 字符以内。 */
fun compressSticker(ctx: Context, uri: Uri): String? {
    return try {
        val orig = decodeSampled(ctx, uri, 720) ?: return null
        var bmp = scaleToMax(orig, 360)
        var quality = 85
        repeat(8) {
            val url = jpegDataUrl(bmp, quality).first
            if (url.length <= 300_000) return url
            if (quality > 55) {
                quality -= 10
            } else {
                bmp = scaleToMax(bmp, (max(bmp.width, bmp.height) * 0.75f).toInt().coerceAtLeast(120))
            }
        }
        null
    } catch (_: Throwable) {
        null
    }
}

/** 读取聊天文件为 data URL（上限约 650KB）。 */
fun readFileAsDataUrl(ctx: Context, uri: Uri): Pair<String, Triple<String, String, Long>> {
    val resolver = ctx.contentResolver
    val name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')?.take(80).orEmpty().ifBlank { "file_${System.currentTimeMillis()}" }
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: throw IllegalStateException("无法读取文件")
    if (bytes.size > 650_000) throw IllegalStateException("文件不能超过 650KB")
    val mime = resolver.getType(uri) ?: "application/octet-stream"
    val dataUrl = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    return dataUrl to Triple(name, mime, bytes.size.toLong())
}

/** 从文件生成音频附件（本地录音用）。 */
fun audioAttachmentFromFile(ctx: Context, file: File, name: String, mime: String): Attachment {
    val bytes = file.readBytes()
    if (bytes.isEmpty()) throw IllegalStateException("录音文件为空")
    if (bytes.size > AUDIO_MAX_BYTES) throw IllegalStateException("音频不能超过约 900KB（录音请控制在 2 分钟以内）")
    val dataUrl = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    return Attachment(kind = "audio", name = name, mime = mime, size = bytes.size.toLong(), data = dataUrl)
}

/** 读取用户选择的音频文件。 */
fun readAudioAttachment(ctx: Context, uri: Uri): Attachment {
    val name = uri.lastPathSegment?.substringAfterLast('/')?.take(80).orEmpty().ifEmpty { "audio_${System.currentTimeMillis()}.m4a" }
    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw IllegalStateException("无法读取音频文件")
    if (bytes.size > AUDIO_MAX_BYTES) throw IllegalStateException("音频不能超过 900KB，请选择更小的文件")
    val mime = ctx.contentResolver.getType(uri)?.takeIf { it.startsWith("audio/") } ?: guessAudioMime(name)
    val dataUrl = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    return Attachment(kind = "audio", name = name, mime = mime, size = bytes.size.toLong(), data = dataUrl)
}

/** 把音频 data URL 写到 cacheDir，返回 File（供 MediaPlayer 播放）。 */
fun writeAudioToCache(ctx: Context, att: Attachment): File {
    val ext = when {
        att.mime.contains("mpeg") || att.name.endsWith(".mp3", true) -> "mp3"
        att.mime.contains("wav") -> "wav"
        att.mime.contains("ogg") -> "ogg"
        att.mime.contains("amr") -> "amr"
        att.mime.contains("flac") -> "flac"
        else -> "m4a"
    }
    val key = (att.id.ifEmpty { att.data.hashCode().toString() }).replace(Regex("[^A-Za-z0-9_-]"), "_")
    val file = File(ctx.cacheDir, "audio_$key.$ext")
    if (!file.exists() || file.length() == 0L) {
        val idx = att.data.indexOf(',')
        val bytes = if (idx >= 0) Base64.decode(att.data.substring(idx + 1), Base64.DEFAULT) else ByteArray(0)
        file.writeBytes(bytes)
    }
    return file
}

/** 简易录音器（m4a / AAC 64kbps）。 */
class AudioRecorder(private val ctx: Context) {
    private var recorder: MediaRecorder? = null
    var currentFile: File? = null
        private set
    private var started = false

    fun start(): File {
        val file = File(ctx.cacheDir, "rec_${System.currentTimeMillis()}.m4a")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(ctx) else @Suppress("DEPRECATION") MediaRecorder()
        rec.setAudioSource(MediaRecorder.AudioSource.MIC)
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        rec.setAudioEncodingBitRate(64000)
        rec.setAudioSamplingRate(44100)
        rec.setOutputFile(file.absolutePath)
        rec.prepare()
        rec.start()
        recorder = rec
        currentFile = file
        started = true
        return file
    }

    fun stop(): File? {
        if (!started) return null
        started = false
        val rec = recorder
        recorder = null
        return try {
            rec?.stop()
            currentFile
        } catch (_: Throwable) {
            currentFile?.delete()
            null
        } finally {
            try {
                rec?.reset()
                rec?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun cancel() {
        if (started) {
            started = false
            try {
                recorder?.stop()
            } catch (_: Throwable) {
            }
            try {
                recorder?.reset()
                recorder?.release()
            } catch (_: Throwable) {
            }
            recorder = null
        }
        currentFile?.delete()
        currentFile = null
    }
}
