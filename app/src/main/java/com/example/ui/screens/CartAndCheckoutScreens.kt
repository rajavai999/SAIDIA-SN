package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ValidationUtils
import com.example.data.model.CartItem
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.StoreConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.SnEmptyState
import com.example.ui.components.SnFeedbackBanner
import com.example.ui.components.SnProductImage
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldAction
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VibrantOrange
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun CartTabContent(
    cartState: UiState<List<CartItem>>,
    productsState: UiState<List<Product>>,
    storeConfig: StoreConfig,
    userProfile: UserProfile?,
    onUpdateQuantity: (String, Long, Long?) -> Unit,
    onToggleSelected: (String, Boolean) -> Unit,
    onRemoveItem: (String) -> Unit,
    onProceedToCheckout: (List<CartItem>) -> Unit,
    onBrowseHome: () -> Unit
) {
    val liveProducts = (productsState as? UiState.Success)?.data ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "শপিং কার্ট",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        when (cartState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VibrantOrange)
            }
            is UiState.Error -> SnEmptyState("কার্ট লোড ব্যর্থ", cartState.message)
            is UiState.Success -> {
                if (cartState.data.isEmpty()) {
                    SnEmptyState(
                        title = "আপনার কার্ট খালি",
                        subtitle = "পণ্য কার্টে যোগ করে সহজেই অর্ডার করুন।",
                        actionLabel = "পণ্য দেখুন",
                        onAction = onBrowseHome
                    )
                } else {
                    val selectedItems = cartState.data.filter { it.selected }
                    val stockIssues = selectedItems.filter { item ->
                        val p = liveProducts.firstOrNull { it.id == item.productId }
                        p == null || !p.active || p.effectiveAvailableStock() < item.quantity
                    }
                    val subtotal = selectedItems.sumOf { item ->
                        val livePrice = liveProducts.firstOrNull { it.id == item.productId }?.priceBdt ?: item.priceBdt
                        livePrice * item.quantity
                    }
                    val estDelivery = if (selectedItems.isEmpty()) 0.0 else {
                        ValidationUtils.computeDeliveryCharge(
                            district = userProfile?.defaultDistrict ?: "ঢাকা",
                            insideDhakaCharge = storeConfig.insideDhakaCharge,
                            outsideDhakaCharge = storeConfig.outsideDhakaCharge,
                            customDeliveryCharge = storeConfig.customDeliveryCharge
                        )
                    }
                    val grandTotal = subtotal + estDelivery

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(cartState.data, key = { it.productId }) { item ->
                            val liveProd = liveProducts.firstOrNull { it.id == item.productId }
                            val avail = liveProd?.effectiveAvailableStock() ?: 0L
                            val unitPrice = liveProd?.priceBdt ?: item.priceBdt
                            val itemSubtotal = unitPrice * item.quantity
                            val exceedsStock = liveProd == null || avail < item.quantity

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = item.selected,
                                        onCheckedChange = { onToggleSelected(item.productId, it) },
                                        colors = CheckboxDefaults.colors(checkedColor = VibrantOrange)
                                    )
                                    SnProductImage(
                                        imageSource = liveProd?.primaryImage() ?: item.imageUrl,
                                        contentDescription = item.titleBn,
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = liveProd?.titleBn ?: item.titleBn,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "৳${unitPrice.toInt()} × ${item.quantity} = ৳${itemSubtotal.toInt()}",
                                            color = VibrantOrange,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        if (exceedsStock) {
                                            Text(
                                                text = if (avail <= 0L) "স্টক শেষ" else "সর্বোচ্চ স্টক: $avail টি",
                                                color = ErrorRed,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        IconButton(
                                            onClick = { onRemoveItem(item.productId) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "মুছুন",
                                                tint = ErrorRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onUpdateQuantity(item.productId, item.quantity - 1L, avail) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "কমান", modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = item.quantity.toString(),
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(
                                                onClick = { onUpdateQuantity(item.productId, item.quantity + 1L, avail) },
                                                enabled = item.quantity < avail,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "বাড়ান", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PriceLine("সাবটোটাল (${selectedItems.size} আইটেম)", "৳${subtotal.toInt()}")
                            PriceLine("ডেলিভারি চার্জ (আনুমানিক)", "৳${estDelivery.toInt()}")
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("মোট মূল্য", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                                    Text(
                                        text = "৳${grandTotal.toInt()}",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = VibrantOrange
                                    )
                                }
                                SnBouncyButton(
                                    onClick = { onProceedToCheckout(selectedItems) },
                                    enabled = selectedItems.isNotEmpty() && stockIssues.isEmpty() && userProfile?.suspended != true,
                                    modifier = Modifier.testTag("checkout_button")
                                ) {
                                    Text(
                                        text = when {
                                            userProfile?.suspended == true -> "অ্যাকাউন্ট স্থগিত"
                                            stockIssues.isNotEmpty() -> "স্টক সমন্বয় করুন"
                                            else -> "চেকআউট করুন"
                                        },
                                        fontWeight = FontWeight.Bold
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
fun CheckoutScreen(
    itemsToOrder: List<CartItem>,
    removeFromCart: Boolean,
    storeConfig: StoreConfig,
    userProfile: UserProfile?,
    isPlacingOrder: Boolean,
    confirmedOrderId: String?,
    actionError: String?,
    onPlaceOrder: (
        orderId: String,
        items: List<CartItem>,
        removeFromCart: Boolean,
        customerName: String,
        phone: String,
        district: String,
        thana: String,
        fullAddress: String,
        paymentMethod: String,
        transactionId: String
    ) -> Unit,
    onOrderConfirmedDone: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(enabled = !isPlacingOrder) { onBack() }

    val defaultFullName = remember(userProfile) {
        listOf(userProfile?.firstName.orEmpty(), userProfile?.lastName.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" ")
    }

    // 5 Compulsory Fields in EXACT required order
    var customerName by rememberSaveable { mutableStateOf(defaultFullName) }
    var mobileNumber by rememberSaveable { mutableStateOf(userProfile?.phone.orEmpty()) }
    var district by rememberSaveable { mutableStateOf(userProfile?.defaultDistrict.orEmpty()) }
    var thana by rememberSaveable { mutableStateOf(userProfile?.defaultThana.orEmpty()) }
    var fullAddress by rememberSaveable { mutableStateOf(userProfile?.defaultAddress.orEmpty()) }

    var paymentMethod by rememberSaveable { mutableStateOf(PaymentMethod.COD.code) }
    var transactionId by rememberSaveable { mutableStateOf("") }
    var validationErrors by remember { mutableStateOf(com.example.core.CheckoutValidationResult(true)) }

    // Stable order ID for this checkout session prevents duplicate orders on retries
    val stableOrderId = rememberSaveable {
        "ORD_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5).uppercase()}"
    }

    val subtotal = remember(itemsToOrder) { itemsToOrder.sumOf { it.priceBdt * it.quantity } }
    val deliveryCharge = remember(district, storeConfig) {
        ValidationUtils.computeDeliveryCharge(
            district = district.ifBlank { "অন্যান্য" },
            insideDhakaCharge = storeConfig.insideDhakaCharge,
            outsideDhakaCharge = storeConfig.outsideDhakaCharge,
            customDeliveryCharge = storeConfig.customDeliveryCharge
        )
    }
    val totalAmount = subtotal + deliveryCharge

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
            IconButton(
                onClick = onBack,
                enabled = !isPlacingOrder,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পিছনে", tint = PureWhite)
            }
            Text(
                text = "অর্ডার চেকআউট",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PureWhite
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SnFeedbackBanner(message = actionError, isError = true)

                // Compulsory Delivery Form (Exact 5-field order)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "ডেলিভারির তথ্য (সবগুলো ঘর পূরণীয়)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        // 1. আপনার নাম
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("১. আপনার নাম *") },
                            placeholder = { Text("আপনার পূর্ণ নাম লিখুন") },
                            isError = validationErrors.customerNameError != null,
                            supportingText = validationErrors.customerNameError?.let { err -> { Text(err) } },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input")
                        )

                        // 2. মোবাইল নাম্বার
                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { mobileNumber = it },
                            label = { Text("২. মোবাইল নাম্বার *") },
                            placeholder = { Text("017XXXXXXXX") },
                            isError = validationErrors.phoneError != null,
                            supportingText = validationErrors.phoneError?.let { err -> { Text(err) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_phone_input")
                        )

                        // 3. জেলা
                        OutlinedTextField(
                            value = district,
                            onValueChange = { district = it },
                            label = { Text("৩. জেলা *") },
                            placeholder = { Text("যেমন: ঢাকা / চট্টগ্রাম / রাজশাহী") },
                            isError = validationErrors.districtError != null,
                            supportingText = validationErrors.districtError?.let { err -> { Text(err) } },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_district_input")
                        )

                        // 4. থানা
                        OutlinedTextField(
                            value = thana,
                            onValueChange = { thana = it },
                            label = { Text("৪. থানা / উপজেলা *") },
                            placeholder = { Text("যেমন: ধানমন্ডি / মিরপুর") },
                            isError = validationErrors.thanaError != null,
                            supportingText = validationErrors.thanaError?.let { err -> { Text(err) } },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_thana_input")
                        )

                        // 5. সম্পূর্ণ ঠিকানা
                        OutlinedTextField(
                            value = fullAddress,
                            onValueChange = { fullAddress = it },
                            label = { Text("৫. সম্পূর্ণ ঠিকানা *") },
                            placeholder = { Text("বাড়ি নং, রোড নং, ফ্ল্যাট/এলাকা") },
                            isError = validationErrors.fullAddressError != null,
                            supportingText = validationErrors.fullAddressError?.let { err -> { Text(err) } },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_address_input")
                        )
                    }
                }

                // Payment Method Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "পেমেন্ট পদ্ধতি নির্বাচন করুন",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        PaymentMethod.entries.forEach { method ->
                            val selected = paymentMethod == method.code
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) VibrantOrange else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { paymentMethod = method.code }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { paymentMethod = method.code },
                                    colors = RadioButtonDefaults.colors(selectedColor = VibrantOrange)
                                )
                                Text(method.labelBn, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (paymentMethod == PaymentMethod.BKASH.code || paymentMethod == PaymentMethod.NAGAD.code) {
                            val number = if (paymentMethod == PaymentMethod.BKASH.code) {
                                storeConfig.bkashNumber
                            } else {
                                storeConfig.nagadNumber
                            }
                            Surface(
                                color = SoftOrangeContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${if (paymentMethod == "BKASH") "bKash" else "Nagad"} নাম্বার: $number",
                                        fontWeight = FontWeight.Bold,
                                        color = VibrantOrange
                                    )
                                    Text(
                                        text = storeConfig.paymentInstructions,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = transactionId,
                                onValueChange = { transactionId = it },
                                label = { Text("Transaction ID (TxID) *") },
                                placeholder = { Text("যেমন: 9GH76KLP2M") },
                                isError = validationErrors.transactionIdError != null,
                                supportingText = validationErrors.transactionIdError?.let { err -> { Text(err) } },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_txid_input")
                            )
                        }
                    }
                }

                // Order Summary Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "অর্ডার সারাংশ (${itemsToOrder.size} টি পণ্য)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        itemsToOrder.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.titleBn} × ${item.quantity}",
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "৳${(item.priceBdt * item.quantity).toInt()}",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        HorizontalDivider()
                        PriceLine("সাবটোটাল", "৳${subtotal.toInt()}")
                        PriceLine(
                            label = if (ValidationUtils.isInsideDhaka(district)) {
                                "ডেলিভারি চার্জ (ঢাকার ভেতরে)"
                            } else {
                                "ডেলিভারি চার্জ (ঢাকার বাইরে)"
                            },
                            value = "৳${deliveryCharge.toInt()}"
                        )
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("সর্বমোট পরিশোধযোগ্য", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                text = "৳${totalAmount.toInt()}",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = VibrantOrange
                            )
                        }
                    }
                }

                SnBouncyButton(
                    onClick = {
                        val check = ValidationUtils.validateCheckout(
                            customerName = customerName,
                            phone = mobileNumber,
                            district = district,
                            thana = thana,
                            fullAddress = fullAddress,
                            paymentMethod = paymentMethod,
                            transactionId = transactionId
                        )
                        validationErrors = check
                        if (check.isValid) {
                            onPlaceOrder(
                                stableOrderId,
                                itemsToOrder,
                                removeFromCart,
                                customerName,
                                mobileNumber,
                                district,
                                thana,
                                fullAddress,
                                paymentMethod,
                                transactionId
                            )
                        }
                    },
                    enabled = !isPlacingOrder && itemsToOrder.isNotEmpty(),
                    containerColor = EmeraldAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("confirm_order_button")
                ) {
                    if (isPlacingOrder) {
                        CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Text("🛒 অর্ডার কনফার্ম করুন", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (confirmedOrderId != null) {
        AlertDialog(
            onDismissRequest = { onOrderConfirmedDone(confirmedOrderId) },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(44.dp)) },
            title = { Text("অর্ডারটি সফলভাবে কনফার্ম হয়েছে!", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("আপনার অর্ডার আইডি: #$confirmedOrderId")
                    Text("বর্তমান অবস্থা: অপেক্ষমান (PENDING)")
                    Text("SAIDIA SN-এ কেনাকাটার জন্য ধন্যবাদ।")
                }
            },
            confirmButton = {
                SnBouncyButton(onClick = { onOrderConfirmedDone(confirmedOrderId) }) {
                    Text("অর্ডার ট্র্যাক করুন")
                }
            }
        )
    }
}

@Composable
fun OrderTrackingScreen(
    order: Order,
    onCancelOrder: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val statusObj = OrderStatus.fromCode(order.status)
    val payStatus = PaymentStatus.fromCode(order.paymentStatus)
    val steps = listOf(
        OrderStatus.PENDING,
        OrderStatus.CONFIRMED,
        OrderStatus.PROCESSING,
        OrderStatus.SHIPPED,
        OrderStatus.DELIVERED
    )
    val currentStepIndex = steps.indexOf(statusObj)
    val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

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
            Column {
                Text("অর্ডার ট্র্যাকিং", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("#${order.id}", color = PureWhite.copy(alpha = 0.85f), fontSize = 11.sp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("অর্ডার অবস্থা", fontWeight = FontWeight.Bold)
                        Surface(
                            color = if (statusObj == OrderStatus.CANCELLED) ErrorRed.copy(alpha = 0.14f) else SoftOrangeContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = statusObj.labelBn,
                                color = if (statusObj == OrderStatus.CANCELLED) ErrorRed else VibrantOrange,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (statusObj == OrderStatus.CANCELLED) {
                        Text("এই অর্ডারটি বাতিল করা হয়েছে এবং পণ্যের স্টক পুনরুদ্ধার হয়েছে।", color = ErrorRed)
                    } else {
                        steps.forEachIndexed { idx, step ->
                            val reached = currentStepIndex >= idx
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (reached) SuccessGreen else MutedGray.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.LocalShipping,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = step.labelBn,
                                    fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                                    color = if (reached) MaterialTheme.colorScheme.onSurface else MutedGray
                                )
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ডেলিভারি ও পেমেন্ট বিবরণ", fontWeight = FontWeight.Bold)
                    PriceLine("নাম", order.customerName)
                    PriceLine("মোবাইল", order.phone)
                    PriceLine("ঠিকানা", "${order.fullAddress}, ${order.thana}, ${order.district}")
                    PriceLine("পেমেন্ট মাধ্যম", PaymentMethod.fromCode(order.paymentMethod).labelBn)
                    if (order.paymentTransactionId.isNotBlank()) {
                        PriceLine("TxID", order.paymentTransactionId)
                    }
                    PriceLine("পেমেন্ট অবস্থা", payStatus.labelBn)
                    HorizontalDivider()
                    order.items.forEach { line ->
                        PriceLine("${line.titleBn} × ${line.quantity}", "৳${(line.priceBdt * line.quantity).toInt()}")
                    }
                    HorizontalDivider()
                    PriceLine("সাবটোটাল", "৳${order.subtotal.toInt()}")
                    PriceLine("ডেলিভারি চার্জ", "৳${order.deliveryCharge.toInt()}")
                    PriceLine("মোট", "৳${order.totalBdt.toInt()}")
                }
            }

            if (order.statusHistory.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("টাইমলাইন ইতিহাস", fontWeight = FontWeight.Bold)
                        order.statusHistory.reversed().forEach { step ->
                            val timeStr = if (step.timestampMillis > 0L) fmt.format(Date(step.timestampMillis)) else ""
                            Column {
                                Text(
                                    text = "${OrderStatus.fromCode(step.status).labelBn} — ${step.note}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                if (timeStr.isNotBlank()) {
                                    Text(timeStr, style = MaterialTheme.typography.labelSmall, color = MutedGray)
                                }
                            }
                        }
                    }
                }
            }

            if (statusObj == OrderStatus.PENDING) {
                OutlinedButton(
                    onClick = { onCancelOrder(order.id) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("অর্ডার বাতিল করুন", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PriceLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MutedGray, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
