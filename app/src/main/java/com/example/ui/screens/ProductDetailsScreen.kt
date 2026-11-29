package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CartItem
import com.example.data.model.Product
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.SnFeedbackBanner
import com.example.ui.components.SnProductImage
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.DeepOrange
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldAction
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VibrantOrange
import com.example.ui.theme.WarningAmber

@Composable
fun ProductDetailsScreen(
    product: Product,
    categoryName: String,
    isWishlisted: Boolean,
    onBack: () -> Unit,
    onToggleWishlist: () -> Unit,
    onAddToCart: (Long) -> Unit,
    onOrderNow: (List<CartItem>) -> Unit
) {
    BackHandler { onBack() }

    val reducedMotion = rememberReducedMotionEnabled()
    val gallery = remember(product) { product.galleryImages() }
    var selectedImageIdx by remember(product.id) { mutableIntStateOf(0) }
    var expandedZoom by remember { mutableStateOf(false) }
    var detailsVisible by remember { mutableStateOf(false) }
    var quantity by remember(product.id) { mutableLongStateOf(1L) }
    var addedFeedback by remember { mutableStateOf<String?>(null) }

    val avail = product.effectiveAvailableStock()
    val inStock = avail > 0L

    LaunchedEffect(product.id) {
        detailsVisible = true
        if (avail > 0L && quantity > avail) quantity = avail
    }

    val imageScale by animateFloatAsState(
        targetValue = if (expandedZoom && !reducedMotion) 1.08f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "detail_zoom"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("product_details_back")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পিছনে যান")
            }
            Text(
                text = "পণ্যের বিস্তারিত",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onToggleWishlist,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("product_details_wishlist")
            ) {
                Icon(
                    imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "উইশলিস্ট",
                    tint = if (isWishlisted) VibrantOrange else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            SnFeedbackBanner(
                message = addedFeedback,
                isError = false,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Large Animated Product Image Gallery
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { expandedZoom = !expandedZoom }
            ) {
                val activeSrc = gallery.getOrNull(selectedImageIdx) ?: ""
                AnimatedContent(
                    targetState = activeSrc,
                    transitionSpec = {
                        if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        else fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                    },
                    label = "gallery_image_switch"
                ) { src ->
                    SnProductImage(
                        imageSource = src,
                        contentDescription = product.titleBn,
                        iconSize = 84.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(imageScale)
                    )
                }

                if (product.discountPercent > 0) {
                    Surface(
                        color = VibrantOrange,
                        shape = RoundedCornerShape(bottomEnd = 16.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "-${product.discountPercent}% ছাড়",
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Multi-image Thumbnails
            if (gallery.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(gallery) { index, img ->
                        val selected = index == selectedImageIdx
                        SnProductImage(
                            imageSource = img,
                            contentDescription = "ছবি ${index + 1}",
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) VibrantOrange else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedImageIdx = index }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(
                visible = detailsVisible,
                enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(280)) + slideInVertically { it / 6 }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = SoftOrangeContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = categoryName.ifBlank { "ক্যাটাগরি" },
                                color = DeepOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${product.rating} (${product.reviewCount} রিভিউ)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                    }

                    Text(
                        text = product.titleBn.ifBlank { product.titleEn },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "৳${product.priceBdt.toInt()}",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = VibrantOrange
                        )
                        if (product.originalPriceBdt > product.priceBdt) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "৳${product.originalPriceBdt.toInt()}",
                                fontSize = 16.sp,
                                color = MutedGray,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }

                    // Stock & Sold Indicators
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = if (inStock) SuccessGreen else ErrorRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (inStock) "উপলব্ধ স্টক: $avail টি" else "স্টক শেষ",
                                    color = if (inStock) SuccessGreen else ErrorRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "বিক্রি হয়েছে: ${product.soldQuantity} টি",
                                color = MutedGray,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Quantity Selector
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("পরিমাণ নির্বাচন করুন", fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (quantity > 1L) quantity-- },
                                    enabled = quantity > 1L,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "পরিমাণ কমান")
                                }
                                AnimatedContent(targetState = quantity, label = "qty_anim") { q ->
                                    Text(
                                        text = q.toString(),
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { if (quantity < avail) quantity++ },
                                    enabled = inStock && quantity < avail,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "পরিমাণ বাড়ান")
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = "পণ্যের বিবরণ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = product.description.ifBlank {
                            "SAIDIA SN-এর প্রিমিয়াম মানের পণ্য। দ্রুত ডেলিভারি এবং বিশ্বস্ত কাস্টমার সাপোর্ট।"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        // Bottom Sticky Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onAddToCart(quantity)
                        addedFeedback = "${quantity} টি পণ্য কার্টে যোগ হয়েছে!"
                    },
                    enabled = inStock,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("details_add_to_cart")
                ) {
                    Icon(Icons.Default.AddShoppingCart, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("কার্টে যোগ", fontWeight = FontWeight.Bold)
                }

                SnBouncyButton(
                    onClick = {
                        val directItem = CartItem(
                            id = product.id,
                            productId = product.id,
                            titleBn = product.titleBn.ifBlank { product.titleEn },
                            priceBdt = product.priceBdt,
                            quantity = quantity,
                            selected = true,
                            imageUrl = product.primaryImage()
                        )
                        onOrderNow(listOf(directItem))
                    },
                    enabled = inStock,
                    containerColor = EmeraldAction,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("details_order_now")
                ) {
                    Icon(Icons.Default.FlashOn, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (inStock) "অর্ডার করুন" else "স্টক শেষ", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
