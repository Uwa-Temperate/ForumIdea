package org.forumidea.free.data

import org.json.JSONArray
import org.json.JSONObject

data class User(
    val uuid: String,
    val uid: String,
    val name: String,
    val bio: String,
    val avatar: String,
    val creator: Boolean,
    val createdAt: Long,
    val banned: Boolean = false,
    val banReason: String = "",
    val bannedUntil: Long = 0,
    val appealStatus: String = "",
    val appealText: String = "",
) {
    companion object {
        fun from(o: JSONObject?): User? {
            if (o == null || o == JSONObject.NULL) return null
            return User(
                uuid = o.optString("uuid"),
                uid = o.optString("uid"),
                name = o.optString("name"),
                bio = o.optString("bio"),
                avatar = o.optString("avatar"),
                creator = o.optBoolean("creator", false),
                createdAt = o.optLong("createdAt"),
                banned = o.optBoolean("banned", false),
                banReason = o.optString("banReason"),
                bannedUntil = o.optLong("bannedUntil"),
                appealStatus = o.optString("appealStatus"),
                appealText = o.optString("appealText"),
            )
        }
    }
}

data class Tag(
    val id: String,
    val name: String,
    val color: String = "",
    val postCount: Int = 0,
    val creatorUUID: String = "",
    val createdAt: Long = 0,
) {
    companion object {
        fun from(o: JSONObject): Tag = Tag(
            id = o.optString("id"),
            name = o.optString("name"),
            color = o.optString("color"),
            postCount = o.optInt("postCount"),
            creatorUUID = o.optString("creatorUUID"),
            createdAt = o.optLong("createdAt"),
        )
    }
}

data class Attachment(
    val id: String = "",
    val kind: String = "image", // image | audio
    val name: String = "",
    val mime: String = "",
    val size: Long = 0,
    val data: String = "",
    val thumb: String = "",
) {
    val isImage: Boolean get() = kind == "image"
    val isAudio: Boolean get() = kind == "audio"
    val isSticker: Boolean get() = kind == "sticker"

    fun toJson(): JSONObject = JSONObject()
        .put("kind", kind)
        .put("name", name)
        .put("mime", mime)
        .put("size", size)
        .put("data", data)
        .put("thumb", thumb)

    companion object {
        fun from(o: JSONObject): Attachment = Attachment(
            id = o.optString("id"),
            kind = o.optString("kind", "image"),
            name = o.optString("name"),
            mime = o.optString("mime"),
            size = o.optLong("size"),
            data = o.optString("data"),
            thumb = o.optString("thumb"),
        )

        fun listFrom(arr: JSONArray?): List<Attachment> {
            if (arr == null) return emptyList()
            val out = ArrayList<Attachment>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(from(o))
            }
            return out
        }
    }
}

data class Post(
    val id: String,
    val authorUUID: String,
    val authorUid: String,
    val authorName: String,
    val authorAvatar: String,
    val authorCreator: Boolean,
    val title: String,
    val content: String,
    val zone: String,
    val tags: List<String>,
    val cover: String,
    val attachments: List<Attachment>,
    val likes: Int,
    val likedByMe: Boolean,
    val views: Int,
    val commentsCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val visibility: String = "public",
    val quoteId: String = "",
    val pollId: String = "",
    val relayRootId: String = "",
    val relayIndex: Int = 0,
    val favorited: Boolean = false,
    val favorites: Int = 0,
) {
    val isAdult: Boolean get() = zone == "adult18"
    val isPrivate: Boolean get() = visibility == "private"
    val isRelay: Boolean get() = relayIndex > 0

    companion object {
        fun from(o: JSONObject): Post = Post(
            id = o.optString("id"),
            authorUUID = o.optString("authorUUID"),
            authorUid = o.optString("authorUid"),
            authorName = o.optString("authorName"),
            authorAvatar = o.optString("authorAvatar"),
            authorCreator = o.optBoolean("authorCreator", false),
            title = o.optString("title"),
            content = o.optString("content"),
            zone = o.optString("zone", "general"),
            tags = o.optJSONArray("tags").toStringList(),
            cover = o.optString("cover"),
            attachments = Attachment.listFrom(o.optJSONArray("attachments")),
            likes = o.optInt("likes"),
            likedByMe = o.optBoolean("likedByMe", false),
            views = o.optInt("views"),
            commentsCount = o.optInt("commentsCount"),
            createdAt = o.optLong("createdAt"),
            updatedAt = o.optLong("updatedAt"),
            visibility = o.optString("visibility", "public").ifBlank { "public" },
            quoteId = o.optString("quoteId"),
            pollId = o.optString("pollId"),
            relayRootId = o.optString("relayRootId"),
            relayIndex = o.optInt("relayIndex"),
            favorited = o.optBoolean("favorited", false),
            favorites = o.optInt("favorites"),
        )
    }
}

