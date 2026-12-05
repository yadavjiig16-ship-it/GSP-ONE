package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Category
import com.example.data.ImageUtils
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.StoreSettings
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald700
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Ruby600
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate900
import com.example.ui.theme.StoreAccentSwatches
import kotlinx.coroutines.launch

@Composable
fun AdminStudioScreen(
    settings: StoreSettings,
    categories: List<Category>,
    products: List<Product>,
    orders: List<Order>,
    feedbackMessage: String?,
    isBusy: Boolean,
    onClose: () -> Unit,
    onClearFeedback: () -> Unit,
    onUpdateStoreSettings: (brandName: String, accentHex: String, deliveryFee: Long) -> Unit,
    onAddProduct: (name: String, category: String, price: Long, discount: Long, imageBase64: String) -> Unit,
    onUpdateProductPrice: (productId: String, newPrice: Long) -> Unit,
    onDeleteProduct: (productId: String) -> Unit,
    onAddCategory: (name: String, icon: String, imageBase64: String) -> Unit,
    onDeleteCategory: (categoryId: String) -> Unit,
    onUpdateOrderStatus: (orderId: String, status: OrderStatus) -> Unit,
    onDeleteOrder: (orderId: String) -> Unit,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var localNotice by remember { mutableStateOf<String?>(null) }

    // Store Settings Form
    var brandInput by remember(settings.brandName) { mutableStateOf(settings.brandName) }
    var accentHexInput by remember(settings.accentColorHex) { mutableStateOf(settings.accentColorHex) }
    var feeInput by remember(settings.deliveryFee) { mutableStateOf(settings.deliveryFee.toString()) }

    // Add Product Form
    var prodName by remember { mutableStateOf("") }
    var prodCategory by remember(categories) {
        mutableStateOf(categories.firstOrNull()?.name ?: "Rice & Atta")
    }
    var prodCatDropdownOpen by remember { mutableStateOf(false) }
    var prodPrice by remember { mutableStateOf("") }
    var prodDiscount by remember { mutableStateOf("") }
    var prodPhotoBase64 by remember { mutableStateOf("") }

    // Add Category Form
    var catName by remember { mutableStateOf("") }
    var catEmoji by remember { mutableStateOf("") }
    var catPhotoBase64 by remember { mutableStateOf("") }

    // Zero-permission Android Photo Pickers (Google Play Policy Compliant)
    val prodPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ImageUtils.compressUriToBase64(context, uri).fold(
                    onSuccess = { encoded ->
                        prodPhotoBase64 = encoded
                        localNotice = "Product photo auto-compressed and ready."
                    },
                    onFailure = { err ->
                        localNotice = err.localizedMessage ?: "Failed to compress product photo."
                    }
                )
            }
        }
    }

    val catPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ImageUtils.compressUriToBase64(context, uri).fold(
                    onSuccess = { encoded ->
                        catPhotoBase64 = encoded
                        localNotice = "Category photo auto-compressed and ready."
                    },
                    onFailure = { err ->
                        localNotice = err.localizedMessage ?: "Failed to compress category photo."
                    }
                )
            }
        }
    }

    Scaffold(
        containerColor = PureWhite,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = Slate900, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = Amber400,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "GSP Mart Live Cloud Studio",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Firebase Real-Time Sync Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald50
                            )
                        }
                    }

                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("close_admin_studio_button")
                    ) {
                        Text("Done & Close", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            val activeNotice = feedbackMessage ?: localNotice
            item {
                AnimatedVisibility(visible = activeNotice != null) {
                    Surface(
                        color = Emerald50,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Emerald700.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onClearFeedback()
                                localNotice = null
                            }
                    ) {
                        Text(
                            text = activeNotice.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Emerald700,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // 1. KPI Cards
            item { AdminKpiGrid(orders = orders) }

            // 2. Orders Manager & CSV Export
            item {
                AdminOrdersSection(
                    orders = orders,
                    onUpdateStatus = onUpdateOrderStatus,
                    onDeleteOrder = onDeleteOrder,
                    onShowMessage = { localNotice = it }
                )
            }

            // 3. Store Settings
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate50),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Store Settings & Custom Delivery Fee",
                            style = MaterialTheme.typography.titleMedium,
                            color = Slate900,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = brandInput,
                            onValueChange = { brandInput = it.take(60) },
                            label = { Text("Brand Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_brand_input")
                        )

                        OutlinedTextField(
                            value = feeInput,
                            onValueChange = { feeInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Delivery Charge (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_delivery_fee_input")
                        )

                        Text(
                            text = "Storefront Accent Color",
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate500
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StoreAccentSwatches.forEach { (hex, color) ->
                                val selected = accentHexInput.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Slate900 else Slate200,
                                            shape = CircleShape
                                        )
                                        .clickable { accentHexInput = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected color",
                                            tint = PureWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onUpdateStoreSettings(
                                    brandInput,
                                    accentHexInput,
                                    feeInput.toLongOrNull() ?: 30L
                                )
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_store_settings_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Store Settings", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 4. Add Product
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate50),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Add Product (Auto-Compress Photo & Live Firebase)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Slate900,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = prodName,
                            onValueChange = { prodName = it.take(120) },
                            label = { Text("Product Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_product_name_input")
                        )

                        Box {
                            OutlinedButton(
                                onClick = { prodCatDropdownOpen = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Category: $prodCategory")
                            }
                            DropdownMenu(
                                expanded = prodCatDropdownOpen,
                                onDismissRequest = { prodCatDropdownOpen = false }
                            ) {
                                categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text("${cat.icon} ${cat.name}") },
                                        onClick = {
                                            prodCategory = cat.name
                                            prodCatDropdownOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = prodPrice,
                                onValueChange = { prodPrice = it.filter(Char::isDigit).take(6) },
                                label = { Text("Price (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_product_price_input")
                            )
                            OutlinedTextField(
                                value = prodDiscount,
                                onValueChange = { prodDiscount = it.filter(Char::isDigit).take(2) },
                                label = { Text("Discount %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_product_discount_input")
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                prodPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pick_product_photo_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (prodPhotoBase64.isNotBlank()) "Photo Selected (Tap to Change)" else "Select Product Photo (Auto-Resized)"
                            )
                        }

                        Button(
                            onClick = {
                                val priceVal = prodPrice.toLongOrNull() ?: 0L
                                val discVal = prodDiscount.toLongOrNull() ?: 0L
                                if (prodName.isBlank() || priceVal <= 0L) {
                                    localNotice = "Enter product name and valid price."
                                } else {
                                    onAddProduct(prodName, prodCategory, priceVal, discVal, prodPhotoBase64)
                                    prodName = ""
                                    prodPrice = ""
                                    prodDiscount = ""
                                    prodPhotoBase64 = ""
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_product_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Product to Firebase", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // 5. Manage Categories
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate50),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Manage Categories",
                            style = MaterialTheme.typography.titleMedium,
                            color = Slate900,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = catName,
                                onValueChange = { catName = it.take(60) },
                                label = { Text("Category Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(2f)
                                    .testTag("new_category_name_input")
                            )
                            OutlinedTextField(
                                value = catEmoji,
                                onValueChange = { catEmoji = it.take(8) },
                                label = { Text("Emoji") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_category_emoji_input")
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                catPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (catPhotoBase64.isNotBlank()) "Category Photo Selected" else "Category Photo (Optional)"
                            )
                        }

                        Button(
                            onClick = {
                                if (catName.isBlank()) {
                                    localNotice = "Please enter a category name."
                                } else {
                                    onAddCategory(catName, catEmoji.ifBlank { "🛍️" }, catPhotoBase64)
                                    catName = ""
                                    catEmoji = ""
                                    catPhotoBase64 = ""
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Slate900,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_category_button")
                        ) {
                            Text("+ Add Category to Firebase", fontWeight = FontWeight.Bold)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            categories.forEach { cat ->
                                Surface(
                                    color = PureWhite,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Slate200),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CategoryMedia(category = cat, sizeDp = 34)
                                            Text(
                                                text = cat.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Slate900
                                            )
                                        }
                                        IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete category",
                                                tint = Ruby600
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Manage Products
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate50),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Manage Products (Firebase Live)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Slate900,
                            fontWeight = FontWeight.Bold
                        )

                        products.forEach { prod ->
                            AdminProductRow(
                                product = prod,
                                onUpdatePrice = { newPrice -> onUpdateProductPrice(prod.id, newPrice) },
                                onDelete = { onDeleteProduct(prod.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminProductRow(
    product: Product,
    onUpdatePrice: (Long) -> Unit,
    onDelete: () -> Unit,
) {
    var priceText by remember(product.id, product.price) { mutableStateOf(product.price.toString()) }

    Surface(
        color = PureWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodySmall,
                color = Slate900,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter(Char::isDigit).take(6) },
                prefix = { Text("₹") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.width(92.dp)
            )
            IconButton(
                onClick = {
                    val parsed = priceText.toLongOrNull()
                    if (parsed != null && parsed > 0L) onUpdatePrice(parsed)
                }
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save product price", tint = Emerald700)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete product", tint = Ruby600)
            }
        }
    }
}
