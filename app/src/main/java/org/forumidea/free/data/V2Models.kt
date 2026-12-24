package org.forumidea.free.data

import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.arr(key: String): JSONArray = optJSONArray(key) ?: JSONArray()

data class GroupInfo(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
    val bio: String = "",
    val announcement: String = "",
    val ownerUuid: String = "",
    val memberCount: Int = 0,
    val createdAt: Long = 0,
    val showOnProfile: Boolean = false,
    val joinApproval: Boolean = false,
) {
    companion object {
        fun from(o: JSONObject?): GroupInfo? {
            if (o == null) return null
            return GroupInfo(
                id = o.optString("id"),
                name = o.optString("name"),
                avatar = o.optString("avatar"),
                bio = o.optString("bio"),
                announcement = o.optString("announcement"),
                ownerUuid = o.optString("ownerUuid"),
                memberCount = o.optInt("memberCount"),
                createdAt = o.optLong("createdAt"),
                showOnProfile = o.optBoolean("showOnProfile"),
                joinApproval = o.optBoolean("joinApproval"),
            )
        }
    }
}

data class GroupPreview(
    val group: GroupInfo,
    val owner: User? = null,
    val isMember: Boolean = false,
    val requested: Boolean = false,
)

data class JoinRequest(
    val id: String,
    val user: User,
    val createdAt: Long = 0,
)

data class PollOption(
    val id: String,
    val text: String,
    val color: String,
    val votes: Int,
)

data class Poll(
    val id: String,
    val postId: String = "",
    val options: List<PollOption> = emptyList(),
    val total: Int = 0,
    val votedOptionId: String = "",
) {
    companion object {
        fun from(o: JSONObject?): Poll? {
            if (o == null) return null
            val a = o.arr("options")
            val opts = ArrayList<PollOption>(a.length())
            for (i in 0 until a.length()) {
                val x = a.optJSONObject(i) ?: continue
                opts.add(PollOption(x.optString("id"), x.optString("text"), x.optString("color", "#1E88E5"), x.optInt("votes")))
            }
            return Poll(o.optString("id"), o.optString("postId"), opts, o.optInt("total"), o.optString("votedOptionId"))
        }
    }
}

data class RelayMember(
    val postId: String,
    val index: Int,
    val authorUuid: String,
    val authorName: String,
    val authorUid: String,
    val authorAvatar: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val mine: Boolean,
)

data class RelayInfo(
    val rootId: String,
    val roster: List<RelayMember> = emptyList(),
) {
    companion object {
        fun from(o: JSONObject?): RelayInfo? {
            if (o == null) return null
            val a = o.arr("roster")
            val list = ArrayList<RelayMember>(a.length())
            for (i in 0 until a.length()) {
                val x = a.optJSONObject(i) ?: continue
                list.add(
                    RelayMember(
                        postId = x.optString("postId"),
                        index = x.optInt("index"),
                        authorUuid = x.optString("authorUuid"),
                        authorName = x.optString("authorName"),
                        authorUid = x.optString("authorUid"),
                        authorAvatar = x.optString("authorAvatar"),
                        title = x.optString("title"),
                        content = x.optString("content"),
                        createdAt = x.optLong("createdAt"),
                        mine = x.optBoolean("mine"),
                    )
                )
            }
            return RelayInfo(o.optString("rootId"), list)
        }
    }
}

data class QuoteInfo(
    val id: String,
    val authorUuid: String = "",
    val authorName: String = "",
    val authorUid: String = "",
    val title: String = "",
    val content: String = "",
    val deleted: Boolean = false,
) {
    companion object {
        fun from(o: JSONObject?): QuoteInfo? {
            if (o == null) return null
            return QuoteInfo(
                id = o.optString("id"),
                authorUuid = o.optString("authorUuid"),
                authorName = o.optString("authorName"),
                authorUid = o.optString("authorUid"),
                title = o.optString("title"),
                content = o.optString("content"),
                deleted = o.optBoolean("deleted"),
            )
        }
    }
}

data class PostDetailV2(
    val post: Post,
    val poll: Poll? = null,
    val relay: RelayInfo? = null,
    val quote: QuoteInfo? = null,
)

data class NotificationItem(
    val id: String,
    val type: String = "",
    val title: String = "",
    val body: String = "",
    val linkType: String = "",
    val linkId: String = "",
    val actorUuid: String = "",
    val actorName: String = "",
    val read: Boolean = false,
    val createdAt: Long = 0,
) {
    companion object {
        fun from(o: JSONObject): NotificationItem = NotificationItem(
            id = o.optString("id"),
            type = o.optString("type"),
            title = o.optString("title"),
            body = o.optString("body"),
            linkType = o.optString("linkType"),
            linkId = o.optString("linkId"),
            actorUuid = o.optString("actorUuid"),
            actorName = o.optString("actorName"),
            read = o.optBoolean("read"),
            createdAt = o.optLong("createdAt"),
        )
    }
}

data class Announcement(val id: String, val content: String, val createdAt: Long) {
    companion object {
        fun from(o: JSONObject): Announcement = Announcement(o.optString("id"), o.optString("content"), o.optLong("createdAt"))
    }
}