data class Comment(
    val id: String,
    val postId: String,
    val authorUUID: String,
    val authorUid: String,
    val authorName: String,
    val authorAvatar: String,
    val authorCreator: Boolean,
    val content: String,
    val likes: Int,
    val likedByMe: Boolean,
    val parentId: String = "",
    val replyToId: String = "",
    val replyToUuid: String = "",
    val replyToName: String = "",
    val replyToUid: String = "",
    val createdAt: Long,
) {
    val isReply: Boolean get() = parentId.isNotBlank()
    companion object {
        fun from(o: JSONObject): Comment = Comment(
            id = o.optString("id"),
            postId = o.optString("postId"),
            authorUUID = o.optString("authorUUID"),
            authorUid = o.optString("authorUid"),
            authorName = o.optString("authorName"),
            authorAvatar = o.optString("authorAvatar"),
            authorCreator = o.optBoolean("authorCreator", false),
            content = o.optString("content"),
            likes = o.optInt("likes"),
            likedByMe = o.optBoolean("likedByMe", false),
            parentId = o.optString("parentId"),
            replyToId = o.optString("replyToId"),
            replyToUuid = o.optString("replyToUuid"),
            replyToName = o.optString("replyToName"),
            replyToUid = o.optString("replyToUid"),
            createdAt = o.optLong("createdAt"),
        )
    }
}

data class Stats(
    val users: Int = 0,
    val posts: Int = 0,
    val comments: Int = 0,
    val todayActive: Int = 0,
)

/** 站点信息：目前只有首页公告，仅「论坛制作者」可修改。 */
data class SiteInfo(
    val announcement: String = "",
    val announcementMax: Int = 200,
)

/** 某个用户的主页汇总数据。 */
data class UserPage(
    val user: User,
    val postCount: Int = 0,
    val commentCount: Int = 0,
    val likesReceived: Int = 0,
    val followers: Int = 0,
    val following: Int = 0,
    val isFollowing: Boolean = false,
    val isFollowedBy: Boolean = false,
    val mutual: Boolean = false,
    val isBlocked: Boolean = false,
    val blockedMe: Boolean = false,
    val groups: List<GroupInfo> = emptyList(),
)

/** 用户列表项（邀请入群 / 管理后台）。 */
data class PersonItem(
    val user: User,
    val mutual: Boolean = false,
    val following: Boolean = false,
)

/** 「我的评论」列表项：评论内容 + 所属帖子。 */
data class UserComment(
    val id: String,
    val postId: String,
    val postTitle: String,
    val content: String,
    val likes: Int,
    val createdAt: Long,
) {
    companion object {
        fun from(o: JSONObject): UserComment = UserComment(
            id = o.optString("id"),
            postId = o.optString("postId"),
            postTitle = o.optString("postTitle"),
            content = o.optString("content"),
            likes = o.optInt("likes"),
            createdAt = o.optLong("createdAt"),
        )
    }
}

fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    val out = ArrayList<String>(length())
    for (i in 0 until length()) out.add(optString(i))
    return out
}
