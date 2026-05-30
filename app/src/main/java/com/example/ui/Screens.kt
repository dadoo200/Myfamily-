package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.viewmodel.FamilyViewModel
import com.example.viewmodel.SyncState
import java.text.SimpleDateFormat
import java.util.*

// --- اتجاه واجهة المستخدم ---
enum class Screen {
    Onboarding,
    Dashboard,
    NewRequest,
    MyRequests,
    IncomingRequests,
    Announcements,
    Notifications,
    Stats,
    Settings,
    RequestDetails
}

// ألوان مخصصة للتصميم العائلي الاحترافي المصقول (Professional Polish)
object FamilyThemeColors {
    val DarkGreen = Color(0xFF00201C)
    val PrimaryTeal = Color(0xFF006B5E)
    val SecondaryGreen = Color(0xFF76F6E5)
    val LightGreenBg = Color(0xFFFBFDF8)
    
    val BorderColor = Color(0xFFDAE5E1)
    val SlateGray = Color(0xFF3F4947)
    val BottomNavBg = Color(0xFFF3F4EE)
    
    val PriorityLow = Color(0xFF64B5F6)
    val PriorityMedium = Color(0xFF81C784)
    val PriorityHigh = Color(0xFFFFB74D)
    val PriorityUrgent = Color(0xFFE57373)

    val StatusNew = Color(0xFF4FC3F7)
    val StatusUnderReview = Color(0xFFFFD54F)
    val StatusApproved = Color(0xFF81C784)
    val StatusRejected = Color(0xFFE57373)
    val StatusCompleted = Color(0xFF9575CD)
    val StatusCancelled = Color(0xFFB0BEC5)

