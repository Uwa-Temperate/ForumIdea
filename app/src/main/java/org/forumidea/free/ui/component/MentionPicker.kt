package org.forumidea.free.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.forumidea.free.data.PersonItem
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 输入 @ 后弹出的用户候选列表（抖音式）：头像 + 昵称 + @UID，点按即插入。 */
@Composable
fun MentionCandidateList(
    candidates: List<PersonItem>,
    query: String,
    onPick: (PersonItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MiuixTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
    ) {
        if (candidates.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("@", color = MentionBlue, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (query.isBlank()) "输入昵称或 UID 搜索用户" else "没有找到「@$query」",
                    color = cs.onSurfaceVariantSummary,
                    fontSize = 12.5.sp,
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 224.dp)) {
                itemsIndexed(candidates, key = { _, p -> p.user.uuid }) { i, p ->
                    Reveal(index = i) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(p) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ForumAvatar(avatar = p.user.avatar, name = p.user.name, size = 32.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = p.user.name.ifBlank { "用户" },
                                        color = cs.onSurface,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (p.user.creator) {
                                        Spacer(Modifier.width(5.dp))
                                        CreatorBadge(12.dp)
                                    }
                                }
                                Text("@${p.user.uid}", color = MentionBlue, fontSize = 11.5.sp, maxLines = 1)
                            }
                            if (!p.mutual && p.following) {
                                Text("已关注", color = cs.onSurfaceVariantSummary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 输入框末尾是否正在输入 @对象：返回 @ 后面的关键字（可为空串），否则返回 null。 */
fun trailingMentionQuery(text: String): String? {
    val i = text.lastIndexOf('@')
    if (i < 0) return null
    val tail = text.substring(i + 1)
    if (tail.length > 24) return null
    if (tail.any { it.isWhitespace() }) return null
    return tail
}

/** 把输入框里最后一个 @关键字 替换成 @uid + 空格。 */
fun applyMentionAt(text: String, uid: String): String {
    val i = text.lastIndexOf('@')
    if (i < 0) return text
    return text.substring(0, i) + "@" + uid + " "
}

fun filterMentionCandidates(list: List<PersonItem>, query: String?): List<PersonItem> {
    if (query == null) return emptyList()
    val q = query.trim()
    return list.filter { p ->
        q.isEmpty() || p.user.name.contains(q, true) || p.user.uid.contains(q, true)
    }
}
