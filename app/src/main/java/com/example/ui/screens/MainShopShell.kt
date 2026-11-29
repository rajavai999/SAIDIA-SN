package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CartItem
import com.example.data.model.UiState
import com.example.ui.components.SnAnimatedBadge
import com.example.ui.components.SnBrandLogo
import com.example.ui.components.SnFeedbackBanner
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.viewmodel.StorefrontViewModel

enum class MainTab(
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("হোম", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    CATEGORIES("ক্যাটাগরি", Icons.Filled.Category, Icons.Outlined.Category, "nav_categories"),
    WISHLIST("উইশলিস্ট", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_wishlist"),
    CART("কার্ট", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart, "nav_cart"),
    PROFILE("প্রোফাইল", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun MainShopShell(
    viewModel: StorefrontViewModel,
    onSignOut: () -> Unit,
    onOpenAdminLogin: () -> Unit
) {
    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var selectedProductId by rememberSaveable { mutableStateOf<String?>(null) }
    var trackingOrderId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var checkoutRequest by remember { mutableStateOf<Pair<List<CartItem>, Boolean>?>(null) }

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categories.collectAsStateWithLifecycle()
    val productsState by viewModel.products.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val wishlistState by viewModel.wishlist.collectAsStateWithLifecycle()
    val cartState by viewModel.cart.collectAsStateWithLifecycle()
    val ordersState by viewModel.orders.collectAsStateWithLifecycle()
    val notificationsState by viewModel.userNotifications.collectAsStateWithLifecycle()
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotionEnabled()

    val userProfile = (profileState as? UiState.Success)?.data
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val cartItems = (cartState as? UiState.Success)?.data ?: emptyList()
    val cartCount = cartItems.sumOf { it.quantity.toInt() }
    val wishlistItems = (wishlistState as? UiState.Success)?.data ?: emptyList()
    val wishlistProductIds = remember(wishlistItems) { wishlistItems.map { it.productId }.toSet() }
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }

    // Full-screen overlay routes (with BackHandler inside each screen)
    val activeCheckout = checkoutRequest
    if (activeCheckout != null) {
        CheckoutScreen(
            itemsToOrder = activeCheckout.first,
            removeFromCart = activeCheckout.second,
            storeConfig = storeConfig,
            userProfile = userProfile,
            isPlacingOrder = actionState.isPlacingOrder,
            confirmedOrderId = actionState.confirmedOrderId,
            actionError = actionState.actionError,
            onPlaceOrder = viewModel::placeOrder,
            onOrderConfirmedDone = { orderId ->
                viewModel.clearConfirmedOrder()
                checkoutRequest = null
                selectedProductId = null
                trackingOrderId = orderId
            },
            onBack = {
                viewModel.clearFeedback()
                checkoutRequest = null
            }
        )
        return
    }

    val activeOrderToTrack = trackingOrderId?.let { oid -> orders.firstOrNull { it.id == oid } }
    if (activeOrderToTrack != null) {
        OrderTrackingScreen(
            order = activeOrderToTrack,
            onCancelOrder = viewModel::cancelPendingOrder,
            onBack = { trackingOrderId = null }
        )
        return
    }

    if (showNotifications) {
        UserNotificationsScreen(
            notificationsState = notificationsState,
            onMarkRead = viewModel::markNotificationRead,
            onBack = { showNotifications = false }
        )
        return
    }

    val activeProduct = selectedProductId?.let { pid -> products.firstOrNull { it.id == pid } }
    if (activeProduct != null) {
        val catName = categories.firstOrNull { it.id == activeProduct.categoryId }?.nameBn ?: ""
        ProductDetailsScreen(
            product = activeProduct,
            categoryName = catName,
            isWishlisted = wishlistProductIds.contains(activeProduct.id),
            onBack = { selectedProductId = null },
            onToggleWishlist = {
                viewModel.toggleWishlist(activeProduct, wishlistProductIds.contains(activeProduct.id))
            },
            onAddToCart = { qty -> viewModel.addToCart(activeProduct, qty) },
            onOrderNow = { directItems ->
                viewModel.clearFeedback()
                checkoutRequest = directItems to false
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == MainTab.CART) {
                                        BadgedBox(badge = { SnAnimatedBadge(count = cartCount) }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.labelBn
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelBn
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.labelBn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 11.sp
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        SnBrandLogo(size = 42.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == MainTab.CART) {
                                        BadgedBox(badge = { SnAnimatedBadge(count = cartCount) }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.labelBn
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelBn
                                        )
                                    }
                                },
                                label = { Text(tab.labelBn) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    SnFeedbackBanner(
                        message = actionState.actionError ?: actionState.actionMessage,
                        isError = actionState.actionError != null,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            else fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        },
                        label = "main_tab_transition"
                    ) { tab ->
                        when (tab) {
                            MainTab.HOME -> HomeTabContent(
                                storeConfig = storeConfig,
                                userProfile = userProfile,
                                categoriesState = categoriesState,
                                productsState = productsState,
                                selectedCategoryId = actionState.selectedCategoryId,
                                searchQuery = actionState.searchQuery,
                                sortOption = actionState.sortOption,
                                wishlistProductIds = wishlistProductIds,
                                cartCount = cartCount,
                                unreadNotificationsCount = unreadNotifCount,
                                onSearchChange = viewModel::onSearchQueryChange,
                                onCategorySelect = viewModel::selectCategory,
                                onSortChange = viewModel::setSortOption,
                                onClearFilters = viewModel::clearFilters,
                                onOpenProductDetails = { product -> selectedProductId = product.id },
                                onToggleWishlist = { product ->
                                    viewModel.toggleWishlist(product, wishlistProductIds.contains(product.id))
                                },
                                onAddToCart = { product -> viewModel.addToCart(product, 1L) },
                                onOpenCart = { currentTab = MainTab.CART },
                                onOpenNotifications = { showNotifications = true },
                                onOpenProfile = { currentTab = MainTab.PROFILE }
                            )

                            MainTab.CATEGORIES -> CategoriesTabContent(
                                categoriesState = categoriesState,
                                productsState = productsState,
                                onCategoryClicked = { catId ->
                                    viewModel.selectCategory(catId)
                                    currentTab = MainTab.HOME
                                }
                            )

                            MainTab.WISHLIST -> WishlistTabContent(
                                wishlistState = wishlistState,
                                productsState = productsState,
                                onOpenProductDetails = { product -> selectedProductId = product.id },
                                onRemoveFromWishlist = { item ->
                                    viewModel.toggleWishlist(
                                        com.example.data.model.Product(
                                            id = item.productId,
                                            titleBn = item.titleBn,
                                            priceBdt = item.priceBdt,
                                            imageUrl = item.imageUrl
                                        ),
                                        true
                                    )
                                },
                                onAddToCart = { product -> viewModel.addToCart(product, 1L) },
                                onBrowseHome = { currentTab = MainTab.HOME }
                            )

                            MainTab.CART -> CartTabContent(
                                cartState = cartState,
                                productsState = productsState,
                                storeConfig = storeConfig,
                                userProfile = userProfile,
                                onUpdateQuantity = viewModel::updateCartQuantity,
                                onToggleSelected = viewModel::toggleCartItemSelected,
                                onRemoveItem = viewModel::removeCartItem,
                                onProceedToCheckout = { selectedItems ->
                                    viewModel.clearFeedback()
                                    checkoutRequest = selectedItems to true
                                },
                                onBrowseHome = { currentTab = MainTab.HOME }
                            )

                            MainTab.PROFILE -> ProfileTabContent(
                                profileState = profileState,
                                ordersState = ordersState,
                                unreadNotificationsCount = unreadNotifCount,
                                isUpdating = actionState.isUpdatingProfile,
                                onUpdateProfile = viewModel::updateProfile,
                                onChangePassword = viewModel::changePassword,
                                onOpenOrderTracking = { order -> trackingOrderId = order.id },
                                onOpenNotifications = { showNotifications = true },
                                onOpenWishlist = { currentTab = MainTab.WISHLIST },
                                onOpenCart = { currentTab = MainTab.CART },
                                onSignOut = onSignOut,
                                onOpenAdminLogin = onOpenAdminLogin
                            )
                        }
                    }
                }
            }
        }
    }
}
