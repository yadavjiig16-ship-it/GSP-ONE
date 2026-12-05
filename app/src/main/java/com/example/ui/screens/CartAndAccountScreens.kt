package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CartItem
import com.example.data.CustomerAccount
import com.example.data.DeliveryAddress
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber50
import com.example.ui.theme.Amber600
import com.example.ui.theme.Cobalt50
import com.example.ui.theme.Cobalt600
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald700
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Ruby50
import com.example.ui.theme.Ruby600
import com.example.ui.theme.Ruby700
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900

@Composable
fun CartTabContent(
    cartItems: List<CartItem>,
    deliveryFee: Long,
    deliveryAddress: DeliveryAddress?,
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    isPlacingOrder: Boolean,
    onChangeAddress: () -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onPlaceOrder: () -> Unit,
    onBrowseProducts: () -> Unit,
) {
    val subtotal = cartItems.sumOf { it.lineTotal }
    val appliedDeliveryFee = if (cartItems.isNotEmpty()) deliveryFee else 0L
    val totalPayable = subtotal + appliedDeliveryFee

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, Slate200),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "My Shopping Cart",
                            style = MaterialTheme.typography.titleLarge,
                            color = Slate900
                        )
                        Surface(
                            color = Emerald50,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "COD Available",
                                style = MaterialTheme.typography.labelMedium,
                                color = Emerald700,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Slate100)

                    if (cartItems.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = null,
                                tint = Slate500,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Your cart is empty",
                                style = MaterialTheme.typography.titleMedium,
                                color = Slate900
                            )
                            Text(
                                text = "Add fresh groceries from the Home tab to get started.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate500
                            )
                            OutlinedButton(
                                onClick = onBrowseProducts,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Browse Products")
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            cartItems.forEach { item ->
                                Surface(
                                    color = Slate50,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Slate200),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.product.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Slate900
                                            )
                                            Text(
                                                text = "₹${item.product.finalPrice} × ${item.quantity} = ₹${item.lineTotal}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Slate700,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            IconButton(
                                                onClick = { onUpdateQty(item.product.id, -1) },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("cart_dec_${item.product.id}")
                                            ) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                                            }
                                            Text(
                                                text = "${item.quantity}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Slate900
                                            )
                                            IconButton(
                                                onClick = { onUpdateQty(item.product.id, 1) },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("cart_inc_${item.product.id}")
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                                            }
                                            IconButton(
                                                onClick = { onRemoveItem(item.product.id) },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("cart_remove_${item.product.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove item",
                                                    tint = Ruby600
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Delivery Address Summary Card
                    Surface(
                        color = Slate50,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalShipping,
                                        contentDescription = null,
                                        tint = Slate900,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Delivery Details",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Slate900
                                    )
                                }
                                TextButton(
                                    onClick = onChangeAddress,
                                    modifier = Modifier.testTag("cart_change_address_button")
                                ) {
                                    Text("Change", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (deliveryAddress == null) {
                                Text(
                                    text = "No address filled yet. Tap \"Change\" to enter delivery details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate500
                                )
                            } else {
                                Text(
                                    text = "${deliveryAddress.fullName} | Mobile: ${deliveryAddress.phone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate900,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${deliveryAddress.house}, ${deliveryAddress.city} - ${deliveryAddress.pincode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate700
                                )
                            }
                        }
                    }

                    // Bill Breakdown
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Items Total", style = MaterialTheme.typography.bodyMedium, color = Slate700)
                            Text("₹$subtotal", style = MaterialTheme.typography.bodyMedium, color = Slate900)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Delivery Charge", style = MaterialTheme.typography.bodyMedium, color = Slate700)
                            Text(
                                text = "₹$appliedDeliveryFee",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Slate900,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider(color = Slate100)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Payable",
                                style = MaterialTheme.typography.titleMedium,
                                color = Slate900,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "₹$totalPayable",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Amber600,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    AnimatedVisibility(visible = feedbackMessage != null) {
                        Surface(
                            color = if (feedbackIsError) Ruby50 else Emerald50,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (feedbackIsError) Ruby600.copy(alpha = 0.3f) else Emerald700.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (feedbackIsError) Ruby700 else Emerald700,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onPlaceOrder,
                        enabled = !isPlacingOrder,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("place_order_button")
                    ) {
                        if (isPlacingOrder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = "Confirm & Place Order (Firebase Live)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountTabContent(
    brandName: String,
    customerAccount: CustomerAccount?,
    customerOrders: List<Order>,
    onEditAddress: () -> Unit,
    onOpenSupport: () -> Unit,
    onLogoutCustomer: () -> Unit,
    onDisconnectCloud: () -> Unit,
) {
    val displayName = customerAccount?.displayName?.takeIf { it.isNotBlank() } ?: "GSP Mart Customer"
    val mobile = customerAccount?.mobile.orEmpty()
    val initials = displayName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "GM" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Customer Mobile Account Card + Log Out
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, Slate200),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = Slate900,
                            shape = CircleShape,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Amber400,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Slate900
                            )
                            Text(
                                text = "Mobile: +91 $mobile",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate700,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$brandName Official • Password Protected",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald700
                            )
                        }
                    }

                    // Menu Items
                    Surface(
                        color = Slate50,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onEditAddress)
                            .testTag("account_edit_address_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Amber600)
                                Text(
                                    text = "My Delivery Address & Mobile Number",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Slate900
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Slate500)
                        }
                    }

                    Surface(
                        color = Slate50,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSupport)
                            .testTag("account_support_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = Emerald700)
                                Text(
                                    text = "24x7 Customer Support",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Slate900
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Slate500)
                        }
                    }

                    // Customer Log Out Button
                    Button(
                        onClick = onLogoutCustomer,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Ruby50,
                            contentColor = Ruby700
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("customer_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Log Out Customer Account",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Order History Section
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = Slate900)
                Text(
                    text = "My Order History (${customerOrders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate900,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (customerOrders.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No orders placed from +91 $mobile yet. Your live order tracking will appear here once you place an order.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(customerOrders, key = { it.id }) { order ->
                CustomerOrderCard(order = order)
            }
        }

        item {
            TextButton(
                onClick = onDisconnectCloud,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("disconnect_cloud_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = Slate500,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Switch Device Cloud Sync Account",
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate500
                )
            }
        }
    }
}

@Composable
private fun CustomerOrderCard(order: Order) {
    val (bg, fg) = when (order.statusEnum) {
        OrderStatus.PENDING -> Amber50 to Amber600
        OrderStatus.PACKED -> Cobalt50 to Cobalt600
        OrderStatus.SHIPPED -> Cobalt50 to Cobalt600
        OrderStatus.DELIVERED -> Emerald50 to Emerald700
        OrderStatus.CANCELLED -> Ruby50 to Ruby700
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Order #${order.id}",
                        style = MaterialTheme.typography.titleSmall,
                        color = Slate900,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = order.orderDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500
                    )
                }
                Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = order.status,
                        style = MaterialTheme.typography.labelMedium,
                        color = fg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = order.itemsSummary,
                style = MaterialTheme.typography.bodySmall,
                color = Slate700
            )
            Text(
                text = "Total: ₹${order.total} (Cash on Delivery)",
                style = MaterialTheme.typography.titleSmall,
                color = Amber600,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CustomerSupportDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("24x7 Customer Support") },
        text = {
            Text(
                text = "Need help with your GSP Mart grocery order? Call or WhatsApp our support team anytime at +91 9234471293.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+919234471293"))
                    context.startActivity(dialIntent)
                    onDismiss()
                }
            ) {
                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Call +91 9234471293")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
