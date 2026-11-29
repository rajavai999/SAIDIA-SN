package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.ProductSortOption
import com.example.data.model.StoreConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.ui.components.SnAnimatedBadge
import com.example.ui.components.SnAvatarImage
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.SnBrandLogo
import com.example.ui.components.SnEmptyState
import com.example.ui.components.SnProductCard
import com.example.ui.components.SnProductImage
import com.example.ui.theme.Charcoal
import com.example.ui.theme.DeepOrange
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeContainer
import com.example.ui.theme.VibrantOrange

@Composable
fun HomeTabContent(
    storeConfig: StoreConfig,
    userProfile: UserProfile?,
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    selectedCategoryId: String?,
    searchQuery: String,
    sortOption: ProductSortOption,
    wishlistProductIds: Set<String>,
    cartCount: Int,
    unreadNotificationsCount: Int,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onSortChange: (ProductSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onOpenProductDetails: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    onOpenCart: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()
    val allCategories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    // Hide empty categories if any non-empty category exists
    val nonEmptyCategories = remember(allCategories, allProducts) {
        val populated = allCategories.filter { cat -> allProducts.any { it.categoryId == cat.id } }
        if (populated.isNotEmpty()) populated else allCategories
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header with Logo, Notifications, Cart Badge, Profile Icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(VibrantOrange, DeepOrange)))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SnBrandLogo(size = 38.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = storeConfig.storeName.ifBlank { "SAIDIA SN" },
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = storeConfig.storeDescription.ifBlank { "Your Shopping, Your Choice." },
                    fontSize = 11.sp,
                    color = PureWhite.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_notifications_button")
            ) {
                BadgedBox(badge = { SnAnimatedBadge(count = unreadNotificationsCount) }) {
                    Icon(Icons.Filled.Notifications, contentDescription = "নোটিফিকেশন", tint = PureWhite)
                }
            }
            IconButton(
                onClick = onOpenCart,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_cart_button")
            ) {
                BadgedBox(badge = { SnAnimatedBadge(count = cartCount) }) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = "কার্ট", tint = PureWhite)
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
                    .minimumInteractiveComponentSize()
                    .padding(4.dp)
                    .testTag("home_profile_button"),
                contentAlignment = Alignment.Center
            ) {
                val initials = "${userProfile?.firstName?.take(1) ?: "S"}${userProfile?.lastName?.take(1) ?: "N"}"
                SnAvatarImage(
                    imageSource = userProfile?.profileImage ?: "",
                    fallbackInitials = initials,
                    size = 32.dp
                )
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("SAIDIA SN-এ পণ্য খুঁজুন...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "সার্চ মুছুন")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("home_search_input")
        )

        when (productsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VibrantOrange)
                }
            }
            is UiState.Error -> {
                SnEmptyState(title = "পণ্য লোড করা যায়নি", subtitle = productsState.message)
            }
            is UiState.Success -> {
                val isFilteredView = searchQuery.isNotBlank() ||
                    selectedCategoryId != null ||
                    sortOption != ProductSortOption.ALL

                val filteredProducts = remember(allProducts, selectedCategoryId, searchQuery, sortOption) {
                    val base = allProducts.filter { p ->
                        val matchesCat = selectedCategoryId == null || p.categoryId == selectedCategoryId
                        val q = searchQuery.trim()
                        val matchesQ = q.isEmpty() ||
                            p.titleBn.contains(q, ignoreCase = true) ||
                            p.titleEn.contains(q, ignoreCase = true) ||
                            p.description.contains(q, ignoreCase = true)
                        val matchesStock = sortOption != ProductSortOption.IN_STOCK_ONLY || p.effectiveAvailableStock() > 0L
                        val matchesDiscount = sortOption != ProductSortOption.DISCOUNT || p.discountPercent > 0L
                        matchesCat && matchesQ && matchesStock && matchesDiscount
                    }
                    when (sortOption) {
                        ProductSortOption.NEWEST -> base.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        ProductSortOption.LOWEST_PRICE -> base.sortedBy { it.priceBdt }
                        ProductSortOption.HIGHEST_PRICE -> base.sortedByDescending { it.priceBdt }
                        ProductSortOption.BEST_SELLING -> base.sortedByDescending { it.soldQuantity }
                        ProductSortOption.DISCOUNT -> base.sortedByDescending { it.discountPercent }
                        else -> base
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Promotional Banner
                    item(key = "promo_banner") {
                        PromoHeroBanner(
                            storeConfig = storeConfig,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // 2. Product Categories Carousel
                    if (nonEmptyCategories.isNotEmpty()) {
                        item(key = "categories_row") {
                            Column {
                                SectionHeaderRow(
                                    title = "ক্যাটাগরি সমূহ",
                                    actionLabel = if (selectedCategoryId != null) "সব দেখুন" else null,
                                    onAction = { onCategorySelect(null) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(nonEmptyCategories, key = { it.id }) { cat ->
                                        val isSelected = selectedCategoryId == cat.id
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) VibrantOrange else MaterialTheme.colorScheme.surface,
                                            tonalElevation = 2.dp,
                                            shadowElevation = 1.dp,
                                            modifier = Modifier
                                                .clickable {
                                                    onCategorySelect(if (isSelected) null else cat.id)
                                                }
                                                .testTag("home_category_${cat.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (cat.imageUrl.isNotBlank()) {
                                                    SnProductImage(
                                                        imageSource = cat.imageUrl,
                                                        contentDescription = cat.nameBn,
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                    )
                                                } else {
                                                    Icon(
                                                        Icons.Default.Category,
                                                        contentDescription = null,
                                                        tint = if (isSelected) PureWhite else VibrantOrange,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = cat.nameBn.ifBlank { cat.nameEn },
                                                    color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Sort / Filter Chips
                    item(key = "sort_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(ProductSortOption.entries) { option ->
                                FilterChip(
                                    selected = sortOption == option,
                                    onClick = { onSortChange(option) },
                                    label = { Text(option.labelBn) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VibrantOrange,
                                        selectedLabelColor = PureWhite
                                    ),
                                    modifier = Modifier.testTag("sort_${option.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (!isFilteredView && allProducts.size > 4) {
                        val usedInHighlights = mutableSetOf<String>()

                        val featuredList = allProducts
                            .filter { it.featured }
                            .take(8)
                        featuredList.forEach { usedInHighlights.add(it.id) }

                        val newArrivals = allProducts
                            .filter { it.newArrival && it.id !in usedInHighlights }
                            .take(8)
                        newArrivals.forEach { usedInHighlights.add(it.id) }

                        val bestSelling = allProducts
                            .filter { it.soldQuantity > 0L && it.id !in usedInHighlights }
                            .sortedByDescending { it.soldQuantity }
                            .take(8)
                        bestSelling.forEach { usedInHighlights.add(it.id) }

                        val discountList = allProducts
                            .filter { it.discountPercent > 0L && it.id !in usedInHighlights }
                            .sortedByDescending { it.discountPercent }
                            .take(8)
                        discountList.forEach { usedInHighlights.add(it.id) }

                        val recommended = allProducts
                            .filter { it.id !in usedInHighlights }
                            .sortedByDescending { it.rating }
                            .take(8)

                        // 3. Featured
                        if (featuredList.size >= 2) {
                            item(key = "sec_featured") {
                                HorizontalProductSection(
                                    title = "ফিচার্ড পণ্য",
                                    products = featuredList,
                                    wishlistIds = wishlistProductIds,
                                    onOpenDetails = onOpenProductDetails,
                                    onToggleWishlist = onToggleWishlist,
                                    onAddToCart = onAddToCart
                                )
                            }
                        }

                        // 4. New Arrivals
                        if (newArrivals.size >= 2) {
                            item(key = "sec_new") {
                                HorizontalProductSection(
                                    title = "নতুন আগমন",
                                    products = newArrivals,
                                    wishlistIds = wishlistProductIds,
                                    onOpenDetails = onOpenProductDetails,
                                    onToggleWishlist = onToggleWishlist,
                                    onAddToCart = onAddToCart
                                )
                            }
                        }

                        // 5. Best-selling
                        if (bestSelling.size >= 2) {
                            item(key = "sec_bestselling") {
                                HorizontalProductSection(
                                    title = "বেস্ট সেলিং পণ্য",
                                    products = bestSelling,
                                    wishlistIds = wishlistProductIds,
                                    onOpenDetails = onOpenProductDetails,
                                    onToggleWishlist = onToggleWishlist,
                                    onAddToCart = onAddToCart
                                )
                            }
                        }

                        // 6. Discount Products
                        if (discountList.size >= 2) {
                            item(key = "sec_discount") {
                                HorizontalProductSection(
                                    title = "ডিসকাউন্ট অফার",
                                    products = discountList,
                                    wishlistIds = wishlistProductIds,
                                    onOpenDetails = onOpenProductDetails,
                                    onToggleWishlist = onToggleWishlist,
                                    onAddToCart = onAddToCart
                                )
                            }
                        }

                        // 7. Recommended
                        if (recommended.size >= 2) {
                            item(key = "sec_recommended") {
                                HorizontalProductSection(
                                    title = "আপনার জন্য প্রস্তাবিত",
                                    products = recommended,
                                    wishlistIds = wishlistProductIds,
                                    onOpenDetails = onOpenProductDetails,
                                    onToggleWishlist = onToggleWishlist,
                                    onAddToCart = onAddToCart
                                )
                            }
                        }
                    }

                    // 8. All Products (or Filtered Results)
                    item(key = "all_products_header") {
                        SectionHeaderRow(
                            title = if (isFilteredView) "ফিল্টারকৃত পণ্য (${filteredProducts.size})" else "সকল পণ্য (${filteredProducts.size})",
                            actionLabel = if (isFilteredView) "ফিল্টার মুছুন" else null,
                            onAction = onClearFilters
                        )
                    }

                    if (filteredProducts.isEmpty()) {
                        item(key = "empty_products") {
                            SnEmptyState(
                                title = if (isFilteredView) "কোনো পণ্য পাওয়া যায়নি" else "এখনও কোনো পণ্য যোগ করা হয়নি",
                                subtitle = if (isFilteredView) "অন্য কীওয়ার্ড বা ফিল্টার চেষ্টা করুন।" else "অ্যাডমিন প্যানেল থেকে পণ্য যোগ করলে এখানে দেখাবে।",
                                actionLabel = if (isFilteredView) "সব পণ্য দেখুন" else null,
                                onAction = if (isFilteredView) onClearFilters else null
                            )
                        }
                    } else {
                        val rows = filteredProducts.chunked(2)
                        items(rows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { product ->
                                    SnProductCard(
                                        product = product,
                                        isWishlisted = wishlistProductIds.contains(product.id),
                                        onOpenDetails = { onOpenProductDetails(product) },
                                        onToggleWishlist = { onToggleWishlist(product) },
                                        onAddToCart = { onAddToCart(product) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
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
private fun PromoHeroBanner(
    storeConfig: StoreConfig,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(146.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        if (storeConfig.promoImageUrl.isNotBlank()) {
            SnProductImage(
                imageSource = storeConfig.promoImageUrl,
                contentDescription = storeConfig.promoTitle,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_hero_banner),
                contentDescription = "SAIDIA SN প্রোমোশনাল ব্যানার",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Charcoal.copy(alpha = 0.78f), Color.Transparent)
                    )
                )
                .padding(16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Surface(color = VibrantOrange, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "স্পেশাল অফার",
                        color = PureWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = storeConfig.promoTitle.ifBlank { "আপনার পছন্দের সেরা কালেকশন" },
                    color = PureWhite,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
                if (storeConfig.promoSubtitle.isNotBlank()) {
                    Text(
                        text = storeConfig.promoSubtitle,
                        color = PureWhite.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = VibrantOrange, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun HorizontalProductSection(
    title: String,
    products: List<Product>,
    wishlistIds: Set<String>,
    onOpenDetails: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onAddToCart: (Product) -> Unit
) {
    Column {
        SectionHeaderRow(title = title)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(products.take(10), key = { "${title}_${it.id}" }) { product ->
                SnProductCard(
                    product = product,
                    isWishlisted = wishlistIds.contains(product.id),
                    onOpenDetails = { onOpenDetails(product) },
                    onToggleWishlist = { onToggleWishlist(product) },
                    onAddToCart = { onAddToCart(product) },
                    modifier = Modifier.width(172.dp)
                )
            }
        }
    }
}

@Composable
fun CategoriesTabContent(
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    onCategoryClicked: (String) -> Unit
) {
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    var catQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "সকল ক্যাটাগরি",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = catQuery,
            onValueChange = { catQuery = it },
            placeholder = { Text("ক্যাটাগরি খুঁজুন...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))

        when (categoriesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VibrantOrange)
            }
            is UiState.Error -> SnEmptyState("ক্যাটাগরি লোড ব্যর্থ", categoriesState.message)
            is UiState.Success -> {
                val visibleCategories = remember(categoriesState.data, products, catQuery) {
                    val populated = categoriesState.data.filter { c -> products.any { it.categoryId == c.id } }
                    val base = if (populated.isNotEmpty()) populated else categoriesState.data
                    val q = catQuery.trim()
                    if (q.isEmpty()) base else base.filter {
                        it.nameBn.contains(q, ignoreCase = true) || it.nameEn.contains(q, ignoreCase = true)
                    }
                }
                if (visibleCategories.isEmpty()) {
                    SnEmptyState(
                        title = "কোনো ক্যাটাগরি নেই",
                        subtitle = "অ্যাডমিন প্যানেল থেকে ক্যাটাগরি তৈরি ও পাবলিশ করা যাবে।"
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 155.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visibleCategories, key = { it.id }) { category ->
                            val count = products.count { it.categoryId == category.id }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCategoryClicked(category.id) }
                                    .testTag("category_card_${category.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    if (category.imageUrl.isNotBlank()) {
                                        SnProductImage(
                                            imageSource = category.imageUrl,
                                            contentDescription = category.nameBn,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(84.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(SoftOrangeContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Category, contentDescription = null, tint = VibrantOrange)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = category.nameBn.ifBlank { category.nameEn },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$count টি পণ্য",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedGray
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
fun WishlistTabContent(
    wishlistState: UiState<List<WishlistItem>>,
    productsState: UiState<List<Product>>,
    onOpenProductDetails: (Product) -> Unit,
    onRemoveFromWishlist: (WishlistItem) -> Unit,
    onAddToCart: (Product) -> Unit,
    onBrowseHome: () -> Unit
) {
    val liveProducts = (productsState as? UiState.Success)?.data ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "আমার উইশলিস্ট",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        when (wishlistState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VibrantOrange)
            }
            is UiState.Error -> SnEmptyState("উইশলিস্ট লোড ব্যর্থ", wishlistState.message)
            is UiState.Success -> {
                if (wishlistState.data.isEmpty()) {
                    SnEmptyState(
                        title = "উইশলিস্ট খালি",
                        subtitle = "আপনার পছন্দের পণ্যগুলো হার্ট আইকনে ট্যাপ করে এখানে সংরক্ষণ করুন।",
                        actionLabel = "শপিং করুন",
                        onAction = onBrowseHome
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(wishlistState.data, key = { it.productId }) { item ->
                            val liveProduct = liveProducts.firstOrNull { it.id == item.productId } ?: Product(
                                id = item.productId,
                                titleBn = item.titleBn,
                                priceBdt = item.priceBdt,
                                imageUrl = item.imageUrl,
                                availableStock = 0L,
                                inStock = false
                            )
                            val inStock = liveProduct.effectiveAvailableStock() > 0L

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(2.dp),
                                modifier = Modifier.clickable { onOpenProductDetails(liveProduct) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SnProductImage(
                                        imageSource = liveProduct.primaryImage(),
                                        contentDescription = liveProduct.titleBn,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = liveProduct.titleBn.ifBlank { item.titleBn },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "৳${liveProduct.priceBdt.toInt()}",
                                            color = VibrantOrange,
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    SnBouncyButton(
                                        onClick = { onAddToCart(liveProduct) },
                                        enabled = inStock,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(if (inStock) "কার্টে যোগ" else "স্টক শেষ", fontSize = 12.sp)
                                    }
                                    IconButton(
                                        onClick = { onRemoveFromWishlist(item) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "সরান",
                                            tint = ErrorRed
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
