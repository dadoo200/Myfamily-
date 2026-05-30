package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyDao {

    // --- Users ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserDb)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserDb>)

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun getAllUsersFlow(): Flow<List<UserDb>>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserDb?

    @Query("DELETE FROM users")
    suspend fun clearUsers()

    // --- Requests ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: RequestDb)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequests(requests: List<RequestDb>)

    @Query("SELECT * FROM requests ORDER BY createdAt DESC")
    fun getAllRequestsFlow(): Flow<List<RequestDb>>

    @Query("SELECT * FROM requests WHERE id = :requestId LIMIT 1")
    suspend fun getRequestById(requestId: String): RequestDb?

    @Query("UPDATE requests SET status = :status WHERE id = :requestId")
    suspend fun updateRequestStatus(requestId: String, status: String)

    @Query("DELETE FROM requests WHERE id = :requestId")
    suspend fun deleteRequestById(requestId: String)

    @Query("DELETE FROM requests")
    suspend fun clearRequests()

    // --- Comments ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommentDb)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComments(comments: List<CommentDb>)

    @Query("SELECT * FROM comments WHERE requestId = :requestId ORDER BY createdAt ASC")
    fun getCommentsForRequestFlow(requestId: String): Flow<List<CommentDb>>

    @Query("DELETE FROM comments")
    suspend fun clearComments()

    // --- Notifications ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationDb)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<NotificationDb>)

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun getAllNotificationsFlow(): Flow<List<NotificationDb>>

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markNotificationAsRead(notificationId: String)

    @Query("DELETE FROM notifications")
    suspend fun clearNotifications()

    // --- Announcements ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: AnnouncementDb)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncements(announcements: List<AnnouncementDb>)

    @Query("SELECT * FROM announcements ORDER BY isPinned DESC, createdAt DESC")
    fun getAllAnnouncementsFlow(): Flow<List<AnnouncementDb>>

    @Query("DELETE FROM announcements WHERE id = :announcementId")
    suspend fun deleteAnnouncementById(announcementId: String)

    @Query("DELETE FROM announcements")
    suspend fun clearAnnouncements()
}
