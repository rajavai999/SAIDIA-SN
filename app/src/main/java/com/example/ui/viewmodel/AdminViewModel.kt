package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ValidationUtils
import com.example.data.firebase.GoogleCredentialHelper
import com.example.data.model.AdminActivityLog
import com.example.data.model.AdminSettings
import com.example.data.model.Category
import com.example.data.model.InventoryLog
import com.example.data.model.NotificationItem
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.SellerAdminProfile
import com.example.data.model.StoreConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.AdminRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminSessionUiState(
    val isSecurityGateUnlocked: Boolean = false,
    val isAdminAuthenticated: Boolean = false,
    val isSecondaryGoogleVerified: Boolean = false,
    val isAuthorizedAdminGoogle: Boolean = false,
    val isCheckingSettings: Boolean = false,
    val hasRegisteredSellerProfile: Boolean = false,
    val secondaryAdminEmail: String? = null,
    val secondaryAuthError: String? = null,
    val hasInitializedSettings: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val verifiedAdminSettings: AdminSettings? = null,
    val authenticatedSellerAdmin: SellerAdminProfile? = null
)

data class AdminDashboardStats(
    val totalProducts: Int = 0,
    val totalOrders: Int = 0,
    val totalUsers: Int = 0,
    val completedSalesBdt: Double = 0.0,
    val pendingSalesBdt: Double = 0.0,
    val totalSalesBdt: Double = 0.0,
    val totalSoldItems: Long = 0L,
    val totalAvailableStock: Long = 0L,
    val totalReservedStock: Long = 0L,
    val outOfStockProducts: Int = 0,
    val lowStockProducts: Int = 0,
    val pendingOrders: Int = 0,
    val confirmedOrders: Int = 0,
    val processingOrders: Int = 0,
    val shippedOrders: Int = 0,
    val deliveredOrders: Int = 0,
    val cancelledOrders: Int = 0,
    val unreadNotifications: Int = 0
)