    val CardBg = Color(0xFFFFFFFF)
    val Charcoal = Color(0xFF191C19)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: FamilyViewModel) {
    // إجبار اتجاه الواجهة ليكون RTL من اليمين إلى اليسار للغة العربية دائماً
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        
        val activeUser by viewModel.activeUser.collectAsState()
        var currentScreen by remember { mutableStateOf(Screen.Onboarding) }
        var selectedRequestIdForDetails by remember { mutableStateOf<String?>(null) }
        
        // التحقق مما إذا كان المستخدم مسجلاً بالفعل لتوجيهه للرئيسية
        LaunchedEffect(activeUser) {
            currentScreen = if (activeUser == null) {
                Screen.Onboarding
            } else {
                if (currentScreen == Screen.Onboarding) Screen.Dashboard else currentScreen
            }
        }

        // هيكل الواجهة الأساسي
        Scaffold(
            topBar = {
                if (currentScreen != Screen.Onboarding) {
                    FamilyTopBar(
                        activeUser = activeUser,
                        currentScreen = currentScreen,
                        onBack = {
                            if (currentScreen == Screen.RequestDetails) {
                                // العودة للشاشة المناسبة
                                currentScreen = if (activeUser?.role in listOf("FATHER", "MOTHER")) {
                                    Screen.IncomingRequests
                                } else {
                                    Screen.MyRequests
                                }
                            } else {
                                currentScreen = Screen.Dashboard
                            }
                        },
                        onLogout = {
                            viewModel.logout()
                            currentScreen = Screen.Onboarding
                        },
                        onSwitchUser = { id, name, role ->
                            viewModel.switchProfileTo(id, name, role)
                        }
                    )
                }
            },
            bottomBar = {
                if (currentScreen != Screen.Onboarding) {
                    FamilyBottomNavigation(
                        currentScreen = currentScreen,
                        onNavigate = { currentScreen = it }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White,
                                FamilyThemeColors.LightGreenBg.copy(alpha = 0.3f)
                            )
                        )
                    )
            ) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        slideInHorizontally { width -> width } + fadeIn() togetherWith
                                slideOutHorizontally { width -> -width } + fadeOut()
                    },
                    label = "ScreenTransition"
                ) { screen ->
                    when (screen) {
                        Screen.Onboarding -> OnboardingScreen(viewModel = viewModel)
                        Screen.Dashboard -> DashboardScreen(
                            viewModel = viewModel,
                            onNavigate = { currentScreen = it },
                            onViewRequestDetails = { id ->
                                selectedRequestIdForDetails = id
                                currentScreen = Screen.RequestDetails
                            }
                        )
                        Screen.NewRequest -> NewRequestScreen(
                            viewModel = viewModel,
                            onBackToDashboard = { currentScreen = Screen.Dashboard }
                        )
                        Screen.MyRequests -> RequestsListScreen(
                            viewModel = viewModel,
                            isForParents = false,
                            onViewDetails = { id ->
                                selectedRequestIdForDetails = id
                                currentScreen = Screen.RequestDetails
                            }
                        )
                        Screen.IncomingRequests -> RequestsListScreen(
                            viewModel = viewModel,
                            isForParents = true,
                            onViewDetails = { id ->
                                selectedRequestIdForDetails = id
                                currentScreen = Screen.RequestDetails
                            }
                        )
                        Screen.RequestDetails -> {
                            selectedRequestIdForDetails?.let { reqId ->
                                RequestDetailsScreen(
                                    viewModel = viewModel,
                                    requestId = reqId,
                                    onBack = {
                                        currentScreen = if (activeUser?.role in listOf("FATHER", "MOTHER")) {
                                            Screen.IncomingRequests
                                        } else {
                                            Screen.MyRequests
                                        }
                                    }
                                )
                            }
                        }
                        Screen.Announcements -> AnnouncementsScreen(viewModel = viewModel)
                        Screen.Notifications -> NotificationsScreen(viewModel = viewModel)
                        Screen.Stats -> StatsScreen(viewModel = viewModel)
                        Screen.Settings -> SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

// --- شريط التطبيق العلوي مع مبدل ملفات التعريف الفائق للمصححين ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyTopBar(
    activeUser: UserDb?,
    currentScreen: Screen,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onSwitchUser: (String, String, String) -> Unit
) {
    var showSwitchMenu by remember { mutableStateOf(false) }

    Column {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = when (currentScreen) {
                            Screen.Dashboard -> "طلبات الأسرة"
                            Screen.NewRequest -> "إنشاء طلب جديد"
                            Screen.MyRequests -> "طلباتي العائلية"
                            Screen.IncomingRequests -> "الطلبات الواردة"
                            Screen.RequestDetails -> "تفاصيل الطلب"
                            Screen.Announcements -> "الإعلانات العائلية"
                            Screen.Notifications -> "مركز الإشعارات"
                            Screen.Stats -> "إحصائيات المنزل"
                            Screen.Settings -> "الإعدادات الربط السحابي"
                            else -> "طلبات الأسرة"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = FamilyThemeColors.Charcoal
                    )
                    activeUser?.let {
                        Text(
                            text = "${it.name} (${it.getRoleArabic()})",
                            fontSize = 12.sp,
                            color = FamilyThemeColors.SlateGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                if (currentScreen != Screen.Dashboard) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "للخلف",
                            tint = FamilyThemeColors.SlateGray
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .padding(start = 12.dp, end = 4.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(FamilyThemeColors.PrimaryTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeUser?.name?.firstOrNull()?.toString() ?: "ع",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            },
            actions = {
                // زر فائق لتبديل الأدوار للتسهيل السريع للاختبارات بقالب مريح
                Button(
                    onClick = { showSwitchMenu = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FamilyThemeColors.BorderColor,
                        contentColor = FamilyThemeColors.Charcoal
                    ),
                    modifier = Modifier.padding(end = 4.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = "تغيير الحساب", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تبديل الدور", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                IconButton(onClick = onLogout) {
                    Icon(Icons.Default.ExitToApp, contentDescription = "خروج", tint = FamilyThemeColors.SlateGray)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = FamilyThemeColors.LightGreenBg
            )
        )
        HorizontalDivider(color = FamilyThemeColors.BorderColor, thickness = 1.dp)

        // مبدل الحسابات السريع للمحاكاة الفورية بدون تسجيل خروج
        if (showSwitchMenu) {
            AlertDialog(
                onDismissRequest = { showSwitchMenu = false },
                title = { Text("تبديل الحساب السريع (للاختبار والمحاكاة)", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("اختر فرداً من العائلة لمحاكاة واجهته وصلاحياته:", fontSize = 13.sp)
                        ProfileSwitchOption("أب", "الأب أحمد", "FATHER") {
                            onSwitchUser("u_father", "الأب أحمد", "FATHER")
                            showSwitchMenu = false
                        }
                        ProfileSwitchOption("أم", "الأم فاطمة", "MOTHER") {
                            onSwitchUser("u_mother", "الأم فاطمة", "MOTHER")
                            showSwitchMenu = false
                        }
                        ProfileSwitchOption("ابن", "الابن يوسف", "SON") {
                            onSwitchUser("u_son", "الابن يوسف", "SON")
                            showSwitchMenu = false
                        }
                        ProfileSwitchOption("ابنة", "الابنة سارة", "DAUGHTER") {
                            onSwitchUser("u_daughter", "الابنة سارة", "DAUGHTER")
                            showSwitchMenu = false
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSwitchMenu = false }) {
                        Text("إغلاق")
                    }
                }
            )
        }
    }
}

@Composable
fun ProfileSwitchOption(roleAr: String, name: String, role: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = when (role) {
                "FATHER", "MOTHER" -> FamilyThemeColors.PrimaryTeal.copy(alpha = 0.1f)
                else -> FamilyThemeColors.SecondaryGreen.copy(alpha = 0.1f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (role in listOf("FATHER", "MOTHER")) FamilyThemeColors.PrimaryTeal else FamilyThemeColors.SecondaryGreen
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(roleAr.firstOrNull()?.toString() ?: "ع", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(roleAr, fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

// --- شريط التنقل السفلي الاحترافي المصقول ---
@Composable
fun FamilyBottomNavigation(currentScreen: Screen, onNavigate: (Screen) -> Unit) {
    Column {
        HorizontalDivider(color = FamilyThemeColors.BorderColor, thickness = 1.dp)
        NavigationBar(
            containerColor = FamilyThemeColors.BottomNavBg,
            tonalElevation = 0.dp
        ) {
            NavigationBarItem(
                icon = { Icon(Icons.Default.Home, contentDescription = "الرئيسية") },
                label = { Text("الرئيسية", fontSize = 10.sp) },
                selected = currentScreen == Screen.Dashboard,
                onClick = { onNavigate(Screen.Dashboard) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = FamilyThemeColors.PrimaryTeal,
                    selectedTextColor = FamilyThemeColors.PrimaryTeal,
                    indicatorColor = FamilyThemeColors.BorderColor,
                    unselectedIconColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f),
                    unselectedTextColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f)
                )
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.Campaign, contentDescription = "الإعلانات") },
                label = { Text("الإعلانات", fontSize = 10.sp) },
                selected = currentScreen == Screen.Announcements,
                onClick = { onNavigate(Screen.Announcements) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = FamilyThemeColors.PrimaryTeal,
                    selectedTextColor = FamilyThemeColors.PrimaryTeal,
                    indicatorColor = FamilyThemeColors.BorderColor,
                    unselectedIconColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f),
                    unselectedTextColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f)
                )
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.Notifications, contentDescription = "الإشعارات") },
                label = { Text("الإشعارات", fontSize = 10.sp) },
                selected = currentScreen == Screen.Notifications,
                onClick = { onNavigate(Screen.Notifications) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = FamilyThemeColors.PrimaryTeal,
                    selectedTextColor = FamilyThemeColors.PrimaryTeal,
                    indicatorColor = FamilyThemeColors.BorderColor,
                    unselectedIconColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f),
                    unselectedTextColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f)
                )
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.Analytics, contentDescription = "الإحصائيات") },
                label = { Text("الإحصائيات", fontSize = 10.sp) },
                selected = currentScreen == Screen.Stats,
                onClick = { onNavigate(Screen.Stats) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = FamilyThemeColors.PrimaryTeal,
                    selectedTextColor = FamilyThemeColors.PrimaryTeal,
                    indicatorColor = FamilyThemeColors.BorderColor,
                    unselectedIconColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f),
                    unselectedTextColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f)
                )
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.Settings, contentDescription = "الإعدادات") },
                label = { Text("الإعدادات", fontSize = 10.sp) },
                selected = currentScreen == Screen.Settings,
                onClick = { onNavigate(Screen.Settings) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = FamilyThemeColors.PrimaryTeal,
                    selectedTextColor = FamilyThemeColors.PrimaryTeal,
                    indicatorColor = FamilyThemeColors.BorderColor,
                    unselectedIconColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f),
                    unselectedTextColor = FamilyThemeColors.SlateGray.copy(alpha = 0.6f)
                )
            )
        }
    }
}

