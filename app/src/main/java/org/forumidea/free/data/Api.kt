package org.forumidea.free.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(
    val status: Int,
    message: String,
    val code: String = "",
) : Exception(message)

object Api {
    const val BASE = "https://forumidea.pages.dev"

    private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    /** 当前会话 token，由 AppState 注入。 */
    @Volatile
    var tokenProvider: () -> String? = { null }

    private suspend fun call(
        method: String,
        path: String,
        body: JSONObject? = null,
        auth: Boolean = true,
    ): JSONObject = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(BASE + path)
        val token = tokenProvider()
        if (auth && !token.isNullOrEmpty()) builder.header("Authorization", "Bearer $token")

        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((body ?: JSONObject()).toString().toRequestBody(JSON_TYPE))
            "PATCH" -> builder.patch((body ?: JSONObject()).toString().toRequestBody(JSON_TYPE))
            "DELETE" -> builder.delete()
            else -> builder.method(method, body?.toString()?.toRequestBody(JSON_TYPE))
        }

        val text: String
        val status: Int
        try {
            client.newCall(builder.build()).execute().use { resp ->
                status = resp.code
                text = resp.body?.string().orEmpty()
            }
        } catch (e: IOException) {
            throw ApiException(0, "网络连接失败，请检查网络后重试")
        }

        val obj = try {
            if (text.isBlank()) JSONObject() else JSONObject(text)
        } catch (e: Exception) {
            JSONObject()
        }

        if (status !in 200..299) {
            throw ApiException(status, obj.optString("error", "请求失败（$status）"), obj.optString("code"))
        }
        obj
    }

    // ── 认证 ──
    suspend fun register(uid: String, name: String, password: String, bio: String, avatar: String): JSONObject =
        call("POST", "/api/auth/register", JSONObject().put("uid", uid).put("name", name).put("password", password).put("bio", bio).put("avatar", avatar), auth = false)

    suspend fun login(key: String, password: String): JSONObject =
        call("POST", "/api/auth/login", JSONObject().put("uid", key).put("password", password), auth = false)

    suspend fun me(): User? = User.from(call("GET", "/api/auth/me").optJSONObject("user"))

    suspend fun logout() {
        try {
            call("POST", "/api/auth/logout", JSONObject())
        } catch (_: Exception) {
        }
    }

    /** 用指定 token 注销（已清理本地 token 时使用）。 */
    suspend fun revoke(oldToken: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url(BASE + "/api/auth/logout")
                    .header("Authorization", "Bearer $oldToken")
                    .post("{}".toRequestBody(JSON_TYPE))
                    .build()
                client.newCall(req).execute().use { it.body?.string() }
            }
        }
    }

    suspend fun updateProfile(name: String?, bio: String?, avatar: String?): User? {
        val body = JSONObject()
        if (name != null) body.put("name", name)
        if (bio != null) body.put("bio", bio)
        if (avatar != null) body.put("avatar", avatar)
        return User.from(call("PATCH", "/api/auth/profile", body).optJSONObject("user"))
    }

    suspend fun changePassword(old: String, new: String) {
        call("POST", "/api/auth/change-password", JSONObject().put("oldPassword", old).put("newPassword", new))
    }

    // ── 帖子 ──
    suspend fun posts(
        zone: String? = null,
        tag: String? = null,
        q: String? = null,
        author: String? = null,
        sort: String? = null,
        limit: Int = 20,
        offset: Int = 0,
    ): List<Post> {
        val sb = StringBuilder("/api/posts?limit=$limit&offset=$offset")
        if (!zone.isNullOrEmpty()) sb.append("&zone=").append(enc(zone))
        if (!tag.isNullOrEmpty()) sb.append("&tag=").append(enc(tag))
        if (!q.isNullOrEmpty()) sb.append("&q=").append(enc(q))
        if (!author.isNullOrEmpty()) sb.append("&author=").append(enc(author))
        if (!sort.isNullOrEmpty()) sb.append("&sort=").append(enc(sort))
        val arr = call("GET", sb.toString()).optJSONArray("posts") ?: JSONArray()
        val out = ArrayList<Post>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(Post.from(it)) }
        return out
    }

    suspend fun postDetail(id: String): Post = Post.from(call("GET", "/api/posts/$id").getJSONObject("post"))

    suspend fun createPost(
        title: String,
        content: String,
        zone: String,
        tags: List<String>,
        attachments: List<Attachment>,
        visibility: String = "public",
        quoteId: String = "",
        poll: List<String>? = null,
        relay: Boolean = false,
        relayRootId: String = "",
    ): Post {
        val arr = JSONArray()
        tags.forEach { arr.put(it) }
        val atts = JSONArray()
        attachments.forEach { atts.put(it.toJson()) }
        val body = JSONObject().put("title", title).put("content", content).put("zone", zone).put("tags", arr).put("attachments", atts)
            .put("visibility", visibility)
        if (quoteId.isNotBlank()) body.put("quoteId", quoteId)
        if (poll != null) {
            val pa = JSONArray()
            poll.forEachIndexed { i, text ->
                val color = when (i) {
                    0 -> "#E53935"
                    1 -> "#1E88E5"
                    else -> listOf("#43A047", "#FB8C00", "#8E24AA", "#00ACC1", "#F4511E", "#3949AB")[(i - 2) % 6]
                }
                pa.put(JSONObject().put("text", text).put("color", color))
            }
            body.put("poll", pa)
        }
        if (relay) body.put("relay", true)
        if (relayRootId.isNotBlank()) body.put("relayRootId", relayRootId)
        return Post.from(call("POST", "/api/posts", body).getJSONObject("post"))
    }

    suspend fun deletePost(id: String) {
        call("DELETE", "/api/posts/$id")
    }

    suspend fun togglePostLike(id: String): Pair<Boolean, Int> {
        val o = call("POST", "/api/posts/$id/like", JSONObject())
        return o.optBoolean("liked") to o.optInt("likes")
    }

    suspend fun comments(postId: String): List<Comment> {
        val arr = call("GET", "/api/posts/$postId/comments").optJSONArray("comments") ?: JSONArray()
        val out = ArrayList<Comment>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(Comment.from(it)) }
        return out
    }

    suspend fun addComment(postId: String, content: String, replyToId: String = ""): Comment {
        val body = JSONObject().put("content", content)
        if (replyToId.isNotBlank()) body.put("replyToId", replyToId)
        return Comment.from(call("POST", "/api/posts/$postId/comments", body).getJSONObject("comment"))
    }

    suspend fun deleteComment(id: String) {
        call("DELETE", "/api/comments/$id")
    }

    suspend fun toggleCommentLike(id: String): Pair<Boolean, Int> {
        val o = call("POST", "/api/comments/$id/like", JSONObject())
        return o.optBoolean("liked") to o.optInt("likes")
    }

    // ── 标签 ──
    suspend fun tags(): List<Tag> {
        val arr = call("GET", "/api/tags", auth = true).optJSONArray("tags") ?: JSONArray()
        val out = ArrayList<Tag>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(Tag.from(it)) }
        return out
    }

    suspend fun createTag(name: String): Tag = Tag.from(call("POST", "/api/tags", JSONObject().put("name", name)).getJSONObject("tag"))

    suspend fun deleteTag(id: String) {
        call("DELETE", "/api/tags/$id")
    }

    // ── 用户 ──
    suspend fun userPage(uuid: String): UserPage {
        val o = call("GET", "/api/users/$uuid", auth = true)
        val user = User.from(o.optJSONObject("user")) ?: throw ApiException(404, "用户不存在")
        val ga = o.optJSONArray("groups") ?: JSONArray()
        val groups = ArrayList<GroupInfo>(ga.length())
        for (i in 0 until ga.length()) GroupInfo.from(ga.optJSONObject(i))?.let { groups.add(it) }
        return UserPage(
            user = user,
            postCount = o.optInt("postCount"),
            commentCount = o.optInt("commentCount"),
            likesReceived = o.optInt("likesReceived"),
            followers = o.optInt("followers"),
            following = o.optInt("following"),
            isFollowing = o.optBoolean("isFollowing"),
            isFollowedBy = o.optBoolean("isFollowedBy"),
            mutual = o.optBoolean("mutual"),
            isBlocked = o.optBoolean("isBlocked"),
            blockedMe = o.optBoolean("blockedMe"),
            groups = groups,
        )
    }

    suspend fun toggleBlock(uuid: String, block: Boolean): Boolean =
        call("POST", "/api/v2/users/$uuid/block", JSONObject().put("block", block)).optBoolean("blocked")

    suspend fun people(q: String = ""): List<PersonItem> {
        val path = if (q.isBlank()) "/api/v2/people" else "/api/v2/people?q=" + java.net.URLEncoder.encode(q, "UTF-8")
        val arr = call("GET", path, auth = true).optJSONArray("users") ?: JSONArray()
        val out = ArrayList<PersonItem>(arr.length())
        for (i in 0 until arr.length()) {
            val x = arr.optJSONObject(i) ?: continue
            val u = User.from(x) ?: continue
            out.add(PersonItem(u, x.optBoolean("mutual"), x.optBoolean("following")))
        }
        return out
    }

    suspend fun userComments(uuid: String): List<UserComment> {
        val arr = call("GET", "/api/users/$uuid/comments", auth = true).optJSONArray("comments") ?: JSONArray()
        val out = ArrayList<UserComment>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(UserComment.from(it)) }
        return out
    }

    suspend fun stats(): Stats {
        val o = call("GET", "/api/stats", auth = true)
        return Stats(o.optInt("users"), o.optInt("posts"), o.optInt("comments"), o.optInt("todayActive"))
    }

    // ── 站点 ──
    suspend fun site(): SiteInfo {
        val o = call("GET", "/api/site", auth = false)
        return SiteInfo(
            announcement = o.optString("announcement"),
            announcementMax = o.optInt("announcementMax", 200).coerceAtLeast(20),
        )
    }

    /** 修改首页公告（仅论坛制作者，否则 403）。返回保存后的公告。 */
    suspend fun updateAnnouncement(text: String): String {
        val o = call("PATCH", "/api/site/announcement", JSONObject().put("announcement", text))
        return o.optString("announcement", text)
    }

    private fun enc(s: String): String = java.net.URLEncoder.encode(s, "UTF-8")

    // ══ 2.0 接口 ══════════════════════════════════════════════════════

    private fun listOfPosts(arr: JSONArray?): List<Post> {
        val out = ArrayList<Post>(arr?.length() ?: 0)
        if (arr != null) for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(Post.from(it)) }
        return out
    }

    suspend fun deviceQuickRegister(deviceId: String, secret: String, name: String): JSONObject =
        call("POST", "/api/v2/device/quick-register", JSONObject().put("deviceId", deviceId).put("secret", secret).put("name", name), auth = false)

    suspend fun deviceLogin(deviceId: String, secret: String): JSONObject =
        call("POST", "/api/v2/device/login", JSONObject().put("deviceId", deviceId).put("secret", secret), auth = false)

    suspend fun postDetailV2(id: String): PostDetailV2 {
        val o = call("GET", "/api/v2/posts/$id")
        return PostDetailV2(
            post = Post.from(o.getJSONObject("post")),
            poll = Poll.from(o.optJSONObject("poll")),
            relay = RelayInfo.from(o.optJSONObject("relay")),
            quote = QuoteInfo.from(o.optJSONObject("quote")),
        )
    }

    suspend fun toggleFavorite(id: String): Pair<Boolean, Int> {
        val o = call("POST", "/api/v2/posts/$id/favorite", JSONObject())
        return o.optBoolean("favorited") to o.optInt("favorites")
    }

    suspend fun setPostVisibility(id: String, private: Boolean): String {
        val o = call("POST", "/api/v2/posts/$id/visibility", JSONObject().put("private", private))
        return o.optString("visibility", if (private) "private" else "public")
    }

    suspend fun votePoll(pollId: String, optionId: String): Poll? =
        Poll.from(call("POST", "/api/v2/polls/$pollId/vote", JSONObject().put("optionId", optionId)).optJSONObject("poll"))

    suspend fun joinRelay(postId: String, title: String, content: String): Post =
        Post.from(call("POST", "/api/v2/posts/$postId/relay", JSONObject().put("title", title).put("content", content)).getJSONObject("post"))

    suspend fun toggleFollow(uuid: String): Triple<Boolean, Int, Boolean> {
        val o = call("POST", "/api/v2/follows/$uuid", JSONObject())
        return Triple(o.optBoolean("following"), o.optInt("followers"), o.optBoolean("mutual"))
    }

    suspend fun favorites(): List<Post> = listOfPosts(call("GET", "/api/v2/favorites").optJSONArray("posts"))

    suspend fun likes(): List<Post> = listOfPosts(call("GET", "/api/v2/likes").optJSONArray("posts"))

    suspend fun submitFeedback(kind: String, targetType: String, targetId: String, targetUuid: String, content: String) {
        call("POST", "/api/v2/feedback", JSONObject().put("kind", kind).put("targetType", targetType).put("targetId", targetId).put("targetUuid", targetUuid).put("content", content))
    }

    suspend fun notifications(): Pair<Int, List<NotificationItem>> {
        val o = call("GET", "/api/v2/notifications")
        val arr = o.optJSONArray("notifications") ?: JSONArray()
        val out = ArrayList<NotificationItem>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(NotificationItem.from(it)) }
        return o.optInt("unread") to out
    }

    suspend fun markNotificationsRead(ids: List<String>? = null) {
        val body = JSONObject()
        if (ids != null && ids.isNotEmpty()) {
            val arr = JSONArray()
            ids.forEach { arr.put(it) }
            body.put("ids", arr)
        }
        call("POST", "/api/v2/notifications/read", body)
    }

    suspend fun unreadRaw(since: Long): JSONObject = call("GET", "/api/v2/notifications/unread?since=$since")

    suspend fun announcements(): List<Announcement> {
        val arr = call("GET", "/api/v2/site/announcements", auth = false).optJSONArray("announcements") ?: JSONArray()
        val out = ArrayList<Announcement>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(Announcement.from(it)) }
        return out
    }

    suspend fun openDm(uuid: String): Pair<ConversationSummary, Boolean> {
        val o = call("POST", "/api/v2/dm/$uuid", JSONObject())
        return ConversationSummary.from(o.getJSONObject("conversation")) to o.optBoolean("mutual")
    }

    suspend fun conversations(): Pair<Int, List<ConversationSummary>> {
        val o = call("GET", "/api/v2/conversations")
        val arr = o.optJSONArray("conversations") ?: JSONArray()
        val out = ArrayList<ConversationSummary>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(ConversationSummary.from(it)) }
        return o.optInt("unread") to out
    }

    suspend fun chat(convId: String): ChatPayload {
        val o = call("GET", "/api/v2/conversations/$convId/messages?limit=150")
        val arr = o.optJSONArray("messages") ?: JSONArray()
        val out = ArrayList<ChatMessage>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(ChatMessage.from(it)) }
        return ChatPayload(ConversationSummary.from(o.getJSONObject("conversation")), out, o.optBoolean("peerMutual"))
    }

    suspend fun sendMessage(convId: String, kind: String, content: String, meta: JSONObject = JSONObject()): ChatMessage =
        ChatMessage.from(call("POST", "/api/v2/conversations/$convId/messages", JSONObject().put("kind", kind).put("content", content).put("meta", meta)).getJSONObject("message"))

    suspend fun deleteMessage(id: String) {
        call("DELETE", "/api/v2/messages/$id")
    }

    suspend fun recallMessage(id: String) {
        call("POST", "/api/v2/messages/$id/recall")
    }

    suspend fun deleteMessages(ids: List<String>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        call("POST", "/api/v2/messages/delete", JSONObject().put("ids", arr))
    }

    suspend fun createGroup(name: String, bio: String, avatar: String): ConversationSummary =
        ConversationSummary.from(
            call(
                "POST",
                "/api/v2/groups",
                JSONObject().put("name", name).put("bio", bio).put("avatar", avatar),
            ).getJSONObject("conversation"),
        )

    suspend fun dissolveGroup(id: String) {
        call("DELETE", "/api/v2/groups/$id")
    }

    suspend fun inviteAllToGroup(id: String): Int =
        call("POST", "/api/v2/groups/$id/members", JSONObject().put("all", true)).optInt("added")

    suspend fun groupMutes(id: String): Map<String, Long> {
        val arr = call("GET", "/api/v2/groups/$id/mutes").optJSONArray("mutes") ?: JSONArray()
        val out = HashMap<String, Long>()
        for (i in 0 until arr.length()) {
            val x = arr.optJSONObject(i) ?: continue
            out[x.optString("uuid")] = x.optLong("until")
        }
        return out
    }

    suspend fun muteGroupMember(id: String, uuid: String, minutes: Int) {
        call("POST", "/api/v2/groups/$id/mutes", JSONObject().put("uuid", uuid).put("minutes", minutes))
    }

    suspend fun unmuteGroupMember(id: String, uuid: String) {
        call("DELETE", "/api/v2/groups/$id/mutes/$uuid")
    }

    suspend fun togglePinConversation(id: String): Boolean =
        call("POST", "/api/v2/conversations/$id/pin", JSONObject()).optBoolean("pinned")

    /** 从我的消息列表中删除会话（私信 / 群聊均只对自己隐藏，对方再次发消息会重新出现）。 */
    suspend fun deleteConversation(id: String) {
        call("DELETE", "/api/v2/conversations/$id")
    }

    suspend fun updateGroup(
        id: String,
        name: String? = null,
        bio: String? = null,
        avatar: String? = null,
        announcement: String? = null,
        showOnProfile: Boolean? = null,
        joinApproval: Boolean? = null,
    ): ConversationSummary {
        val b = JSONObject()
        if (name != null) b.put("name", name)
        if (bio != null) b.put("bio", bio)
        if (avatar != null) b.put("avatar", avatar)
        if (announcement != null) b.put("announcement", announcement)
        if (showOnProfile != null) b.put("showOnProfile", showOnProfile)
        if (joinApproval != null) b.put("joinApproval", joinApproval)
        return ConversationSummary.from(call("PATCH", "/api/v2/groups/$id", b).getJSONObject("conversation"))
    }

    suspend fun groupPreview(id: String): GroupPreview {
        val o = call("GET", "/api/v2/groups/$id/preview")
        val g = GroupInfo.from(o.optJSONObject("group")) ?: throw ApiException(404, "群聊不存在")
        return GroupPreview(g, User.from(o.optJSONObject("owner")), o.optBoolean("isMember"), o.optBoolean("requested"))
    }

    suspend fun joinGroup(id: String): Pair<Boolean, Boolean> {
        val o = call("POST", "/api/v2/groups/$id/join", JSONObject())
        return o.optBoolean("joined") to o.optBoolean("requested")
    }

    suspend fun groupJoinRequests(id: String): List<JoinRequest> {
        val arr = call("GET", "/api/v2/groups/$id/join-requests").optJSONArray("requests") ?: JSONArray()
        val out = ArrayList<JoinRequest>(arr.length())
        for (i in 0 until arr.length()) {
            val x = arr.optJSONObject(i) ?: continue
            val u = User.from(x.optJSONObject("user")) ?: continue
            out.add(JoinRequest(x.optString("id"), u, x.optLong("createdAt")))
        }
        return out
    }

    suspend fun handleJoinRequest(id: String, requestId: String, accept: Boolean) {
        call("POST", "/api/v2/groups/$id/join-requests/$requestId", JSONObject().put("action", if (accept) "accept" else "reject"))
    }

    suspend fun groupMembers(id: String): Pair<String, List<User>> {
        val o = call("GET", "/api/v2/groups/$id/members")
        val arr = o.optJSONArray("members") ?: JSONArray()
        val out = ArrayList<User>(arr.length())
        for (i in 0 until arr.length()) User.from(arr.optJSONObject(i))?.let { out.add(it) }
        return o.optString("ownerUuid") to out
    }

    suspend fun addGroupMember(id: String, uuid: String) {
        call("POST", "/api/v2/groups/$id/members", JSONObject().put("uuid", uuid))
    }

    suspend fun removeGroupMember(id: String, uuid: String) {
        call("DELETE", "/api/v2/groups/$id/members/$uuid")
    }

    suspend fun stickers(): List<Sticker> {
        val arr = call("GET", "/api/v2/stickers").optJSONArray("stickers") ?: JSONArray()
        val out = ArrayList<Sticker>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(Sticker.from(it)) }
        return out
    }

    suspend fun addSticker(name: String, data: String): Sticker =
        Sticker.from(call("POST", "/api/v2/stickers", JSONObject().put("name", name).put("data", data)).getJSONObject("sticker"))

    suspend fun deleteSticker(id: String) {
        call("DELETE", "/api/v2/stickers/$id")
    }

    suspend fun v2Site(): DonationInfo {
        val o = call("GET", "/api/v2/site", auth = false).optJSONObject("donation") ?: JSONObject()
        return DonationInfo(o.optString("text"), o.optString("qr"))
    }

    suspend fun appVersion(): AppVersionInfo? {
        val o = call("GET", "/api/v2/app/version", auth = false).optJSONObject("latest") ?: return null
        return AppVersionInfo(o.optInt("versionCode"), o.optString("versionName"), o.optString("apkUrl"), o.optString("note"))
    }

    suspend fun injections(target: String, vc: Int = 0): List<Injection> {
        val arr = call("GET", "/api/v2/app/injections?target=${enc(target)}&vc=$vc", auth = false).optJSONArray("injections") ?: JSONArray()
        val out = ArrayList<Injection>(arr.length())
        for (i in 0 until arr.length()) {
            val x = arr.optJSONObject(i) ?: continue
            out.add(Injection(x.optString("id"), x.optString("name"), x.optString("targetUuid"), x.optJSONObject("payload") ?: JSONObject()))
        }
        return out
    }

    suspend fun appeal(content: String) {
        call("POST", "/api/v2/appeal", JSONObject().put("content", content))
    }

    // ── 制作者后台 ──
    suspend fun adminReports(): List<ReportItem> {
        val arr = call("GET", "/api/v2/admin/reports").optJSONArray("reports") ?: JSONArray()
        val out = ArrayList<ReportItem>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(ReportItem.from(it)) }
        return out
    }

    suspend fun adminHandleReport(id: String, action: String, reply: String, banDays: Int?, banReason: String) {
        val b = JSONObject().put("action", action).put("reply", reply)
        if (banDays != null) b.put("banDays", banDays).put("banReason", banReason)
        call("POST", "/api/v2/admin/reports/$id", b)
    }

    suspend fun adminBan(uuid: String, reason: String, days: Int) {
        call("POST", "/api/v2/admin/ban", JSONObject().put("uuid", uuid).put("reason", reason).put("days", days))
    }

    suspend fun adminUnban(uuid: String) {
        call("POST", "/api/v2/admin/unban", JSONObject().put("uuid", uuid))
    }

    suspend fun adminInjections(): List<AdminInjection> {
        val arr = call("GET", "/api/v2/admin/injections").optJSONArray("injections") ?: JSONArray()
        val out = ArrayList<AdminInjection>(arr.length())
        for (i in 0 until arr.length()) {
            val x = arr.optJSONObject(i) ?: continue
            out.add(AdminInjection(x.optString("id"), x.optString("name"), x.optString("targetUuid"), x.optString("raw"), x.optBoolean("enabled", true), x.optLong("createdAt")))
        }
        return out
    }

    suspend fun adminCreateInjection(name: String, targetUuid: String, payload: String) {
        call("POST", "/api/v2/admin/injections", JSONObject().put("name", name).put("targetUuid", targetUuid).put("payload", payload))
    }

    suspend fun adminDeleteInjection(id: String) {
        call("DELETE", "/api/v2/admin/injections/$id")
    }

    suspend fun adminPublishVersion(code: Int, name: String, apkUrl: String, note: String) {
        call("POST", "/api/v2/admin/version", JSONObject().put("versionCode", code).put("versionName", name).put("apkUrl", apkUrl).put("note", note))
    }

    suspend fun adminSaveDonation(text: String, qr: String) {
        call("POST", "/api/v2/admin/site", JSONObject().put("donationText", text).put("donationQr", qr))
    }
}
