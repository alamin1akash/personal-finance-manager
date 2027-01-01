package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Group
import androidx.compose.ui.graphics.vector.ImageVector

object IconHelper {
    fun getIcon(name: String): ImageVector {
        return when (name.lowercase()) {
            "payments" -> Icons.Default.Payments
            "account_balance" -> Icons.Default.AccountBalance
            "phone_android" -> Icons.Default.PhoneAndroid
            "account_balance_wallet" -> Icons.Default.AccountBalanceWallet
            "storefront" -> Icons.Default.Storefront
            "laptop_mac" -> Icons.Default.LaptopMac
            "trending_up" -> Icons.AutoMirrored.Filled.TrendingUp
            "card_giftcard" -> Icons.Default.CardGiftcard
            "attach_money" -> Icons.Default.AttachMoney
            "restaurant" -> Icons.Default.Restaurant
            "shopping_cart" -> Icons.Default.ShoppingCart
            "home" -> Icons.Default.Home
            "receipt_long" -> Icons.AutoMirrored.Filled.ReceiptLong
            "directions_bus" -> Icons.Default.DirectionsBus
            "local_mall" -> Icons.Default.LocalMall
            "local_hospital" -> Icons.Default.LocalHospital
            "school" -> Icons.Default.School
            "movie" -> Icons.Default.Movie
            "savings" -> Icons.Default.Savings
            "swap_horiz" -> Icons.Default.SwapHoriz
            "credit_card" -> Icons.Default.CreditCard
            "currency_bitcoin", "crypto", "bitcoin" -> Icons.Default.CurrencyBitcoin
            "group" -> Icons.Default.Group
            else -> Icons.Default.Category
        }
    }
}
