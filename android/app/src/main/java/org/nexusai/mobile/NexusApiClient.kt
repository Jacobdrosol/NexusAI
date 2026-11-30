package org.nexusai.mobile

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Base64
import java.util.concurrent.TimeUnit

class NexusApiClient(private val store: InstanceStore) {
    private val cookies = mutableListOf<Cookie>()
    private val cookieJar = object : CookieJar {
        override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(cookies) {
            cookies.filter { it.matches(url) }
        }

        override fun saveFromResponse(url: HttpUrl, incoming: List<Cookie>) {
            synchronized(cookies) {
                cookies.removeAll { existing -> incoming.any { it.name == existing.name && it.domain == existing.domain } }
                cookies.addAll(incoming)
                store.saveCookies(cookies)
            }
        }
    }
    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()
    private val streamClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    @Volatile private var streamCall: okhttp3.Call? = null
    @Volatile private var streamCancelled = false

    init {
        store.instanceUrl()?.let { cookies.addAll(store.loadCookies(it)) }
    }

    fun hasConfiguredInstance(): Boolean = store.instanceUrl() != null

    fun hasStoredSession(): Boolean = synchronized(cookies) { cookies.isNotEmpty() }

    @Throws(IOException::class)
    fun signIn(email: String, password: String): MobileSession {
        val base = requireInstanceUrl()
        val request = Request.Builder()
            .url(base.newBuilder().addPathSegments("api/auth/login").build())
            .post(
                JSONObject()
                    .put("email", email.trim())
                    .put("password", password)
                    .toString()
                    .toRequestBody(JSON_MEDIA)
            )
            .build()
        return client.newCall(request).execute().use { response -> response.toSession() }
    }

