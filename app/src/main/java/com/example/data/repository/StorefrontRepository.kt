package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.ValidationUtils
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.NotificationItem
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.StoreConfig
import com.example.data.model.WishlistItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StorefrontRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")
    }

    private fun safeFirestoreImage(url: String): String {
        return if (url.length <= 180_000) url else ""
    }

    fun observeCategories(): Flow<List<Category>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "categories"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Category::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path, auth)
                    }
                    throw error
                }
        )
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "products"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Product::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path, auth)
                    }
                    throw error
                }
        )
    }

    fun observeStoreConfig(): Flow<StoreConfig> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(StoreConfig())
            return@flow
        }
        val path = "admin_settings/store_config"
        emitAll(
            db.collection("admin_settings").document("store_config")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StoreConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: StoreConfig()
                    } else {
                        StoreConfig()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path, auth)
                    }
                    emit(StoreConfig())
                }
        )
    }

    fun observeWishlist(userId: String): Flow<List<WishlistItem>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "wishlists/$userId/items"
        emitAll(
            db.collection("wishlists").document(userId).collection("items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WishlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path, auth)
                    }
                    throw error
                }
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CartItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path, auth)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<Order>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path, auth)
                    }
                    throw error
                }
        )
    }

    fun observeUserNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "notifications"
        emitAll(
            db.collection(path)
                .whereEqualTo("recipientType", "USER")
                .whereEqualTo("targetUserId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NotificationItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path, auth)
                    }
                    throw error
                }
        )
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            require(notificationId.isNotBlank())
            db.collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(product: Product, currentlyWishlisted: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "wishlists/${uid ?: "unauth"}/items/${product.id}"
        return try {
            val currentUid = requireUserId()
            require(product.id.isNotBlank()) { "পণ্য আইডি খালি হতে পারবে না।" }
            val docRef = db.collection("wishlists").document(currentUid)
                .collection("items").document(product.id)
            if (currentlyWishlisted) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to currentUid,
                        "productId" to product.id,
                        "titleBn" to product.titleBn.take(160),
                        "priceBdt" to product.priceBdt,
                        "imageUrl" to safeFirestoreImage(product.primaryImage()),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun addToCart(product: Product, addQuantity: Long = 1L): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/cart/${product.id}"
        return try {
            val currentUid = requireUserId()
            require(product.id.isNotBlank()) { "পণ্য আইডি খালি হতে পারবে না।" }
            require(addQuantity >= 1L) { "সঠিক পরিমাণ নির্বাচন করুন।" }

            val liveProductSnap = db.collection("products").document(product.id).get().await()
            val liveProduct = liveProductSnap.toObject(Product::class.java)
                ?: return Result.failure(IllegalStateException("পণ্যটি আর পাওয়া যাচ্ছে না।"))
            if (!liveProduct.active || liveProduct.availableStock <= 0L) {
                return Result.failure(IllegalStateException("দুঃখিত, এই পণ্যটি বর্তমানে স্টক আউট।"))
            }

            val docRef = db.collection("users").document(currentUid)
                .collection("cart").document(product.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val currentQty = existing.getLong("quantity") ?: 1L
                val targetQty = currentQty + addQuantity
                if (targetQty > liveProduct.availableStock) {
                    return Result.failure(
                        IllegalStateException("সর্বোচ্চ ${liveProduct.availableStock} টি স্টকে আছে।")
                    )
                }
                docRef.update(
                    mapOf(
                        "quantity" to targetQty.coerceAtMost(99L),
                        "selected" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                if (addQuantity > liveProduct.availableStock) {
                    return Result.failure(
                        IllegalStateException("সর্বোচ্চ ${liveProduct.availableStock} টি স্টকে আছে।")
                    )
                }
                docRef.set(
                    mapOf(
                        "userId" to currentUid,
                        "productId" to liveProduct.id,
                        "titleBn" to liveProduct.titleBn.take(160),
                        "priceBdt" to liveProduct.priceBdt,
                        "quantity" to addQuantity.coerceIn(1L, 99L),
                        "selected" to true,
                        "imageUrl" to safeFirestoreImage(liveProduct.primaryImage()),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(
        productId: String,
        newQuantity: Long,
        maxStockHint: Long? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/cart/$productId"
        return try {
            val currentUid = requireUserId()
            require(productId.isNotBlank())
            val docRef = db.collection("users").document(currentUid)
                .collection("cart").document(productId)
            if (newQuantity <= 0L) {
                docRef.delete().await()
            } else {
                val prodSnap = db.collection("products").document(productId).get().await()
                val available = prodSnap.getLong("availableStock") ?: maxStockHint ?: 99L
                if (newQuantity > available) {
                    return Result.failure(
                        IllegalStateException("দুঃখিত, এই পণ্যটি সর্বোচ্চ $available টি স্টকে আছে।")
                    )
                }
                docRef.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1L, 99L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun toggleCartItemSelected(productId: String, selected: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/cart/$productId"
        return try {
            val currentUid = requireUserId()
            require(productId.isNotBlank())
            db.collection("users").document(currentUid)
                .collection("cart").document(productId)
                .update(
                    mapOf(
                        "selected" to selected,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun removeCartItem(productId: String): Result<Unit> {
        return updateCartQuantity(productId, 0L)
    }

    suspend fun placeOrderTransactional(
        orderId: String,
        requestedItems: List<CartItem>,
        removeFromCart: Boolean,
        customerName: String,
        phone: String,
        district: String,
        thana: String,
        fullAddress: String,
        paymentMethod: String,
        transactionId: String
    ): Result<String> {
        val path = "orders/$orderId"
        return try {
            val currentUid = requireUserId()
            require(orderId.isNotBlank()) { "অর্ডার আইডি সঠিক নয়।" }
            require(requestedItems.isNotEmpty()) { "অর্ডার করার জন্য অন্তত একটি পণ্য নির্বাচন করুন।" }

            val normalizedPhone = ValidationUtils.normalizeBangladeshPhone(phone)
            val validation = ValidationUtils.validateCheckout(
                customerName = customerName,
                phone = normalizedPhone,
                district = district,
                thana = thana,
                fullAddress = fullAddress,
                paymentMethod = paymentMethod,
                transactionId = transactionId
            )
            if (!validation.isValid) {
                val firstErr = listOfNotNull(
                    validation.customerNameError,
                    validation.phoneError,
                    validation.districtError,
                    validation.thanaError,
                    validation.fullAddressError,
                    validation.transactionIdError
                ).firstOrNull() ?: "সঠিক তথ্য দিন।"
                return Result.failure(IllegalArgumentException(firstErr))
            }

            db.runTransaction { tx ->
                val userSnap = tx.get(db.collection("users").document(currentUid))
                if (userSnap.getBoolean("suspended") == true) {
                    throw IllegalStateException("আপনার অ্যাকাউন্টটি সাময়িকভাবে স্থগিত করা হয়েছে।")
                }

                val orderRef = db.collection("orders").document(orderId)
                if (tx.get(orderRef).exists()) {
                    throw IllegalStateException("এই অর্ডারটি ইতিমধ্যে কনফার্ম হয়েছে।")
                }

                val configSnap = tx.get(db.collection("admin_settings").document("store_config"))
                val insideDhaka = configSnap.getDouble("insideDhakaCharge") ?: 60.0
                val outsideDhaka = configSnap.getDouble("outsideDhakaCharge") ?: 120.0
                val customDelivery = configSnap.getDouble("customDeliveryCharge") ?: 0.0
                val deliveryCharge = ValidationUtils.computeDeliveryCharge(
                    district = district,
                    insideDhakaCharge = insideDhaka,
                    outsideDhakaCharge = outsideDhaka,
                    customDeliveryCharge = customDelivery
                )

                data class ProductPrep(
                    val ref: com.google.firebase.firestore.DocumentReference,
                    val product: Product,
                    val qty: Long,
                    val newAvailable: Long,
                    val newReserved: Long
                )

                val prepped = mutableListOf<ProductPrep>()
                for (req in requestedItems) {
                    val pRef = db.collection("products").document(req.productId)
                    val pSnap = tx.get(pRef)
                    val prod = pSnap.toObject(Product::class.java)
                        ?: throw IllegalStateException("${req.titleBn} পণ্যটি আর পাওয়া যাচ্ছে না।")
                    if (!prod.active) {
                        throw IllegalStateException("${prod.titleBn} বর্তমানে বিক্রয়ের জন্য উন্মুক্ত নয়।")
                    }
                    val currentAvail = pSnap.getLong("availableStock") ?: 0L
                    val currentReserved = pSnap.getLong("reservedQuantity") ?: 0L
                    if (currentAvail < req.quantity) {
                        throw IllegalStateException(
                            "${prod.titleBn} পণ্যের পর্যাপ্ত স্টক নেই (উপলব্ধ: $currentAvail টি)।"
                        )
                    }
                    prepped.add(
                        ProductPrep(
                            ref = pRef,
                            product = prod,
                            qty = req.quantity,
                            newAvailable = currentAvail - req.quantity,
                            newReserved = currentReserved + req.quantity
                        )
                    )
                }

                // Authoritative line items & totals using live Firestore prices
                val orderItemsMap = prepped.map { p ->
                    mapOf(
                        "productId" to p.product.id,
                        "titleBn" to p.product.titleBn.take(160),
                        "priceBdt" to p.product.priceBdt,
                        "quantity" to p.qty,
                        "imageUrl" to safeFirestoreImage(p.product.primaryImage())
                    )
                }
                val subtotal = prepped.sumOf { it.product.priceBdt * it.qty }
                val totalBdt = subtotal + deliveryCharge
                val itemCount = prepped.sumOf { it.qty }.coerceIn(1L, 500L)
                val paymentStatus = if (paymentMethod == "COD") "COD_PENDING" else "PENDING_VERIFICATION"

                // Perform all writes after reads
                prepped.forEach { p ->
                    tx.update(
                        p.ref,
                        mapOf(
                            "reservedQuantity" to p.newReserved,
                            "availableStock" to p.newAvailable,
                            "inStock" to (p.newAvailable > 0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val logId = "inv_${orderId}_${p.product.id}"
                    tx.set(
                        db.collection("inventory_logs").document(logId),
                        mapOf(
                            "productId" to p.product.id,
                            "productName" to p.product.titleBn.take(160),
                            "changeType" to "RESERVE",
                            "quantityDelta" to -p.qty,
                            "previousAvailable" to (p.newAvailable + p.qty),
                            "newAvailable" to p.newAvailable,
                            "actorId" to currentUid,
                            "note" to "অর্ডার #$orderId এর জন্য স্টক রিজার্ভ",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (p.newAvailable <= 5L) {
                        val stockNotifId = "stock_${orderId}_${p.product.id}"
                        tx.set(
                            db.collection("notifications").document(stockNotifId),
                            mapOf(
                                "recipientType" to "ADMIN",
                                "targetUserId" to "ADMIN",
                                "titleBn" to if (p.newAvailable == 0L) "স্টক শেষ হয়েছে!" else "লো স্টক সতর্কতা",
                                "bodyBn" to "${p.product.titleBn} পণ্যের স্টক বর্তমানে ${p.newAvailable} টি।",
                                "category" to "STOCK",
                                "referenceId" to p.product.id,
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                tx.set(
                    orderRef,
                    mapOf(
                        "userId" to currentUid,
                        "customerName" to customerName.trim(),
                        "phone" to normalizedPhone,
                        "district" to district.trim(),
                        "thana" to thana.trim(),
                        "fullAddress" to fullAddress.trim(),
                        "items" to orderItemsMap,
                        "subtotal" to subtotal,
                        "deliveryCharge" to deliveryCharge,
                        "totalBdt" to totalBdt,
                        "itemCount" to itemCount,
                        "paymentMethod" to paymentMethod,
                        "paymentTransactionId" to transactionId.trim(),
                        "paymentStatus" to paymentStatus,
                        "status" to OrderStatus.PENDING.code,
                        "statusHistory" to listOf(
                            mapOf(
                                "status" to OrderStatus.PENDING.code,
                                "note" to "অর্ডার সফলভাবে গৃহীত হয়েছে।",
                                "timestampMillis" to System.currentTimeMillis()
                            )
                        ),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (removeFromCart) {
                    requestedItems.forEach { item ->
                        val cartDoc = db.collection("users").document(currentUid)
                            .collection("cart").document(item.productId)
                        tx.delete(cartDoc)
                    }
                }

                val notifId = "ord_admin_${orderId}"
                tx.set(
                    db.collection("notifications").document(notifId),
                    mapOf(
                        "recipientType" to "ADMIN",
                        "targetUserId" to "ADMIN",
                        "titleBn" to if (paymentMethod == "COD") "নতুন অর্ডার এসেছে (#${orderId.takeLast(6)})" else "নতুন অর্ডার ও পেমেন্ট যাচাই (#${orderId.takeLast(6)})",
                        "bodyBn" to "${customerName.trim()} • ৳${totalBdt.toInt()} • $district",
                        "category" to if (paymentMethod == "COD") "ORDER" else "PAYMENT",
                        "referenceId" to orderId,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val currentUid = requireUserId()
            db.runTransaction { tx ->
                val orderRef = db.collection("orders").document(orderId)
                val orderSnap = tx.get(orderRef)
                val order = orderSnap.toObject(Order::class.java)
                    ?: throw IllegalStateException("অর্ডার পাওয়া যায়নি।")
                if (order.userId != currentUid) {
                    throw IllegalStateException("এই অর্ডার বাতিল করার অনুমতি নেই।")
                }
                if (order.status != OrderStatus.PENDING.code) {
                    throw IllegalStateException("শুধুমাত্র অপেক্ষমান (PENDING) অর্ডার বাতিল করা যায়।")
                }

                data class RestorePrep(
                    val ref: com.google.firebase.firestore.DocumentReference,
                    val title: String,
                    val productId: String,
                    val prevAvail: Long,
                    val newAvail: Long,
                    val newReserved: Long,
                    val delta: Long
                )

                val restores = mutableListOf<RestorePrep>()
                for (item in order.items) {
                    val pRef = db.collection("products").document(item.productId)
                    val pSnap = tx.get(pRef)
                    if (pSnap.exists()) {
                        val avail = pSnap.getLong("availableStock") ?: 0L
                        val reserved = pSnap.getLong("reservedQuantity") ?: 0L
                        val restoreQty = minOf(item.quantity, reserved).coerceAtLeast(0L)
                        if (restoreQty > 0L) {
                            restores.add(
                                RestorePrep(
                                    ref = pRef,
                                    title = item.titleBn,
                                    productId = item.productId,
                                    prevAvail = avail,
                                    newAvail = avail + restoreQty,
                                    newReserved = reserved - restoreQty,
                                    delta = restoreQty
                                )
                            )
                        }
                    }
                }

                restores.forEach { r ->
                    tx.update(
                        r.ref,
                        mapOf(
                            "reservedQuantity" to r.newReserved,
                            "availableStock" to r.newAvail,
                            "inStock" to (r.newAvail > 0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        db.collection("inventory_logs").document("cancel_${orderId}_${r.productId}_${UUID.randomUUID().toString().take(4)}"),
                        mapOf(
                            "productId" to r.productId,
                            "productName" to r.title.take(160),
                            "changeType" to "RESTORE",
                            "quantityDelta" to r.delta,
                            "previousAvailable" to r.prevAvail,
                            "newAvailable" to r.newAvail,
                            "actorId" to currentUid,
                            "note" to "কাস্টমার অর্ডার #$orderId বাতিল করেছেন",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val updatedHistory = order.statusHistory.map {
                    mapOf("status" to it.status, "note" to it.note, "timestampMillis" to it.timestampMillis)
                } + mapOf(
                    "status" to OrderStatus.CANCELLED.code,
                    "note" to "কাস্টমার কর্তৃক অর্ডার বাতিল করা হয়েছে।",
                    "timestampMillis" to System.currentTimeMillis()
                )

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to OrderStatus.CANCELLED.code,
                        "statusHistory" to updatedHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }
}
