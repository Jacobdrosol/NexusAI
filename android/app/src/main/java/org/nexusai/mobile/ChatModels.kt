package org.nexusai.mobile

data class MobileUser(val id: String, val email: String, val role: String)
data class MobileSession(val user: MobileUser)

data class AndroidUpdate(
    val minimumVersionCode: Int,
    val latestVersionCode: Int,
    val releaseUrl: String,
)

data class MobileBootstrap(val apiVersion: Int, val androidUpdate: AndroidUpdate)

data class ChatProject(val id: String, val name: String)

data class ChatRouteOption(val id: String, val name: String)

data class ChatBootstrap(val bots: List<ChatRouteOption>, val models: List<ChatRouteOption>)

data class ChatConversation(
    val id: String,
    val title: String,
    val projectId: String?,
    val projectName: String?,
    val memoryEnabled: Boolean,
    val defaultBotId: String?,
    val defaultModelId: String?,
    val toolAccessEnabled: Boolean,
    val toolAccessFilesystem: Boolean,
    val toolAccessRepoSearch: Boolean,
    val updatedAt: String,
    val archivedAt: String?,
    val bridgeProjectIds: List<String>,
) {
    val isBridged: Boolean get() = bridgeProjectIds.isNotEmpty()
}

data class ChatAttachment(
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dataUrl: String,
    val kind: String,
) {
    val isImage: Boolean get() = kind == "image" || mimeType.startsWith("image/")
}

data class ResponseVariant(val id: String, val index: Int)

data class ChatMessage(
    val id: String,
    val role: String,
    val content: String,
    val createdAt: String,
    val botId: String?,
    val provider: String?,
    val model: String?,
    val attachments: List<ChatAttachment>,
    val variants: List<ResponseVariant>,
    val variantIndex: Int,
    val deliveryFailed: Boolean,
    val mode: String?,
    val usageTotal: Int,
) {
    val isUser: Boolean get() = role == "user"
}

data class StreamUpdate(
    val type: String,
    val text: String? = null,
    val message: ChatMessage? = null,
)

data class PendingAttachment(
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val kind: String,
    val bytes: ByteArray,
)
