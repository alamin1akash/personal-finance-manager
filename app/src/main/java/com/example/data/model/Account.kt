package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AccountType {
    CASH,
    BANK,
    BKASH,
    NAGAD,
    OTHER
}

enum class WalletOwnershipMode {
    PRIVATE,
    SHARED,
    FAMILY
}

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nameBn: String = name,
    val type: AccountType,
    val initialBalance: Double = 0.0,
    val iconName: String = "account_balance_wallet",
    val colorHex: String = "#0F5132",
    val isArchived: Boolean = false,
    val openingBalanceDate: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val last4Digits: String = "",
    val senderKeywords: String = "",
    val ownershipMode: WalletOwnershipMode = WalletOwnershipMode.PRIVATE,
    val remoteId: String? = null,
    val ownerUserId: String? = null
)
