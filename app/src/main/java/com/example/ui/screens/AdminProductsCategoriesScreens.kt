package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ImageUtils
import com.example.core.ValidationUtils
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.SnEmptyState
import com.example.ui.components.SnProductImage
import com.example.ui.theme.EmeraldAction
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VibrantOrange
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch

@Composable
fun AdminProductsTab(
    products: List<Product>,
    categories: List<Category>,
    isLoading: Boolean,
    onSaveProduct: (
        productId: String?,
        titleBn: String,
        titleEn: String,
        description: String,
        categoryId: String,
        images: List<String>,
        discountPriceBdt: Double,
        originalPriceBdt: Double,
        stockQuantity: Long,
        badgeText: String,
        featured: Boolean,
        newArrival: Boolean,
        active: Boolean
    ) -> Unit,
    onAdjustStock: (String, Long, String) -> Unit,
    onTogglePublish: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onReportError: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, LOW_STOCK, OUT_OF_STOCK, UNPUBLISHED
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductForm by remember { mutableStateOf(false) }
    var stockAdjustProduct by remember { mutableStateOf<Product?>(null) }
    var deleteConfirmProduct by remember { mutableStateOf<Product?>(null) }

    val filtered = remember(products, search, filterMode) {
        products.filter { p ->
            val q = search.trim()
            val matchQ = q.isEmpty() || p.titleBn.contains(q, ignoreCase = true) || p.titleEn.contains(q, ignoreCase = true)
            val matchFilter = when (filterMode) {
                "LOW_STOCK" -> p.availableStock in 1L..5L
                "OUT_OF_STOCK" -> p.availableStock <= 0L
                "UNPUBLISHED" -> !p.active
                else -> true
            }
            matchQ && matchFilter
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("পণ্য ম্যানেজমেন্ট (${products.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            SnBouncyButton(
                onClick = {
                    editingProduct = null
                    showProductForm = true
                },
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("admin_add_product_button")
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("নতুন পণ্য", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("পণ্য খুঁজুন...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val filters = listOf(
                "ALL" to "সব (${products.size})",
                "LOW_STOCK" to "লো স্টক (${products.count { it.availableStock in 1L..5L }})",
                "OUT_OF_STOCK" to "স্টক শেষ (${products.count { it.availableStock <= 0L }})",
                "UNPUBLISHED" to "আনপাবলিশড (${products.count { !it.active }})"
            )
            items(filters) { (key, label) ->
                FilterChip(
                    selected = filterMode == key,
                    onClick = { filterMode = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VibrantOrange,
                        selectedLabelColor = PureWhite
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            SnEmptyState(
                title = "কোনো পণ্য পাওয়া যায়নি",
                subtitle = "নতুন পণ্য যোগ করতে উপরের বাটনে ট্যাপ করুন।"
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { product ->
                    val catName = categories.firstOrNull { it.id == product.categoryId }?.nameBn ?: "ক্যাটাগরি নেই"
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SnProductImage(
                                    imageSource = product.primaryImage(),
                                    contentDescription = product.titleBn,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.titleBn, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$catName • ৳${product.priceBdt.toInt()} (আসল ৳${product.originalPriceBdt.toInt()})", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                        val stockColor = when {
                                            product.availableStock <= 0L -> ErrorRed
                                            product.availableStock <= 5L -> WarningAmber
                                            else -> SuccessGreen
                                        }
                                        Surface(color = stockColor.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = "স্টক: ${product.availableStock} | রিজার্ভ: ${product.reservedQuantity} | বিক্রি: ${product.soldQuantity}",
                                                color = stockColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Switch(
                                    checked = product.active,
                                    onCheckedChange = { onTogglePublish(product) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = VibrantOrange)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { stockAdjustProduct = product },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Inventory, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("+/- স্টক", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        editingProduct = product
                                        showProductForm = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("এডিট", fontSize = 12.sp)
                                }
                                IconButton(onClick = { deleteConfirmProduct = product }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "মুছুন", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProductForm) {
        ProductEditorDialog(
            initial = editingProduct,
            categories = categories,
            onDismiss = { showProductForm = false },
            onReportError = onReportError,
            onSave = { titleBn, titleEn, desc, catId, imgs, price, origPrice, stock, badge, feat, newArr, active ->
                onSaveProduct(
                    editingProduct?.id, titleBn, titleEn, desc, catId, imgs,
                    price, origPrice, stock, badge, feat, newArr, active
                )
                showProductForm = false
            }
        )
    }

    stockAdjustProduct?.let { target ->
        var deltaText by remember { mutableStateOf("10") }
        var note by remember { mutableStateOf("নতুন স্টক যোগ") }
        AlertDialog(
            onDismissRequest = { stockAdjustProduct = null },
            title = { Text("স্টক সমন্বয়: ${target.titleBn}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("বর্তমান উপলব্ধ স্টক: ${target.availableStock} টি", color = MutedGray)
                    OutlinedTextField(
                        value = deltaText,
                        onValueChange = { deltaText = it },
                        label = { Text("পরিবর্তন সংখ্যা (+ বা -)") },
                        placeholder = { Text("যেমন: 10 বা -2") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("কারণ / নোট") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                SnBouncyButton(
                    onClick = {
                        val delta = deltaText.trim().toLongOrNull()
                        if (delta == null || delta == 0L) {
                            onReportError("সঠিক স্টক সংখ্যা লিখুন।")
                        } else {
                            onAdjustStock(target.id, delta, note)
                            stockAdjustProduct = null
                        }
                    }
                ) { Text("আপডেট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { stockAdjustProduct = null }) { Text("বাতিল") }
            }
        )
    }

    deleteConfirmProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmProduct = null },
            title = { Text("পণ্য মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("'${target.titleBn}' স্থায়ীভাবে মুছে ফেলা হবে।") },
            confirmButton = {
                SnBouncyButton(
                    onClick = {
                        onDeleteProduct(target)
                        deleteConfirmProduct = null
                    },
                    containerColor = ErrorRed
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmProduct = null }) { Text("না") }
            }
        )
    }
}

@Composable
private fun ProductEditorDialog(
    initial: Product?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onReportError: (String) -> Unit,
    onSave: (
        titleBn: String,
        titleEn: String,
        desc: String,
        catId: String,
        images: List<String>,
        price: Double,
        origPrice: Double,
        stock: Long,
        badge: String,
        featured: Boolean,
        newArrival: Boolean,
        active: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var titleBn by remember { mutableStateOf(initial?.titleBn ?: "") }
    var titleEn by remember { mutableStateOf(initial?.titleEn ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id ?: "") }
    var images by remember { mutableStateOf(initial?.galleryImages() ?: emptyList()) }
    var priceText by remember { mutableStateOf(initial?.priceBdt?.toInt()?.toString() ?: "") }
    var originalPriceText by remember { mutableStateOf(initial?.originalPriceBdt?.toInt()?.toString() ?: "") }
    var stockText by remember { mutableStateOf(initial?.availableStock?.toString() ?: "20") }
    var badgeText by remember { mutableStateOf(initial?.badgeText ?: "") }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var newArrival by remember { mutableStateOf(initial?.newArrival ?: true) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    val multiImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val added = mutableListOf<String>()
                for (uri in uris) {
                    val res = ImageUtils.uriToProductDataUri(context, uri)
                    if (res.isSuccess) added.add(res.getOrThrow())
                    else onReportError(res.exceptionOrNull()?.localizedMessage ?: "ছবি প্রসেস ব্যর্থ")
                }
                images = (images + added).take(6)
            }
        }
    }

    val liveOrig = originalPriceText.toDoubleOrNull() ?: 0.0
    val livePrice = priceText.toDoubleOrNull() ?: 0.0
    val liveDiscount = ValidationUtils.computeDiscountPercent(maxOf(liveOrig, livePrice), livePrice)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "নতুন পণ্য যোগ করুন" else "পণ্য এডিট করুন",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Multi-image gallery picker
                Text("পণ্যের ছবি (${images.size}/6)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SoftOrangeContainer)
                                .clickable {
                                    multiImagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "ছবি যোগ করুন", tint = VibrantOrange)
                        }
                    }
                    items(images) { img ->
                        Box(modifier = Modifier.size(68.dp)) {
                            SnProductImage(
                                imageSource = img,
                                contentDescription = "পণ্য ছবি",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Surface(
                                color = ErrorRed,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.TopEnd)
                                    .clickable { images = images.filterNot { it == img } }
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "সরান", tint = PureWhite, modifier = Modifier.padding(2.dp))
                            }
                        }
                    }
                }

                OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("পণ্যের নাম (বাংলা) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Product Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("ক্যাটাগরি নির্বাচন করুন *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (categories.isEmpty()) {
                    Text("প্রথমে ক্যাটাগরি তৈরি করুন।", color = ErrorRed, fontSize = 12.sp)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id },
                                label = { Text(cat.nameBn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VibrantOrange,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = originalPriceText,
                        onValueChange = { originalPriceText = it },
                        label = { Text("আসল দাম ৳") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("বিক্রয় দাম ৳ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (liveDiscount > 0L) {
                    Text("স্বয়ংক্রিয় ডিসকাউন্ট: -$liveDiscount%", color = EmeraldAction, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("উপলব্ধ স্টক *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = badgeText,
                        onValueChange = { badgeText = it },
                        label = { Text("ব্যাজ (যেমন: ফ্ল্যাশ সেল)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("পণ্যের বিস্তারিত বিবরণ") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                SwitchRow("ফিচার্ড পণ্য", featured) { featured = it }
                SwitchRow("নতুন আগমন (New Arrival)", newArrival) { newArrival = it }
                SwitchRow("স্টোরে পাবলিশড", active) { active = it }
            }
        },
        confirmButton = {
            SnBouncyButton(
                onClick = {
                    val price = priceText.trim().toDoubleOrNull()
                    val orig = originalPriceText.trim().toDoubleOrNull() ?: price
                    val stock = stockText.trim().toLongOrNull()
                    when {
                        titleBn.isBlank() -> onReportError("পণ্যের বাংলা নাম লিখুন।")
                        categoryId.isBlank() -> onReportError("ক্যাটাগরি নির্বাচন করুন।")
                        price == null || price < 0.0 -> onReportError("সঠিক বিক্রয় দাম লিখুন।")
                        stock == null || stock < 0L -> onReportError("সঠিক স্টক সংখ্যা লিখুন।")
                        else -> onSave(
                            titleBn, titleEn, description, categoryId, images,
                            price, orig ?: price, stock, badgeText, featured, newArrival, active
                        )
                    }
                }
            ) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
fun AdminCategoriesTab(
    categories: List<Category>,
    products: List<Product>,
    isLoading: Boolean,
    onSaveCategory: (String?, String, String, String, String, Long, Boolean) -> Unit,
    onTogglePublish: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onReportError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ক্যাটাগরি সমূহ (${categories.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            SnBouncyButton(
                onClick = {
                    editingCategory = null
                    showForm = true
                },
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("admin_add_category_button")
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("নতুন ক্যাটাগরি", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (categories.isEmpty()) {
            SnEmptyState("কোনো ক্যাটাগরি নেই", "নতুন ক্যাটাগরি যোগ করুন বা স্টার্টার ক্যাটালগ সিড করুন।")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(categories, key = { it.id }) { cat ->
                    val count = products.count { it.categoryId == cat.id }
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
                            SnProductImage(
                                imageSource = cat.imageUrl,
                                contentDescription = cat.nameBn,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.nameBn, fontWeight = FontWeight.Bold)
                                Text("${cat.nameEn} • $count টি পণ্য • ক্রম: ${cat.sortOrder}", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                            }
                            Switch(
                                checked = cat.active,
                                onCheckedChange = { onTogglePublish(cat) },
                                colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = VibrantOrange)
                            )
                            IconButton(onClick = {
                                editingCategory = cat
                                showForm = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "এডিট")
                            }
                            IconButton(onClick = { onDeleteCategory(cat) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "মুছুন", tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        var nameBn by remember { mutableStateOf(editingCategory?.nameBn ?: "") }
        var nameEn by remember { mutableStateOf(editingCategory?.nameEn ?: "") }
        var sortText by remember { mutableStateOf((editingCategory?.sortOrder ?: (categories.size + 1L)).toString()) }
        var imageUrl by remember { mutableStateOf(editingCategory?.imageUrl ?: "") }
        var active by remember { mutableStateOf(editingCategory?.active ?: true) }

        val imgPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val res = ImageUtils.uriToProductDataUri(context, uri)
                    if (res.isSuccess) imageUrl = res.getOrThrow()
                    else onReportError(res.exceptionOrNull()?.localizedMessage ?: "ছবি আপলোড ব্যর্থ")
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editingCategory == null) "নতুন ক্যাটাগরি" else "ক্যাটাগরি এডিট", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SnProductImage(
                            imageSource = imageUrl,
                            contentDescription = "ক্যাটাগরি ছবি",
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        OutlinedButton(
                            onClick = {
                                imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Text("গ্যালারি থেকে ছবি দিন")
                        }
                    }
                    OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text("ক্যাটাগরির নাম (বাংলা) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Category Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = sortText,
                        onValueChange = { sortText = it },
                        label = { Text("ক্রম (Sort Order)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SwitchRow("পাবলিশড (ব্যবহারকারীরা দেখবে)", active) { active = it }
                }
            },
            confirmButton = {
                SnBouncyButton(
                    onClick = {
                        if (nameBn.isBlank()) {
                            onReportError("ক্যাটাগরির নাম লিখুন।")
                        } else {
                            onSaveCategory(
                                editingCategory?.id,
                                nameBn,
                                nameEn,
                                editingCategory?.iconName ?: "category",
                                imageUrl,
                                sortText.toLongOrNull() ?: 1L,
                                active
                            )
                            showForm = false
                        }
                    }
                ) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = VibrantOrange)
        )
    }
}
