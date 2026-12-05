package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutFirebaseCloud
import com.example.data.GspMartRepository
import com.example.data.SessionDataStore
import com.example.data.UiState
import com.example.ui.screens.AdminLoginDialog
import com.example.ui.screens.AdminStudioScreen
import com.example.ui.screens.CloudConnectScreen
import com.example.ui.screens.CustomerAuthScreen
import com.example.ui.screens.CustomerSupportDialog
import com.example.ui.screens.DeliveryAddressDialog
import com.example.ui.screens.StorefrontScaffold
import com.example.ui.theme.GspMartTheme
import com.example.ui.theme.parseAccentHex
import com.example.viewmodel.GspMartViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GspMartRoot()
        }
    }
}

@Composable
fun GspMartRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        GspMartTheme {
            CloudConnectScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            AuthenticatedGspMartApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedGspMartApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GspMartViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GspMartViewModel(
                    repository = GspMartRepository(db),
                    sessionStore = SessionDataStore(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val storeSettings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val authUiState by viewModel.authUiState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val customerAccount by viewModel.activeCustomerAccount.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()

    val accentColor = remember(storeSettings.accentColorHex) {
        parseAccentHex(storeSettings.accentColorHex)
    }

    GspMartTheme(accentColor = accentColor) {
        when {
            authUiState.isCheckingSession -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            authUiState.activeMobile == null -> {
                CustomerAuthScreen(
                    brandName = storeSettings.brandName,
                    authState = authUiState,
                    onLogin = viewModel::loginCustomer,
                    onSignUp = viewModel::signUpCustomer,
                    onClearMessages = viewModel::clearAuthMessages
                )
            }

            uiState.isAdminStudioOpen -> {
                AdminStudioScreen(
                    settings = storeSettings,
                    categories = (categoriesState as? UiState.Success)?.data.orEmpty(),
                    products = (productsState as? UiState.Success)?.data.orEmpty(),
                    orders = (ordersState as? UiState.Success)?.data.orEmpty(),
                    feedbackMessage = uiState.studioFeedbackMessage,
                    isBusy = uiState.isStudioBusy,
                    onClose = viewModel::closeAdminStudio,
                    onClearFeedback = viewModel::clearStudioFeedback,
                    onUpdateStoreSettings = viewModel::updateStoreSettings,
                    onAddProduct = viewModel::addProduct,
                    onUpdateProductPrice = viewModel::updateProductPrice,
                    onDeleteProduct = viewModel::deleteProduct,
                    onAddCategory = viewModel::addCategory,
                    onDeleteCategory = viewModel::deleteCategory,
                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                    onDeleteOrder = viewModel::deleteOrder
                )
            }

            else -> {
                StorefrontScaffold(
                    settings = storeSettings,
                    uiState = uiState,
                    customerAccount = customerAccount,
                    categoriesState = categoriesState,
                    productsState = productsState,
                    ordersState = ordersState,
                    cartItems = cartItems,
                    onSelectTab = viewModel::selectTab,
                    onSearchChange = viewModel::updateSearchQuery,
                    onSelectCategory = viewModel::selectCategory,
                    onClearCategory = viewModel::clearCategoryFilter,
                    onAddToCart = viewModel::addToCart,
                    onBuyNow = viewModel::buyNow,
                    onUpdateCartQty = viewModel::updateCartQuantity,
                    onRemoveFromCart = viewModel::removeFromCart,
                    onPlaceOrder = viewModel::placeCustomerOrder,
                    onOpenAddressDialog = viewModel::openAddressDialog,
                    onOpenSupportDialog = viewModel::openSupportDialog,
                    onOpenAdminLogin = viewModel::openAdminLoginDialog,
                    onLogoutCustomer = viewModel::logoutCustomer,
                    onDisconnectCloud = {
                        signOutFirebaseCloud(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    }
                )
            }
        }

        if (uiState.isAddressDialogOpen) {
            DeliveryAddressDialog(
                initialAddress = customerAccount?.toDeliveryAddress(),
                defaultMobile = customerAccount?.mobile ?: authUiState.activeMobile.orEmpty(),
                defaultName = customerAccount?.displayName.orEmpty(),
                onDismiss = viewModel::closeAddressDialog,
                onSave = viewModel::saveDeliveryAddress
            )
        }

        if (uiState.isSupportDialogOpen) {
            CustomerSupportDialog(onDismiss = viewModel::closeSupportDialog)
        }

        if (uiState.isAdminLoginDialogOpen) {
            AdminLoginDialog(
                errorMessage = uiState.adminLoginError,
                onDismiss = viewModel::closeAdminLoginDialog,
                onVerify = viewModel::verifyAdminLogin
            )
        }
    }
}