    @Throws(IOException::class)
    fun restoreSession(): MobileSession? {
        val base = store.instanceUrl() ?: return null
        val request = Request.Builder().url(base.newBuilder().addPathSegments("api/auth/session").build()).build()
        return client.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403) return null
            if (!response.isSuccessful) throw IOException("NexusAI session check failed (${response.code}).")
            response.toSession()
        }
    }

    @Throws(IOException::class)
    fun fetchBootstrap(): MobileBootstrap {
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/mobile/bootstrap").build())
            .build()
        return client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("NexusAI update check failed (${response.code}).")
            val root = JSONObject(body)
            val android = root.optJSONObject("android") ?: JSONObject()
            MobileBootstrap(
                apiVersion = root.optInt("api_version", 0),
                androidUpdate = AndroidUpdate(
                    minimumVersionCode = android.optInt("minimum_version_code", 1),
                    latestVersionCode = android.optInt("latest_version_code", 1),
                    releaseUrl = android.optString("release_url"),
                ),
            )
        }
    }

    @Throws(IOException::class)
    fun csrfToken(): String {
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/auth/csrf").build())
            .build()
        return client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("Your session needs to be renewed.")
            JSONObject(body).optString("csrf_token").takeIf { it.isNotBlank() }
                ?: throw IOException("NexusAI did not issue a CSRF token.")
        }
    }

    @Throws(IOException::class)
    fun listProjects(): List<ChatProject> = getJsonArray(
        requireInstanceUrl().newBuilder().addPathSegments("api/projects").build(),
    ).toChatProjects()

    @Throws(IOException::class)
    fun listConversations(projectId: String? = null, unscoped: Boolean = false, archived: Boolean = false): List<ChatConversation> {
        val builder = requireInstanceUrl().newBuilder().addPathSegments("api/chat/conversations")
        if (!projectId.isNullOrBlank()) builder.addQueryParameter("project_id", projectId)
        if (unscoped) builder.addQueryParameter("project_id", UNSCOPED)
        builder.addQueryParameter("archived", if (archived) "archived" else "active")
        return getJsonArray(builder.build()).toChatConversations()
    }

    @Throws(IOException::class)
    fun chatBootstrap(): ChatBootstrap {
        val request = Request.Builder().url(
            requireInstanceUrl().newBuilder().addPathSegments("api/chat/bootstrap").build(),
        ).build()
        return client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(jsonError(body, "Chat configuration is unavailable."))
            val payload = JSONObject(body)
            ChatBootstrap(
                bots = payload.optJSONArray("bots").toRouteOptions(),
                models = payload.optJSONArray("models").toRouteOptions(),
            )
        }
    }

    @Throws(IOException::class)
    fun createConversation(
        title: String,
        projectId: String?,
        botId: String? = null,
        memoryEnabled: Boolean = true,
        toolAccessEnabled: Boolean = false,
        toolAccessFilesystem: Boolean = false,
        toolAccessRepoSearch: Boolean = false,
        scope: String = if (projectId.isNullOrBlank()) "global" else "project",
        bridgeProjectIds: List<String> = emptyList(),
    ): ChatConversation {
        val payload = JSONObject()
            .put("title", title)
            .put("scope", scope)
            .put("memory_profiles_enabled", memoryEnabled)
            .put("tool_access_enabled", toolAccessEnabled)
            .put("tool_access_filesystem", toolAccessEnabled && toolAccessFilesystem)
            .put("tool_access_repo_search", toolAccessEnabled && toolAccessRepoSearch)
        if (!projectId.isNullOrBlank()) payload.put("project_id", projectId)
        if (bridgeProjectIds.isNotEmpty()) {
            payload.put("bridge_project_ids", JSONArray(bridgeProjectIds))
        }
        if (!botId.isNullOrBlank()) payload.put("default_bot_id", botId)
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/chat/conversations").build())
            .header("X-CSRFToken", csrfToken())
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()
        return client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(jsonError(body, "Could not create the chat."))
            JSONObject(body).toChatConversation()
        }
    }

    @Throws(IOException::class)
    fun listMessages(conversationId: String): List<ChatMessage> = getJsonArray(
        requireInstanceUrl().newBuilder().addPathSegments("api/chat/conversations/$conversationId/messages").build(),
    ).toChatMessages()

    @Throws(IOException::class)
    fun renameConversation(conversationId: String, title: String): ChatConversation {
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/chat/conversations/$conversationId/title").build())
            .header("X-CSRFToken", csrfToken())
            .put(JSONObject().put("title", title).toString().toRequestBody(JSON_MEDIA))
            .build()
        return client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(jsonError(body, "Could not rename the chat."))
            JSONObject(body).toChatConversation()
        }
    }

    @Throws(IOException::class)
    fun archiveConversation(conversationId: String): ChatConversation = conversationAction(conversationId, "archive", "Could not archive chat.")

    @Throws(IOException::class)
    fun restoreConversation(conversationId: String): ChatConversation = conversationAction(conversationId, "restore", "Could not restore chat.")

    @Throws(IOException::class)
    fun deleteConversation(conversationId: String) {
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/chat/conversations/$conversationId").build())
            .header("X-CSRFToken", csrfToken())
            .delete()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Could not delete chat (${response.code}).")
        }
    }

    @Throws(IOException::class)
    fun updateMemory(conversationId: String, enabled: Boolean): ChatConversation = mutateConversation(
        conversationId, "memory-profile", JSONObject().put("enabled", enabled).put("profile_id", "default"), "Chat memory update failed.",
    )

    @Throws(IOException::class)
    fun updateRoute(conversationId: String, botId: String?): ChatConversation = mutateConversation(
        conversationId, "route-defaults", JSONObject().put("default_bot_id", botId ?: "").put("default_model_id", JSONObject.NULL), "Default bot update failed.",
    )

    @Throws(IOException::class)
    fun updateToolAccess(
        conversationId: String,
        enabled: Boolean,
        filesystem: Boolean,
        repoSearch: Boolean,
    ): ChatConversation = mutateConversation(
        conversationId,
        "tool-access",
        JSONObject()
            .put("enabled", enabled)
            .put("filesystem", enabled && filesystem)
            .put("repo_search", enabled && repoSearch),
        "Tool access update failed.",
    )

    @Throws(IOException::class)
    fun selectResponseVariant(conversationId: String, messageId: String) {
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/chat/conversations/$conversationId/messages/$messageId/select-response").build())
            .header("X-CSRFToken", csrfToken())
            .post(EMPTY_JSON.toRequestBody(JSON_MEDIA))
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(jsonError(body, "Could not switch response."))
        }
    }

    @Throws(IOException::class)
    fun deleteMessagePair(conversationId: String, messageId: String) {
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/chat/conversations/$conversationId/messages/$messageId").build())
            .header("X-CSRFToken", csrfToken())
            .delete()
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(jsonError(body, "Could not delete messages."))
        }
    }

    fun cancelStream() {
        streamCancelled = true
        streamCall?.cancel()
    }

    @Throws(IOException::class)
    fun sendMessageFallback(
        conversationId: String,
        content: String,
        botId: String?,
        attachments: List<PendingAttachment> = emptyList(),
        rerunAssistantMessageId: String? = null,
        useWorkspaceTools: Boolean = false,
    ): List<ChatMessage> {
        val payload = JSONObject()
            .put("conversation_id", conversationId)
            .put("content", content)
            .put("use_workspace_tools", useWorkspaceTools)
            .put("attachments", attachments.toJson())
        if (!botId.isNullOrBlank()) payload.put("bot_id", botId)
        if (!rerunAssistantMessageId.isNullOrBlank()) payload.put("rerun_assistant_message_id", rerunAssistantMessageId)
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/chat/messages").build())
            .header("X-CSRFToken", csrfToken())
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()
        return client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (response.code == 401 || response.code == 403) throw IOException("Your NexusAI session expired. Sign in again.")
            if (!response.isSuccessful) throw IOException(jsonError(body, "Message failed (${response.code})."))
            val root = JSONObject(body)
            listOfNotNull(root.optJSONObject("user_message"), root.optJSONObject("assistant_message")).map { it.toChatMessage() }
        }
    }

    /**
     * Streams a chat turn using the dashboard SSE proxy. Emits `user_message`,
     * `status`, `token`, `assistant_message`, `done` and `error` updates.
     */
    fun streamMessage(
        conversationId: String,
        content: String,
        botId: String?,
        attachments: List<PendingAttachment> = emptyList(),
        rerunAssistantMessageId: String? = null,
        useWorkspaceTools: Boolean = false,
    ): Flow<StreamUpdate> = flow {
        streamCancelled = false
        val csrf = csrfToken()
        val payload = JSONObject()
            .put("conversation_id", conversationId)
            .put("content", content)
            .put("include_project_context", false)
            .put("context_items", JSONArray())
            .put("context_item_ids", JSONArray())
            .put("use_workspace_tools", useWorkspaceTools)
            .put("attachments", attachments.toJson())
        if (!botId.isNullOrBlank()) payload.put("bot_id", botId)
        if (!rerunAssistantMessageId.isNullOrBlank()) payload.put("rerun_assistant_message_id", rerunAssistantMessageId)
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/chat/stream").build())
            .header("X-CSRFToken", csrf)
            .header("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()
        val call = streamClient.newCall(request)
        streamCall = call
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    if (response.code == 401 || response.code == 403) {
                        throw IOException("Your NexusAI session expired. Sign in again.")
                    }
                    throw IOException(jsonError(body, "Message failed (${response.code})."))
                }
                val source = response.body?.source() ?: throw IOException("The stream returned no body.")
                val eventName = StringBuilder()
                val data = StringBuilder()
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    when {
                        line.isEmpty() -> {
                            val parsed = parseStreamEvent(
                                eventName.toString().ifBlank { "message" },
                                data.toString(),
                            )
                            if (parsed != null) emit(parsed)
                            eventName.setLength(0)
                            data.setLength(0)
                        }
                        line.startsWith("event:") -> eventName.append(line.removePrefix("event:").trim())
                        line.startsWith("data:") -> {
                            if (data.isNotEmpty()) data.append('\n')
                            data.append(line.removePrefix("data:").trimStart())
                        }
                    }
                }
                if (data.isNotEmpty()) {
                    val parsed = parseStreamEvent(eventName.toString().ifBlank { "message" }, data.toString())
                    if (parsed != null) emit(parsed)
                }
            }
        } catch (io: IOException) {
            if (!streamCancelled) throw io
        } finally {
            streamCall = null
        }
    }.flowOn(Dispatchers.IO)

    private fun parseStreamEvent(event: String, raw: String): StreamUpdate? {
        val parsed = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        return when (event) {
            "token" -> StreamUpdate("token", text = parsed.optString("text"))
            "status" -> StreamUpdate("status", text = parsed.optString("label").ifBlank { "Working" })
            "context_summary" -> StreamUpdate("status", text = "Reading project context")
            "user_message" -> StreamUpdate("user_message", message = parsed.toChatMessage())
            "assistant_message" -> StreamUpdate("assistant_message", message = parsed.toChatMessage())
            "error" -> StreamUpdate("error", text = parsed.optString("error").ifBlank { parsed.optString("message") })
            "done" -> StreamUpdate("done")
            else -> null
        }
    }

    fun clearSession() {
        synchronized(cookies) { cookies.clear() }
        store.clearSessionCookies()
    }

    private fun requireInstanceUrl(): HttpUrl = store.instanceUrl()
        ?: throw IllegalStateException("Configure a NexusAI instance first.")

    private fun Response.toSession(): MobileSession {
        val body = body?.string().orEmpty()
        if (!isSuccessful) {
            val message = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
            throw IOException(message.ifBlank { "NexusAI sign-in failed ($code)." })
        }
        val user = JSONObject(body).getJSONObject("user")
        return MobileSession(
            MobileUser(
                id = user.optString("id"),
                email = user.optString("email"),
                role = user.optString("role"),
            ),
        )
    }

    private fun getJsonArray(url: HttpUrl): JSONArray {
        val request = Request.Builder().url(url).build()
        return client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(jsonError(body, "NexusAI request failed (${response.code})."))
            JSONArray(body)
        }
    }

    private fun conversationAction(conversationId: String, action: String, fallback: String): ChatConversation {
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/chat/conversations/$conversationId/$action").build())
            .header("X-CSRFToken", csrfToken())
            .post(EMPTY_JSON.toRequestBody(JSON_MEDIA))
            .build()
        return client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(jsonError(body, fallback))
            JSONObject(body).toChatConversation()
        }
    }

    private fun mutateConversation(conversationId: String, action: String, payload: JSONObject, fallback: String): ChatConversation {
        val request = Request.Builder()
            .url(requireInstanceUrl().newBuilder().addPathSegments("api/chat/conversations/$conversationId/$action").build())
            .header("X-CSRFToken", csrfToken())
            .put(payload.toString().toRequestBody(JSON_MEDIA))
            .build()
        return client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(jsonError(body, fallback))
            JSONObject(body).toChatConversation()
        }
    }

    private fun jsonError(body: String, fallback: String): String = runCatching {
        val payload = JSONObject(body)
        val contextMessage = payload.optJSONObject("effective_context")?.optString("message").orEmpty()
        payload.optString("error").ifBlank { contextMessage }.ifBlank { fallback }
    }.getOrDefault(fallback)

    private companion object {
        const val UNSCOPED = "__unscoped__"
        const val EMPTY_JSON = "{}"
        val JSON_MEDIA = "application/json".toMediaType()
    }
}

