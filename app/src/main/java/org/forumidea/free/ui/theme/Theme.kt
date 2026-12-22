package org.forumidea.free.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * 直接使用 Miuix 官方默认配色（小米 HyperOS 观感）：
 * - 浅色：主色 #3482FF、页面 #FFFFFF、卡片 #FFFFFF、底色 #F7F7F7、
 *   浅蓝容器 #EAF2FF、正文纯黑、次要文字 60% 黑、分割线 #E0E0E0。
 * - 深色：主色 #277AF7、页面 #242424、卡片 #242424、纯黑底、分割线 #393939。
 */
@Composable
fun ForumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) remember { darkColorScheme() } else remember { lightColorScheme() }
    MiuixTheme(colors = colors, content = content)
}
