package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserNet(
    val id: String,
    val name: String,
    val role: String,
    val created_at: Long
)

@JsonClass(generateAdapter = true)
data class RequestNet(
    val id: String,
    val user_id: String,
    val user_name: String,
    val user_role: String,
    val title: String,
    val description: String,
    val type: String,
    val amount: Double?,
    val priority: String,
    val status: String,
    val image_url: String?,
    val created_at: Long
)

@JsonClass(generateAdapter = true)
data class CommentNet(
    val id: String,
    val request_id: String,
    val user_id: String,
    val user_name: String,
    val user_role: String,
    val comment: String,
    val created_at: Long
)

@JsonClass(generateAdapter = true)
data class NotificationNet(
    val id: String,
    val user_id: String,
    val title: String,
    val body: String,
    val read: Boolean,
    val created_at: Long
)

@JsonClass(generateAdapter = true)
data class AnnouncementNet(
    val id: String,
    val title: String,
    val content: String,
    val author_name: String,
    val is_pinned: Boolean,
    val created_at: Long
)

@JsonClass(generateAdapter = true)
data class SyncResponse(
    val status: String?,
    val users: List<UserNet>?,
    val requests: List<RequestNet>?,
    val comments: List<CommentNet>?,
    val notifications: List<NotificationNet>?,
    val announcements: List<AnnouncementNet>?
)

@JsonClass(generateAdapter = true)
data class GenericPayload(
    val action: String,
    val user: UserNet? = null,
    val request: RequestNet? = null,
    val comment: CommentNet? = null,
    val announcement: AnnouncementNet? = null,
    val requestId: String? = null,
    val status: String? = null,
    val actorName: String? = null
)

@JsonClass(generateAdapter = true)
data class ActionResponse(
    val status: String?,
    val message: String?
)
