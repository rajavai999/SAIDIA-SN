package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class OrderStatus(val code: String, val labelBn: String) {
    PENDING("PENDING", "অপেক্ষমান"),
    CONFIRMED("CONFIRMED", "নিশ্চিত হয়েছে"),
    PROCESSING("PROCESSING", "প্রস্তুত হচ্ছে"),
    SHIPPED("SHIPPED", "ডেলিভারির পথে"),
    DELIVERED("DELIVERED", "ডেলিভারি সম্পন্ন"),
    CANCELLED("CANCELLED", "বাতিল করা হয়েছে");

    companion object {
        fun fromCode(code: String): OrderStatus =
            entries.firstOrNull { it.code == code } ?: PENDING
    }
}

enum class PaymentMethod(val code: String, val labelBn: String) {
    COD("COD", "ক্যাশ অন ডেলিভারি (COD)"),
    BKASH("BKASH", "বিকাশ (bKash)"),
    NAGAD("NAGAD", "নগদ (Nagad)");

    companion object {
        fun fromCode(code: String): PaymentMethod =
            entries.firstOrNull { it.code == code } ?: COD
    }
}

enum class PaymentStatus(val code: String, val labelBn: String) {
    COD_PENDING("COD_PENDING", "ডেলিভারিতে পরিশোধযোগ্য"),
    PENDING_VERIFICATION("PENDING_VERIFICATION", "পেমেন্ট যাচাই অপেক্ষমান"),
    VERIFIED("VERIFIED", "পেমেন্ট ভেরিফাইড"),
    FAILED("FAILED", "পেমেন্ট ব্যর্থ");

    companion object {
        fun fromCode(code: String): PaymentStatus =
            entries.firstOrNull { it.code == code } ?: COD_PENDING
    }
}

enum class ProductSortOption(val labelBn: String) {
    ALL("সব"),
    NEWEST("নতুন"),
    LOWEST_PRICE("কম দাম"),
    HIGHEST_PRICE("বেশি দাম"),
    BEST_SELLING("বেস্ট সেলিং"),
    DISCOUNT("ডিসকাউন্ট"),
    IN_STOCK_ONLY("স্টকে আছে")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val phone: String = "",
    val profileImage: String = "",
    val defaultDistrict: String = "",
    val defaultThana: String = "",
    val defaultAddress: String = "",
    val suspended: Boolean = false,
    val role: String = "USER",
    val emailVerified: Boolean = false,
    val authProvider: String = "GOOGLE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSecurity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val iconName: String = "category",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val description: String = "",
    val categoryId: String = "",
    val images: List<String> = emptyList(),
    val imageUrl: String = "",
    val priceBdt: Double = 0.0,
    val originalPriceBdt: Double = 0.0,
    val discountPercent: Long = 0L,
    val rating: Double = 4.5,
    val reviewCount: Long = 0L,
    val badgeText: String = "",
    val featured: Boolean = false,
    val newArrival: Boolean = true,
    val initialStock: Long = 0L,
    val totalStockAdded: Long = 0L,
    val soldQuantity: Long = 0L,
    val reservedQuantity: Long = 0L,
    val availableStock: Long = 0L,
    val inStock: Boolean = true,
    val active: Boolean = true,
    val createdBy: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun galleryImages(): List<String> {
        val list = images.filter { it.isNotBlank() }
        if (list.isNotEmpty()) return list
        return if (imageUrl.isNotBlank()) listOf(imageUrl) else emptyList()
    }

    fun primaryImage(): String = images.firstOrNull { it.isNotBlank() } ?: imageUrl

    fun effectiveAvailableStock(): Long = availableStock.coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val titleBn: String = "",
    val priceBdt: Double = 0.0,
    val imageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val titleBn: String = "",
    val priceBdt: Double = 0.0,
    val quantity: Long = 1L,
    val selected: Boolean = true,
    val imageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val titleBn: String = "",
    val priceBdt: Double = 0.0,
    val quantity: Long = 1L,
    val imageUrl: String = ""
)

@Keep
@IgnoreExtraProperties
data class OrderStatusStep(
    val status: String = "PENDING",
    val note: String = "",
    val timestampMillis: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val phone: String = "",
    val district: String = "",
    val thana: String = "",
    val fullAddress: String = "",
    val items: List<OrderLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryCharge: Double = 0.0,
    val totalBdt: Double = 0.0,
    val itemCount: Long = 1L,
    val paymentMethod: String = "COD",
    val paymentTransactionId: String = "",
    val paymentStatus: String = "COD_PENDING",
    val status: String = "PENDING",
    val statusHistory: List<OrderStatusStep> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "",
    val adminIdentityKey: String = "",
    val adminIdHash: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val displayName: String = "Main Admin",
    val profileImage: String = "",
    val role: String = "MAIN_ADMIN",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SellerAdminProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val adminName: String = "",
    val email: String = "",
    val emailLower: String = "",
    val phone: String = "",
    val phoneHash: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val role: String = "SELLER_ADMIN",
    val active: Boolean = true,
    val profileImage: String = "",
    val authProvider: String = "GOOGLE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    @DocumentId val id: String = "store_config",
    val storeName: String = "SAIDIA SN",
    val storeDescription: String = "Your Shopping, Your Choice.",
    val storeContact: String = "01700000000",
    val storeLogo: String = "",
    val insideDhakaCharge: Double = 60.0,
    val outsideDhakaCharge: Double = 120.0,
    val customDeliveryCharge: Double = 0.0,
    val bkashNumber: String = "01700000000",
    val nagadNumber: String = "01800000000",
    val paymentInstructions: String = "উপরের নাম্বারে Send Money করে Transaction ID (TxID) লিখে অর্ডার কনফার্ম করুন।",
    val promoTitle: String = "ঈদ ও সিজনাল স্পেশাল অফার",
    val promoSubtitle: String = "সেরা কালেকশনে ৫০% পর্যন্ত আকর্ষণীয় ছাড়!",
    val promoImageUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientType: String = "USER",
    val targetUserId: String = "",
    val titleBn: String = "",
    val bodyBn: String = "",
    val category: String = "ORDER",
    val referenceId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryLog(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val changeType: String = "ADJUST",
    val quantityDelta: Long = 0L,
    val previousAvailable: Long = 0L,
    val newAvailable: Long = 0L,
    val actorId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminActivityLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminName: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
