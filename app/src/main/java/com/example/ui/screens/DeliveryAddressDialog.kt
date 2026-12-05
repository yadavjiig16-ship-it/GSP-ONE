package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DeliveryAddress
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Ruby600
import com.example.ui.theme.Slate900

@Composable
fun DeliveryAddressDialog(
    initialAddress: DeliveryAddress?,
    defaultMobile: String,
    defaultName: String,
    onDismiss: () -> Unit,
    onSave: (DeliveryAddress) -> Unit,
) {
    var fullName by remember { mutableStateOf(initialAddress?.fullName ?: defaultName) }
    var phone by remember { mutableStateOf(initialAddress?.phone ?: defaultMobile) }
    var house by remember { mutableStateOf(initialAddress?.house ?: "") }
    var city by remember { mutableStateOf(initialAddress?.city ?: "") }
    var pincode by remember { mutableStateOf(initialAddress?.pincode ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Delivery Details (5 Fields)",
                            style = MaterialTheme.typography.titleLarge,
                            color = Slate900
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_address_dialog_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close delivery dialog")
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Ruby600,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it.take(80); validationError = null },
                    label = { Text("1. Full Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("address_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter(Char::isDigit).take(10); validationError = null },
                    label = { Text("2. Mobile Number (10 Digits) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("address_phone_input")
                )

                OutlinedTextField(
                    value = house,
                    onValueChange = { house = it.take(160); validationError = null },
                    label = { Text("3. House No / Mohalla / Village *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("address_house_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it.take(80); validationError = null },
                        label = { Text("4. City *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("address_city_input")
                    )

                    OutlinedTextField(
                        value = pincode,
                        onValueChange = { pincode = it.filter(Char::isDigit).take(6); validationError = null },
                        label = { Text("5. Pin Code *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("address_pincode_input")
                    )
                }

                Button(
                    onClick = {
                        when {
                            fullName.isBlank() -> validationError = "Please enter your full name."
                            phone.length != 10 -> validationError = "Mobile number must be exactly 10 digits."
                            house.isBlank() -> validationError = "Please enter your house number, mohalla, or village."
                            city.isBlank() -> validationError = "Please enter your city."
                            pincode.length != 6 -> validationError = "Pin code must be exactly 6 digits."
                            else -> onSave(
                                DeliveryAddress(
                                    fullName = fullName.trim(),
                                    phone = phone.trim(),
                                    house = house.trim(),
                                    city = city.trim(),
                                    pincode = pincode.trim()
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_address_button")
                ) {
                    Text(
                        text = "Save Delivery Details",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
