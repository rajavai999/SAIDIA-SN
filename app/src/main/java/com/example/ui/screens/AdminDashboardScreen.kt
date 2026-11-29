package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.NotificationItem
import com.example.data.model.UiState
import com.example.ui.components.SnAnimatedBadge
import com.example.ui.components.SnAnimatedCounterText
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.SnFeedbackBanner
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.AdminDeepSlate
import com.example.ui.theme.AdminIndigoAccent
import com.example.ui.theme.AdminMidnightNavy
import com.example.ui.theme.AdminOutlineLight
import com.example.ui.theme.AdminTealAccent
import com.example.ui.theme.Charcoal
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldAction
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VibrantOrange
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.AdminDashboardStats
import com.example.ui.viewmodel.AdminViewModel

private enum class AdminSectionTab(val labelBn: String) {
    OVERVIEW("ড্যাশবোর্ড"),
    PRODUCTS("পণ্য"),
    CATEGORIES("ক্যাটাগরি"),
    ORDERS("অর্ডার"),
    REPORTS("রিপোর্ট"),
    USERS("কাস্টমার"),
    SETTINGS("সেটিংস ও প্রোফাইল")
}

@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    isNormalUserSignedIn: Boolean,
    onReturnToApp: () -> Unit,
    onAdminLoggedOut: () -> Unit
) {
    BackHandler { onReturnToApp() }

    val reducedMotion = rememberReducedMotionEnabled()
    val sessionState by adminViewModel.sessionState.collectAsStateWithLifecycle()
    val settingsState by adminViewModel.adminSettings.collectAsStateWithLifecycle()
    val liveSellerAdmin by adminViewModel.currentSellerAdmin.collectAsStateWithLifecycle()
    val storeConfig by adminViewModel.storeConfig.collectAsStateWithLifecycle()
    val stats by adminViewModel.dashboardStats.collectAsStateWithLifecycle()
    val usersState by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val ordersState by adminViewModel.allOrders.collectAsStateWithLifecycle()
    val categoriesState by adminViewModel.allCategories.collectAsStateWithLifecycle()
    val productsState by adminViewModel.allProducts.collectAsStateWithLifecycle()
    val notificationsState by adminViewModel.adminNotifications.collectAsStateWithLifecycle()
    val inventoryLogsState by adminViewModel.inventoryLogs.collectAsStateWithLifecycle()
    val activityLogsState by adminViewModel.activityLogs.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data ?: sessionState.verifiedAdminSettings
    val activeSellerAdmin = liveSellerAdmin ?: sessionState.authenticatedSellerAdmin
    val headerAdminName = activeSellerAdmin?.adminName?.takeIf { it.isNotBlank() }
        ?: settings?.displayName?.takeIf { it.isNotBlank() }
        ?: "SAIDIA SN ADMIN"
    val headerRole = activeSellerAdmin?.role?.takeIf { it.isNotBlank() }
        ?: settings?.role?.takeIf { it.isNotBlank() }
        ?: "SELLER_ADMIN"

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val inventoryLogs = (inventoryLogsState as? UiState.Success)?.data ?: emptyList()
    val activityLogs = (activityLogsState as? UiState.Success)?.data ?: emptyList()

    var selectedSection by rememberSaveable { mutableStateOf(AdminSectionTab.OVERVIEW) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    val pulseAlpha = if (reducedMotion) {
        1f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "admin_live_dot")
        infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000),
                repeatMode = RepeatMode.Reverse
            ),
            label = "live_alpha"
        ).value
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Midnight Navy Executive Admin Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(AdminMidnightNavy, AdminDeepSlate, AdminIndigoAccent.copy(alpha = 0.85f))
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onReturnToApp,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "অ্যাপে ফিরুন", tint = PureWhite)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(VibrantOrange)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = headerAdminName,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = if (headerRole == "MAIN_ADMIN") VibrantOrange.copy(alpha = 0.22f) else AdminTealAccent.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (headerRole == "MAIN_ADMIN") "MAIN ADMIN" else "SELLER ADMIN",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (headerRole == "MAIN_ADMIN") SoftOrangeContainer else PureWhite,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "রিয়েলটাইম ম্যানেজমেন্ট",
                            fontSize = 11.sp,
                            color = PureWhite.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = { showNotificationsDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_notifications_button")
                ) {
                    BadgedBox(badge = { SnAnimatedBadge(count = stats.unreadNotifications) }) {
                        Icon(Icons.Default.Notifications, contentDescription = "অ্যাডমিন নোটিফিকেশন", tint = PureWhite)
                    }
                }
                IconButton(
                    onClick = { adminViewModel.logoutAdmin(onAdminLoggedOut) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "অ্যাডমিন লগআউট", tint = PureWhite)
                }
            }
        }

        // Scrollable Section Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            items(AdminSectionTab.entries) { tab ->
                FilterChip(
                    selected = selectedSection == tab,
                    onClick = { selectedSection = tab },
                    label = { Text(tab.labelBn, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AdminMidnightNavy,
                        selectedLabelColor = PureWhite
                    ),
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }
        HorizontalDivider(color = AdminOutlineLight)

        SnFeedbackBanner(
            message = sessionState.errorMessage ?: sessionState.statusMessage,
            isError = sessionState.errorMessage != null,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        AnimatedContent(
            targetState = selectedSection,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                } else {
                    (fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 18 }) togetherWith fadeOut(tween(150))
                }
            },
            label = "admin_section_transition",
            modifier = Modifier.weight(1f)
        ) { section ->
            when (section) {
                AdminSectionTab.OVERVIEW -> AdminOverviewTab(
                    stats = stats,
                    isNormalUserSignedIn = isNormalUserSignedIn,
                    isLoading = sessionState.isLoading,
                    isGoogleVerified = sessionState.isSecondaryGoogleVerified,
                    reducedMotion = reducedMotion,
                    onSeedCatalog = { adminViewModel.seedStarterCatalog() },
                    onNavigateTab = { selectedSection = it }
                )

                AdminSectionTab.PRODUCTS -> AdminProductsTab(
                    products = products,
                    categories = categories,
                    isLoading = sessionState.isLoading,
                    onSaveProduct = adminViewModel::saveProduct,
                    onAdjustStock = adminViewModel::adjustProductStock,
                    onTogglePublish = adminViewModel::toggleProductPublish,
                    onDeleteProduct = adminViewModel::deleteProduct,
                    onReportError = { adminViewModel.setError(it) }
                )

                AdminSectionTab.CATEGORIES -> AdminCategoriesTab(
                    categories = categories,
                    products = products,
                    isLoading = sessionState.isLoading,
                    onSaveCategory = adminViewModel::saveCategory,
                    onTogglePublish = adminViewModel::toggleCategoryPublish,
                    onDeleteCategory = adminViewModel::deleteCategory,
                    onReportError = { adminViewModel.setError(it) }
                )

                AdminSectionTab.ORDERS -> AdminOrdersTab(
                    orders = orders,
                    onUpdateOrderStatus = adminViewModel::updateOrderStatus,
                    onVerifyPayment = adminViewModel::verifyOrderPayment
                )

                AdminSectionTab.REPORTS -> AdminReportsTab(
                    stats = stats,
                    orders = orders,
                    products = products,
                    inventoryLogs = inventoryLogs
                )

                AdminSectionTab.USERS -> AdminUsersTab(
                    users = users,
                    orders = orders,
                    onToggleSuspension = adminViewModel::toggleUserSuspension
                )

                AdminSectionTab.SETTINGS -> AdminSettingsAndProfileTab(
                    storeConfig = storeConfig,
                    adminSettings = settings,
                    sellerAdmin = activeSellerAdmin,
                    activityLogs = activityLogs,
                    isLoading = sessionState.isLoading,
                    onSaveStoreConfig = adminViewModel::saveStoreConfig,
                    onUpdateDisplayName = adminViewModel::updateDisplayName,
                    onUpdateProfileImage = adminViewModel::updateProfileImage,
                    onChangeAdminPassword = adminViewModel::changeAdminPassword,
                    onAdminLogout = { adminViewModel.logoutAdmin(onAdminLoggedOut) },
                    onReportError = { adminViewModel.setError(it) }
                )
            }
        }
    }

    if (showNotificationsDialog) {
        AdminNotificationsDialog(
            notifications = notifications,
            onMarkRead = adminViewModel::markNotificationRead,
            onDismiss = { showNotificationsDialog = false }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    stats: AdminDashboardStats,
    isNormalUserSignedIn: Boolean,
    isLoading: Boolean,
    isGoogleVerified: Boolean,
    reducedMotion: Boolean,
    onSeedCatalog: () -> Unit,
    onNavigateTab: (AdminSectionTab) -> Unit
) {
    var visibleCards by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { visibleCards = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isNormalUserSignedIn) {
            Surface(
                color = SuccessGreen.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "সাধারণ ইউজার সেশন আলাদাভাবে সক্রিয় আছে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = Charcoal
                    )
                }
            }
        }

        // All 13 Real-time Database-Backed Animated Stat Cards
        val metrics = remember(stats) {
            listOf(
                Triple("মোট পণ্য", stats.totalProducts, VibrantOrange) to Pair("", ""),
                Triple("মোট অর্ডার", stats.totalOrders, AdminIndigoAccent) to Pair("", ""),
                Triple("মোট কাস্টমার", stats.totalUsers, VibrantOrange) to Pair("", ""),
                Triple("মোট বিক্রয়", stats.totalSalesBdt.toInt(), SuccessGreen) to Pair("৳", ""),
                Triple("বিক্রিত আইটেম", stats.totalSoldItems.toInt(), AdminTealAccent) to Pair("", " টি"),
                Triple("উপলব্ধ স্টক", stats.totalAvailableStock.toInt(), SuccessGreen) to Pair("", " টি"),
                Triple("রিজার্ভড স্টক", stats.totalReservedStock.toInt(), WarningAmber) to Pair("", " টি"),
                Triple("স্টক শেষ পণ্য", stats.outOfStockProducts, ErrorRed) to Pair("", " টি"),
                Triple("পেন্ডিং অর্ডার", stats.pendingOrders, WarningAmber) to Pair("", ""),
                Triple("কনফার্মড অর্ডার", stats.confirmedOrders, AdminTealAccent) to Pair("", ""),
                Triple("প্রসেসিং অর্ডার", stats.processingOrders + stats.shippedOrders, VibrantOrange) to Pair("", ""),
                Triple("ডেলিভার্ড অর্ডার", stats.deliveredOrders, SuccessGreen) to Pair("", ""),
                Triple("বাতিল অর্ডার", stats.cancelledOrders, ErrorRed) to Pair("", "")
            )
        }

        val rows = metrics.chunked(2)
        rows.forEachIndexed { rowIdx, pair ->
            AnimatedVisibility(
                visible = visibleCards,
                enter = if (reducedMotion) fadeIn(tween(1))
                else fadeIn(tween(260, delayMillis = (rowIdx * 45).coerceAtMost(240))) +
                    slideInVertically(tween(280, delayMillis = (rowIdx * 45).coerceAtMost(240))) { 22 }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (triple, fix) ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, AdminOutlineLight.copy(alpha = 0.7f)),
                            elevation = CardDefaults.cardElevation(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(triple.third)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(triple.first, style = MaterialTheme.typography.bodySmall, color = MutedGray)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                SnAnimatedCounterText(
                                    targetValue = triple.second,
                                    prefix = fix.first,
                                    suffix = fix.second,
                                    color = triple.third,
                                    fontSize = 22
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (stats.lowStockProducts > 0 || stats.outOfStockProducts > 0) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.14f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateTab(AdminSectionTab.PRODUCTS) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("⚠️ ইনভেন্টরি সতর্কতা", fontWeight = FontWeight.Bold, color = WarningAmber)
                    Text(
                        text = "${stats.lowStockProducts} টি লো-স্টক এবং ${stats.outOfStockProducts} টি স্টক শেষ পণ্য আছে। দেখতে ট্যাপ করুন।",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, AdminOutlineLight.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("স্টোরফ্রন্ট ক্যাটালগ ও কনফিগারেশন", fontWeight = FontWeight.Bold, color = AdminMidnightNavy)
                Text(
                    text = "নতুন স্টার্টার ক্যাটাগরি, পণ্য ও ডেলিভারি/পেমেন্ট সেটিংস Firestore-এ সিড বা মাইগ্রেট করুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
                SnBouncyButton(
                    onClick = onSeedCatalog,
                    enabled = !isLoading && isGoogleVerified,
                    containerColor = EmeraldAction,
                    modifier = Modifier.fillMaxWidth().testTag("admin_seed_catalog_button")
                ) {
                    Icon(Icons.Default.AddBusiness, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("স্টার্টার ক্যাটালগ ও সেটিংস যোগ করুন")
                }
            }
        }
    }
}

@Composable
private fun AdminNotificationsDialog(
    notifications: List<NotificationItem>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("অ্যাডমিন নোটিফিকেশন (${notifications.count { !it.read }} অপঠিত)", fontWeight = FontWeight.Bold) },
        text = {
            if (notifications.isEmpty()) {
                Text("কোনো নোটিফিকেশন নেই।", color = MutedGray)
            } else {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications.take(30), key = { it.id }) { notif ->
                        Surface(
                            color = if (notif.read) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) else SoftOrangeContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!notif.read) onMarkRead(notif.id) }
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(notif.titleBn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(notif.bodyBn, fontSize = 12.sp, color = MutedGray)
                                }
                                if (!notif.read) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(VibrantOrange)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
        }
    )
}
