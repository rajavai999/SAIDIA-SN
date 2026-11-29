package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ImageUtils
import com.example.data.model.AdminActivityLog
import com.example.data.model.AdminSettings
import com.example.data.model.InventoryLog
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.SellerAdminProfile
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.ui.components.SnAvatarImage
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.SnEmptyState
import com.example.ui.components.SnProductImage
import com.example.ui.theme.AdminIndigoAccent
import com.example.ui.theme.AdminMidnightNavy
import com.example.ui.theme.AdminTealAccent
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AdminOrdersTab(
    orders: List<Order>,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onVerifyPayment: (String, Boolean) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(orders, search, statusFilter) {
        orders.filter { o ->
            val q = search.trim()
            val matchQ = q.isEmpty() ||
                o.id.contains(q, ignoreCase = true) ||
                o.customerName.contains(q, ignoreCase = true) ||
                o.phone.contains(q, ignoreCase = true)
            val matchS = statusFilter == "ALL" || o.status == statusFilter
            matchQ && matchS
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("অর্ডার ম্যানেজমেন্ট (${orders.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Order ID, নাম বা মোবাইল দিয়ে খুঁজুন...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = statusFilter == "ALL",
                    onClick = { statusFilter = "ALL" },
                    label = { Text("সব (${orders.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VibrantOrange, selectedLabelColor = PureWhite)
                )
            }
            items(OrderStatus.entries) { st ->
                val count = orders.count { it.status == st.code }
                FilterChip(
                    selected = statusFilter == st.code,
                    onClick = { statusFilter = st.code },
                    label = { Text("${st.labelBn} ($count)") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VibrantOrange, selectedLabelColor = PureWhite)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            SnEmptyState("কোনো অর্ডার পাওয়া যায়নি", "ফিল্টার পরিবর্তন করে আবার দেখুন।")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered, key = { it.id }) { order ->
                    val statusObj = OrderStatus.fromCode(order.status)
                    val payStatus = PaymentStatus.fromCode(order.paymentStatus)
                    val isFinal = statusObj == OrderStatus.DELIVERED || statusObj == OrderStatus.CANCELLED

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#${order.id.takeLast(10)}", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold)
                                Surface(
                                    color = if (statusObj == OrderStatus.CANCELLED) ErrorRed.copy(alpha = 0.14f) else SoftOrangeContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = statusObj.labelBn,
                                        color = if (statusObj == OrderStatus.CANCELLED) ErrorRed else VibrantOrange,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text("কাস্টমার: ${order.customerName} (${order.phone})", fontWeight = FontWeight.SemiBold)
                            Text("ঠিকানা: ${order.fullAddress}, ${order.thana}, ${order.district}", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                            Text("পণ্য (${order.itemCount} টি): ${order.items.joinToString { "${it.titleBn}×${it.quantity}" }}", style = MaterialTheme.typography.bodySmall)
                            Text("মোট: ৳${order.totalBdt.toInt()} (ডেলিভারি ৳${order.deliveryCharge.toInt()}) • ${PaymentMethod.fromCode(order.paymentMethod).labelBn}", fontWeight = FontWeight.Bold, color = EmeraldAction)

                            if (order.paymentMethod != "COD") {
                                Text(
                                    text = "TxID: ${order.paymentTransactionId} • ${payStatus.labelBn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (payStatus == PaymentStatus.VERIFIED) SuccessGreen else WarningAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (payStatus == PaymentStatus.PENDING_VERIFICATION) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SnBouncyButton(
                                            onClick = { onVerifyPayment(order.id, true) },
                                            containerColor = SuccessGreen,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) { Text("পেমেন্ট ভেরিফাই", fontSize = 12.sp) }
                                        OutlinedButton(onClick = { onVerifyPayment(order.id, false) }) {
                                            Text("ভুল TxID", color = ErrorRed, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            if (!isFinal) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val nextOptions = listOf(
                                        OrderStatus.CONFIRMED,
                                        OrderStatus.PROCESSING,
                                        OrderStatus.SHIPPED,
                                        OrderStatus.DELIVERED,
                                        OrderStatus.CANCELLED
                                    ).filter { it.code != order.status }
                                    items(nextOptions) { next ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { onUpdateOrderStatus(order.id, next) },
                                            label = {
                                                Text(
                                                    text = next.labelBn,
                                                    color = if (next == OrderStatus.CANCELLED) ErrorRed else MaterialTheme.colorScheme.onSurface
                                                )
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
fun AdminReportsTab(
    stats: AdminDashboardStats,
    orders: List<Order>,
    products: List<Product>,
    inventoryLogs: List<InventoryLog>
) {
    var period by remember { mutableStateOf("DAILY") } // DAILY, WEEKLY, MONTHLY

    val chartBuckets = remember(orders, period) {
        buildSalesBuckets(orders, period)
    }
    val bestSellers = remember(products) { products.sortedByDescending { it.soldQuantity }.take(5) }
    val lowOrOut = remember(products) { products.filter { it.availableStock <= 5L }.sortedBy { it.availableStock } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("বিক্রয় ও স্টক রিপোর্ট", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ReportSummaryCard("সম্পন্ন বিক্রয় (Delivered)", "৳${stats.completedSalesBdt.toInt()}", SuccessGreen, Modifier.weight(1f))
            ReportSummaryCard("অপেক্ষমান বিক্রয়", "৳${stats.pendingSalesBdt.toInt()}", WarningAmber, Modifier.weight(1f))
        }

        // Sales Chart Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("বিক্রয় বিশ্লেষণ চার্ট", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("DAILY" to "দৈনিক", "WEEKLY" to "সাপ্তাহিক", "MONTHLY" to "মাসিক").forEach { (k, label) ->
                            FilterChip(
                                selected = period == k,
                                onClick = { period = k },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VibrantOrange, selectedLabelColor = PureWhite)
                            )
                        }
                    }
                }

                val maxVal = (chartBuckets.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val count = chartBuckets.size.coerceAtLeast(1)
                    val slotW = size.width / count
                    val barW = slotW * 0.56f
                    chartBuckets.forEachIndexed { idx, (_, value) ->
                        val ratio = (value / maxVal).toFloat().coerceIn(0.05f, 1f)
                        val barH = size.height * ratio
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = if (value > 0.0) VibrantOrange else SoftOrangeContainer,
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    chartBuckets.forEach { (label, valAmt) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(label, fontSize = 10.sp, color = MutedGray)
                            Text("৳${valAmt.toInt()}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Low / Out of Stock Products
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("লো স্টক ও স্টক শেষ পণ্য (${lowOrOut.size})", fontWeight = FontWeight.Bold)
                if (lowOrOut.isEmpty()) {
                    Text("সব পণ্যে পর্যাপ্ত স্টক আছে।", color = SuccessGreen, fontSize = 13.sp)
                } else {
                    lowOrOut.forEach { p ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.titleBn, modifier = Modifier.weight(1f))
                            Text(
                                text = if (p.availableStock <= 0L) "স্টক শেষ" else "${p.availableStock} টি বাকি",
                                color = if (p.availableStock <= 0L) ErrorRed else WarningAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Best-Selling Products
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("সর্বাধিক বিক্রিত পণ্য", fontWeight = FontWeight.Bold)
                bestSellers.forEach { p ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.titleBn, modifier = Modifier.weight(1f))
                        Text("${p.soldQuantity} টি বিক্রি", color = EmeraldAction, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recent Inventory Logs
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("সাম্প্রতিক ইনভেন্টরি লগ (${inventoryLogs.size})", fontWeight = FontWeight.Bold)
                inventoryLogs.take(15).forEach { log ->
                    Text(
                        text = "${log.productName} • ${log.changeType} (${log.quantityDelta}) • স্টক: ${log.previousAvailable}→${log.newAvailable}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (log.note.isNotBlank()) {
                        Text(log.note, fontSize = 11.sp, color = MutedGray)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun AdminUsersTab(
    users: List<UserProfile>,
    orders: List<Order>,
    onToggleSuspension: (UserProfile, Boolean) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(users, search) {
        val q = search.trim()
        if (q.isEmpty()) users else users.filter {
            it.firstName.contains(q, ignoreCase = true) ||
                it.lastName.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true) ||
                it.phone.contains(q, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("কাস্টমার ম্যানেজমেন্ট (${users.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("নাম, ইমেইল বা ফোন দিয়ে খুঁজুন...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            SnEmptyState("কোনো কাস্টমার পাওয়া যায়নি", "নিবন্ধিত কাস্টমাররা এখানে প্রদর্শিত হবেন।")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.uid }) { user ->
                    val userOrders = orders.count { it.userId == user.uid }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SnAvatarImage(
                                imageSource = user.profileImage,
                                fallbackInitials = "${user.firstName.take(1)}${user.lastName.take(1)}",
                                size = 48.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${user.firstName} ${user.lastName}", fontWeight = FontWeight.Bold)
                                Text(user.email, style = MaterialTheme.typography.bodySmall, color = MutedGray)
                                Text(
                                    text = "মোবাইল: ${user.phone.ifBlank { "-" }} • মোট অর্ডার: $userOrders",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (user.suspended) {
                                    Text("অ্যাকাউন্ট স্থগিত", color = ErrorRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (user.suspended) "স্থগিত" else "সক্রিয়", fontSize = 10.sp, color = MutedGray)
                                Switch(
                                    checked = !user.suspended,
                                    onCheckedChange = { active -> onToggleSuspension(user, !active) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = SuccessGreen)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSettingsAndProfileTab(
    storeConfig: StoreConfig,
    adminSettings: AdminSettings?,
    sellerAdmin: SellerAdminProfile?,
    activityLogs: List<AdminActivityLog>,
    isLoading: Boolean,
    onSaveStoreConfig: (StoreConfig) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onUpdateProfileImage: (String) -> Unit,
    onChangeAdminPassword: (String, String) -> Unit,
    onAdminLogout: () -> Unit,
    onReportError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var storeName by remember(storeConfig) { mutableStateOf(storeConfig.storeName) }
    var storeDesc by remember(storeConfig) { mutableStateOf(storeConfig.storeDescription) }
    var storeContact by remember(storeConfig) { mutableStateOf(storeConfig.storeContact) }
    var insideDhaka by remember(storeConfig) { mutableStateOf(storeConfig.insideDhakaCharge.toInt().toString()) }
    var outsideDhaka by remember(storeConfig) { mutableStateOf(storeConfig.outsideDhakaCharge.toInt().toString()) }
    var customCharge by remember(storeConfig) { mutableStateOf(storeConfig.customDeliveryCharge.toInt().toString()) }
    var bkashNum by remember(storeConfig) { mutableStateOf(storeConfig.bkashNumber) }
    var nagadNum by remember(storeConfig) { mutableStateOf(storeConfig.nagadNumber) }
    var payInstr by remember(storeConfig) { mutableStateOf(storeConfig.paymentInstructions) }
    var promoTitle by remember(storeConfig) { mutableStateOf(storeConfig.promoTitle) }
    var promoSub by remember(storeConfig) { mutableStateOf(storeConfig.promoSubtitle) }
    var promoImg by remember(storeConfig) { mutableStateOf(storeConfig.promoImageUrl) }

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showChangePassDialog by remember { mutableStateOf(false) }

    val adminPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = ImageUtils.uriToCompactDataUri(context, uri)
                if (res.isSuccess) onUpdateProfileImage(res.getOrThrow())
                else onReportError(res.exceptionOrNull()?.localizedMessage ?: "ছবি আপডেট ব্যর্থ")
            }
        }
    }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = ImageUtils.uriToProductDataUri(context, uri)
                if (res.isSuccess) promoImg = res.getOrThrow()
                else onReportError(res.exceptionOrNull()?.localizedMessage ?: "ব্যানার ছবি আপলোড ব্যর্থ")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val resolvedName = sellerAdmin?.adminName?.takeIf { it.isNotBlank() }
            ?: adminSettings?.displayName?.takeIf { it.isNotBlank() }
            ?: "SAIDIA SN Admin"
        val resolvedImage = sellerAdmin?.profileImage?.takeIf { it.isNotBlank() }
            ?: adminSettings?.profileImage
            ?: ""
        val resolvedRole = sellerAdmin?.role?.takeIf { it.isNotBlank() }
            ?: adminSettings?.role?.takeIf { it.isNotBlank() }
            ?: "SELLER_ADMIN"
        val resolvedEmail = sellerAdmin?.email?.takeIf { it.isNotBlank() }
        val resolvedPhone = sellerAdmin?.phone?.takeIf { it.isNotBlank() }
        val initials = resolvedName.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "AD" }

        // Admin Profile Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    SnAvatarImage(
                        imageSource = resolvedImage,
                        fallbackInitials = initials,
                        size = 80.dp
                    )
                    Surface(
                        color = VibrantOrange,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable {
                                adminPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.CameraAlt, null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(resolvedName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AdminMidnightNavy)
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = if (resolvedRole == "MAIN_ADMIN") AdminIndigoAccent.copy(alpha = 0.12f) else AdminTealAccent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (resolvedRole == "MAIN_ADMIN") "প্রধান অ্যাডমিন • MAIN_ADMIN" else "সেলার অ্যাডমিন • SELLER_ADMIN",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (resolvedRole == "MAIN_ADMIN") AdminIndigoAccent else AdminTealAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (resolvedEmail != null || resolvedPhone != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = listOfNotNull(resolvedEmail, resolvedPhone).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showEditNameDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("নাম এডিট", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { showChangePassDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Lock, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("পাসওয়ার্ড", fontSize = 12.sp)
                    }
                }
            }
        }

        // Store, Delivery, Payment & Promo Banner Settings
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("স্টোর, ডেলিভারি চার্জ ও পেমেন্ট সেটিংস", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text("দোকানের নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = storeDesc, onValueChange = { storeDesc = it }, label = { Text("দোকানের ট্যাগলাইন / বিবরণ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = storeContact, onValueChange = { storeContact = it }, label = { Text("যোগাযোগের নাম্বার") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = insideDhaka,
                        onValueChange = { insideDhaka = it },
                        label = { Text("ঢাকার ভেতরে ৳") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = outsideDhaka,
                        onValueChange = { outsideDhaka = it },
                        label = { Text("ঢাকার বাইরে ৳") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = customCharge,
                    onValueChange = { customCharge = it },
                    label = { Text("কাস্টম ডেলিভারি চার্জ ৳ (০ দিলে ঢাকা/বাইরে প্রযোজ্য হবে)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bkashNum, onValueChange = { bkashNum = it }, label = { Text("bKash নাম্বার") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = nagadNum, onValueChange = { nagadNum = it }, label = { Text("Nagad নাম্বার") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = payInstr, onValueChange = { payInstr = it }, label = { Text("পেমেন্ট নির্দেশনা") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("হোম প্রোমোশনাল ব্যানার", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = promoTitle, onValueChange = { promoTitle = it }, label = { Text("ব্যানার শিরোনাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = promoSub, onValueChange = { promoSub = it }, label = { Text("ব্যানার সাবটাইটেল") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (promoImg.isNotBlank()) {
                        SnProductImage(
                            imageSource = promoImg,
                            contentDescription = "ব্যানার",
                            modifier = Modifier.size(64.dp, 44.dp).clip(RoundedCornerShape(8.dp))
                        )
                    }
                    OutlinedButton(
                        onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) { Text("ব্যানার ছবি পরিবর্তন") }
                }

                SnBouncyButton(
                    onClick = {
                        onSaveStoreConfig(
                            storeConfig.copy(
                                storeName = storeName,
                                storeDescription = storeDesc,
                                storeContact = storeContact,
                                insideDhakaCharge = insideDhaka.toDoubleOrNull() ?: 60.0,
                                outsideDhakaCharge = outsideDhaka.toDoubleOrNull() ?: 120.0,
                                customDeliveryCharge = customCharge.toDoubleOrNull() ?: 0.0,
                                bkashNumber = bkashNum,
                                nagadNumber = nagadNum,
                                paymentInstructions = payInstr,
                                promoTitle = promoTitle,
                                promoSubtitle = promoSub,
                                promoImageUrl = promoImg
                            )
                        )
                    },
                    enabled = !isLoading,
                    containerColor = EmeraldAction,
                    modifier = Modifier.fillMaxWidth().testTag("save_store_config_button")
                ) { Text("সেটিংস সংরক্ষণ করুন", fontWeight = FontWeight.Bold) }
            }
        }

        // Admin Activity Audit Logs
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("অ্যাডমিন অ্যাক্টিভিটি লগ (${activityLogs.size})", fontWeight = FontWeight.Bold)
                activityLogs.take(15).forEach { log ->
                    Text("${log.action} • ${log.targetType}: ${log.details}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                }
            }
        }

        OutlinedButton(
            onClick = onAdminLogout,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_logout_full_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, null, tint = ErrorRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text("ADMIN LOGOUT (শুধুমাত্র অ্যাডমিন সেশন বন্ধ হবে)", color = ErrorRed, fontWeight = FontWeight.Bold)
        }
    }

    if (showEditNameDialog) {
        val currentName = sellerAdmin?.adminName?.takeIf { it.isNotBlank() }
            ?: adminSettings?.displayName
            ?: ""
        var newName by remember(currentName) { mutableStateOf(currentName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("অ্যাডমিন নাম পরিবর্তন", fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("নতুন নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                SnBouncyButton(onClick = { onUpdateDisplayName(newName); showEditNameDialog = false }) { Text("আপডেট") }
            },
            dismissButton = { TextButton(onClick = { showEditNameDialog = false }) { Text("বাতিল") } }
        )
    }

    if (showChangePassDialog) {
        var curPw by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePassDialog = false },
            title = { Text("অ্যাডমিন পাসওয়ার্ড পরিবর্তন", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = curPw, onValueChange = { curPw = it }, label = { Text("বর্তমান পাসওয়ার্ড") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPw, onValueChange = { newPw = it }, label = { Text("নতুন পাসওয়ার্ড") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                SnBouncyButton(onClick = { onChangeAdminPassword(curPw, newPw); showChangePassDialog = false }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showChangePassDialog = false }) { Text("বাতিল") } }
        )
    }
}

@Composable
private fun ReportSummaryCard(title: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MutedGray)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = color)
        }
    }
}

private fun buildSalesBuckets(orders: List<Order>, period: String): List<Pair<String, Double>> {
    val activeOrders = orders.filter { it.status != OrderStatus.CANCELLED.code }
    val cal = Calendar.getInstance()
    val buckets = LinkedHashMap<String, Double>()
    when (period) {
        "MONTHLY" -> {
            val fmt = SimpleDateFormat("MMM", Locale.getDefault())
            for (i in 4 downTo 0) {
                val c = Calendar.getInstance().apply { add(Calendar.MONTH, -i) }
                buckets[fmt.format(c.time)] = 0.0
            }
            activeOrders.forEach { ord ->
                val d = ord.createdAt?.toDate() ?: return@forEach
                val key = fmt.format(d)
                if (buckets.containsKey(key)) buckets[key] = (buckets[key] ?: 0.0) + ord.totalBdt
            }
        }
        "WEEKLY" -> {
            for (i in 3 downTo 0) {
                val label = "W-${i + 1}"
                buckets[label] = 0.0
            }
            val nowMs = System.currentTimeMillis()
            val weekMs = 7L * 24 * 60 * 60 * 1000
            activeOrders.forEach { ord ->
                val t = ord.createdAt?.toDate()?.time ?: return@forEach
                val diffWeeks = ((nowMs - t) / weekMs).toInt()
                if (diffWeeks in 0..3) {
                    val key = "W-${diffWeeks + 1}"
                    buckets[key] = (buckets[key] ?: 0.0) + ord.totalBdt
                }
            }
        }
        else -> {
            val fmt = SimpleDateFormat("dd/MM", Locale.getDefault())
            for (i in 4 downTo 0) {
                val c = Calendar.getInstance().apply { timeInMillis = cal.timeInMillis; add(Calendar.DAY_OF_YEAR, -i) }
                buckets[fmt.format(c.time)] = 0.0
            }
            activeOrders.forEach { ord ->
                val d = ord.createdAt?.toDate() ?: Date()
                val key = fmt.format(d)
                if (buckets.containsKey(key)) buckets[key] = (buckets[key] ?: 0.0) + ord.totalBdt
            }
        }
    }
    return buckets.entries.map { it.key to it.value }
}
