package org.forumidea.free.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 全局会话状态：token 持久化在 SharedPreferences，"我" 的用户信息放在 Compose state 里。
 */
class AppState(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("forumidea_session", Context.MODE_PRIVATE)

    var token by mutableStateOf(prefs.getString("token", null))
        private set

    var me by mutableStateOf<User?>(null)

    /** 首次启动恢复会话完成前为 true。 */
    var booting by mutableStateOf(true)

    /** 发帖 / 评论 / 删除后自增，让列表页重新加载。 */
    var refreshTick by mutableIntStateOf(0)
        private set

    /** 外观模式：system / light / dark。 */
    var themeMode by mutableStateOf(prefs.getString("theme_mode", "system") ?: "system")
        private set

    /** 首页默认排序：latest / hot / discuss。 */
    var defaultSort by mutableStateOf(prefs.getString("default_sort", "latest") ?: "latest")
        private set

    /** 是否已确认年满 18 岁；确认一次后本机不再重复弹窗。 */
    var adultConfirmed by mutableStateOf(prefs.getBoolean("adult_confirmed", false))
        private set

    /** 用户点过“稍后”的更新版本号，同一版本不再提示。 */
    var dismissedVersion by mutableIntStateOf(prefs.getInt("dismissed_version", 0))
        private set

    /** 已展示过的热注入 id，避免每次启动重复弹出。 */
    var seenInjectionId by mutableStateOf(prefs.getString("seen_injection", "") ?: "")
        private set

    fun dismissVersion(code: Int) {
        dismissedVersion = code
        prefs.edit().putInt("dismissed_version", code).apply()
    }

    fun markInjectionSeen(id: String) {
        seenInjectionId = id
        prefs.edit().putString("seen_injection", id).apply()
    }

    fun confirmAdult() {
        adultConfirmed = true
        prefs.edit().putBoolean("adult_confirmed", true).apply()
    }

    fun changeThemeMode(mode: String) {
        themeMode = mode
        prefs.edit().putString("theme_mode", mode).apply()
    }

    fun changeDefaultSort(sort: String) {
        defaultSort = sort
        prefs.edit().putString("default_sort", sort).apply()
    }

    fun isDarkTheme(systemDark: Boolean): Boolean = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    init {
        Api.tokenProvider = { token }
    }

    suspend fun restore() {
        val t = token
        if (t.isNullOrEmpty()) {
            booting = false
            return
        }
        try {
            me = Api.me()
        } catch (e: ApiException) {
            if (e.status == 401) clearLocal()
        } catch (_: Exception) {
            // 网络异常时保留 token，下次操作再校验
        }
        booting = false
    }

    fun onAuth(newToken: String, user: User) {
        token = newToken
        me = user
        prefs.edit().putString("token", newToken).apply()
    }

    fun updateMe(user: User) {
        me = user
    }

    fun logout(scope: CoroutineScope) {
        val old = token
        clearLocal()
        if (!old.isNullOrEmpty()) {
            scope.launch { Api.revoke(old) }
        }
    }

    fun bumpRefresh() {
        refreshTick++
    }

    /** 会话失效（服务端返回 401 且不是 18+ 权限提示）时调用。 */
    fun sessionExpired() {
        clearLocal()
    }

    private fun clearLocal() {
        token = null
        me = null
        prefs.edit().remove("token").apply()
    }
}
