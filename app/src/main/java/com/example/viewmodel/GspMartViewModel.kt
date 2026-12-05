package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartItem
import com.example.data.Category
import com.example.data.CustomerAccount
import com.example.data.DeliveryAddress
import com.example.data.GspMartRepository
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PasswordSecurity
import com.example.data.Product
import com.example.data.SessionDataStore
import com.example.data.StoreSettings
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StoreTab {
    HOME,
    CATEGORIES,
    CART,
    ACCOUNT,
}

data class CustomerAuthUiState(
    val isCheckingSession: Boolean = true,
    val activeMobile: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
)

data class StorefrontUiState(
    val selectedTab: StoreTab = StoreTab.HOME,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val isAddressDialogOpen: Boolean = false,
    val isSupportDialogOpen: Boolean = false,
    val isAdminLoginDialogOpen: Boolean = false,
    val isAdminStudioOpen: Boolean = false,
    val adminLoginError: String? = null,
    val orderFeedbackMessage: String? = null,
    val orderFeedbackIsError: Boolean = false,
    val isPlacingOrder: Boolean = false,
    val studioFeedbackMessage: String? = null,
    val isStudioBusy: Boolean = false,
) {
    val isSecretAdminUnlocked: Boolean
        get() = searchQuery.trim() == "3018" || searchQuery.trim() == "4015"
}

