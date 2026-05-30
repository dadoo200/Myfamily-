package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserDb(
    @PrimaryKey val id: String,
    val name: String,
    val role: String, // "FATHER", "MOTHER", "SON", "DAUGHTER"
    val createdAt: Long = System.currentTimeMillis()
) {
    fun getRoleArabic(): String {
        return when (role) {
            "FATHER" -> "أب"
            "MOTHER" -> "أم"
            "SON" -> "ابن"
            "DAUGHTER" -> "ابنة"
            else -> role
        }
    }
}

@Entity(tableName = "requests")
data class RequestDb(
    @PrimaryKey val id: String,
    val userId: String,
    val userName: String,
    val userRole: String,
    val title: String,
    val description: String,
    val type: String, // ALLOWANCE, GROCERY, SCHOOL, TRIP, RIDE, ELECTRONICS, CLOTHES, GENERAL
    val amount: Double?,
    val priority: String, // LOW, MEDIUM, HIGH, URGENT
    val status: String, // NEW, UNDER_REVIEW, APPROVED, REJECTED, COMPLETED, CANCELLED
    val imageUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun getTypeArabic(): String {
        return when (type) {
            "ALLOWANCE" -> "مصروف مالي"
            "GROCERY" -> "شراء أغراض"
            "SCHOOL" -> "أدوات مدرسية"
            "TRIP" -> "رحلة أو نزهة"
            "RIDE" -> "طلب نقل أو مشوار"
            "ELECTRONICS" -> "طلب إلكترونيات"
            "CLOTHES" -> "طلب ملابس"
            else -> "طلب عام"
        }
    }

    fun getPriorityArabic(): String {
        return when (priority) {
            "LOW" -> "منخفضة"
            "MEDIUM" -> "متوسطة"
            "HIGH" -> "عالية"
            "URGENT" -> "عاجلة"
            else -> priority
        }
    }

    fun getStatusArabic(): String {
        return when (status) {
            "NEW" -> "جديد"
            "UNDER_REVIEW" -> "قيد المراجعة"
            "APPROVED" -> "تمت الموافقة"
            "REJECTED" -> "مرفوض"
            "COMPLETED" -> "مكتمل"
            "CANCELLED" -> "ملغي"
            else -> status
        }
    }
}

@Entity(tableName = "comments")
data class CommentDb(
    @PrimaryKey val id: String,
    val requestId: String,
    val userId: String,
    val userName: String,
    val userRole: String,
    val comment: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationDb(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "announcements")
data class AnnouncementDb(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val authorName: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
