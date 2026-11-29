package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ImageUtils
import com.example.data.model.NotificationItem
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.SnAvatarImage
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.SnEmptyState
import com.example.ui.components.SnFeedbackBanner
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VibrantOrange
import kotlinx.coroutines.launch

@Composable
fun ProfileTabContent(
    profileState: UiState<UserProfile?>,
    ordersState: UiState<List<Order>>,
    unreadNotificationsCount: Int,
    isUpdating: Boolean,
    onUpdateProfile: (String, String, String, String?, String?, String?, String?) -> Unit,
    onChangePassword: (String, String) -> Unit,
    onOpenOrderTracking: (Order) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenCart: () -> Unit,
    onSignOut: () -> Unit,
    onOpenAdminLogin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = (profileState as? UiState.Success)?.data
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()

    var showEditDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var pickerError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && profile != null) {
            scope.launch {
                val res = ImageUtils.uriToCompactDataUri(context, uri)
                if (res.isSuccess) {
                    pickerError = null
                    onUpdateProfile(
                        profile.firstName.ifBlank { "SAIDIA" },
                        profile.lastName.ifBlank { "User" },
                        profile.phone,
                        res.getOrNull(),
                        null,
                        null,
                        null
                    )
                } else {
                    pickerError = res.exceptionOrNull()?.localizedMessage ?: "ছবি আপলোড করা যায়নি।"
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (pickerError != null) {
                SnFeedbackBanner(message = pickerError, isError = true)
            }
            if (profile?.suspended == true) {
                SnFeedbackBanner(
                    message = "আপনার অ্যাকাউন্টটি সাময়িকভাবে স্থগিত করা হয়েছে। সহায়তার জন্য অ্যাডমিনের সাথে যোগাযোগ করুন।",
                    isError = true
                )
            }

            // Profile Header Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        val initials = "${profile?.firstName?.take(1) ?: "S"}${profile?.lastName?.take(1) ?: "N"}"
                        SnAvatarImage(
                            imageSource = profile?.profileImage ?: "",
                            fallbackInitials = initials,
                            size = 92.dp
                        )
                        Surface(
                            color = VibrantOrange,
                            shape = CircleShape,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("pick_profile_photo_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = "প্রোফাইল ছবি পরিবর্তন করুন",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${profile?.firstName ?: "SAIDIA"} ${profile?.lastName ?: "User"}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Verified,
                            contentDescription = null,
                            tint = if (profile?.emailVerified == true) SuccessGreen else MutedGray,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (profile?.emailVerified == true) "ভেরিফাইড অ্যাকাউন্ট (${profile.role})" else "USER",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (profile?.emailVerified == true) SuccessGreen else MutedGray
                        )
                    }
                }
            }

            // Quick Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenNotifications,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("নোটিফিকেশন ($unreadNotificationsCount)", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenWishlist,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("উইশলিস্ট", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenCart,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("কার্ট", fontSize = 12.sp)
                }
            }

            // Account Information & Delivery Address Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("অ্যাকাউন্ট ও ডেলিভারি তথ্য", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ProfileInfoRow("ফাস্ট নেম", profile?.firstName ?: "-")
                    HorizontalDivider()
                    ProfileInfoRow("লাস্ট নেম", profile?.lastName ?: "-")
                    HorizontalDivider()
                    ProfileInfoRow("ইমেইল", profile?.email ?: "-")
                    HorizontalDivider()
                    ProfileInfoRow("মোবাইল নাম্বার", profile?.phone?.ifBlank { "যোগ করা হয়নি" } ?: "-")
                    HorizontalDivider()
                    val savedAddr = listOf(
                        profile?.defaultAddress.orEmpty(),
                        profile?.defaultThana.orEmpty(),
                        profile?.defaultDistrict.orEmpty()
                    ).filter { it.isNotBlank() }.joinToString(", ")
                    ProfileInfoRow("সংরক্ষিত ঠিকানা", savedAddr.ifBlank { "যোগ করা হয়নি" })
                }
            }

            // Profile Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SnBouncyButton(
                    onClick = { showEditDialog = true },
                    enabled = profile != null && !isUpdating,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_profile_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("তথ্য ও ঠিকানা এডিট")
                }
                OutlinedButton(
                    onClick = { showPasswordDialog = true },
                    enabled = !isUpdating,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("change_password_button")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("পাসওয়ার্ড")
                }
            }

            // Order History with Click-to-Track
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "আমার অর্ডার ইতিহাস (${orders.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (orders.isEmpty()) {
                        Text("এখনও কোনো অর্ডার নেই।", style = MaterialTheme.typography.bodyMedium, color = MutedGray)
                    } else {
                        orders.forEach { order ->
                            val st = OrderStatus.fromCode(order.status)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenOrderTracking(order) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "অর্ডার #${order.id.takeLast(8)} • ৳${order.totalBdt.toInt()}",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${order.itemCount} টি আইটেম • ${st.labelBn}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (st == OrderStatus.CANCELLED) ErrorRed else VibrantOrange
                                    )
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = "ট্র্যাক করুন", tint = MutedGray)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("user_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ErrorRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("লগআউট করুন", color = ErrorRed, fontWeight = FontWeight.Bold)
            }

            // Discreet AD PN Admin entry even while User is signed in
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenAdminLogin)
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("profile_ad_pn_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Admin Portal",
                        tint = MutedGray.copy(alpha = 0.7f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "AD PN",
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        color = MutedGray.copy(alpha = 0.75f),
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        var editFirst by remember { mutableStateOf(profile.firstName) }
        var editLast by remember { mutableStateOf(profile.lastName) }
        var editPhone by remember { mutableStateOf(profile.phone) }
        var editDistrict by remember { mutableStateOf(profile.defaultDistrict) }
        var editThana by remember { mutableStateOf(profile.defaultThana) }
        var editAddress by remember { mutableStateOf(profile.defaultAddress) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("প্রোফাইল ও ঠিকানা আপডেট", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = editFirst, onValueChange = { editFirst = it }, label = { Text("ফাস্ট নেম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editLast, onValueChange = { editLast = it }, label = { Text("লাস্ট নেম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, label = { Text("মোবাইল নাম্বার") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editDistrict, onValueChange = { editDistrict = it }, label = { Text("জেলা") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editThana, onValueChange = { editThana = it }, label = { Text("থানা / উপজেলা") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editAddress, onValueChange = { editAddress = it }, label = { Text("সম্পূর্ণ ঠিকানা") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                SnBouncyButton(
                    onClick = {
                        onUpdateProfile(editFirst, editLast, editPhone, null, editDistrict, editThana, editAddress)
                        showEditDialog = false
                    }
                ) { Text("সংরক্ষণ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showPasswordDialog) {
        var curPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var showCur by remember { mutableStateOf(false) }
        var showNew by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("পাসওয়ার্ড পরিবর্তন", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = curPass,
                        onValueChange = { curPass = it },
                        label = { Text("বর্তমান পাসওয়ার্ড") },
                        visualTransformation = if (showCur) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showCur = !showCur }) {
                                Icon(if (showCur) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("নতুন পাসওয়ার্ড") },
                        visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNew = !showNew }) {
                                Icon(if (showNew) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                SnBouncyButton(
                    onClick = {
                        onChangePassword(curPass, newPass)
                        showPasswordDialog = false
                    }
                ) { Text("পরিবর্তন করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
fun UserNotificationsScreen(
    notificationsState: UiState<List<NotificationItem>>,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VibrantOrange)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পিছনে", tint = PureWhite)
            }
            Text("নোটিফিকেশন সমূহ", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }

        val itemsList = (notificationsState as? UiState.Success)?.data ?: emptyList()
        if (itemsList.isEmpty()) {
            SnEmptyState(
                title = "কোনো নোটিফিকেশন নেই",
                subtitle = "আপনার অর্ডার স্ট্যাটাস ও পেমেন্ট আপডেট এখানে দেখাবে।"
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(itemsList, key = { it.id }) { notif ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (notif.read) MaterialTheme.colorScheme.surface else SoftOrangeContainer.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!notif.read) onMarkRead(notif.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = null,
                                tint = if (notif.read) MutedGray else VibrantOrange,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(notif.titleBn, fontWeight = FontWeight.Bold)
                                Text(notif.bodyBn, style = MaterialTheme.typography.bodySmall, color = MutedGray)
                            }
                            if (!notif.read) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(VibrantOrange)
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
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MutedGray)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
