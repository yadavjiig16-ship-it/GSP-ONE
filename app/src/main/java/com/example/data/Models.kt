package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class StoreSettings(
    @DocumentId val id: String = "config",
    val userId: String = "",
    val brandName: String = "GSP Mart",
    val accentColorHex: String = "#F59E0B",
    val deliveryFee: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val icon: String = "🛍️",
    val imageBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Grocery",
    val price: Long = 0L,
    val discount: Long = 0L,
    val imageBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val finalPrice: Long
        get() = if (discount > 0L) {
            (price - (price * discount / 100.0)).roundToLong().coerceAtLeast(1L)
        } else {
            price
        }
}

@Keep
@IgnoreExtraProperties
data class CustomerAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mobile: String = "",
    val displayName: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val addressName: String = "",
    val addressPhone: String = "",
    val addressHouse: String = "",
    val addressCity: String = "",
    val addressPincode: String = "",
    val cartProductIds: List<String> = emptyList(),
    val cartQuantities: List<Long> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDeliveryAddress(): DeliveryAddress? {
        if (addressName.isBlank() || addressHouse.isBlank() || addressCity.isBlank() || addressPincode.isBlank()) {
            return null
        }
        return DeliveryAddress(
            fullName = addressName,
            phone = addressPhone.ifBlank { mobile },
            house = addressHouse,
            city = addressCity,
            pincode = addressPincode
        )
    }
}

data class DeliveryAddress(
    val fullName: String,
    val phone: String,
    val house: String,
    val city: String,
    val pincode: String,
) {
    fun shortSummary(): String = "$fullName ($phone) • $house, $city - $pincode"
}

data class CartItem(
    val product: Product,
    val quantity: Int,
) {
    val lineTotal: Long get() = product.finalPrice * quantity
}

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    PACKED("Packed"),
    SHIPPED("Shipped"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    companion object {
        fun fromLabel(raw: String): OrderStatus =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerMobile: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerHouse: String = "",
    val customerCity: String = "",
    val customerPincode: String = "",
    val itemsSummary: String = "",
    val subtotal: Long = 0L,
    val deliveryFee: Long = 0L,
    val total: Long = 0L,
    val status: String = OrderStatus.PENDING.label,
    val orderDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: OrderStatus get() = OrderStatus.fromLabel(status)
}