// --- 1. شاشة التسجيل الأولى (Onboarding) ---
@Composable
fun OnboardingScreen(viewModel: FamilyViewModel) {
    var nameInput by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("FATHER") } // FATHER, MOTHER, SON, DAUGHTER
    val context = LocalContext.current

    val rolesList = listOf(
        Triple("أب", "FATHER", Icons.Default.SupervisorAccount),
        Triple("أم", "MOTHER", Icons.Default.Face),
        Triple("ابن", "SON", Icons.Default.DirectionsRun),
        Triple("ابنة", "DAUGHTER", Icons.Default.ChildCare)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "طلبات الأسرة 👨‍👩‍👧‍👦",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = FamilyThemeColors.PrimaryTeal,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "نظّم تواصل وطلبات عائلتك بذكاء، أمان وسهولة",
            fontSize = 15.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // إدخال الاسم
        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("أدخل اسمك الكريم فقط") },
            placeholder = { Text("مثال: يوسف، سارة، الأب أحمد") },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FamilyThemeColors.PrimaryTeal,
                focusedLabelColor = FamilyThemeColors.PrimaryTeal
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "اختر دورك في العائلة:",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        // اختيار شبكة الأدوار بطاقة جميلة لكل دور
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rolesList.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { (label, roleVal, icon) ->
                        val isSelected = selectedRole == roleVal
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(95.dp)
                                .clickable { selectedRole = roleVal }
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) FamilyThemeColors.PrimaryTeal else Color.LightGray.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) FamilyThemeColors.PrimaryTeal.copy(alpha = 0.08f) else Color.White
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) FamilyThemeColors.PrimaryTeal else Color.LightGray.copy(alpha = 0.2f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) Color.White else Color.Gray,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) FamilyThemeColors.PrimaryTeal else Color.DarkGray,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // زر الدخول المباشر
        Button(
            onClick = {
                if (nameInput.trim().isEmpty()) {
                    // إشعار بسيط
                    return@Button
                }
                viewModel.login(nameInput.trim(), selectedRole) {
                    // تم تسجيل الدخول محلياً بنجاح
                }
            },
            enabled = nameInput.trim().isNotEmpty(),
            colors = ButtonDefaults.buttonColors(
                containerColor = FamilyThemeColors.PrimaryTeal
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("ابدأ الاستخدام مباشرة 🚀", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

// --- 2. الرئيسية (Dashboard) ---
@Composable
fun DashboardScreen(
    viewModel: FamilyViewModel,
    onNavigate: (Screen) -> Unit,
    onViewRequestDetails: (String) -> Unit = {}
) {
    val activeUser by viewModel.activeUser.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val stats by viewModel.familyStats.collectAsState()
    val unreadNotifs by viewModel.unreadNotificationsCount.collectAsState()
    val allRequests by viewModel.requests.collectAsState()

    val isParent = activeUser?.role in listOf("FATHER", "MOTHER")

    val recentRequests = remember(allRequests) {
        allRequests.sortedByDescending { it.createdAt }.take(2)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // بطاقة الترحيب العائلية المصقولة بتدرج لوني دافئ
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = FamilyThemeColors.PrimaryTeal
                ),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "مرحباً بك يا ${activeUser?.name} 👋",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "مستوى التراخيص والمسؤولية: ${activeUser?.getRoleArabic()}",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeUser?.getRoleArabic()?.firstOrNull()?.toString() ?: "ع",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.15f), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إجمالي نشاط المنزل: ${stats.totalCount} طلب وعملية",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "بانتظارك: ${stats.pendingCount}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // لوحة حالة مزامنة السحابة
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, FamilyThemeColors.BorderColor),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(FamilyThemeColors.PrimaryTeal.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = FamilyThemeColors.PrimaryTeal,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("مزامنة لوحة القيادة السحابية", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(
                                text = when (syncState) {
                                    is SyncState.Idle -> "جداول Google Sheets متطابقة"
                                    is SyncState.Syncing -> "جاري تحديث البيانات السحابية..."
                                    is SyncState.Success -> (syncState as SyncState.Success).message
                                    is SyncState.Error -> (syncState as SyncState.Error).message
                                },
                                fontSize = 11.sp,
                                color = when (syncState) {
                                    is SyncState.Success -> Color(0xFF2E7D32)
                                    is SyncState.Error -> Color.Red
                                    else -> FamilyThemeColors.SlateGray
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.syncWithSheets() }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "مزامنة الآن", tint = FamilyThemeColors.PrimaryTeal)
                    }
                }
            }
        }

        // ملخص الأرقام السريع (Quick Stats Summary) المتناسق مع تصميم Professional Polish
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // البطاقة الأولى: مجمل الطلبات
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFDAE5E1))
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stats.totalCount.toString(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00201C)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "الطلبات",
                            fontSize = 11.sp,
                            color = Color(0xFF3F4947),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                // البطاقة الثانية: قيد المراجعة / الانتظار
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFE7E0FF))
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stats.pendingCount.toString(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D192B)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "قيد المراجعة",
                            fontSize = 11.sp,
                            color = Color(0xFF49454F),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // البطاقة الثالثة: مكتملة ومغلقة
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFD1E4FF))
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stats.completedCount.toString(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF001D36)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "مكتملة",
                            fontSize = 11.sp,
                            color = Color(0xFF43474E),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // شبكة البطاقات العصرية لوظائف التطبيق الفورية (Professional Polish HTML Layout)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // بطاقة البطل المميزة: طلب جديد (Full Width, col-span-2)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .clickable { onNavigate(Screen.NewRequest) },
                    colors = CardDefaults.cardColors(containerColor = FamilyThemeColors.SecondaryGreen),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = "طلب جديد",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = Color(0xFF00201C)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "إرسال طلب مالي أو منزلي لأولياء الأمور",
                                fontSize = 12.sp,
                                color = Color(0xFF005047)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "إضافة طلب",
                                tint = Color(0xFF00201C),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // بقية وظائف الشبكة في صفوف ثنائية (كل صف فيه بطاقتين)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // بطاقة طلباتي أو طلبات الواردة حسب دور المستخدم
                    if (isParent) {
                        DashboardActionCard(
                            title = "الطلبات الواردة",
                            desc = "إدارة واعتماد طلبات الأبناء",
                            icon = Icons.Default.Inbox,
                            bgColor = FamilyThemeColors.BorderColor,
                            iconColor = FamilyThemeColors.PrimaryTeal,
                            modifier = Modifier.weight(1f),
                            badgeCount = stats.pendingCount
                        ) {
                            onNavigate(Screen.IncomingRequests)
                        }
                    } else {
                        DashboardActionCard(
                            title = "طلباتي عائلية",
                            desc = "سجل حالات ومتابعة طلباتك",
                            icon = Icons.Default.SendAndArchive,
                            bgColor = FamilyThemeColors.BorderColor,
                            iconColor = FamilyThemeColors.PrimaryTeal,
                            modifier = Modifier.weight(1f)
                        ) {
                            onNavigate(Screen.MyRequests)
                        }
                    }

                    // إحصائيات الأسرة
                    DashboardActionCard(
                        title = "طبيعة الاستهلاك",
                        desc = "رسوم ذكية وتوزيع المصاريف",
                        icon = Icons.Default.Analytics,
                        bgColor = FamilyThemeColors.BorderColor,
                        iconColor = FamilyThemeColors.PrimaryTeal,
                        modifier = Modifier.weight(1f)
                    ) {
                        onNavigate(Screen.Stats)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // الإعلانات
                    DashboardActionCard(
                        title = "لوحة المنشورات",
                        desc = "توجيهات عامة وإعلانات المنزل",
                        icon = Icons.Default.Campaign,
                        bgColor = FamilyThemeColors.BorderColor,
                        iconColor = FamilyThemeColors.PrimaryTeal,
                        modifier = Modifier.weight(1f)
                    ) {
                        onNavigate(Screen.Announcements)
                    }

                    // الإشعارات
                    DashboardActionCard(
                        title = "الإشعارات",
                        desc = "مركز التراكب والتحديث الآني",
                        icon = Icons.Default.Notifications,
                        bgColor = FamilyThemeColors.BorderColor,
                        iconColor = FamilyThemeColors.PrimaryTeal,
                        modifier = Modifier.weight(1f),
                        badgeCount = unreadNotifs
                    ) {
                        onNavigate(Screen.Notifications)
                    }
                }

                // صف سفلي لإعدادات الربط
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clickable { onNavigate(Screen.Settings) },
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, FamilyThemeColors.BorderColor),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FamilyThemeColors.BorderColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AppSettingsAlt,
                                    contentDescription = null,
                                    tint = FamilyThemeColors.PrimaryTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "إعدادات الربط السحابي والـ API",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = FamilyThemeColors.Charcoal
                                )
                                Text(
                                    text = "تعديل رابط Google Sheets ومعلومات الحساب",
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        }

        // آخر الطلبات (Recent Order Snippet in HTML) المضافة حديثاً للتطبيق
        item {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "آخر الطلبات العائلية",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = FamilyThemeColors.Charcoal
                    )
                    TextButton(
                        onClick = {
                            if (isParent) {
                                onNavigate(Screen.IncomingRequests)
                            } else {
                                onNavigate(Screen.MyRequests)
                            }
                        },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "عرض الكل",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = FamilyThemeColors.PrimaryTeal
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                if (recentRequests.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, FamilyThemeColors.BorderColor),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "لا توجد طلبات عائلية مضافة بعد.",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentRequests.forEach { req ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        // التنقل لصفحة التفاصيل بنقرة مريحة
                                        onViewRequestDetails(req.id)
                                    },
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, FamilyThemeColors.BorderColor),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    when (req.type) {
                                                        "ALLOWANCE" -> Color(0xFFFFF9C4)
                                                        "GROCERY" -> Color(0xFFC8E6C9)
                                                        "SCHOOL" -> Color(0xFFFFCCBC)
                                                        else -> Color(0xFFE3F2FD)
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = when (req.type) {
                                                    "ALLOWANCE" -> "💵"
                                                    "GROCERY" -> "🛒"
                                                    "SCHOOL" -> "🎒"
                                                    "TRIP" -> "🏕️"
                                                    "RIDE" -> "🚗"
                                                    else -> "📝"
                                                },
                                                fontSize = 18.sp
                                            )
                                        }
                                        
                                        Spacer(modifier = Modifier.width(12.dp))
                                        
                                        Column {
                                            Text(
                                                text = req.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = FamilyThemeColors.Charcoal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "بواسطة: ${req.userName} • ${req.getTypeArabic()}",
                                                fontSize = 11.sp,
                                                color = Color.Gray,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when (req.status) {
                                                    "UNDER_REVIEW" -> Color(0xFFFFF8E1)
                                                    "APPROVED" -> Color(0xFFE8F5E9)
                                                    "REJECTED" -> Color(0xFFFFEBEE)
                                                    "COMPLETED" -> Color(0xFFF3E5F5)
                                                    else -> Color(0xFFF5F5F5)
                                                }
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = when (req.status) {
                                                    "UNDER_REVIEW" -> Color(0xFFFFD54F)
                                                    "APPROVED" -> Color(0xFF81C784)
                                                    "REJECTED" -> Color(0xFFE57373)
                                                    "COMPLETED" -> Color(0xFFB39DDB)
                                                    else -> Color.LightGray
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = req.getStatusArabic(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (req.status) {
                                                "UNDER_REVIEW" -> Color(0xFFF57F17)
                                                "APPROVED" -> Color(0xFF2E7D32)
                                                "REJECTED" -> Color(0xFFC62828)
                                                "COMPLETED" -> Color(0xFF6A1B9A)
                                                else -> Color.DarkGray
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardActionCard(
    title: String,
    desc: String,
    icon: ImageVector,
    bgColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(130.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, FamilyThemeColors.BorderColor),
        elevation = CardDefaults.cardElevation(0.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
                }

                Column {
                    Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FamilyThemeColors.Charcoal)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = desc, fontSize = 10.sp, color = FamilyThemeColors.SlateGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .padding(10.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.Red)
                        .align(Alignment.TopEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// --- 3. شاشة إنشاء طلب جديد (NewRequest) ---
@Composable
fun NewRequestScreen(viewModel: FamilyViewModel, onBackToDashboard: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("MEDIUM") } // LOW, MEDIUM, HIGH, URGENT
    var requestType by remember { mutableStateOf("ALLOWANCE") } // ALLOWANCE, GROCERY, SCHOOL, TRIP, RIDE, ELECTRONICS, CLOTHES, GENERAL

    val priorities = listOf(
        Pair("LOW", "منخفضة"),
        Pair("MEDIUM", "متوسطة"),
        Pair("HIGH", "عالية"),
        Pair("URGENT", "عاجلة ⚡")
    )

    val typesList = listOf(
        Pair("ALLOWANCE", "مصروف مالي 💵"),
        Pair("GROCERY", "شراء أغراض 🛒"),
        Pair("SCHOOL", "أدوات مدرسية 🎒"),
        Pair("TRIP", "رحلة أو نزهة 🏕️"),
        Pair("RIDE", "طلب نقل أو مشوار 🚗"),
        Pair("ELECTRONICS", "طلب إلكترونيات 💻"),
        Pair("CLOTHES", "طلب ملابس 👕"),
        Pair("GENERAL", "طلب عام ⚙️")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("تفاصيل الطلب الجديد", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = FamilyThemeColors.Charcoal)
            Text("يرجى ملء البيانات التالية بدقة، وسيصل الوالدان إشعار فوري بعد الإرسال.", fontSize = 12.sp, color = Color.Gray)
        }

        // نوع الطلب (بطاقات اختيار دائرية جميلة)
        item {
            Column {
                Text("نوع الطلب:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // سكرول ناعم مدمج لخيارات الأنواع
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(typesList.chunked(2)) { list ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                list.forEach { (typeVal, typeAr) ->
                                    val isSelected = requestType == typeVal
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { requestType = typeVal }
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) FamilyThemeColors.PrimaryTeal else Color.LightGray.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(8.dp)
                                            ),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) FamilyThemeColors.PrimaryTeal.copy(alpha = 0.08f) else Color.White
                                        )
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) {
                                            Text(typeAr, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // عنوان الطلب
        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان الطلب") },
                placeholder = { Text("مثال: شراء كراسة الرسم، مصروف بوم الجمعة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FamilyThemeColors.PrimaryTeal,
                    focusedLabelColor = FamilyThemeColors.PrimaryTeal
                )
            )
        }

        // وصف الطلب
        item {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("وصف لطلبك (لماذا تحتاجه؟)") },
                placeholder = { Text("أدخل تفاصيل الطلب والمبيعات أو مبررات طلبك هنا بالتفصيل...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FamilyThemeColors.PrimaryTeal,
                    focusedLabelColor = FamilyThemeColors.PrimaryTeal
                )
            )
        }

        // المبلغ المالي المطلوب (اختياري)
        item {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("المبلغ التقديري المطلوب (بالريال/العملة) - اختياري") },
                placeholder = { Text("مثال: 50, 150") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FamilyThemeColors.PrimaryTeal,
                    focusedLabelColor = FamilyThemeColors.PrimaryTeal
                )
            )
        }

        // مستوى الأولوية
        item {
            Column {
                Text("الأولوية والاستعجال:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    priorities.forEach { (pKey, pAr) ->
                        val isSelected = priority == pKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) {
                                        when (pKey) {
                                            "LOW" -> FamilyThemeColors.PriorityLow
                                            "MEDIUM" -> FamilyThemeColors.PriorityMedium
                                            "HIGH" -> FamilyThemeColors.PriorityHigh
                                            "URGENT" -> FamilyThemeColors.PriorityUrgent
                                            else -> FamilyThemeColors.PrimaryTeal
                                        }
                                    } else Color.LightGray.copy(alpha = 0.2f)
                                )
                                .clickable { priority = pKey }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pAr,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else Color.DarkGray
                            )
                        }
                    }
                }
            }
        }

        // زر إرسال الطلب
        item {
            Button(
                onClick = {
                    if (title.trim().isEmpty() || description.trim().isEmpty()) return@Button
                    val amount = amountText.toDoubleOrNull()
                    viewModel.submitRequest(
                        title = title.trim(),
                        description = description.trim(),
                        type = requestType,
                        amount = amount,
                        priority = priority
                    ) {
                        onBackToDashboard()
                    }
                },
                enabled = title.trim().isNotEmpty() && description.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = FamilyThemeColors.PrimaryTeal),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("إرسال الطلب الآن للوالدين 🚀", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

// --- 4. شاشة عرض قائمة الطلبات (لأولياء الأمور والأبناء مع البحث والتصفية المتطورة) ---
@Composable
fun RequestsListScreen(
    viewModel: FamilyViewModel,
    isForParents: Boolean,
    onViewDetails: (String) -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsState()
    val filteredRequests by viewModel.filteredRequests.collectAsState()

    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedType by viewModel.selectedTypeFilter.collectAsState()
    val selectedStatus by viewModel.selectedStatusFilter.collectAsState()

    val typesList = listOf(
        Pair("ALLOWANCE", "مصروف"),
        Pair("GROCERY", "أغراض"),
        Pair("SCHOOL", "مدرسة"),
        Pair("TRIP", "رحلة"),
        Pair("RIDE", "مشوار"),
        Pair("ELECTRONICS", "إلكترونيات"),
        Pair("CLOTHES", "ملابس")
    )

    val statusesList = listOf(
        Pair("NEW", "جديد"),
        Pair("UNDER_REVIEW", "مراجعة"),
        Pair("APPROVED", "مقبول"),
        Pair("REJECTED", "مرفوض"),
        Pair("COMPLETED", "مكتمل"),
        Pair("CANCELLED", "ملغي")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = if (isForParents) "إدارة الطلبات الواردة" else "سجل ومتابعة طلباتي",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = FamilyThemeColors.Charcoal
        )
        Text(
            text = if (isForParents) "تحكم واطلع على طلبات الأبناء وعلق عليها" else "اطّلع على الموافقات والردود والقرارات الفورية",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // شريط البحث المطور
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.searchQuery.value = it },
            placeholder = { Text("ابحث باسم مقدم الطلب، أو الكلمات...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FamilyThemeColors.PrimaryTeal
            )
        )

        // فلاتر التصفية السريعة (تصفية حسب الحالة وحسب النوع)
        // فلتر الحالات
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selectedStatus == null) FamilyThemeColors.PrimaryTeal else Color.LightGray.copy(alpha = 0.2f)
                    )
                    .clickable { viewModel.selectedStatusFilter.value = null }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    "الكل",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedStatus == null) Color.White else Color.DarkGray
                )
            }

            statusesList.forEach { (statusVal, statusAr) ->
                val isSelected = selectedStatus == statusVal
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) FamilyThemeColors.PrimaryTeal else Color.LightGray.copy(alpha = 0.2f)
                        )
                        .clickable { viewModel.selectedStatusFilter.value = statusVal }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        statusAr,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else Color.DarkGray
                    )
                }
            }
        }

        // فلتر الأنواع
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selectedType == null) FamilyThemeColors.PrimaryTeal else Color.LightGray.copy(alpha = 0.2f)
                    )
                    .clickable { viewModel.selectedTypeFilter.value = null }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    "كل الأنواع",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedType == null) Color.White else Color.DarkGray
                )
            }

            typesList.take(4).forEach { (typeVal, typeAr) ->
                val isSelected = selectedType == typeVal
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) FamilyThemeColors.PrimaryTeal else Color.LightGray.copy(alpha = 0.2f)
                        )
                        .clickable { viewModel.selectedTypeFilter.value = typeVal }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        typeAr,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else Color.DarkGray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // قائمة الطلبات الفعلية
        if (filteredRequests.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.LightGray.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Inbox, contentDescription = null, modifier = Modifier.size(32.dp), tint = Color.Gray)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("لا توجد طلبات عائلية مطابقة حالياً", color = Color.Gray, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val viewerId = activeUser?.id
                // فرز مخصص للطلب للحصول على طلباتنا نحن أولاً أو الطلبات ككل
                val viewableRequests = if (isForParents) {
                    filteredRequests // الآباء يرون كل شيء
                } else {
                    filteredRequests.filter { it.userId == viewerId } // الأبناء يرون فقط طلباتهم الخاصة
                }

                if (viewableRequests.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("أنت لم تقم بإنشاء أي طلبات بعد.", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                }

                items(viewableRequests) { req ->
                    RequestCard(request = req) {
                        onViewDetails(req.id)
                    }
                }
            }
        }
    }
}

