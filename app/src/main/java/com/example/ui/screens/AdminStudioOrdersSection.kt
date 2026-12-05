package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.ui.theme.Amber50
import com.example.ui.theme.Amber600
import com.example.ui.theme.Amber950
import com.example.ui.theme.Cobalt50
import com.example.ui.theme.Cobalt600
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald600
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
import java.io.File

@Composable
fun AdminLoginDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onVerify: (mobileId: String, password: String) -> Unit,
) {
    var adminMobile by remember { mutableStateOf("") }
    var adminPass by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = Slate900)
                            Text(
                                text = "Firebase Admin Login",
                                style = MaterialTheme.typography.titleLarge,
                                color = Slate900
                            )
                        }
                        Text(
                            text = "Owner: GAURAJ KUMAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = Amber600
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close admin login")
                    }
                }

                OutlinedTextField(
                    value = adminMobile,
                    onValueChange = { adminMobile = it.filter(Char::isDigit).take(12) },
                    label = { Text("Admin Mobile ID") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_mobile_input")
                )

                OutlinedTextField(
                    value = adminPass,
                    onValueChange = { adminPass = it },
                    label = { Text("Admin Security Password") },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_password_input")
                )

                if (errorMessage != null) {
                    Surface(
                        color = Ruby50,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Ruby700,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = { onVerify(adminMobile, adminPass) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Slate900,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_verify_button")
                ) {
                    Text(
                        text = "Verify & Open Live Studio",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AdminKpiGrid(orders: List<Order>) {
    val total = orders.size
    val delivered = orders.count { it.statusEnum == OrderStatus.DELIVERED }
    val pending = orders.count {
        it.statusEnum == OrderStatus.PENDING ||
            it.statusEnum == OrderStatus.PACKED ||
            it.statusEnum == OrderStatus.SHIPPED
    }
    val cancelled = orders.count { it.statusEnum == OrderStatus.CANCELLED }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiStatCard("TOTAL ORDERS", "$total", Amber50, Amber950, Amber600, Modifier.weight(1f))
            KpiStatCard("DELIVERED", "$delivered", Emerald50, Emerald700, Emerald600, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiStatCard("OPEN / PENDING", "$pending", Cobalt50, Cobalt600, Cobalt600, Modifier.weight(1f))
            KpiStatCard("CANCELLED", "$cancelled", Ruby50, Ruby700, Ruby600, Modifier.weight(1f))
        }
    }
}

@Composable
private fun KpiStatCard(
    label: String,
    value: String,
    bgColor: Color,
    valueColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = valueColor.copy(alpha = 0.85f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = valueColor,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun AdminOrdersSection(
    orders: List<Order>,
    onUpdateStatus: (String, OrderStatus) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var orderSearch by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var filterMenuExpanded by remember { mutableStateOf(false) }

    val filtered = remember(orders, orderSearch, statusFilter) {
        val q = orderSearch.trim().lowercase()
        orders.filter { o ->
            val matchesQuery = q.isBlank() ||
                o.id.lowercase().contains(q) ||
                o.customerName.lowercase().contains(q) ||
                o.customerPhone.contains(q)
            val matchesStatus = statusFilter == "ALL" || o.status.equals(statusFilter, ignoreCase = true)
            matchesQuery && matchesStatus
        }
    }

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
                text = "Live Firebase Customer Orders & CSV Export",
                style = MaterialTheme.typography.titleMedium,
                color = Slate900,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = orderSearch,
                onValueChange = { orderSearch = it },
                placeholder = { Text("Search Order ID, Name or Mobile...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_order_search_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { filterMenuExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            text = if (statusFilter == "ALL") "Status: All" else "Status: $statusFilter",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    DropdownMenu(
                        expanded = filterMenuExpanded,
                        onDismissRequest = { filterMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Statuses") },
                            onClick = { statusFilter = "ALL"; filterMenuExpanded = false }
                        )
                        OrderStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.label) },
                                onClick = { statusFilter = st.label; filterMenuExpanded = false }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        exportOrdersCsv(context, orders, onShowMessage)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald600,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(46.dp)
                        .testTag("export_csv_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (filtered.isEmpty()) {
                Text(
                    text = "No matching orders found in Firebase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filtered.forEach { order ->
                        AdminOrderItemCard(
                            order = order,
                            onUpdateStatus = { newStatus -> onUpdateStatus(order.id, newStatus) },
                            onDelete = { onDeleteOrder(order.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrderItemCard(
    order: Order,
    onUpdateStatus: (OrderStatus) -> Unit,
    onDelete: () -> Unit,
) {
    var statusMenuOpen by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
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
                        text = order.orderDate.ifBlank { "Today" },
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box {
                        OutlinedButton(
                            onClick = { statusMenuOpen = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text(
                                text = order.status,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        DropdownMenu(
                            expanded = statusMenuOpen,
                            onDismissRequest = { statusMenuOpen = false }
                        ) {
                            OrderStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.label) },
                                    onClick = {
                                        statusMenuOpen = false
                                        onUpdateStatus(st)
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete order",
                            tint = Ruby600
                        )
                    }
                }
            }

            HorizontalDivider(color = Slate100)

            Text(
                text = "Customer: ${order.customerName} (${order.customerPhone})",
                style = MaterialTheme.typography.bodySmall,
                color = Slate900,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Total Amount: ₹${order.total} (COD)",
                style = MaterialTheme.typography.bodySmall,
                color = Amber600,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Address: ${order.customerHouse}, ${order.customerCity} - ${order.customerPincode}",
                style = MaterialTheme.typography.bodySmall,
                color = Slate500
            )
            Surface(
                color = Slate50,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Slate100),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Items: ${order.itemsSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate700,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

private fun exportOrdersCsv(
    context: Context,
    orders: List<Order>,
    onShowMessage: (String) -> Unit,
) {
    if (orders.isEmpty()) {
        onShowMessage("No orders available to export yet.")
        return
    }
    try {
        val sb = StringBuilder()
        sb.appendLine("Order ID,Customer Name,Mobile,Address,City,PinCode,Items,Total,Status")
        orders.forEach { o ->
            fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
            sb.appendLine(
                "${o.id},${esc(o.customerName)},${o.customerPhone},${esc(o.customerHouse)},${esc(o.customerCity)},${o.customerPincode},${esc(o.itemsSummary)},${o.total},${o.status}"
            )
        }
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val csvFile = File(exportDir, "GSP_Mart_Firebase_Orders.csv")
        csvFile.writeText(sb.toString())

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "GSP Mart Firebase Orders CSV")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export Orders CSV"))
    } catch (e: Exception) {
        onShowMessage("CSV export failed: ${e.localizedMessage ?: "Unknown error"}")
    }
}
