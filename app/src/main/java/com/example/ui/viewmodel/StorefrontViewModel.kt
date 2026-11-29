package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.NotificationItem
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.ProductSortOption
import com.example.data.model.StoreConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.repository.StorefrontRepository
import com.example.data.repository.UserRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StorefrontActionState(
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val sortOption: ProductSortOption = ProductSortOption.ALL,
    val isUpdatingProfile: Boolean = false,
    val isPlacingOrder: Boolean = false,
    val confirmedOrderId: String? = null,
    val actionMessage: String? = null,
    val actionError: String? = null
)

class StorefrontViewModel(
    private val currentUserId: String,
    private val userRepository: UserRepository,
    private val storefrontRepository: StorefrontRepository
) : ViewModel() {

    private val _actionState = MutableStateFlow(StorefrontActionState())
    val actionState: StateFlow<StorefrontActionState> = _actionState.asStateFlow()

    val userProfile: StateFlow<UiState<UserProfile?>> = userRepository.observeUserProfile(currentUserId)
        .toUiStateFlow("প্রোফাইল লোড করা যায়নি।")

    val categories: StateFlow<UiState<List<Category>>> = storefrontRepository.observeCategories()
        .toUiStateFlow("ক্যাটাগরি লোড করা যায়নি।")

    val products: StateFlow<UiState<List<Product>>> = storefrontRepository.observeProducts()
        .toUiStateFlow("পণ্য লোড করা যায়নি।")

    val storeConfig: StateFlow<StoreConfig> = storefrontRepository.observeStoreConfig()
        .catch { emit(StoreConfig()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = StoreConfig()
        )

    val wishlist: StateFlow<UiState<List<WishlistItem>>> = storefrontRepository.observeWishlist(currentUserId)
        .toUiStateFlow("উইশলিস্ট লোড করা যায়নি।")

    val cart: StateFlow<UiState<List<CartItem>>> = storefrontRepository.observeCart(currentUserId)
        .toUiStateFlow("কার্ট লোড করা যায়নি।")

    val orders: StateFlow<UiState<List<Order>>> = storefrontRepository.observeOrders(currentUserId)
        .toUiStateFlow("অর্ডার লোড করা যায়নি।")

    val userNotifications: StateFlow<UiState<List<NotificationItem>>> =
        storefrontRepository.observeUserNotifications(currentUserId)
            .toUiStateFlow("নোটিফিকেশন লোড করা যায়নি।")

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> {
        return map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    fun selectCategory(categoryId: String?) {
        _actionState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun onSearchQueryChange(query: String) {
        _actionState.update { it.copy(searchQuery = query) }
    }

    fun setSortOption(option: ProductSortOption) {
        _actionState.update { it.copy(sortOption = option) }
    }

    fun clearFilters() {
        _actionState.update {
            it.copy(selectedCategoryId = null, searchQuery = "", sortOption = ProductSortOption.ALL)
        }
    }

    fun clearFeedback() {
        _actionState.update { it.copy(actionMessage = null, actionError = null) }
    }

    fun clearConfirmedOrder() {
        _actionState.update { it.copy(confirmedOrderId = null) }
    }

    fun toggleWishlist(product: Product, currentlyWishlisted: Boolean) {
        viewModelScope.launch {
            val res = storefrontRepository.toggleWishlist(product, currentlyWishlisted)
            _actionState.update {
                if (res.isSuccess) {
                    it.copy(
                        actionError = null,
                        actionMessage = if (currentlyWishlisted) "উইশলিস্ট থেকে সরানো হয়েছে" else "উইশলিস্টে যোগ হয়েছে"
                    )
                } else {
                    it.copy(actionError = res.exceptionOrNull()?.localizedMessage ?: "উইশলিস্ট আপডেট ব্যর্থ")
                }
            }
        }
    }

    fun addToCart(product: Product, quantity: Long = 1L) {
        viewModelScope.launch {
            val res = storefrontRepository.addToCart(product, quantity)
            _actionState.update {
                if (res.isSuccess) {
                    it.copy(actionError = null, actionMessage = "পণ্যটি সফলভাবে কার্টে যোগ হয়েছে!")
                } else {
                    it.copy(actionError = res.exceptionOrNull()?.localizedMessage ?: "কার্টে যোগ করা যায়নি")
                }
            }
        }
    }

    fun updateCartQuantity(productId: String, newQuantity: Long, maxStockHint: Long? = null) {
        viewModelScope.launch {
            val res = storefrontRepository.updateCartQuantity(productId, newQuantity, maxStockHint)
            if (res.isFailure) {
                _actionState.update {
                    it.copy(actionError = res.exceptionOrNull()?.localizedMessage ?: "কার্ট আপডেট ব্যর্থ")
                }
            }
        }
    }

    fun toggleCartItemSelected(productId: String, selected: Boolean) {
        viewModelScope.launch {
            val res = storefrontRepository.toggleCartItemSelected(productId, selected)
            if (res.isFailure) {
                _actionState.update {
                    it.copy(actionError = res.exceptionOrNull()?.localizedMessage ?: "নির্বাচন আপডেট ব্যর্থ")
                }
            }
        }
    }

    fun removeCartItem(productId: String) {
        viewModelScope.launch {
            val res = storefrontRepository.removeCartItem(productId)
            if (res.isFailure) {
                _actionState.update {
                    it.copy(actionError = res.exceptionOrNull()?.localizedMessage ?: "পণ্য সরানো যায়নি")
                }
            }
        }
    }

    fun placeOrder(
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
    ) {
        if (_actionState.value.isPlacingOrder) return
        viewModelScope.launch {
            _actionState.update {
                it.copy(isPlacingOrder = true, actionError = null, actionMessage = null)
            }
            val res = storefrontRepository.placeOrderTransactional(
                orderId = orderId,
                requestedItems = items,
                removeFromCart = removeFromCart,
                customerName = customerName,
                phone = phone,
                district = district,
                thana = thana,
                fullAddress = fullAddress,
                paymentMethod = paymentMethod,
                transactionId = transactionId
            )
            _actionState.update {
                if (res.isSuccess) {
                    it.copy(
                        isPlacingOrder = false,
                        confirmedOrderId = res.getOrThrow(),
                        actionMessage = "অর্ডারটি সফলভাবে কনফার্ম হয়েছে!"
                    )
                } else {
                    it.copy(
                        isPlacingOrder = false,
                        actionError = res.exceptionOrNull()?.localizedMessage ?: "অর্ডার সম্পন্ন করা যায়নি"
                    )
                }
            }
        }
    }

    fun cancelPendingOrder(orderId: String) {
        viewModelScope.launch {
            val res = storefrontRepository.cancelPendingOrder(orderId)
            _actionState.update {
                if (res.isSuccess) {
                    it.copy(actionError = null, actionMessage = "অর্ডারটি বাতিল করা হয়েছে এবং স্টক পুনরুদ্ধার হয়েছে।")
                } else {
                    it.copy(actionError = res.exceptionOrNull()?.localizedMessage ?: "অর্ডার বাতিল করা যায়নি")
                }
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            storefrontRepository.markNotificationRead(notificationId)
        }
    }

    fun updateProfile(
        firstName: String,
        lastName: String,
        phone: String,
        profileImage: String? = null,
        defaultDistrict: String? = null,
        defaultThana: String? = null,
        defaultAddress: String? = null
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isUpdatingProfile = true, actionError = null, actionMessage = null) }
            val res = userRepository.updateProfile(
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                profileImage = profileImage,
                defaultDistrict = defaultDistrict,
                defaultThana = defaultThana,
                defaultAddress = defaultAddress
            )
            _actionState.update {
                if (res.isSuccess) {
                    it.copy(isUpdatingProfile = false, actionMessage = "প্রোফাইল আপডেট হয়েছে!")
                } else {
                    it.copy(
                        isUpdatingProfile = false,
                        actionError = res.exceptionOrNull()?.localizedMessage ?: "প্রোফাইল আপডেট করা যায়নি।"
                    )
                }
            }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isUpdatingProfile = true, actionError = null, actionMessage = null) }
            val res = userRepository.changeUserPassword(currentPassword, newPassword)
            _actionState.update {
                if (res.isSuccess) {
                    it.copy(isUpdatingProfile = false, actionMessage = "পাসওয়ার্ড পরিবর্তন হয়েছে!")
                } else {
                    it.copy(
                        isUpdatingProfile = false,
                        actionError = res.exceptionOrNull()?.localizedMessage ?: "পাসওয়ার্ড পরিবর্তন ব্যর্থ হয়েছে।"
                    )
                }
            }
        }
    }
}
