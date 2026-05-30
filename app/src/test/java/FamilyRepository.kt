package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class FamilyRepository(
    private val context: Context,
    private val familyDao: FamilyDao,
    private val apiService: FamilyApiService = FamilyApiService.instance
) {
    private val prefs = context.getSharedPreferences("family_prefs", Context.MODE_PRIVATE)

    // --- SharedPreferences Profile Helpers ---
    fun getSyncUrl(): String = prefs.getString("sync_url", "") ?: ""
    fun setSyncUrl(url: String) {
        prefs.edit().putString("sync_url", url).apply()
    }

    fun getActiveUserId(): String = prefs.getString("active_user_id", "") ?: ""
    fun getActiveUserName(): String = prefs.getString("active_user_name", "") ?: ""
    fun getActiveUserRole(): String = prefs.getString("active_user_role", "") ?: ""

    fun setProfile(id: String, name: String, role: String) {
        prefs.edit()
            .putString("active_user_id", id)
            .putString("active_user_name", name)
            .putString("active_user_role", role)
            .apply()
    }

    fun clearProfile() {
        prefs.edit()
            .remove("active_user_id")
            .remove("active_user_name")
            .remove("active_user_role")
            .apply()
    }

    fun isLoggedIn(): Boolean {
        return getActiveUserId().isNotEmpty()
    }

    // --- Local DB Flows ---
    val allRequests: Flow<List<RequestDb>> = familyDao.getAllRequestsFlow()
    val allNotifications: Flow<List<NotificationDb>> = familyDao.getAllNotificationsFlow()
    val allAnnouncements: Flow<List<AnnouncementDb>> = familyDao.getAllAnnouncementsFlow()
    val allUsers: Flow<List<UserDb>> = familyDao.getAllUsersFlow()

    fun getCommentsForRequest(requestId: String): Flow<List<CommentDb>> {
        return familyDao.getCommentsForRequestFlow(requestId)
    }

    // --- Actions with Bi-Directional Cloud Sync ---

    /**
     * تسجيل مستخدم جديد محلياً وسحابياً إذا توفر الاتصال ورابط المزامنة
     */
    suspend fun registerUser(userId: String, name: String, role: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val user = UserDb(id = userId, name = name, role = role)
            familyDao.insertUser(user)
            setProfile(userId, name, role)

            val url = getSyncUrl()
            if (url.isNotEmpty()) {
                val payload = GenericPayload(
                    action = "createUser",
                    user = UserNet(user.id, user.name, user.role, user.createdAt)
                )
                try {
                    apiService.postAction(url, payload)
                } catch (e: Exception) {
                    Log.e("FamilyRepository", "Failed to sync createUser to cloud: ${e.message}")
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * إنشاء طلب جديد وحفظه محلياً وإرساله للسحابة
     */
    suspend fun createRequest(
        id: String,
        title: String,
        description: String,
        type: String,
        amount: Double?,
        priority: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userId = getActiveUserId()
            val userName = getActiveUserName()
            val userRole = getActiveUserRole()

            val request = RequestDb(
                id = id,
                userId = userId,
                userName = userName,
                userRole = userRole,
                title = title,
                description = description,
                type = type,
                amount = amount,
                priority = priority,
                status = "NEW"
            )
            familyDao.insertRequest(request)

            // إشعار محلي تلقائي
            familyDao.insertNotification(
                NotificationDb(
                    id = "n_${System.currentTimeMillis()}",
                    userId = userId,
                    title = "تم إنشاء الطلب بنجاح",
                    body = "طلبك بعنوان '${title}' مسجل الآن وحالته: جديد"
                )
            )

            val url = getSyncUrl()
            if (url.isNotEmpty()) {
                val payload = GenericPayload(
                    action = "createRequest",
                    request = RequestNet(
                        id = request.id,
                        user_id = request.userId,
                        user_name = request.userName,
                        user_role = request.userRole,
                        title = request.title,
                        description = request.description,
                        type = request.type,
                        amount = request.amount,
                        priority = request.priority,
                        status = request.status,
                        image_url = request.imageUrl,
                        created_at = request.createdAt
                    )
                )
                try {
                    apiService.postAction(url, payload)
                } catch (e: Exception) {
                    Log.e("FamilyRepository", "Failed to sync createRequest to cloud: ${e.message}")
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * تحديث حالة الطلب من قبل أحد الوالدين (أو إلغاؤه من قبل الابن)
     */
    suspend fun updateRequestStatus(requestId: String, newStatus: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val localRequest = familyDao.getRequestById(requestId) ?: return@withContext Result.failure(Exception("الطلب غير موجود"))
            familyDao.insertRequest(localRequest.copy(status = newStatus))

            // إضافة تعليق آلي في السجل الزمني
            val actorName = getActiveUserName()
            val commenterRole = getActiveUserRole()
            val statusAr = when (newStatus) {
                "NEW" -> "جديد"
                "UNDER_REVIEW" -> "قيد المراجعة"
                "APPROVED" -> "تمت الموافقة"
                "REJECTED" -> "مرفوض"
                "COMPLETED" -> "مكتمل"
                "CANCELLED" -> "ملغي"
                else -> newStatus
            }
            
            val logComment = CommentDb(
                id = "c_log_${System.currentTimeMillis()}",
                requestId = requestId,
                userId = getActiveUserId(),
                userName = "سجل الطلب",
                userRole = "SYSTEM",
                comment = "قام $actorName بتغيير حالة الطلب إلى: $statusAr",
                createdAt = System.currentTimeMillis()
            )
            familyDao.insertComment(logComment)

            // إخطار مقدم الطلب
            familyDao.insertNotification(
                NotificationDb(
                    id = "n_${System.currentTimeMillis()}",
                    userId = localRequest.userId,
                    title = "تحديث طلب: ${localRequest.title}",
                    body = "قام $actorName بتغيير الحالة إلى: $statusAr"
                )
            )

            val url = getSyncUrl()
            if (url.isNotEmpty()) {
                val payload = GenericPayload(
                    action = "updateRequestStatus",
                    requestId = requestId,
                    status = newStatus,
                    actorName = actorName
                )
                try {
                    apiService.postAction(url, payload)
                } catch (e: Exception) {
                    Log.e("FamilyRepository", "Failed to sync updateRequestStatus: ${e.message}")
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * إرسال تعليق جديد على طلب ما
     */
    suspend fun sendComment(requestId: String, text: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val comment = CommentDb(
                id = "c_${System.currentTimeMillis()}",
                requestId = requestId,
                userId = getActiveUserId(),
                userName = getActiveUserName(),
                userRole = getActiveUserRole(),
                comment = text
            )
            familyDao.insertComment(comment)

            val url = getSyncUrl()
            if (url.isNotEmpty()) {
                val payload = GenericPayload(
                    action = "createComment",
                    comment = CommentNet(
                        id = comment.id,
                        request_id = comment.requestId,
                        user_id = comment.userId,
                        user_name = comment.userName,
                        user_role = comment.userRole,
                        comment = comment.comment,
                        created_at = comment.createdAt
                    )
                )
                try {
                    apiService.postAction(url, payload)
                } catch (e: Exception) {
                    Log.e("FamilyRepository", "Failed to sync comment to cloud: ${e.message}")
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * نشر إعلان عائلي جديد
     */
    suspend fun createAnnouncement(title: String, content: String, isPinned: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val announcement = AnnouncementDb(
                id = "a_${System.currentTimeMillis()}",
                title = title,
                content = content,
                authorName = getActiveUserName(),
                isPinned = isPinned
            )
            familyDao.insertAnnouncement(announcement)

            // إشعار محلي للكل عدا الناشر
            familyDao.insertNotification(
                NotificationDb(
                    id = "n_${System.currentTimeMillis()}",
                    userId = "ALL",
                    title = "إعلان عائلي جديد: $title",
                    body = content
                )
            )

            val url = getSyncUrl()
            if (url.isNotEmpty()) {
                val payload = GenericPayload(
                    action = "createAnnouncement",
                    announcement = AnnouncementNet(
                        id = announcement.id,
                        title = announcement.title,
                        content = announcement.content,
                        author_name = announcement.authorName,
                        is_pinned = announcement.isPinned,
                        created_at = announcement.createdAt
                    )
                )
                try {
                    apiService.postAction(url, payload)
                } catch (e: Exception) {
                    Log.e("FamilyRepository", "Failed to sync announcement to cloud: ${e.message}")
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * مزامنة ثنائية الاتجاه مع Sheets Web App بالكامل
     */
    suspend fun syncWithCloud(): Result<Unit> = withContext(Dispatchers.IO) {
        val url = getSyncUrl()
        if (url.isEmpty()) {
            return@withContext Result.failure(Exception("لم يتم تهيئة رابط Google Apps Script في الإعدادات"))
        }
        try {
            val syncData = apiService.syncData(url)
            
            // 1. مزامنة المستخدمين
            syncData.users?.let { list ->
                val usersDb = list.map { UserDb(it.id, it.name, it.role, it.created_at) }
                familyDao.clearUsers()
                familyDao.insertUsers(usersDb)
            }

            // 2. مزامنة الطلبات
            syncData.requests?.let { list ->
                val requestsDb = list.map {
                    RequestDb(
                        id = it.id,
                        userId = it.user_id,
                        userName = it.user_name,
                        userRole = it.user_role,
                        title = it.title,
                        description = it.description,
                        type = it.type,
                        amount = it.amount,
                        priority = it.priority,
                        status = it.status,
                        imageUrl = it.image_url,
                        createdAt = it.created_at
                    )
                }
                familyDao.clearRequests()
                familyDao.insertRequests(requestsDb)
            }

            // 3. مزامنة التعليقات
            syncData.comments?.let { list ->
                val commentsDb = list.map {
                    CommentDb(
                        id = it.id,
                        requestId = it.request_id,
                        userId = it.user_id,
                        userName = it.user_name,
                        userRole = it.user_role,
                        comment = it.comment,
                        createdAt = it.created_at
                    )
                }
                familyDao.clearComments()
                familyDao.insertComments(commentsDb)
            }

            // 4. مزامنة الإشعارات
            syncData.notifications?.let { list ->
                val notificationsDb = list.map {
                    NotificationDb(
                        id = it.id,
                        userId = it.user_id,
                        title = it.title,
                        body = it.body,
                        isRead = it.read,
                        createdAt = it.created_at
                    )
                }
                familyDao.clearNotifications()
                familyDao.insertNotifications(notificationsDb)
            }

            // 5. مزامنة الإعلانات
            syncData.announcements?.let { list ->
                val announcementsDb = list.map {
                    AnnouncementDb(
                        id = it.id,
                        title = it.title,
                        content = it.content,
                        authorName = it.author_name,
                        isPinned = it.is_pinned,
                        createdAt = it.created_at
                    )
                }
                familyDao.clearAnnouncements()
                familyDao.insertAnnouncements(announcementsDb)
            }

            // إضافة مستخدمنا الحالي في حالة عدم وجوده في القائمة المرجعة من السيرفر
            val activeId = getActiveUserId()
            if (activeId.isNotEmpty()) {
                val activeDbUser = familyDao.getUserById(activeId)
                if (activeDbUser == null) {
                    val activeUser = UserDb(
                        id = activeId,
                        name = getActiveUserName(),
                        role = getActiveUserRole()
                    )
                    familyDao.insertUser(activeUser)
                    // رفع المستخدم للسيرفر
                    apiService.postAction(url, GenericPayload(
                        action = "createUser",
                        user = UserNet(activeUser.id, activeUser.name, activeUser.role, activeUser.createdAt)
                    ))
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FamilyRepository", "Error syncing with cloud: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * إعادة تعيين كامل للبيانات محلياً وسحابياً
     */
    suspend fun clearAllData(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            familyDao.clearUsers()
            familyDao.clearRequests()
            familyDao.clearComments()
            familyDao.clearNotifications()
            familyDao.clearAnnouncements()
            clearProfile()

            val url = getSyncUrl()
            if (url.isNotEmpty()) {
                try {
                    apiService.postAction(url, GenericPayload(action = "clearAll"))
                } catch (e: Exception) {
                    Log.e("FamilyRepository", "Failed to call clearAll on cloud: ${e.message}")
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * قراءة إشعار محلياً
     */
    suspend fun markNotificationRead(id: String) = withContext(Dispatchers.IO) {
        familyDao.markNotificationAsRead(id)
    }

    /**
     * حذف طلب محلياً
     */
    suspend fun deleteLocalRequest(requestId: String) = withContext(Dispatchers.IO) {
        familyDao.deleteRequestById(requestId)
    }

    /**
     * حذف إعلان محلياً
     */
    suspend fun deleteLocalAnnouncement(announcementId: String) = withContext(Dispatchers.IO) {
        familyDao.deleteAnnouncementById(announcementId)
    }
}