private fun List<PendingAttachment>.toJson(): JSONArray = JSONArray().also { array ->
    forEach { attachment ->
        val base64 = Base64.getEncoder().encodeToString(attachment.bytes)
        array.put(
            JSONObject()
                .put("name", attachment.name)
                .put("mime_type", attachment.mimeType)
                .put("kind", attachment.kind)
                .put("size_bytes", attachment.sizeBytes)
                .put("data_url", "data:${attachment.mimeType};base64,$base64"),
        )
    }
}

private fun JSONArray.toChatConversations(): List<ChatConversation> = buildList {
    for (index in 0 until length()) {
        optJSONObject(index)?.let { add(it.toChatConversation()) }
    }
}

private fun JSONArray.toChatMessages(): List<ChatMessage> = buildList {
    for (index in 0 until length()) {
        optJSONObject(index)?.let { add(it.toChatMessage()) }
    }
}

private fun JSONArray.toChatProjects(): List<ChatProject> = buildList {
    for (index in 0 until length()) {
        val row = optJSONObject(index) ?: continue
        add(ChatProject(row.optString("id"), row.optString("name", row.optString("id"))))
    }
}

private fun JSONArray?.toRouteOptions(): List<ChatRouteOption> = buildList {
    val rows = this@toRouteOptions ?: return@buildList
    for (index in 0 until rows.length()) {
        val row = rows.optJSONObject(index) ?: continue
        val id = row.optString("id")
        if (id.isNotBlank()) add(ChatRouteOption(id, row.optString("name", id)))
    }
}

