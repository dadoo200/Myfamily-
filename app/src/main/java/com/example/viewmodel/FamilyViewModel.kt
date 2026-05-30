package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface SyncState {
    object Idle : SyncState
    object Syncing : SyncState
    data class Success(val message: String) : SyncState
    data class Error(val message: String) : SyncState
}

class FamilyViewModel(private val repository: FamilyRepository) : ViewModel() {

    // --- Active User State ---
    private val _activeUser = MutableStateFlow<UserDb?>(null)
    val activeUser: StateFlow<UserDb?> = _activeUser.asStateFlow()

    // --- Google Sheets Sync URL ---
    private val _syncUrl = MutableStateFlow("")
    val syncUrl: StateFlow<String> = _syncUrl.asStateFlow()

    // --- Synchronization State ---
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    // --- Search & Filters State ---
    val searchQuery = MutableStateFlow("")
    val selectedTypeFilter = MutableStateFlow<String?>(null)
    val selectedStatusFilter = MutableStateFlow<String?>(null)
    val selectedPriorityFilter = MutableStateFlow<String?>(null)

    init {
        loadUserProfile()
    }

    private fun loadUserProfile() {
        val id = repository.getActiveUserId()
        val name = repository.getActiveUserName()
        val role = repository.getActiveUserRole()
        _syncUrl.value = repository.getSyncUrl()

        if (id.isNotEmpty() && name.isNotEmpty() && role.isNotEmpty()) {
            _activeUser.value = UserDb(id, name, role)
        } else {
            _activeUser.value = null
        }
    }

    fun updateSyncUrl(url: String) {
        repository.setSyncUrl(url)
        _syncUrl.value = url
    }

    // --- User login / Registration ---
    fun login(name: String, role: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            val id = "u_" + System.currentTimeMillis() + "_" + (100..999).random()
            repository.registerUser(id, name, role)
            loadUserProfile()
            onComplete()
            // حاول المزامنة تلقائياً إذا كان هناك رابط
            if (repository.getSyncUrl().isNotEmpty()) {
                syncWithSheets()
            }
        }
    }

    // --- Change profile / Simulate another user (Convenient for parent/child testing!) ---
    fun switchProfileTo(id: String, name: String, role: String) {
        viewModelScope.launch {
            repository.setProfile(id, name, role)
            loadUserProfile()
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.clearProfile()
            _activeUser.value = null
        }
    }

    // --- Requests Flow with Filters ---
    val requests: StateFlow<List<RequestDb>> = repository.allRequests
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredRequests: StateFlow<List<RequestDb>> = combine(
        requests,
        searchQuery,
        selectedTypeFilter,
        selectedStatusFilter,
        selectedPriorityFilter
    ) { reqList, query, type, status, priority ->
        reqList.filter { req ->
            val matchQuery = query.isEmpty() ||
                    req.title.contains(query, ignoreCase = true) ||
                    req.description.contains(query, ignoreCase = true) ||
                    req.userName.contains(query, ignoreCase = true)

            val matchType = type == null || req.type == type
            val matchStatus = status == null || req.status == status
            val matchPriority = priority == null || req.priority == priority

            matchQuery && matchType && matchStatus && matchPriority
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // --- Notifications ---
    val notifications: StateFlow<List<NotificationDb>> = repository.allNotifications
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _unreadNotificationsCount = MutableStateFlow(0)
    val unreadNotificationsCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.isRead && (it.userId == _activeUser.value?.id || it.userId == "ALL" || _activeUser.value?.role in listOf("FATHER", "MOTHER")) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    // --- Announcements ---
    val announcements: StateFlow<List<AnnouncementDb>> = repository.allAnnouncements
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- Comments Flow per Request ---
    fun getComments(requestId: String): Flow<List<CommentDb>> {
        return repository.getCommentsForRequest(requestId)
    }

    // --- Actions ---
    fun submitRequest(
        title: String,
        description: String,
        type: String,
        amount: Double?,
        priority: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val id = "req_" + System.currentTimeMillis() + "_" + (1000..9999).random()
            val result = repository.createRequest(id, title, description, type, amount, priority)
            if (result.isSuccess) {
                onSuccess()
            }
        }
    }

    fun updateRequestState(requestId: String, status: String) {
        viewModelScope.launch {
            repository.updateRequestStatus(requestId, status)
        }
    }

    fun deleteRequest(requestId: String) {
        viewModelScope.launch {
            repository.deleteLocalRequest(requestId)
        }
    }

    fun sendNewComment(requestId: String, text: String) {
        if (text.trim().isEmpty()) return
        viewModelScope.launch {
            repository.sendComment(requestId, text)
        }
    }

    fun postAnnouncement(title: String, content: String, isPinned: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = repository.createAnnouncement(title, content, isPinned)
            if (result.isSuccess) {
                onSuccess()
            }
        }
    }

    fun deleteAnnouncement(announcementId: String) {
        viewModelScope.launch {
            repository.deleteLocalAnnouncement(announcementId)
        }
    }

    // --- Cloud Sync ---
    fun syncWithSheets() {
        if (_syncUrl.value.isEmpty()) {
            _syncState.value = SyncState.Error("يرجى إدخال عنوان خادم المزامنة في الإعدادات أولاً")
            return
        }
        viewModelScope.launch {
            _syncState.value = SyncState.Syncing
            val result = repository.syncWithCloud()
            if (result.isSuccess) {
                _syncState.value = SyncState.Success("تمت المزامنة السحابية بنجاح!")
            } else {
                val errMsg = result.exceptionOrNull()?.message ?: "خطأ غير معروف في الاتصال بالشبكة"
                _syncState.value = SyncState.Error("فشلت المزامنة: $errMsg")
            }
        }
    }

    fun clearSyncState() {
        _syncState.value = SyncState.Idle
    }

    fun clearAllDataAndReset(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.clearAllData()
            loadUserProfile()
            onComplete()
        }
    }

    // --- Household Stats ---
    val familyStats: StateFlow<FamilyStatsData> = requests.map { list ->
        val total = list.size
        val approved = list.count { it.status == "APPROVED" }
        val rejected = list.count { it.status == "REJECTED" }
        val completed = list.count { it.status == "COMPLETED" }
        val pending = list.count { it.status == "NEW" || it.status == "UNDER_REVIEW" }

        val typeCounts = list.groupBy { it.type }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }

        val topType = if (typeCounts.isNotEmpty()) {
            val typeKey = typeCounts.first().first
            when (typeKey) {
                "ALLOWANCE" -> "مصروف مالي"
                "GROCERY" -> "شراء أغراض"
                "SCHOOL" -> "أدوات مدرسية"
                "TRIP" -> "رحلة أو نزهة"
                "RIDE" -> "طلب نقل أو مشوار"
                "ELECTRONICS" -> "طلب إلكترونيات"
                "CLOTHES" -> "طلب ملابس"
                else -> "طلب عام"
            }
        } else {
            "لا يوجد"
        }

        FamilyStatsData(
            totalCount = total,
            approvedCount = approved,
            rejectedCount = rejected,
            completedCount = completed,
            pendingCount = pending,
            topType = topType,
            typeDistribution = typeCounts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FamilyStatsData()
    )
}

data class FamilyStatsData(
    val totalCount: Int = 0,
    val approvedCount: Int = 0,
    val rejectedCount: Int = 0,
    val completedCount: Int = 0,
    val pendingCount: Int = 0,
    val topType: String = "لا يوجد",
    val typeDistribution: List<Pair<String, Int>> = emptyList()
)

class FamilyViewModelFactory(private val repository: FamilyRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FamilyViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FamilyViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
