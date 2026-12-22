package org.forumidea.free.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.forumidea.free.MainActivity
import org.forumidea.free.R
import org.forumidea.free.data.Api
import org.json.JSONArray

/**
 * 常驻前台服务：每 15 秒轮询云端未读消息与通知，有新的就弹系统通知。
 */
class NotifyService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = Notification.Builder(this, CH_SERVICE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("浑水摸鱼论坛")
            .setContentText("正在接收消息通知")
            .setOngoing(true)
            .setContentIntent(openIntent())
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1, n)
        }
        if (job?.isActive != true) {
            job = scope.launch {
                while (isActive) {
                    runCatching { poll() }
                    delay(15_000)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        job?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun openIntent(): PendingIntent {
        val i = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = getSystemService(NotificationManager::class.java)
        val service = NotificationChannel(CH_SERVICE, "后台消息服务", NotificationManager.IMPORTANCE_MIN).apply {
            setShowBadge(false)
        }
        val msg = NotificationChannel(CH_MSG, "新消息与通知", NotificationManager.IMPORTANCE_HIGH)
        nm.createNotificationChannel(service)
        nm.createNotificationChannel(msg)
    }

    private suspend fun poll() {
        val prefs = getSharedPreferences("forumidea_notify", MODE_PRIVATE)
        val since = prefs.getLong("since", 0L)
        val now = System.currentTimeMillis()
        if (since == 0L) {
            prefs.edit().putLong("since", now).apply()
            return
        }
        val session = getSharedPreferences("forumidea_session", MODE_PRIVATE)
        val token = session.getString("token", null)
        if (token.isNullOrEmpty()) return
        Api.tokenProvider = { getSharedPreferences("forumidea_session", MODE_PRIVATE).getString("token", null) }
        val o = Api.unreadRaw(since)
        val items = o.optJSONArray("items") ?: JSONArray()
        if (items.length() == 0) return
        val nm = getSystemService(NotificationManager::class.java)
        for (i in 0 until items.length()) {
            val it = items.optJSONObject(i) ?: continue
            val isMsg = it.optString("kind") == "message"
            val title = it.optString("title").ifBlank { if (isMsg) "新消息" else "新通知" }
            val body = it.optString("body")
            val id = 2000 + (it.optString("id").hashCode() and 0xFFFF)
            val n = Notification.Builder(this, CH_MSG)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(openIntent())
                .build()
            runCatching { nm.notify(id, n) }
        }
        prefs.edit().putLong("since", now).apply()
    }

    companion object {
        const val CH_SERVICE = "fi_service"
        const val CH_MSG = "fi_msg"

        fun start(ctx: Context) {
            val i = Intent(ctx, NotifyService::class.java)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        }

        fun stop(ctx: Context) {
            runCatching { ctx.stopService(Intent(ctx, NotifyService::class.java)) }
        }

        /** 用户手动退出时清掉轮询游标。 */
        fun resetCursor(ctx: Context) {
            ctx.getSharedPreferences("forumidea_notify", Context.MODE_PRIVATE).edit().remove("since").apply()
        }
    }
}