internal fun JSONObject.toChatConversation(): ChatConversation {
    val project = optJSONObject("project")
    val projectName = project?.let { row ->
        if (row.isNull("name")) null else row.optString("name").takeIf { it.isNotBlank() }
    } ?: stringOrNull("project_name")
    val bridgeProjectIds = buildList {
        val rows = optJSONArray("bridge_project_ids")
        if (rows != null) {
            for (index in 0 until rows.length()) {
                val id = rows.optString(index)
                if (id.isNotBlank()) add(id)
            }
        }
    }
    return ChatConversation(
        id = optString("id"),
        title = optString("title", "Untitled chat").ifBlank { "Untitled chat" },
        projectId = stringOrNull("project_id"),
        projectName = projectName,
        memoryEnabled = optBoolean("memory_profiles_enabled", true),
        defaultBotId = stringOrNull("default_bot_id"),
        defaultModelId = stringOrNull("default_model_id"),
        toolAccessEnabled = optBoolean("tool_access_enabled", false),
        toolAccessFilesystem = optBoolean("tool_access_filesystem", false),
        toolAccessRepoSearch = optBoolean("tool_access_repo_search", false),
        updatedAt = optString("updated_at"),
        archivedAt = stringOrNull("archived_at"),
        bridgeProjectIds = bridgeProjectIds,
    )
}