@Composable
fun RequestCard(request: RequestDb, onClick: () -> Unit) {
    val dateString = remember(request.createdAt) {
        val formatter = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        formatter.format(Date(request.createdAt))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, FamilyThemeColors.BorderColor),
        elevation = CardDefaults.cardElevation(0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // الصف الأول: كاتب الطلب ونوع الطلب والتاريخ
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                when (request.userRole) {
                                    "FATHER" -> FamilyThemeColors.PrimaryTeal
                                    "MOTHER" -> Color(0xFFE91E63)
                                    else -> FamilyThemeColors.SecondaryGreen
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (request.userName.isNotEmpty()) request.userName.first().toString() else "ب",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(request.userName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(request.getTypeArabic(), fontSize = 10.sp, color = FamilyThemeColors.PrimaryTeal)
                    }
                }

                // بطاقة مستوى الأولوية
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when (request.priority) {
                                "LOW" -> FamilyThemeColors.PriorityLow.copy(alpha = 0.2f)
                                "MEDIUM" -> FamilyThemeColors.PriorityMedium.copy(alpha = 0.2f)
                                "HIGH" -> FamilyThemeColors.PriorityHigh.copy(alpha = 0.2f)
                                "URGENT" -> FamilyThemeColors.PriorityUrgent.copy(alpha = 0.2f)
                                else -> Color.LightGray
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = request.getPriorityArabic(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (request.priority) {
                            "LOW" -> FamilyThemeColors.PriorityLow
                            "MEDIUM" -> FamilyThemeColors.PriorityMedium
                            "HIGH" -> FamilyThemeColors.PriorityHigh
                            "URGENT" -> FamilyThemeColors.PriorityUrgent
                            else -> Color.DarkGray
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // الصف الثاني: عنوان الطلب والوصف
            Text(
                text = request.title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = FamilyThemeColors.Charcoal
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = request.description,
                fontSize = 12.sp,
                color = Color.Gray,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = Color.LightGray.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(10.dp))

            // الصف الثالث: المبلغ والحالة التاريخية للطلب
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // المبلغ المطلول (إذا وجد)
                if (request.amount != null) {
                    Text(
                        text = "المبلغ المطلوب: ${request.amount} ريال",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF388E3C)
                    )
                } else {
                    Text(
                        text = "بدون مبلغ مالي",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                // شارة الحالة
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when (request.status) {
                                "NEW" -> FamilyThemeColors.StatusNew
                                "UNDER_REVIEW" -> FamilyThemeColors.StatusUnderReview
                                "APPROVED" -> FamilyThemeColors.StatusApproved
                                "REJECTED" -> FamilyThemeColors.StatusRejected
                                "COMPLETED" -> FamilyThemeColors.StatusCompleted
                                "CANCELLED" -> FamilyThemeColors.StatusCancelled
                                else -> Color.LightGray
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = request.getStatusArabic(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(dateString, fontSize = 9.sp, color = Color.Gray, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
        }
    }
}

// --- 5. شاشة تفاصيل الطلب مع اتخاذ الإجراءات والبحث والمحادثة الفورية شبه الحية ---
@Composable
fun RequestDetailsScreen(
    viewModel: FamilyViewModel,
    requestId: String,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsState()
    val requests by viewModel.requests.collectAsState()
    val comments by viewModel.getComments(requestId).collectAsState(initial = emptyList())
    
    val request = remember(requests) { requests.find { it.id == requestId } }
    var commentText by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()

    // تمرير تلقائي لآخر المحادثة عند وصول تعليقات جديدة
    LaunchedEffect(comments.size) {
        if (comments.isNotEmpty()) {
            lazyListState.animateScrollToItem(comments.size - 1)
        }
    }

    if (request == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("عذراً، الطلب غير موجود أو تم حذفه محلياً", fontSize = 14.sp)
        }
        return
    }

    val dateStr = remember(request.createdAt) {
        val formatter = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        formatter.format(Date(request.createdAt))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // جزء تفاصيل الطلب المقسمة
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                // بطاقة الطلب الأساسية والتفاصيل الكلية
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "مقدم الطلب: ${request.userName}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            // حالة حالية عريضة
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when (request.status) {
                                            "NEW" -> FamilyThemeColors.StatusNew
                                            "UNDER_REVIEW" -> FamilyThemeColors.StatusUnderReview
                                            "APPROVED" -> FamilyThemeColors.StatusApproved
                                            "REJECTED" -> FamilyThemeColors.StatusRejected
                                            "COMPLETED" -> FamilyThemeColors.StatusCompleted
                                            "CANCELLED" -> FamilyThemeColors.StatusCancelled
                                            else -> Color.LightGray
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    request.getStatusArabic(),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(request.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = FamilyThemeColors.PrimaryTeal)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(request.description, fontSize = 13.sp, color = Color.DarkGray)

                        Spacer(modifier = Modifier.height(12.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("نوع الطلب:", fontSize = 11.sp, color = Color.Gray)
                                Text(request.getTypeArabic(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                            Column {
                                Text("الأولوية والاستعجال:", fontSize = 11.sp, color = Color.Gray)
                                Text(request.getPriorityArabic(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                            Column {
                                Text("المبلغ التقديري:", fontSize = 11.sp, color = Color.Gray)
                                Text(
                                    if (request.amount != null) "${request.amount} ريال" else "بدون مبلغ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (request.amount != null) Color(0xFF388E3C) else Color.DarkGray
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("تاريخ التقديم: $dateStr", fontSize = 10.sp, color = Color.Gray, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    }
                }
            }

            // لوحة القرارات والتحكم وإتاحة الأزرار (تظهر فقط لأصحاب الصلاحية!)
            val isParent = activeUser?.role in listOf("FATHER", "MOTHER")
            val isRequestOwner = activeUser?.id == request.userId

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("لوحة التحكم بالطلب والقرارات السريعة:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))

                        if (isParent) {
                            // قرارات الوالدين: قبول، رفض، قيد المراجعة، اكتمال
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.updateRequestState(request.id, "APPROVED") },
                                    colors = ButtonDefaults.buttonColors(containerColor = FamilyThemeColors.StatusApproved),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("موافقة", fontSize = 11.sp, color = Color.White)
                                }

                                Button(
                                    onClick = { viewModel.updateRequestState(request.id, "REJECTED") },
                                    colors = ButtonDefaults.buttonColors(containerColor = FamilyThemeColors.StatusRejected),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("رفض", fontSize = 11.sp, color = Color.White)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.updateRequestState(request.id, "UNDER_REVIEW") },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("قيد المراجعة", fontSize = 10.sp)
                                }

                                Button(
                                    onClick = { viewModel.updateRequestState(request.id, "COMPLETED") },
                                    colors = ButtonDefaults.buttonColors(containerColor = FamilyThemeColors.StatusCompleted),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    Icon(Icons.Default.DoneAll, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("مكتمل", fontSize = 10.sp, color = Color.White)
                                }
                            }
                        } else {
                            // خيارات كاتب الطلب (الابن/الابنة): إلغاء الطلب فقط إذا لم يوافق عليه بعد
                            if (isRequestOwner) {
                                if (request.status in listOf("NEW", "UNDER_REVIEW")) {
                                    Button(
                                        onClick = { viewModel.updateRequestState(request.id, "CANCELLED") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, tint = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("إلغاء الطلب بالكامل ⚠️", color = Color.White)
                                    }
                                } else {
                                    Text(
                                        "تمت معالجة الطلب بالفعل من قبل الوالدين، لا يمكنك التعديل أو الإلغاء حالياً.",
                                        fontSize = 11.sp,
                                        color = Color.Red,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                Text(
                                    "أنت لست مقدم هذا الطلب. فقط أصحاب الصلاحية أو كاتب الطلب هم من يستطيعون إدارته.",
                                    fontSize = 11.sp,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // قسم السجل الزمني والتعليقات
            item {
                Text(
                    text = "سجل المناقشة المباشر والتعليقات والردود 💬",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = FamilyThemeColors.Charcoal,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            if (comments.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Text(
                            "لا توجد مناقشات أو ردود على هذا الطلب بعد. شارك تعليقاً في الأسفل لبدء المباحثة العائلية!",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(comments) { comment ->
                    val isSystem = comment.userRole == "SYSTEM"
                    val isMe = comment.userId == activeUser?.id

                    if (isSystem) {
                        // فقاعة آلة السجل
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.LightGray.copy(alpha = 0.4f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(comment.comment, fontSize = 10.sp, color = Color.DarkGray, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        // فقاعة دردشة مخصصة
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            if (!isMe) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (comment.userRole in listOf("FATHER", "MOTHER")) FamilyThemeColors.PrimaryTeal else FamilyThemeColors.SecondaryGreen
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(comment.userName.firstOrNull()?.toString() ?: "ع", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            Card(
                                modifier = Modifier.widthIn(max = 240.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isMe) FamilyThemeColors.PrimaryTeal.copy(alpha = 0.1f) else Color.White
                                ),
                                shape = RoundedCornerShape(
                                    topStart = 12.dp,
                                    topEnd = 12.dp,
                                    bottomStart = if (isMe) 12.dp else 0.dp,
                                    bottomEnd = if (isMe) 0.dp else 12.dp
                                ),
                                border = if (isMe) null else BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    if (!isMe) {
                                        Text(
                                            text = "${comment.userName} (${comment.userRole})",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = FamilyThemeColors.PrimaryTeal
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                    }
                                    Text(comment.comment, fontSize = 12.sp, color = FamilyThemeColors.Charcoal)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // شريط الكتابة السفلي للدردشة والمناقشات
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("اكتب تعليقاً أو استفساراً عائلياً...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FamilyThemeColors.PrimaryTeal,
                        focusedLabelColor = FamilyThemeColors.PrimaryTeal
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (commentText.trim().isEmpty()) return@IconButton
                        viewModel.sendNewComment(request.id, commentText.trim())
                        commentText = ""
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(FamilyThemeColors.PrimaryTeal)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "إرسال",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// --- 6. الإعلانات العائلية (Announcements) ---
@Composable
fun AnnouncementsScreen(viewModel: FamilyViewModel) {
    val activeUser by viewModel.activeUser.collectAsState()
    val announcements by viewModel.announcements.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var announcementTitle by remember { mutableStateOf("") }
    var announcementContent by remember { mutableStateOf("") }
    var isPinned by remember { mutableStateOf(false) }

    val isParent = activeUser?.role in listOf("FATHER", "MOTHER")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("الإعلانات العائلية الهامة 📢", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = FamilyThemeColors.Charcoal)
                Text("الأخبار العامة، القرارات المجمعة والتعاميم لأفراد المنزل", fontSize = 12.sp, color = Color.Gray)
            }

            if (isParent) {
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = FamilyThemeColors.PrimaryTeal)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إعلان جديد", fontSize = 12.sp, color = Color.White)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (announcements.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("لا توجد إعلانات عائلية منشورة حالياً", color = Color.Gray, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(announcements) { announce ->
                    val dateString = remember(announce.createdAt) {
                        val formatter = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
                        formatter.format(Date(announce.createdAt))
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (announce.isPinned) Color(0xFFFFFDE7) else Color.White
                        ),
                        elevation = CardDefaults.cardElevation(if (announce.isPinned) 4.dp else 2.dp),
                        border = if (announce.isPinned) BorderStroke(1.dp, Color(0xFFFBC02D)) else null
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Campaign,
                                        contentDescription = null,
                                        tint = if (announce.isPinned) Color(0xFFF57F17) else FamilyThemeColors.PrimaryTeal,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "بواسطة: ${announce.authorName}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = FamilyThemeColors.PrimaryTeal
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (announce.isPinned) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFFFFF9C4))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("مثبت 📌", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF57F17))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }

                                    if (isParent) {
                                        IconButton(
                                            onClick = { viewModel.deleteAnnouncement(announce.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف الإعلان", tint = Color.Red, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(announce.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FamilyThemeColors.Charcoal)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(announce.content, fontSize = 13.sp, color = Color.DarkGray)
                            
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(dateString, fontSize = 9.sp, color = Color.Gray, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                        }
                    }
                }
            }
        }

        // حوار إضافة إعلان جديد
        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text("إنشاء إعلان عائلي جديد 📢", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = announcementTitle,
                            onValueChange = { announcementTitle = it },
                            label = { Text("عنوان الإعلان") },
                            placeholder = { Text("مثال: رحلة العائلة الجمعة القادمة") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FamilyThemeColors.PrimaryTeal)
                        )

                        OutlinedTextField(
                            value = announcementContent,
                            onValueChange = { announcementContent = it },
                            label = { Text("تفاصيل الإعلان") },
                            placeholder = { Text("مثال: سنذهب إلى النزهة الساعة 4 عصراً، يرجى الاستعداد.") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FamilyThemeColors.PrimaryTeal)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = isPinned,
                                onCheckedChange = { isPinned = it },
                                colors = CheckboxDefaults.colors(checkedColor = FamilyThemeColors.PrimaryTeal)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تثبيت الإعلان في الأعلى 📌", fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (announcementTitle.trim().isEmpty() || announcementContent.trim().isEmpty()) return@Button
                            viewModel.postAnnouncement(
                                announcementTitle.trim(),
                                announcementContent.trim(),
                                isPinned
                            ) {
                                showAddDialog = false
                                announcementTitle = ""
                                announcementContent = ""
                                isPinned = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FamilyThemeColors.PrimaryTeal)
                    ) {
                        Text("نشر الآن", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("إلغاء")
                    }
                }
            )
        }
    }
}

// --- 7. مركز الإشعارات (Notifications) ---
@Composable
fun NotificationsScreen(viewModel: FamilyViewModel) {
    val activeUser by viewModel.activeUser.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    val personalNotifs = remember(notifications, activeUser) {
        notifications.filter {
            it.userId == activeUser?.id || it.userId == "ALL" || activeUser?.role in listOf("FATHER", "MOTHER")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("مركز الإشعارات العائلية 🔔", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = FamilyThemeColors.Charcoal)
        Text("سجل الإجراءات، الموافقات، التعليقات والبيانات الجديدة في التطبيق.", fontSize = 12.sp, color = Color.Gray)

        Spacer(modifier = Modifier.height(16.dp))

        if (personalNotifs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.NotificationsNone, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("لا توجد إشعارات أو تنبيهات حالياً", color = Color.Gray, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(personalNotifs) { notice ->
                    val dateStr = remember(notice.createdAt) {
                        val formatter = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
                        formatter.format(Date(notice.createdAt))
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!notice.isRead) {
                                    viewModel.markNotificationRead(notice.id)
                                }
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (notice.isRead) Color.White else Color(0xFFF1FBF7)
                        ),
                        elevation = CardDefaults.cardElevation(1.dp),
                        border = if (!notice.isRead) BorderStroke(1.dp, FamilyThemeColors.SecondaryGreen.copy(alpha = 0.5f)) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (notice.isRead) Color.LightGray.copy(alpha = 0.3f) else FamilyThemeColors.SecondaryGreen.copy(alpha = 0.15f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (notice.isRead) Icons.Default.Notifications else Icons.Default.NotificationImportant,
                                    contentDescription = null,
                                    tint = if (notice.isRead) Color.Gray else FamilyThemeColors.PrimaryTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notice.title,
                                    fontWeight = if (notice.isRead) FontWeight.Normal else FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = FamilyThemeColors.Charcoal
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = notice.body,
                                    fontSize = 11.sp,
                                    color = Color.DarkGray
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(dateStr, fontSize = 9.sp, color = Color.Gray, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- 8. شاشة لوحة الإحصائيات مع رسوم بيانية تفاعلية بلغة الكومبوز الخالصة ---
@Composable
fun StatsScreen(viewModel: FamilyViewModel) {
    val stats by viewModel.familyStats.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("لوحة متابعة وإحصائيات المنزل 📊", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = FamilyThemeColors.Charcoal)
            Text("تحليلات ورسوم ذكية تفصيلية لمجمل الطلبات العائلية وقبولاتها", fontSize = 12.sp, color = Color.Gray)
        }

        // ملخص الأرقام الذكية
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatNumCard(title = "مجمل الطلبات", count = stats.totalCount, color = FamilyThemeColors.Charcoal, modifier = Modifier.weight(1f))
                    StatNumCard(title = "مقبولة", count = stats.approvedCount, color = FamilyThemeColors.StatusApproved, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatNumCard(title = "مرفوضة", count = stats.rejectedCount, color = FamilyThemeColors.StatusRejected, modifier = Modifier.weight(1f))
                    StatNumCard(title = "مكتملة ومغلقة", count = stats.completedCount, color = FamilyThemeColors.StatusCompleted, modifier = Modifier.weight(1f))
                }
            }
        }

        // إحصائية سريعة عن النوع الأكثر طلباً
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("أكثر أنواع الطلبات حاجة وتكراراً:", fontSize = 11.sp, color = Color.Gray)
                        Text(stats.topType, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = FamilyThemeColors.PrimaryTeal)
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(FamilyThemeColors.PrimaryTeal.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = FamilyThemeColors.PrimaryTeal, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }

        // رسم بياني شريطي ذكي بلغة Compose البحتة (لتجنب المكتبات الكبيرة وعثرات البناء)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("توزيع الطلبات حسب الأنواع:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (stats.typeDistribution.isEmpty()) {
                        Text(
                            "لا توجد بيانات كافية لرسم الرسم البياني المخصص بعد.",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        )
                    } else {
                        val maxCount = stats.typeDistribution.maxOfOrNull { it.second } ?: 1

                        stats.typeDistribution.forEach { (typeVal, count) ->
                            val typeLabel = when (typeVal) {
                                "ALLOWANCE" -> "مصروف مالي"
                                "GROCERY" -> "شراء أغراض"
                                "SCHOOL" -> "أدوات مدرسية"
                                "TRIP" -> "رحلة أو نزهة"
                                "RIDE" -> "طلب مشوار"
                                "ELECTRONICS" -> "طلب إلكترونيات"
                                "CLOTHES" -> "طلب ملابس"
                                else -> "طلب عام"
                            }

                            val ratio = count.toFloat() / maxCount.toFloat()

                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(typeLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("$count طلبات", fontSize = 11.sp, color = Color.Gray)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                // شريط بياني ملون بنسبة مخصصة
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.LightGray.copy(alpha = 0.2f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        FamilyThemeColors.SecondaryGreen,
                                                        FamilyThemeColors.PrimaryTeal
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatNumCard(title: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(100.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count.toString(), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = color)
            Text(title, fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
        }
    }
}

// --- 9. شاشة إعدادات المزامنة مع شرح Google Apps Script كامل ---
@Composable
fun SettingsScreen(viewModel: FamilyViewModel) {
    val syncUrl by viewModel.syncUrl.collectAsState()
    var urlInput by remember(syncUrl) { mutableStateOf(syncUrl) }
    var showResetDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("إعدادات الربط والاتصال السحابي 🛠️", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = FamilyThemeColors.Charcoal)
            Text("يربط التطبيق بجدول بيانات Google Sheets كقاعدة بيانات سحابية مركزية.", fontSize = 12.sp, color = Color.Gray)
        }

        // حقل إدخال URL
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("أدخل رابط Google Apps Script المترابط:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("بعد نشر كود الخدمة كتطبيق ويب (Web App)، الصق الرابط هنا واضغط حفظ السحابي.", fontSize = 11.sp, color = Color.Gray)
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FamilyThemeColors.PrimaryTeal)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.updateSyncUrl(urlInput.trim())
                                viewModel.syncWithSheets()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FamilyThemeColors.PrimaryTeal),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("حفظ وصحة الرابط 💾", color = Color.White)
                        }

                        if (urlInput.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    urlInput = ""
                                    viewModel.updateSyncUrl("")
                                },
                                modifier = Modifier.weight(0.5f)
                            ) {
                                Text("مسح")
                            }
                        }
                    }
                }
            }
        }

        // تعليمات التثبيت خطوة بخطوة للمستخدمين
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("خطوات تشغيل وتثبيت السحابة مجاناً ☁️", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = FamilyThemeColors.PrimaryTeal)
                    Spacer(modifier = Modifier.height(6.dp))

                    InstructionsStep("1️⃣", "أنشئ جدول بيانات Google (Google Sheets) جديد واحفظه باسم 'قاعدة طلبات الأسرة'.")
                    InstructionsStep("2️⃣", "من القائمة العلوية للجدول، اختر التمديدات (Extensions) ثم برمجة تطبيقات Google Apps Script.")
                    InstructionsStep("3️⃣", "افتح ملف الكود الموجود بالاسم 'google_apps_script.js' داخل مجلد assets في كود التطبيق، وانسخه والصقه بالكامل.")
                    InstructionsStep("4️⃣", "اضغط حفظ ثم انقر زر 'نشر جديد' (New deployment). اختر من الترس الجانبي 'تطبيق ويب' (Web App).")
                    InstructionsStep("5️⃣", "اختر الصلاحيات كالتالي: المنفذ هو بريدك الإلكتروني، ومن له حق الوصول هو 'أي شخص' (Anyone).")
                    InstructionsStep("6️⃣", "اضغط Deploy وامنح الصلاحية لحسابك، ثم انسخ رابط تطبيق الويب الناتج والصقه هنا في الشريط الأعلى!")
                }
            }
        }

        // جزء إعادة الضبط والمحاكاة لتعبئة البيانات تلقائياً للتسهيل السريع للاختبارات
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F1)),
                border = BorderStroke(1.dp, Color(0xFFFFCDD2))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("منطقة الصيانة وإعادة الضبط الكلي", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Red)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("تسمح لك هذه المنطقة بتهيئة بيانات أولية واختبارية عشوائية للمنزل أو مسح كامل التخزين وإعادة التصفير.", fontSize = 11.sp, color = Color.DarkGray)

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // زر تصفير كامل
                        Button(
                            onClick = { showResetDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إعادة ضبط وصفر التخزين 🧹", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("تأكيد إعادة الضبط الكلي للمنزل والجدول 🧹") },
            text = { Text("سيؤدي هذا لحذف كل الطلبات والتعليقات والملامح محلياً ومن جدول بياناتك على السيرفر كذلك. هل أنت متأكد؟") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllDataAndReset {
                            showResetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("نعم، صفر الكل", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("تراجع")
                }
            }
        )
    }
}

@Composable
fun InstructionsStep(num: String, desc: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(num, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(desc, fontSize = 12.sp, color = Color.DarkGray)
    }
}