class AdminViewModel(
    private val adminRepository: AdminRepository
) : ViewModel() {

    private val _sessionState = MutableStateFlow(
        AdminSessionUiState(
            isSecondaryGoogleVerified = adminRepository.isSecondaryAdminSignedIn(),
            secondaryAdminEmail = adminRepository.currentAdminEmail()
        )
    )
    val sessionState: StateFlow<AdminSessionUiState> = _sessionState.asStateFlow()

    val adminSettings: StateFlow<UiState<AdminSettings?>> = adminRepository.observeAdminSettings()
        .toAdminUiStateFlow("অ্যাডমিন তথ্য লোড করা যায়নি।")

    val currentSellerAdmin: StateFlow<SellerAdminProfile?> = adminRepository.observeCurrentSellerAdminProfile()
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val storeConfig: StateFlow<StoreConfig> = adminRepository.observeStoreConfig()
        .catch { emit(StoreConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StoreConfig())

    val allUsers: StateFlow<UiState<List<UserProfile>>> = adminRepository.observeAllUsers()
        .toAdminUiStateFlow("ব্যবহারকারীর তালিকা লোড করা যায়নি।")

    val allOrders: StateFlow<UiState<List<Order>>> = adminRepository.observeAllOrders()
        .toAdminUiStateFlow("অর্ডার তালিকা লোড করা যায়নি।")

    val allCategories: StateFlow<UiState<List<Category>>> = adminRepository.observeAllCategories()
        .toAdminUiStateFlow("ক্যাটাগরি তালিকা লোড করা যায়নি।")

    val allProducts: StateFlow<UiState<List<Product>>> = adminRepository.observeAllProducts()
        .toAdminUiStateFlow("পণ্য তালিকা লোড করা যায়নি।")

    val adminNotifications: StateFlow<UiState<List<NotificationItem>>> =
        adminRepository.observeAdminNotifications()
            .toAdminUiStateFlow("নোটিফিকেশন লোড করা যায়নি।")

    val inventoryLogs: StateFlow<UiState<List<InventoryLog>>> =
        adminRepository.observeInventoryLogs()
            .toAdminUiStateFlow("ইনভেন্টরি লগ লোড করা যায়নি।")

    val activityLogs: StateFlow<UiState<List<AdminActivityLog>>> =
        adminRepository.observeAdminActivityLogs()
            .toAdminUiStateFlow("অ্যাক্টিভিটি লগ লোড করা যায়নি।")

    val dashboardStats: StateFlow<AdminDashboardStats> = combine(
        allProducts,
        allOrders,
        allUsers,
        adminNotifications
    ) { prodState, orderState, userState, notifState ->
        val products = (prodState as? UiState.Success)?.data ?: emptyList()
        val orders = (orderState as? UiState.Success)?.data ?: emptyList()
        val users = (userState as? UiState.Success)?.data ?: emptyList()
        val notifications = (notifState as? UiState.Success)?.data ?: emptyList()

        val completedOrdersList = orders.filter { it.status == OrderStatus.DELIVERED.code }
        val activePipelineOrders = orders.filter {
            it.status in setOf(
                OrderStatus.PENDING.code,
                OrderStatus.CONFIRMED.code,
                OrderStatus.PROCESSING.code,
                OrderStatus.SHIPPED.code
            )
        }
        val completedSales = completedOrdersList.sumOf { it.totalBdt }
        val pendingSales = activePipelineOrders.sumOf { it.totalBdt }

        AdminDashboardStats(
            totalProducts = products.size,
            totalOrders = orders.size,
            totalUsers = users.size,
            completedSalesBdt = completedSales,
            pendingSalesBdt = pendingSales,
            totalSalesBdt = completedSales + pendingSales,
            totalSoldItems = products.sumOf { it.soldQuantity },
            totalAvailableStock = products.sumOf { it.availableStock },
            totalReservedStock = products.sumOf { it.reservedQuantity },
            outOfStockProducts = products.count { it.availableStock <= 0L },
            lowStockProducts = products.count { it.availableStock in 1L..5L },
            pendingOrders = orders.count { it.status == OrderStatus.PENDING.code },
            confirmedOrders = orders.count { it.status == OrderStatus.CONFIRMED.code },
            processingOrders = orders.count { it.status == OrderStatus.PROCESSING.code },
            shippedOrders = orders.count { it.status == OrderStatus.SHIPPED.code },
            deliveredOrders = completedOrdersList.size,
            cancelledOrders = orders.count { it.status == OrderStatus.CANCELLED.code },
            unreadNotifications = notifications.count { !it.read }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardStats())

    private fun <T> Flow<T>.toAdminUiStateFlow(fallbackError: String): StateFlow<UiState<T>> {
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

    fun getSecondaryAuth(): FirebaseAuth = adminRepository.getSecondaryAuth()

    fun resetSecurityGate() {
        _sessionState.update {
            it.copy(
                isSecurityGateUnlocked = false,
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun verifySecurityGateCode(code: String): Boolean {
        return if (ValidationUtils.verifyAdminPortalCode(code)) {
            _sessionState.update {
                it.copy(
                    isSecurityGateUnlocked = true,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            refreshSecondaryAuthState()
            true
        } else {
            _sessionState.update {
                it.copy(
                    isSecurityGateUnlocked = false,
                    errorMessage = "সঠিক সিকিউরিটি কোড দিন।"
                )
            }
            false
        }
    }

    fun refreshSecondaryAuthState() {
        val verified = adminRepository.isSecondaryAdminSignedIn()
        val email = adminRepository.currentAdminEmail()
        val isMain = adminRepository.isCurrentMainAdmin()
        _sessionState.update {
            it.copy(
                isSecondaryGoogleVerified = verified,
                secondaryAdminEmail = email,
                isCheckingSettings = verified,
                isAuthorizedAdminGoogle = verified,
                secondaryAuthError = null,
                errorMessage = null
            )
        }
        if (verified) {
            viewModelScope.launch {
                val sellerRes = adminRepository.hasRegisteredSellerAdmin()
                val mainInitRes = if (isMain) adminRepository.hasInitializedSettings() else Result.success(false)
                _sessionState.update {
                    it.copy(
                        isCheckingSettings = false,
                        isAuthorizedAdminGoogle = true,
                        hasRegisteredSellerProfile = sellerRes.getOrDefault(false),
                        hasInitializedSettings = mainInitRes.getOrDefault(false),
                        secondaryAuthError = sellerRes.exceptionOrNull()?.let { err ->
                            if ((err as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                                "এই Google অ্যাকাউন্ট (${email ?: ""}) যাচাই করা যায়নি।"
                            } else null
                        }
                    )
                }
            }
        }
    }

    fun switchSecondaryAdminGoogleAccount() {
        adminRepository.signOutSecondaryAuthOnly()
        _sessionState.update {
            it.copy(
                isSecondaryGoogleVerified = false,
                isAuthorizedAdminGoogle = false,
                isCheckingSettings = false,
                hasRegisteredSellerProfile = false,
                secondaryAdminEmail = null,
                secondaryAuthError = null,
                hasInitializedSettings = false,
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun setLoading(loading: Boolean) {
        _sessionState.update { it.copy(isLoading = loading, errorMessage = null) }
    }

    fun setError(message: String?) {
        _sessionState.update { it.copy(isLoading = false, errorMessage = message) }
    }

    fun clearStatus() {
        _sessionState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    fun signUpSellerAdmin(
        adminName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        onSaveCredentialsPrompt: suspend (identifier: String, password: String) -> Unit
    ) {
        val check = ValidationUtils.validateSellerAdminSignUp(
            adminName = adminName,
            email = email,
            phone = phone,
            password = password,
            confirmPassword = confirmPassword
        )
        if (!check.isValid) {
            val err = check.adminNameError ?: check.emailError ?: check.phoneError
                ?: check.passwordError ?: check.confirmPasswordError ?: "সব তথ্য সঠিকভাবে পূরণ করুন।"
            setError(err)
            return
        }
        viewModelScope.launch {
            _sessionState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val res = adminRepository.registerSellerAdmin(adminName, email, phone, password)
            if (res.isSuccess) {
                val profile = res.getOrThrow()
                runCatching { onSaveCredentialsPrompt(profile.email, password) }
                _sessionState.update {
                    it.copy(
                        isLoading = false,
                        hasRegisteredSellerProfile = true,
                        isAdminAuthenticated = true,
                        authenticatedSellerAdmin = profile,
                        statusMessage = "সেলার অ্যাডমিন অ্যাকাউন্ট তৈরি ও লগইন সফল হয়েছে!"
                    )
                }
            } else {
                _sessionState.update {
                    it.copy(
                        isLoading = false,
                        isAdminAuthenticated = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage
                            ?: "সেলার অ্যাডমিন সাইন আপ ব্যর্থ হয়েছে।"
                    )
                }
            }
        }
    }

    fun loginSellerAdmin(
        emailOrPhone: String,
        password: String,
        offerSaveCredential: Boolean = true,
        onSaveCredentialsPrompt: suspend (identifier: String, password: String) -> Unit
    ) {
        val cleanInput = emailOrPhone.trim()
        if (!ValidationUtils.isValidEmailOrBangladeshPhone(cleanInput)) {
            setError("সঠিক ইমেইল অথবা বাংলাদেশি ফোন নাম্বার লিখুন।")
            return
        }
        if (password.isEmpty()) {
            setError("পাসওয়ার্ড লিখুন।")
            return
        }
        viewModelScope.launch {
            _sessionState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val res = adminRepository.loginSellerAdminWithEmailOrPhone(cleanInput, password)
            if (res.isSuccess) {
                val profile = res.getOrThrow()
                if (offerSaveCredential) {
                    runCatching { onSaveCredentialsPrompt(profile.email, password) }
                }
                _sessionState.update {
                    it.copy(
                        isLoading = false,
                        hasRegisteredSellerProfile = true,
                        isAdminAuthenticated = true,
                        authenticatedSellerAdmin = profile,
                        statusMessage = "স্বাগতম, ${profile.adminName}! অ্যাডমিন ড্যাশবোর্ড আনলক হয়েছে।"
                    )
                }
            } else {
                val msg = res.exceptionOrNull()?.message
                if (msg == "ADMIN_NOT_REGISTERED") {
                    _sessionState.update {
                        it.copy(
                            isLoading = false,
                            isAdminAuthenticated = false,
                            hasRegisteredSellerProfile = false,
                            errorMessage = "এই Google অ্যাকাউন্টে কোনো সেলার অ্যাডমিন নিবন্ধন নেই। অনুগ্রহ করে 'সাইন আপ' ট্যাব থেকে অ্যাকাউন্ট তৈরি করুন।"
                        )
                    }
                } else {
                    _sessionState.update {
                        it.copy(
                            isLoading = false,
                            isAdminAuthenticated = false,
                            errorMessage = msg ?: "ইমেইল/ফোন নাম্বার অথবা পাসওয়ার্ড সঠিক নয়।"
                        )
                    }
                }
            }
        }
    }

    fun resetSellerAdminPassword(
        emailOrPhone: String,
        newPassword: String,
        confirmPassword: String,
        onSaveCredentialsPrompt: suspend (identifier: String, password: String) -> Unit
    ) {
        if (newPassword != confirmPassword) {
            setError("নতুন পাসওয়ার্ড দুটি মিলছে না।")
            return
        }
        viewModelScope.launch {
            _sessionState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val res = adminRepository.resetCurrentSellerAdminPassword(emailOrPhone, newPassword)
            if (res.isSuccess) {
                val profile = res.getOrThrow()
                runCatching { onSaveCredentialsPrompt(profile.email, newPassword) }
                _sessionState.update {
                    it.copy(
                        isLoading = false,
                        isAdminAuthenticated = true,
                        authenticatedSellerAdmin = profile,
                        statusMessage = "পাসওয়ার্ড রিসেট ও লগইন সফল হয়েছে!"
                    )
                }
            } else {
                _sessionState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage
                            ?: "পাসওয়ার্ড রিসেট করা যায়নি।"
                    )
                }
            }
        }
    }

    fun loginAdmin(loginId: String, password: String) {
        viewModelScope.launch {
            _sessionState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val res = adminRepository.verifyAdminCredentials(loginId, password)
            if (res.isSuccess) {
                _sessionState.update {
                    it.copy(
                        isLoading = false,
                        isAdminAuthenticated = true,
                        verifiedAdminSettings = res.getOrNull(),
                        statusMessage = "SAIDIA SN Admin ড্যাশবোর্ডে স্বাগতম!"
                    )
                }
            } else {
                val msg = res.exceptionOrNull()?.message
                _sessionState.update {
                    it.copy(
                        isLoading = false,
                        isAdminAuthenticated = false,
                        errorMessage = msg ?: "Admin Login ID অথবা Password সঠিক নয়।"
                    )
                }
            }
        }
    }

    fun initializeFirstTimeAdminCredentials(loginId: String, password: String, displayName: String) {
        viewModelScope.launch {
            _sessionState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val res = adminRepository.initializeMainAdminSettings(loginId, password, displayName)
            if (res.isSuccess) {
                _sessionState.update {
                    it.copy(
                        isLoading = false,
                        hasInitializedSettings = true,
                        isAdminAuthenticated = true,
                        verifiedAdminSettings = res.getOrNull(),
                        statusMessage = "SAIDIA SN Admin ড্যাশবোর্ডে স্বাগতম!"
                    )
                }
            } else {
                _sessionState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage
                            ?: "অ্যাডমিন সেটআপ সম্পন্ন করা যায়নি।"
                    )
                }
            }
        }
    }

    fun saveCategory(
        categoryId: String?,
        nameBn: String,
        nameEn: String,
        iconName: String,
        imageUrl: String,
        sortOrder: Long,
        active: Boolean
    ) {
        launchAdminMutation("ক্যাটাগরি সংরক্ষিত হয়েছে!") {
            adminRepository.saveCategory(categoryId, nameBn, nameEn, iconName, imageUrl, sortOrder, active)
        }
    }

    fun toggleCategoryPublish(category: Category) {
        launchAdminMutation(
            if (category.active) "ক্যাটাগরি আনপাবলিশ হয়েছে।" else "ক্যাটাগরি পাবলিশ হয়েছে।"
        ) {
            adminRepository.toggleCategoryPublish(category)
        }
    }

    fun deleteCategory(category: Category) {
        launchAdminMutation("ক্যাটাগরি মুছে ফেলা হয়েছে।") {
            adminRepository.deleteCategory(category)
        }
    }

    fun saveProduct(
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
    ) {
        launchAdminMutation(
            if (productId == null) "নতুন পণ্য সফলভাবে যোগ হয়েছে!" else "পণ্যের তথ্য আপডেট হয়েছে!"
        ) {
            adminRepository.saveProduct(
                productId, titleBn, titleEn, description, categoryId, images,
                discountPriceBdt, originalPriceBdt, stockQuantity, badgeText,
                featured, newArrival, active
            )
        }
    }

    fun adjustProductStock(productId: String, addDelta: Long, note: String) {
        launchAdminMutation("স্টক সফলভাবে আপডেট হয়েছে!") {
            adminRepository.adjustProductStock(productId, addDelta, note)
        }
    }

    fun toggleProductPublish(product: Product) {
        launchAdminMutation(
            if (product.active) "পণ্যটি আনপাবলিশ করা হয়েছে।" else "পণ্যটি পাবলিশ করা হয়েছে।"
        ) {
            adminRepository.toggleProductPublish(product)
        }
    }

    fun deleteProduct(product: Product) {
        launchAdminMutation("পণ্যটি মুছে ফেলা হয়েছে।") {
            adminRepository.deleteProduct(product)
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        launchAdminMutation("অর্ডার স্ট্যাটাস '${status.labelBn}' এ আপডেট হয়েছে।") {
            adminRepository.updateOrderStatus(orderId, status)
        }
    }

    fun verifyOrderPayment(orderId: String, verified: Boolean) {
        launchAdminMutation(
            if (verified) "পেমেন্ট ভেরিফাই সম্পন্ন হয়েছে।" else "পেমেন্ট ব্যর্থ হিসেবে চিহ্নিত হয়েছে।"
        ) {
            adminRepository.verifyOrderPayment(orderId, verified)
        }
    }

    fun toggleUserSuspension(user: UserProfile, suspended: Boolean) {
        launchAdminMutation(
            if (suspended) "অ্যাকাউন্ট সাময়িকভাবে স্থগিত করা হয়েছে।" else "অ্যাকাউন্ট পুনরায় সক্রিয় করা হয়েছে।"
        ) {
            adminRepository.toggleUserSuspension(user, suspended)
        }
    }

    fun saveStoreConfig(config: StoreConfig) {
        launchAdminMutation("দোকানের সেটিংস সফলভাবে সংরক্ষিত হয়েছে!") {
            adminRepository.saveStoreConfig(config)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            adminRepository.markAdminNotificationRead(id)
        }
    }

    fun updateDisplayName(newName: String) {
        launchAdminMutation("অ্যাডমিন নাম আপডেট হয়েছে।") {
            adminRepository.updateAdminDisplayName(newName)
        }
    }

    fun updateProfileImage(dataUri: String) {
        launchAdminMutation("অ্যাডমিন প্রোফাইল ছবি আপডেট হয়েছে।") {
            adminRepository.updateAdminProfileImage(dataUri)
        }
    }

    fun changeAdminPassword(currentPassword: String, newPassword: String) {
        launchAdminMutation("অ্যাডমিন পাসওয়ার্ড সফলভাবে পরিবর্তিত হয়েছে।") {
            adminRepository.changeAdminPassword(currentPassword, newPassword)
        }
    }

    fun seedStarterCatalog() {
        launchAdminMutation("স্টার্টার ক্যাটাগরি, পণ্য ও স্টোর সেটিংস যোগ/আপডেট হয়েছে!") {
            adminRepository.seedStarterCatalog()
        }
    }

    private fun launchAdminMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _sessionState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val res = block()
            _sessionState.update {
                if (res.isSuccess) {
                    it.copy(isLoading = false, statusMessage = successMessage)
                } else {
                    it.copy(
                        isLoading = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage ?: "অপারেশন ব্যর্থ হয়েছে।"
                    )
                }
            }
        }
    }

    fun logoutAdmin(onLoggedOut: () -> Unit) {
        GoogleCredentialHelper.signOutAdminOnly(
            adminAuth = adminRepository.getSecondaryAuth(),
            scope = viewModelScope
        ) {
            _sessionState.value = AdminSessionUiState(
                isSecurityGateUnlocked = false,
                isAdminAuthenticated = false,
                isSecondaryGoogleVerified = false,
                isAuthorizedAdminGoogle = false,
                hasRegisteredSellerProfile = false,
                secondaryAdminEmail = null,
                authenticatedSellerAdmin = null
            )
            onLoggedOut()
        }
    }
}
