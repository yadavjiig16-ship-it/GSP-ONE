package com.example.data

import android.content.Context
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class GspMartRepository(
    context: Context,
) {
    private val appContext = context.applicationContext

    private fun resolveDbOrNull(): FirebaseFirestore? =
        FirebaseBootstrap.getFirestore(appContext)

    private fun requireDb(): FirebaseFirestore =
        resolveDbOrNull() ?: throw IllegalStateException(
            FirebaseBootstrap.lastInitError
                ?: "Firebase database could not be initialized. Please verify google-services.json and restart the app."
        )

    // --- REALTIME STREAMS ---

    fun observeStoreSettings(): Flow<StoreSettings> = flow {
        val firestore = resolveDbOrNull()
        if (firestore == null) {
            emit(StoreSettings())
            return@flow
        }
        val path = "store_settings/config"
        emitAll(
            firestore.collection("store_settings").document("config")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        runCatching {
                            snapshot.toObject(
                                StoreSettings::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }.getOrNull() ?: StoreSettings()
                    } else {
                        StoreSettings()
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeCategories(): Flow<List<Category>> = flow {
        val firestore = requireDb()
        val path = "categories"
        emitAll(
            firestore.collection("categories")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        runCatching {
                            doc.toObject(
                                Category::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }.getOrNull()
                    }.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        val firestore = requireDb()
        val path = "products"
        emitAll(
            firestore.collection("products")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        runCatching {
                            doc.toObject(
                                Product::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }.getOrNull()
                    }.sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeOrders(): Flow<List<Order>> = flow {
        val firestore = requireDb()
        val path = "orders"
        emitAll(
            firestore.collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        runCatching {
                            doc.toObject(
                                Order::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }.getOrNull()
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCustomerAccount(mobile: String): Flow<CustomerAccount?> = flow {
        val firestore = resolveDbOrNull()
        if (firestore == null) {
            emit(null)
            return@flow
        }
        val path = "customer_accounts/$mobile"
        emitAll(
            firestore.collection("customer_accounts").document(mobile)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        runCatching {
                            snapshot.toObject(
                                CustomerAccount::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }.getOrNull()
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, mobile)
                    throw error
                }
        )
    }

    private fun logStreamError(
        error: Throwable,
        op: OperationType,
        path: String,
        activeMobile: String? = null,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null) {
            handleFirestoreError(exceptionToLog, op, path, activeMobile)
        }
    }

    // --- INITIAL STORE SEEDING ---

    suspend fun ensureInitialCatalogSeeded(): Result<Unit> {
        var currentPath = "store_settings/config"
        return try {
            val firestore = requireDb()
            val settingsRef = firestore.collection("store_settings").document("config")
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                val settingsPayload = mapOf(
                    "brandName" to "GSP Mart",
                    "accentColorHex" to "#F59E0B",
                    "deliveryFee" to 30L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                settingsRef.set(settingsPayload).await()
            }

            currentPath = "categories"
            val existingCats = firestore.collection("categories").limit(1).get().await()
            if (existingCats.isEmpty) {
                val defaultCategories = listOf(
                    Triple("cat_rice_atta", "Rice & Atta", "🌾"),
                    Triple("cat_dal_pulses", "Dal & Pulses", "🫘"),
                    Triple("cat_dairy_ghee", "Dairy & Ghee", "🥛"),
                    Triple("cat_snacks_sweets", "Snacks & Sweets", "🍪"),
                )
                for ((docId, name, icon) in defaultCategories) {
                    val payload = mapOf(
                        "name" to name,
                        "icon" to icon,
                        "imageBase64" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    firestore.collection("categories").document(docId).set(payload).await()
                }
            }

            currentPath = "products"
            val existingProds = firestore.collection("products").limit(1).get().await()
            if (existingProds.isEmpty) {
                val defaultProducts = listOf(
                    listOf("prod_atta_10kg", "Aashirvaad Shudh Chakki Atta (10kg)", "Rice & Atta", 465L, 15L),
                    listOf("prod_amul_ghee_1l", "Amul Pure Cow Desi Ghee (1L)", "Dairy & Ghee", 615L, 10L),
                    listOf("prod_toor_dal_1kg", "Tata Sampann Unpolished Toor Dal (1kg)", "Dal & Pulses", 185L, 12L),
                    listOf("prod_good_day_pack", "Britannia Good Day Cashew Pack (600g)", "Snacks & Sweets", 120L, 10L),
                )
                for (item in defaultProducts) {
                    val docId = item[0] as String
                    val payload = mapOf(
                        "name" to (item[1] as String),
                        "category" to (item[2] as String),
                        "price" to (item[3] as Long),
                        "discount" to (item[4] as Long),
                        "imageBase64" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    firestore.collection("products").document(docId).set(payload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    // --- CUSTOMER MOBILE + PASSWORD AUTHENTICATION ---

    suspend fun signUpCustomerAccount(
        mobile: String,
        displayName: String,
        password: String,
    ): Result<CustomerAccount> {
        val cleanMobile = mobile.trim()
        val path = "customer_accounts/$cleanMobile"
        return try {
            val firestore = requireDb()
            require(cleanMobile.matches(Regex("^[0-9]{10}$"))) {
                "Please enter a valid 10-digit mobile number."
            }
            require(password.length >= 6) {
                "Password must be at least 6 characters."
            }
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) {
                "Please enter your full name."
            }
            val docRef = firestore.collection("customer_accounts").document(cleanMobile)
            val existingDoc = docRef.get().await()
            if (existingDoc.exists()) {
                return Result.failure(
                    IllegalStateException("This mobile number is already registered. Please log in with your password.")
                )
            }
            val hashed = PasswordSecurity.hashPassword(password)
            val payload = mapOf(
                "mobile" to cleanMobile,
                "displayName" to cleanName,
                "passwordSalt" to hashed.saltBase64,
                "passwordHash" to hashed.hashBase64,
                "addressName" to cleanName,
                "addressPhone" to cleanMobile,
                "addressHouse" to "",
                "addressCity" to "",
                "addressPincode" to "",
                "cartProductIds" to emptyList<String>(),
                "cartQuantities" to emptyList<Long>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            val created = runCatching {
                docRef.get().await()
                    .toObject(CustomerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrNull() ?: CustomerAccount(
                id = cleanMobile,
                mobile = cleanMobile,
                displayName = cleanName,
                passwordSalt = hashed.saltBase64,
                passwordHash = hashed.hashBase64,
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, cleanMobile)
            Result.failure(e)
        }
    }

    suspend fun loginCustomerAccount(
        mobile: String,
        password: String,
    ): Result<CustomerAccount> {
        val cleanMobile = mobile.trim()
        val path = "customer_accounts/$cleanMobile"
        return try {
            val firestore = requireDb()
            require(cleanMobile.matches(Regex("^[0-9]{10}$"))) {
                "Please enter a valid 10-digit mobile number."
            }
            val docRef = firestore.collection("customer_accounts").document(cleanMobile)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(
                    IllegalArgumentException("No account found for $cleanMobile. Please Sign Up first.")
                )
            }
            val account = runCatching {
                snap.toObject(
                    CustomerAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }.getOrNull() ?: return Result.failure(IllegalStateException("Account data could not be loaded."))

            val verified = PasswordSecurity.verifyPassword(
                password = password,
                saltBase64 = account.passwordSalt,
                expectedHashBase64 = account.passwordHash
            )
            if (!verified) {
                return Result.failure(
                    SecurityException("Wrong password! Account login denied for $cleanMobile.")
                )
            }
            Result.success(account)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path, cleanMobile)
            Result.failure(e)
        }
    }

    suspend fun saveCustomerAddress(
        mobile: String,
        address: DeliveryAddress,
    ): Result<Unit> {
        val path = "customer_accounts/$mobile"
        return try {
            val firestore = requireDb()
            val payload = mapOf(
                "displayName" to address.fullName.trim().take(80),
                "addressName" to address.fullName.trim().take(80),
                "addressPhone" to address.phone.trim().take(15),
                "addressHouse" to address.house.trim().take(160),
                "addressCity" to address.city.trim().take(80),
                "addressPincode" to address.pincode.trim().take(10),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            firestore.collection("customer_accounts").document(mobile)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, mobile)
            Result.failure(e)
        }
    }

    suspend fun syncCustomerCart(
        mobile: String,
        cartProductIds: List<String>,
        cartQuantities: List<Long>,
    ): Result<Unit> {
        val path = "customer_accounts/$mobile"
        return try {
            val firestore = requireDb()
            val safeIds = cartProductIds.take(50)
            val safeQty = cartQuantities.take(50)
            val payload = mapOf(
                "cartProductIds" to safeIds,
                "cartQuantities" to safeQty,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            firestore.collection("customer_accounts").document(mobile)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, mobile)
            Result.failure(e)
        }
    }

    // --- ORDERS ---

    suspend fun placeOrder(
        customerMobile: String,
        address: DeliveryAddress,
        cartItems: List<CartItem>,
        deliveryFee: Long,
    ): Result<String> {
        val orderId = Random.nextInt(100000, 999999).toString()
        val path = "orders/$orderId"
        return try {
            val firestore = requireDb()
            require(cartItems.isNotEmpty()) { "Your cart is empty." }
            val subtotal = cartItems.sumOf { it.lineTotal }
            val total = subtotal + deliveryFee
            val itemsSummary = cartItems
                .joinToString(", ") { "${it.product.name} (x${it.quantity})" }
                .take(2000)
            val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

            val payload = mapOf(
                "customerMobile" to customerMobile.trim(),
                "customerName" to address.fullName.trim().take(80),
                "customerPhone" to address.phone.trim().take(15),
                "customerHouse" to address.house.trim().take(160),
                "customerCity" to address.city.trim().take(80),
                "customerPincode" to address.pincode.trim().take(10),
                "itemsSummary" to itemsSummary,
                "subtotal" to subtotal,
                "deliveryFee" to deliveryFee,
                "total" to total,
                "status" to OrderStatus.PENDING.label,
                "orderDate" to dateString,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            firestore.collection("orders").document(orderId).set(payload).await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, customerMobile)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val firestore = requireDb()
            require(orderId.isNotBlank()) { "Order ID is required." }
            firestore.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to newStatus.label,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val firestore = requireDb()
            firestore.collection("orders").document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN STORE SETTINGS, CATEGORIES & PRODUCTS ---

    suspend fun updateStoreSettings(
        brandName: String,
        accentColorHex: String,
        deliveryFee: Long,
    ): Result<Unit> {
        val path = "store_settings/config"
        return try {
            val firestore = requireDb()
            val cleanBrand = brandName.trim().ifBlank { "GSP Mart" }.take(60)
            val cleanHex = if (accentColorHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                accentColorHex
            } else {
                "#F59E0B"
            }
            val safeFee = deliveryFee.coerceIn(0L, 10_000L)
            val docRef = firestore.collection("store_settings").document("config")
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "brandName" to cleanBrand,
                        "accentColorHex" to cleanHex,
                        "deliveryFee" to safeFee,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "brandName" to cleanBrand,
                        "accentColorHex" to cleanHex,
                        "deliveryFee" to safeFee,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCategory(
        name: String,
        icon: String,
        imageBase64: String,
    ): Result<Unit> {
        var path = "categories"
        return try {
            val firestore = requireDb()
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Category name is required." }
            val cleanIcon = icon.trim().ifBlank { "🛍️" }.take(16)
            val docRef = firestore.collection("categories").document()
            path = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "icon" to cleanIcon,
                "imageBase64" to imageBase64,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            val firestore = requireDb()
            firestore.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addProduct(
        name: String,
        category: String,
        price: Long,
        discount: Long,
        imageBase64: String,
    ): Result<Unit> {
        var path = "products"
        return try {
            val firestore = requireDb()
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Product name is required." }
            require(price in 1L..1_000_000L) { "Price must be between ₹1 and ₹10,00,000." }
            val cleanCategory = category.trim().ifBlank { "Grocery" }.take(60)
            val safeDiscount = discount.coerceIn(0L, 95L)
            val docRef = firestore.collection("products").document()
            path = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "category" to cleanCategory,
                "price" to price,
                "discount" to safeDiscount,
                "imageBase64" to imageBase64,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProductPrice(
        productId: String,
        newPrice: Long,
    ): Result<Unit> {
        val path = "products/$productId"
        return try {
            val firestore = requireDb()
            require(newPrice in 1L..1_000_000L) { "Price must be between ₹1 and ₹10,00,000." }
            firestore.collection("products").document(productId)
                .update(
                    mapOf(
                        "price" to newPrice,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            val firestore = requireDb()
            firestore.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
