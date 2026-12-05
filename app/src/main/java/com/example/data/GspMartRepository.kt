package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Cloud sync session is required before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    // --- REALTIME STREAMS ---

    fun observeStoreSettings(userId: String): Flow<StoreSettings> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/store_settings/config"
        emitAll(
            userRoot(uid).collection("store_settings").document("config")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StoreSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: StoreSettings(userId = uid)
                    } else {
                        StoreSettings(userId = uid)
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeCategories(userId: String): Flow<List<Category>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/categories"
        emitAll(
            userRoot(uid).collection("categories")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Category::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeProducts(userId: String): Flow<List<Product>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/products"
        emitAll(
            userRoot(uid).collection("products")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Product::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/orders"
        emitAll(
            userRoot(uid).collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCustomerAccount(userId: String, mobile: String): Flow<CustomerAccount?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/customer_accounts/$mobile"
        emitAll(
            userRoot(uid).collection("customer_accounts").document(mobile)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CustomerAccount::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- INITIAL STORE SEEDING ---

    suspend fun ensureInitialCatalogSeeded(userId: String): Result<Unit> {
        var currentPath = "users/$userId/store_settings/config"
        return try {
            val uid = requireUserId(userId)
            val settingsRef = userRoot(uid).collection("store_settings").document("config")
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                val settingsPayload = mapOf(
                    "userId" to uid,
                    "brandName" to "GSP Mart",
                    "accentColorHex" to "#F59E0B",
                    "deliveryFee" to 30L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                settingsRef.set(settingsPayload).await()
            }

            currentPath = "users/$uid/categories"
            val existingCats = userRoot(uid).collection("categories").limit(1).get().await()
            if (existingCats.isEmpty) {
                val defaultCategories = listOf(
                    Triple("cat_rice_atta", "Rice & Atta", "🌾"),
                    Triple("cat_dal_pulses", "Dal & Pulses", "🫘"),
                    Triple("cat_dairy_ghee", "Dairy & Ghee", "🥛"),
                    Triple("cat_snacks_sweets", "Snacks & Sweets", "🍪"),
                )
                for ((docId, name, icon) in defaultCategories) {
                    val payload = mapOf(
                        "userId" to uid,
                        "name" to name,
                        "icon" to icon,
                        "imageBase64" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    userRoot(uid).collection("categories").document(docId).set(payload).await()
                }
            }

            currentPath = "users/$uid/products"
            val existingProds = userRoot(uid).collection("products").limit(1).get().await()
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
                        "userId" to uid,
                        "name" to (item[1] as String),
                        "category" to (item[2] as String),
                        "price" to (item[3] as Long),
                        "discount" to (item[4] as Long),
                        "imageBase64" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    userRoot(uid).collection("products").document(docId).set(payload).await()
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
        userId: String,
        mobile: String,
        displayName: String,
        password: String,
    ): Result<CustomerAccount> {
        val cleanMobile = mobile.trim()
        val path = "users/$userId/customer_accounts/$cleanMobile"
        return try {
            val uid = requireUserId(userId)
            require(cleanMobile.matches(Regex("^[0-9]{10}$"))) {
                "Please enter a valid 10-digit mobile number."
            }
            require(password.length >= 6) {
                "Password must be at least 6 characters."
            }
            val docRef = userRoot(uid).collection("customer_accounts").document(cleanMobile)
            val existingDoc = docRef.get().await()
            if (existingDoc.exists()) {
                return Result.failure(
                    IllegalStateException("This mobile number is already registered. Please log in with your password.")
                )
            }
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) {
                "Please enter your full name."
            }
            val hashed = PasswordSecurity.hashPassword(password)
            val payload = mapOf(
                "userId" to uid,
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
            val created = docRef.get().await()
                .toObject(CustomerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: CustomerAccount(
                    id = cleanMobile,
                    userId = uid,
                    mobile = cleanMobile,
                    displayName = cleanName,
                    passwordSalt = hashed.saltBase64,
                    passwordHash = hashed.hashBase64,
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun loginCustomerAccount(
        userId: String,
        mobile: String,
        password: String,
    ): Result<CustomerAccount> {
        val cleanMobile = mobile.trim()
        val path = "users/$userId/customer_accounts/$cleanMobile"
        return try {
            val uid = requireUserId(userId)
            require(cleanMobile.matches(Regex("^[0-9]{10}$"))) {
                "Please enter a valid 10-digit mobile number."
            }
            val docRef = userRoot(uid).collection("customer_accounts").document(cleanMobile)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(
                    IllegalArgumentException("No account found for $cleanMobile. Please Sign Up first.")
                )
            }
            val account = snap.toObject(
                CustomerAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Account data could not be loaded."))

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
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomerAddress(
        userId: String,
        mobile: String,
        address: DeliveryAddress,
    ): Result<Unit> {
        val path = "users/$userId/customer_accounts/$mobile"
        return try {
            val uid = requireUserId(userId)
            val payload = mapOf(
                "displayName" to address.fullName.trim().take(80),
                "addressName" to address.fullName.trim().take(80),
                "addressPhone" to address.phone.trim().take(15),
                "addressHouse" to address.house.trim().take(160),
                "addressCity" to address.city.trim().take(80),
                "addressPincode" to address.pincode.trim().take(10),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            userRoot(uid).collection("customer_accounts").document(mobile)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncCustomerCart(
        userId: String,
        mobile: String,
        cartProductIds: List<String>,
        cartQuantities: List<Long>,
    ): Result<Unit> {
        val path = "users/$userId/customer_accounts/$mobile"
        return try {
            val uid = requireUserId(userId)
            val safeIds = cartProductIds.take(50)
            val safeQty = cartQuantities.take(50)
            val payload = mapOf(
                "cartProductIds" to safeIds,
                "cartQuantities" to safeQty,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            userRoot(uid).collection("customer_accounts").document(mobile)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS ---

    suspend fun placeOrder(
        userId: String,
        customerMobile: String,
        address: DeliveryAddress,
        cartItems: List<CartItem>,
        deliveryFee: Long,
    ): Result<String> {
        val orderId = Random.nextInt(1000, 9999).toString()
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(cartItems.isNotEmpty()) { "Your cart is empty." }
            val subtotal = cartItems.sumOf { it.lineTotal }
            val total = subtotal + deliveryFee
            val itemsSummary = cartItems
                .joinToString(", ") { "${it.product.name} (x${it.quantity})" }
                .take(2000)
            val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

            val payload = mapOf(
                "userId" to uid,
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
            userRoot(uid).collection("orders").document(orderId).set(payload).await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        userId: String,
        orderId: String,
        newStatus: OrderStatus,
    ): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Order ID is required." }
            userRoot(uid).collection("orders").document(orderId)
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

    suspend fun deleteOrder(userId: String, orderId: String): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            userRoot(uid).collection("orders").document(orderId).delete().await()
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
        userId: String,
        brandName: String,
        accentColorHex: String,
        deliveryFee: Long,
    ): Result<Unit> {
        val path = "users/$userId/store_settings/config"
        return try {
            val uid = requireUserId(userId)
            val cleanBrand = brandName.trim().ifBlank { "GSP Mart" }.take(60)
            val cleanHex = if (accentColorHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                accentColorHex
            } else {
                "#F59E0B"
            }
            val safeFee = deliveryFee.coerceIn(0L, 10_000L)
            val docRef = userRoot(uid).collection("store_settings").document("config")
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
                        "userId" to uid,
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
        userId: String,
        name: String,
        icon: String,
        imageBase64: String,
    ): Result<Unit> {
        var path = "users/$userId/categories"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Category name is required." }
            val cleanIcon = icon.trim().ifBlank { "🛍️" }.take(16)
            val docRef = userRoot(uid).collection("categories").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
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

    suspend fun deleteCategory(userId: String, categoryId: String): Result<Unit> {
        val path = "users/$userId/categories/$categoryId"
        return try {
            val uid = requireUserId(userId)
            userRoot(uid).collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addProduct(
        userId: String,
        name: String,
        category: String,
        price: Long,
        discount: Long,
        imageBase64: String,
    ): Result<Unit> {
        var path = "users/$userId/products"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Product name is required." }
            require(price in 1L..1_000_000L) { "Price must be between ₹1 and ₹10,00,000." }
            val cleanCategory = category.trim().ifBlank { "Grocery" }.take(60)
            val safeDiscount = discount.coerceIn(0L, 95L)
            val docRef = userRoot(uid).collection("products").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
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
        userId: String,
        productId: String,
        newPrice: Long,
    ): Result<Unit> {
        val path = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId(userId)
            require(newPrice in 1L..1_000_000L) { "Price must be between ₹1 and ₹10,00,000." }
            userRoot(uid).collection("products").document(productId)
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

    suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        val path = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId(userId)
            userRoot(uid).collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