@OptIn(ExperimentalCoroutinesApi::class)
class GspMartViewModel(
    private val repository: GspMartRepository,
    private val sessionStore: SessionDataStore,
    private val currentUserId: String,
) : ViewModel() {

    private val _authUiState = MutableStateFlow(CustomerAuthUiState())
    val authUiState: StateFlow<CustomerAuthUiState> = _authUiState.asStateFlow()

    private val _uiState = MutableStateFlow(StorefrontUiState())
    val uiState: StateFlow<StorefrontUiState> = _uiState.asStateFlow()

    private val _optimisticCart = MutableStateFlow<Map<String, Int>?>(null)

    val storeSettings: StateFlow<StoreSettings> = repository.observeStoreSettings(currentUserId)
        .catch { error ->
            unwrapOrRethrow(error, "Error observing store settings")
            emit(StoreSettings(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StoreSettings(userId = currentUserId)
        )

    val categoriesState: StateFlow<UiState<List<Category>>> = repository.observeCategories(currentUserId)
        .map<List<Category>, UiState<List<Category>>> { UiState.Success(it) }
        .catch { error ->
            val msg = unwrapOrRethrow(error, "Error observing categories")
            emit(UiState.Error(msg))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts(currentUserId)
        .map<List<Product>, UiState<List<Product>>> { UiState.Success(it) }
        .catch { error ->
            val msg = unwrapOrRethrow(error, "Error observing products")
            emit(UiState.Error(msg))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val ordersState: StateFlow<UiState<List<Order>>> = repository.observeOrders(currentUserId)
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error ->
            val msg = unwrapOrRethrow(error, "Error observing orders")
            emit(UiState.Error(msg))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val activeCustomerAccount: StateFlow<CustomerAccount?> = _authUiState
        .map { it.activeMobile }
        .flatMapLatest { mobile ->
            if (mobile.isNullOrBlank()) {
                flowOf(null)
            } else {
                repository.observeCustomerAccount(currentUserId, mobile)
                    .catch { error ->
                        unwrapOrRethrow(error, "Error observing customer account")
                        emit(null)
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val cartItems: StateFlow<List<CartItem>> = combine(
        productsState,
        activeCustomerAccount,
        _optimisticCart
    ) { prodState, account, optimistic ->
        val products = (prodState as? UiState.Success)?.data.orEmpty()
        if (products.isEmpty()) return@combine emptyList()
        val prodById = products.associateBy { it.id }

        val qtyMap: Map<String, Int> = optimistic ?: run {
            if (account == null) emptyMap()
            else {
                val map = LinkedHashMap<String, Int>()
                val count = minOf(account.cartProductIds.size, account.cartQuantities.size)
                for (i in 0 until count) {
                    val q = account.cartQuantities[i].toInt()
                    if (q > 0) map[account.cartProductIds[i]] = q
                }
                map
            }
        }

        qtyMap.mapNotNull { (productId, qty) ->
            prodById[productId]?.let { CartItem(it, qty) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialCatalogSeeded(currentUserId)
        }
        viewModelScope.launch {
            sessionStore.observeActiveMobile(currentUserId).collect { savedMobile ->
                _authUiState.update { state ->
                    state.copy(
                        isCheckingSession = false,
                        activeMobile = savedMobile,
                    )
                }
            }
        }
    }

    private fun unwrapOrRethrow(error: Throwable, logLabel: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, logLabel, rootError)
        return rootError.localizedMessage ?: "Failed to load live store data."
    }

    // --- CUSTOMER MOBILE + PASSWORD AUTH ---

    fun clearAuthMessages() {
        _authUiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun signUpCustomer(
        mobile: String,
        displayName: String,
        password: String,
        confirmPassword: String,
    ) {
        val cleanName = displayName.trim()
        val cleanMobile = mobile.trim()
        if (cleanName.isEmpty()) {
            _authUiState.update { it.copy(errorMessage = "Please enter your full name.") }
            return
        }
        if (!cleanMobile.matches(Regex("^[0-9]{10}$"))) {
            _authUiState.update { it.copy(errorMessage = "Please enter a valid 10-digit mobile number.") }
            return
        }
        if (password.length < 6) {
            _authUiState.update { it.copy(errorMessage = "Password must be at least 6 characters long.") }
            return
        }
        if (password != confirmPassword) {
            _authUiState.update { it.copy(errorMessage = "Password and Confirm Password do not match.") }
            return
        }

        viewModelScope.launch {
            _authUiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val result = repository.signUpCustomerAccount(
                userId = currentUserId,
                mobile = cleanMobile,
                displayName = displayName,
                password = password
            )
            result.fold(
                onSuccess = {
                    _optimisticCart.value = null
                    sessionStore.saveActiveMobile(currentUserId, cleanMobile)
                    _authUiState.update {
                        it.copy(
                            isSubmitting = false,
                            activeMobile = cleanMobile,
                            errorMessage = null,
                            successMessage = "Account created successfully!"
                        )
                    }
                },
                onFailure = { err ->
                    _authUiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Could not create account."
                        )
                    }
                }
            )
        }
    }

    fun loginCustomer(mobile: String, password: String) {
        val cleanMobile = mobile.trim()
        if (!cleanMobile.matches(Regex("^[0-9]{10}$"))) {
            _authUiState.update { it.copy(errorMessage = "Please enter a valid 10-digit mobile number.") }
            return
        }
        if (password.isBlank()) {
            _authUiState.update { it.copy(errorMessage = "Please enter your password.") }
            return
        }

        viewModelScope.launch {
            _authUiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val result = repository.loginCustomerAccount(
                userId = currentUserId,
                mobile = cleanMobile,
                password = password
            )
            result.fold(
                onSuccess = {
                    _optimisticCart.value = null
                    sessionStore.saveActiveMobile(currentUserId, cleanMobile)
                    _authUiState.update {
                        it.copy(
                            isSubmitting = false,
                            activeMobile = cleanMobile,
                            errorMessage = null,
                            successMessage = "Welcome back! Your account has been restored."
                        )
                    }
                },
                onFailure = { err ->
                    _authUiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Login failed. Check your mobile number and password."
                        )
                    }
                }
            )
        }
    }

    fun logoutCustomer() {
        viewModelScope.launch {
            sessionStore.clearActiveMobile(currentUserId)
            _optimisticCart.value = null
            _uiState.value = StorefrontUiState()
            _authUiState.update {
                it.copy(
                    activeMobile = null,
                    errorMessage = null,
                    successMessage = "Logged out safely. Enter your mobile & password to sign back in."
                )
            }
        }
    }

    // --- NAVIGATION & FILTERS ---

    fun selectTab(tab: StoreTab) {
        _uiState.update { it.copy(selectedTab = tab, orderFeedbackMessage = null) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(categoryName: String) {
        _uiState.update {
            it.copy(
                selectedCategory = categoryName,
                selectedTab = StoreTab.HOME,
            )
        }
    }

    fun clearCategoryFilter() {
        _uiState.update { it.copy(selectedCategory = "All") }
    }

    // --- CART & CHECKOUT ---

    private fun currentCartMap(): LinkedHashMap<String, Int> {
        val current = LinkedHashMap<String, Int>()
        cartItems.value.forEach { current[it.product.id] = it.quantity }
        return current
    }

    private fun commitCartMap(newMap: Map<String, Int>) {
        val mobile = _authUiState.value.activeMobile ?: return
        _optimisticCart.value = newMap
        viewModelScope.launch {
            val ids = newMap.keys.toList()
            val qtys = newMap.values.map { it.toLong() }
            val result = repository.syncCustomerCart(currentUserId, mobile, ids, qtys)
            if (result.isSuccess) {
                _optimisticCart.value = null
            }
        }
    }

    fun addToCart(product: Product) {
        val map = currentCartMap()
        map[product.id] = (map[product.id] ?: 0) + 1
        commitCartMap(map)
    }

    fun buyNow(product: Product) {
        val map = currentCartMap()
        if (!map.containsKey(product.id)) {
            map[product.id] = 1
            commitCartMap(map)
        }
        val needsAddress = activeCustomerAccount.value?.toDeliveryAddress() == null
        _uiState.update {
            it.copy(
                selectedTab = StoreTab.CART,
                isAddressDialogOpen = needsAddress
            )
        }
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        val map = currentCartMap()
        val next = (map[productId] ?: 0) + delta
        if (next <= 0) map.remove(productId) else map[productId] = next
        commitCartMap(map)
    }

    fun removeFromCart(productId: String) {
        val map = currentCartMap()
        map.remove(productId)
        commitCartMap(map)
    }

    fun openAddressDialog() {
        _uiState.update { it.copy(isAddressDialogOpen = true) }
    }

    fun closeAddressDialog() {
        _uiState.update { it.copy(isAddressDialogOpen = false) }
    }

    fun saveDeliveryAddress(address: DeliveryAddress) {
        val mobile = _authUiState.value.activeMobile ?: return
        viewModelScope.launch {
            repository.saveCustomerAddress(currentUserId, mobile, address)
            _uiState.update { it.copy(isAddressDialogOpen = false) }
        }
    }

    fun openSupportDialog() {
        _uiState.update { it.copy(isSupportDialogOpen = true) }
    }

    fun closeSupportDialog() {
        _uiState.update { it.copy(isSupportDialogOpen = false) }
    }

    fun placeCustomerOrder() {
        val items = cartItems.value
        if (items.isEmpty()) {
            _uiState.update {
                it.copy(
                    orderFeedbackMessage = "Your cart is empty! Add items first.",
                    orderFeedbackIsError = true
                )
            }
            return
        }
        val mobile = _authUiState.value.activeMobile ?: return
        val address = activeCustomerAccount.value?.toDeliveryAddress()
        if (address == null) {
            _uiState.update { it.copy(isAddressDialogOpen = true) }
            return
        }
        val fee = storeSettings.value.deliveryFee

        viewModelScope.launch {
            _uiState.update { it.copy(isPlacingOrder = true, orderFeedbackMessage = null) }
            val result = repository.placeOrder(
                userId = currentUserId,
                customerMobile = mobile,
                address = address,
                cartItems = items,
                deliveryFee = fee
            )
            result.fold(
                onSuccess = { orderId ->
                    commitCartMap(emptyMap())
                    _uiState.update {
                        it.copy(
                            isPlacingOrder = false,
                            orderFeedbackMessage = "Order #$orderId placed successfully! Cash on Delivery confirmed.",
                            orderFeedbackIsError = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isPlacingOrder = false,
                            orderFeedbackMessage = err.localizedMessage ?: "Failed to place order.",
                            orderFeedbackIsError = true
                        )
                    }
                }
            )
        }
    }

    // --- SECRET ADMIN LOGIN & LIVE STUDIO ---

    fun openAdminLoginDialog() {
        _uiState.update { it.copy(isAdminLoginDialogOpen = true, adminLoginError = null) }
    }

    fun closeAdminLoginDialog() {
        _uiState.update { it.copy(isAdminLoginDialogOpen = false, adminLoginError = null) }
    }

    fun verifyAdminLogin(mobileId: String, password: String) {
        if (PasswordSecurity.verifyAdminCredentials(mobileId, password)) {
            _uiState.update {
                it.copy(
                    isAdminLoginDialogOpen = false,
                    isAdminStudioOpen = true,
                    adminLoginError = null,
                    studioFeedbackMessage = null
                )
            }
        } else {
            _uiState.update {
                it.copy(adminLoginError = "Access Denied: Invalid Admin ID or Security Password.")
            }
        }
    }

    fun closeAdminStudio() {
        _uiState.update {
            it.copy(
                isAdminStudioOpen = false,
                searchQuery = "",
                studioFeedbackMessage = null
            )
        }
    }

    fun clearStudioFeedback() {
        _uiState.update { it.copy(studioFeedbackMessage = null) }
    }

    fun updateStoreSettings(brandName: String, accentColorHex: String, deliveryFee: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isStudioBusy = true) }
            val result = repository.updateStoreSettings(currentUserId, brandName, accentColorHex, deliveryFee)
            _uiState.update {
                it.copy(
                    isStudioBusy = false,
                    studioFeedbackMessage = result.fold(
                        onSuccess = { "Store settings synced live to Firebase." },
                        onFailure = { e -> e.localizedMessage ?: "Failed to update settings." }
                    )
                )
            }
        }
    }

    fun addProduct(name: String, category: String, price: Long, discount: Long, imageBase64: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isStudioBusy = true) }
            val result = repository.addProduct(currentUserId, name, category, price, discount, imageBase64)
            _uiState.update {
                it.copy(
                    isStudioBusy = false,
                    studioFeedbackMessage = result.fold(
                        onSuccess = { "Product added to Firebase Live!" },
                        onFailure = { e -> e.localizedMessage ?: "Failed to add product." }
                    )
                )
            }
        }
    }

    fun updateProductPrice(productId: String, newPrice: Long) {
        viewModelScope.launch {
            val result = repository.updateProductPrice(currentUserId, productId, newPrice)
            _uiState.update {
                it.copy(
                    studioFeedbackMessage = result.fold(
                        onSuccess = { "Product price updated live." },
                        onFailure = { e -> e.localizedMessage ?: "Failed to update price." }
                    )
                )
            }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            val result = repository.deleteProduct(currentUserId, productId)
            _uiState.update {
                it.copy(
                    studioFeedbackMessage = result.fold(
                        onSuccess = { "Product removed from store." },
                        onFailure = { e -> e.localizedMessage ?: "Failed to delete product." }
                    )
                )
            }
        }
    }

    fun addCategory(name: String, icon: String, imageBase64: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isStudioBusy = true) }
            val result = repository.addCategory(currentUserId, name, icon, imageBase64)
            _uiState.update {
                it.copy(
                    isStudioBusy = false,
                    studioFeedbackMessage = result.fold(
                        onSuccess = { "Category added to Firebase Live!" },
                        onFailure = { e -> e.localizedMessage ?: "Failed to add category." }
                    )
                )
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            val result = repository.deleteCategory(currentUserId, categoryId)
            _uiState.update {
                it.copy(
                    studioFeedbackMessage = result.fold(
                        onSuccess = { "Category deleted." },
                        onFailure = { e -> e.localizedMessage ?: "Failed to delete category." }
                    )
                )
            }
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            val result = repository.updateOrderStatus(currentUserId, orderId, status)
            _uiState.update {
                it.copy(
                    studioFeedbackMessage = result.fold(
                        onSuccess = { "Order #$orderId marked as ${status.label}." },
                        onFailure = { e -> e.localizedMessage ?: "Status update restricted for this order." }
                    )
                )
            }
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            val result = repository.deleteOrder(currentUserId, orderId)
            _uiState.update {
                it.copy(
                    studioFeedbackMessage = result.fold(
                        onSuccess = { "Order #$orderId deleted." },
                        onFailure = { e -> e.localizedMessage ?: "Failed to delete order." }
                    )
                )
            }
        }
    }

    private companion object {
        const val TAG = "GspMartVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
