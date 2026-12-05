package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CartItem
import com.example.data.Category
import com.example.data.CustomerAccount
import com.example.data.ImageUtils
import com.example.data.Order
import com.example.data.Product
import com.example.data.StoreSettings
import com.example.data.UiState
import com.example.ui.theme.Amber400
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Ruby600
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.viewmodel.StoreTab
import com.example.viewmodel.StorefrontUiState

@Composable
fun StorefrontScaffold(
    settings: StoreSettings,
    uiState: StorefrontUiState,
    customerAccount: CustomerAccount?,
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    ordersState: UiState<List<Order>>,
    cartItems: List<CartItem>,
    onSelectTab: (StoreTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onClearCategory: () -> Unit,
    onAddToCart: (Product) -> Unit,
    onBuyNow: (Product) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onRemoveFromCart: (String) -> Unit,
    onPlaceOrder: () -> Unit,
    onOpenAddressDialog: () -> Unit,
    onOpenSupportDialog: () -> Unit,
    onOpenAdminLogin: () -> Unit,
    onLogoutCustomer: () -> Unit,
    onDisconnectCloud: () -> Unit,
) {
    val totalCartCount = cartItems.sumOf { it.quantity }
    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val customerOrders = remember(allOrders, customerAccount?.mobile) {
        val mob = customerAccount?.mobile.orEmpty()
        if (mob.isBlank()) emptyList() else allOrders.filter { it.customerMobile == mob }
    }

    Scaffold(
        containerColor = Slate50,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GspMartTopHeader(
                brandName = settings.brandName,
                addressSummary = customerAccount?.toDeliveryAddress()?.shortSummary(),
                cartBadgeCount = totalCartCount,
                searchQuery = uiState.searchQuery,
                isSecretAdminUnlocked = uiState.isSecretAdminUnlocked,
                onCartClick = { onSelectTab(StoreTab.CART) },
                onAddressClick = onOpenAddressDialog,
                onSearchChange = onSearchChange,
                onAdminUnlockClick = onOpenAdminLogin
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = PureWhite,
                tonalElevation = 6.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = uiState.selectedTab == StoreTab.HOME,
                    onClick = { onSelectTab(StoreTab.HOME) },
                    modifier = Modifier.testTag("nav_home"),
                    icon = {
                        Icon(
                            imageVector = if (uiState.selectedTab == StoreTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                            contentDescription = "Home"
                        )
                    },
                    label = { Text("Home") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Slate900,
                        selectedTextColor = Slate900,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        unselectedIconColor = Slate500,
                        unselectedTextColor = Slate500
                    )
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == StoreTab.CATEGORIES,
                    onClick = { onSelectTab(StoreTab.CATEGORIES) },
                    modifier = Modifier.testTag("nav_categories"),
                    icon = {
                        Icon(
                            imageVector = if (uiState.selectedTab == StoreTab.CATEGORIES) Icons.Rounded.Category else Icons.Outlined.Category,
                            contentDescription = "Categories"
                        )
                    },
                    label = { Text("Categories") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Slate900,
                        selectedTextColor = Slate900,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        unselectedIconColor = Slate500,
                        unselectedTextColor = Slate500
                    )
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == StoreTab.CART,
                    onClick = { onSelectTab(StoreTab.CART) },
                    modifier = Modifier.testTag("nav_cart"),
                    icon = {
                        BadgedBox(
                            badge = {
                                if (totalCartCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text("$totalCartCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (uiState.selectedTab == StoreTab.CART) Icons.Rounded.ShoppingCart else Icons.Outlined.ShoppingCart,
                                contentDescription = "Cart"
                            )
                        }
                    },
                    label = { Text("Cart") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Slate900,
                        selectedTextColor = Slate900,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        unselectedIconColor = Slate500,
                        unselectedTextColor = Slate500
                    )
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == StoreTab.ACCOUNT,
                    onClick = { onSelectTab(StoreTab.ACCOUNT) },
                    modifier = Modifier.testTag("nav_account"),
                    icon = {
                        Icon(
                            imageVector = if (uiState.selectedTab == StoreTab.ACCOUNT) Icons.Rounded.Person else Icons.Outlined.Person,
                            contentDescription = "Account"
                        )
                    },
                    label = { Text("Account") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Slate900,
                        selectedTextColor = Slate900,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        unselectedIconColor = Slate500,
                        unselectedTextColor = Slate500
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.selectedTab) {
                StoreTab.HOME -> HomeTabContent(
                    brandName = settings.brandName,
                    categoriesState = categoriesState,
                    productsState = productsState,
                    selectedCategory = uiState.selectedCategory,
                    searchQuery = uiState.searchQuery,
                    onViewAllCategories = { onSelectTab(StoreTab.CATEGORIES) },
                    onSelectCategory = onSelectCategory,
                    onClearCategory = onClearCategory,
                    onAddToCart = onAddToCart,
                    onBuyNow = onBuyNow
                )

                StoreTab.CATEGORIES -> CategoriesTabContent(
                    categories = categories,
                    products = products,
                    onSelectCategory = onSelectCategory
                )

                StoreTab.CART -> CartTabContent(
                    cartItems = cartItems,
                    deliveryFee = settings.deliveryFee,
                    deliveryAddress = customerAccount?.toDeliveryAddress(),
                    feedbackMessage = uiState.orderFeedbackMessage,
                    feedbackIsError = uiState.orderFeedbackIsError,
                    isPlacingOrder = uiState.isPlacingOrder,
                    onChangeAddress = onOpenAddressDialog,
                    onUpdateQty = onUpdateCartQty,
                    onRemoveItem = onRemoveFromCart,
                    onPlaceOrder = onPlaceOrder,
                    onBrowseProducts = { onSelectTab(StoreTab.HOME) }
                )

                StoreTab.ACCOUNT -> AccountTabContent(
                    brandName = settings.brandName,
                    customerAccount = customerAccount,
                    customerOrders = customerOrders,
                    onEditAddress = onOpenAddressDialog,
                    onOpenSupport = onOpenSupportDialog,
                    onLogoutCustomer = onLogoutCustomer,
                    onDisconnectCloud = onDisconnectCloud
                )
            }
        }
    }
}

@Composable
private fun GspMartTopHeader(
    brandName: String,
    addressSummary: String?,
    cartBadgeCount: Int,
    searchQuery: String,
    isSecretAdminUnlocked: Boolean,
    onCartClick: () -> Unit,
    onAddressClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onAdminUnlockClick: () -> Unit,
) {
    Surface(
        color = Slate900,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = brandName,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = brandName,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "OWNED BY GAURAJ KUMAR • FIREBASE LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Amber400
                        )
                    }
                }

                Surface(
                    color = Slate800,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onCartClick)
                        .testTag("header_cart_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        BadgedBox(
                            badge = {
                                if (cartBadgeCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text("$cartBadgeCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = "Open shopping cart",
                                tint = PureWhite
                            )
                        }
                    }
                }
            }

            // Delivery Address Bar
            Surface(
                color = Slate800,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onAddressClick)
                    .testTag("header_address_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = Amber400,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "DELIVERY ADDRESS & MOBILE (TAP TO FILL)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Amber400
                            )
                            Text(
                                text = addressSummary ?: "Tap here to enter Name, Mobile, Address & Pin Code",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Search Bar (Secret codes 3018 / 4015 reveal Admin Security Panel)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = "Search groceries, atta, ghee, snacks...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate300
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search products",
                        tint = Slate300
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Slate300
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Slate800,
                    unfocusedContainerColor = Slate800,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Slate700,
                    cursorColor = Amber400
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("store_search_input")
            )

            AnimatedVisibility(visible = isSecretAdminUnlocked) {
                Button(
                    onClick = onAdminUnlockClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Ruby600,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("secret_admin_unlock_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Admin Security Panel Unlocked — Tap to Open",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTabContent(
    brandName: String,
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    selectedCategory: String,
    searchQuery: String,
    onViewAllCategories: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onClearCategory: () -> Unit,
    onAddToCart: (Product) -> Unit,
    onBuyNow: (Product) -> Unit,
) {
    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val allProducts = (productsState as? UiState.Success)?.data.orEmpty()

    val cleanQuery = searchQuery.trim()
    val isSecretCode = cleanQuery == "3018" || cleanQuery == "4015"
    val filteredProducts = remember(allProducts, selectedCategory, cleanQuery, isSecretCode) {
        allProducts.filter { product ->
            val matchesCat = selectedCategory == "All" || product.category.equals(selectedCategory, ignoreCase = true)
            val matchesSearch = cleanQuery.isBlank() || isSecretCode ||
                product.name.contains(cleanQuery, ignoreCase = true) ||
                product.category.contains(cleanQuery, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Hero Special Banner
        item {
            val accent = MaterialTheme.colorScheme.primary
            val onAccent = MaterialTheme.colorScheme.onPrimary
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(accent, accent.copy(alpha = 0.82f))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = Slate900,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${brandName.uppercase()} SPECIAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Fresh Groceries & Daily Needs",
                        style = MaterialTheme.typography.headlineSmall,
                        color = onAccent,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Fast Home Delivery • Cash on Delivery Available",
                        style = MaterialTheme.typography.bodySmall,
                        color = onAccent.copy(alpha = 0.86f),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Categories Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Grocery Categories",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onViewAllCategories) {
                        Text(
                            text = "View All ›",
                            style = MaterialTheme.typography.labelLarge,
                            color = Slate900
                        )
                    }
                }

                if (categoriesState is UiState.Loading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            val isSelected = selectedCategory == cat.name
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else PureWhite
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Slate200
                                ),
                                modifier = Modifier
                                    .width(96.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectCategory(cat.name) }
                                    .testTag("category_chip_${cat.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CategoryMedia(category = cat, sizeDp = 42)
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Slate900,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Products Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedCategory == "All") "All Store Products" else "Category: $selectedCategory",
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate900,
                    fontWeight = FontWeight.Bold
                )
                if (selectedCategory != "All") {
                    TextButton(
                        onClick = onClearCategory,
                        modifier = Modifier.testTag("clear_category_filter_button")
                    ) {
                        Text(
                            text = "Show All",
                            style = MaterialTheme.typography.labelLarge,
                            color = Ruby600
                        )
                    }
                }
            }
        }

        when (productsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = productsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ruby600,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (filteredProducts.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, Slate200),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = null,
                                    tint = Slate500,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No matching products found",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Slate900
                                )
                                Text(
                                    text = "Try clearing your search or selecting another category.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate500
                                )
                            }
                        }
                    }
                } else {
                    val rows = filteredProducts.chunked(2)
                    items(rows, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProductCard(
                                product = pair[0],
                                onAddToCart = { onAddToCart(pair[0]) },
                                onBuyNow = { onBuyNow(pair[0]) },
                                modifier = Modifier.weight(1f)
                            )
                            if (pair.size > 1) {
                                ProductCard(
                                    product = pair[1],
                                    onAddToCart = { onAddToCart(pair[1]) },
                                    onBuyNow = { onBuyNow(pair[1]) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    onAddToCart: () -> Unit,
    onBuyNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val decodedBitmap = remember(product.imageBase64) {
        ImageUtils.decodeBase64ToImageBitmap(product.imageBase64)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, Slate200),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Slate100),
                contentAlignment = Alignment.Center
            ) {
                if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = product.name,
                        tint = Slate500,
                        modifier = Modifier.size(40.dp)
                    )
                }

                if (product.discount > 0L) {
                    Surface(
                        color = Ruby600,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "${product.discount}% OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = product.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Slate900,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "₹${product.finalPrice}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (product.discount > 0L) {
                        Text(
                            text = "₹${product.price}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onAddToCart,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Slate300),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .testTag("add_to_cart_${product.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddShoppingCart,
                        contentDescription = null,
                        tint = Slate900,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add to Cart",
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate900,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onBuyNow,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .testTag("buy_now_${product.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Buy Now",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoriesTabContent(
    categories: List<Category>,
    products: List<Product>,
    onSelectCategory: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "All Store Categories",
                style = MaterialTheme.typography.headlineSmall,
                color = Slate900
            )
        }

        val pairs = categories.chunked(2)
        items(pairs, key = { row -> row.joinToString("_") { it.id } }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { cat ->
                    val count = products.count { it.category.equals(cat.name, ignoreCase = true) }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectCategory(cat.name) }
                            .testTag("full_category_${cat.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CategoryMedia(category = cat, sizeDp = 46)
                            Column {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Slate900,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$count items",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate500
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun CategoryMedia(category: Category, sizeDp: Int) {
    val decoded = remember(category.imageBase64) {
        ImageUtils.decodeBase64ToImageBitmap(category.imageBase64)
    }
    if (decoded != null) {
        Image(
            bitmap = decoded,
            contentDescription = category.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Surface(
            color = Slate100,
            shape = CircleShape,
            modifier = Modifier.size(sizeDp.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = category.icon.ifBlank { "🛍️" },
                    fontSize = (sizeDp * 0.5f).sp
                )
            }
        }
    }
}