data class ConversationSummary(
    val id: String,
    val type: String = "dm",
    val name: String = "",
    val avatar: String = "",
    val bio: String = "",
    val announcement: String = "",
    val ownerUuid: String = "",
    val unread: Int = 0,
    val pinned: Boolean = false,
    val pinnedAt: Long = 0,
    val lastKind: String = "",
    val lastPreview: String = "",
    val lastTime: Long = 0,
    val peer: User? = null,
    val memberCount: Int = 0,
    val showOnProfile: Boolean = false,
    val joinApproval: Boolean = false,
) {
    val isGroup: Boolean get() = type == "group"

    companion object {
        fun from(o: JSONObject): ConversationSummary {
            val last = o.optJSONObject("lastMessage")
            return ConversationSummary(
                id = o.optString("id"),
                type = o.optString("type", "dm"),
                name = o.optString("name"),
                avatar = o.optString("avatar"),
                bio = o.optString("bio"),
                announcement = o.optString("announcement"),
                ownerUuid = o.optString("ownerUuid"),
                unread = o.optInt("unread"),
                pinned = o.optBoolean("pinned"),
                pinnedAt = o.optLong("pinnedAt"),
                lastKind = last?.optString("kind").orEmpty(),
                lastPreview = last?.optString("preview").orEmpty(),
                lastTime = last?.optLong("createdAt") ?: o.optLong("updatedAt"),
                peer = User.from(o.optJSONObject("peer")),
                memberCount = o.optInt("memberCount"),
                showOnProfile = o.optBoolean("showOnProfile"),
                joinApproval = o.optBoolean("joinApproval"),
            )
        }
    }
}

data class ChatMessage(
    val id: String,
    val convId: String = "",
    val senderUuid: String = "",
    val senderName: String = "",
    val senderUid: String = "",
    val senderCreator: Boolean = false,
    val kind: String = "text",
    val content: String = "",
    val metaName: String = "",
    val metaMime: String = "",
    val metaSize: Long = 0,
    val metaStickerId: String = "",
    val metaQuoteId: String = "",
    val metaQuoteSender: String = "",
    val metaQuotePreview: String = "",
    val recalled: Boolean = false,
    val recalledAt: Long = 0,
    val createdAt: Long = 0,
) {
    companion object {
        fun from(o: JSONObject): ChatMessage {
            val m = o.optJSONObject("meta") ?: JSONObject()
            return ChatMessage(
                id = o.optString("id"),
                convId = o.optString("convId"),
                senderUuid = o.optString("senderUuid"),
                senderName = o.optString("senderName"),
                senderUid = o.optString("senderUid"),
                senderCreator = o.optBoolean("senderCreator"),
                kind = o.optString("kind", "text"),
                content = o.optString("content"),
                metaName = m.optString("name"),
                metaMime = m.optString("mime"),
                metaSize = m.optLong("size"),
                metaStickerId = m.optString("stickerId"),
                metaQuoteId = m.optString("quoteId"),
                metaQuoteSender = m.optString("quoteSender"),
                metaQuotePreview = m.optString("quotePreview"),
                recalled = o.optBoolean("recalled"),
                recalledAt = o.optLong("recalledAt"),
                createdAt = o.optLong("createdAt"),
            )
        }
    }
}

data class ChatPayload(
    val conversation: ConversationSummary?,
    val messages: List<ChatMessage>,
    val peerMutual: Boolean,
)

data class Sticker(
    val id: String,
    val name: String = "",
    val data: String = "",
    val createdAt: Long = 0,
) {
    companion object {
        fun from(o: JSONObject): Sticker = Sticker(o.optString("id"), o.optString("name"), o.optString("data"), o.optLong("createdAt"))
    }
}

data class AppVersionInfo(
    val versionCode: Int,
    val versionName: String = "",
    val apkUrl: String = "",
    val note: String = "",
)

data class Injection(
    val id: String,
    val name: String = "",
    val targetUuid: String = "",
    val payload: JSONObject,
)

data class AdminInjection(
    val id: String,
    val name: String = "",
    val targetUuid: String = "",
    val raw: String = "",
    val enabled: Boolean = true,
    val createdAt: Long = 0,
)

data class ReportItem(
    val id: String,
    val kind: String = "report",
    val targetType: String = "",
    val targetId: String = "",
    val targetUuid: String = "",
    val reporterUuid: String = "",
    val reporterName: String = "",
    val content: String = "",
    val status: String = "open",
    val reply: String = "",
    val createdAt: Long = 0,
    val handledAt: Long = 0,
    val targetExcerpt: String = "",
    val targetName: String = "",
) {
    companion object {
        fun from(o: JSONObject): ReportItem = ReportItem(
            id = o.optString("id"),
            kind = o.optString("kind", "report"),
            targetType = o.optString("targetType"),
            targetId = o.optString("targetId"),
            targetUuid = o.optString("targetUuid"),
            reporterUuid = o.optString("reporterUuid"),
            reporterName = o.optString("reporterName"),
            content = o.optString("content"),
            status = o.optString("status", "open"),
            reply = o.optString("reply"),
            createdAt = o.optLong("createdAt"),
            handledAt = o.optLong("handledAt"),
            targetExcerpt = o.optString("targetExcerpt"),
            targetName = o.optString("targetName"),
        )
    }
}

data class DonationInfo(
    val text: String = "",
    val qr: String = "",
)

data class DeviceCode(
    val deviceId: String,
    val secret: String,
    val uid: String = "",
    val name: String = "",
)