private fun JSONObject.stringOrNull(key: String): String? {
    if (isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() }
}

internal fun JSONObject.toChatMessage(): ChatMessage {
    val meta = runCatching {
        when (val raw = opt("metadata")) {
            is JSONObject -> raw
            is String -> if (raw.isBlank()) null else JSONObject(raw)
            else -> null
        }
    }.getOrNull()
    val attachments = buildList {
        val rows = meta?.optJSONArray("attachments")
        if (rows != null) {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                add(
                    ChatAttachment(
                        name = row.optString("name", "Attachment"),
                        mimeType = row.optString("mime_type"),
                        sizeBytes = row.optLong("size_bytes", 0L),
                        dataUrl = row.optString("data_url"),
                        kind = row.optString("kind"),
                    ),
                )
            }
        }
    }
    val variants = buildList {
        val rows = meta?.optJSONArray("response_variants")
        if (rows != null) {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id")
                if (id.isNotBlank()) add(ResponseVariant(id, row.optInt("index", index + 1)))
            }
        }
    }
    val usage = meta?.optJSONObject("usage")
    return ChatMessage(
        id = optString("id"),
        role = optString("role").ifBlank { "assistant" },
        content = optString("content"),
        createdAt = optString("created_at"),
        botId = optString("bot_id").takeIf { it.isNotBlank() },
        provider = optString("provider").takeIf { it.isNotBlank() },
        model = optString("model").takeIf { it.isNotBlank() },
        attachments = attachments,
        variants = variants,
        variantIndex = meta?.optInt("response_variant_index", 1) ?: 1,
        deliveryFailed = meta?.optBoolean("delivery_failed", false) == true,
        mode = meta?.optString("mode")?.takeIf { it.isNotBlank() },
        usageTotal = usage?.optInt("total_tokens", 0)
            ?: meta?.optInt("total_tokens", 0)
            ?: 0,
    )
}
