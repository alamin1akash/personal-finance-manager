package com.example.data.model

data class TransactionDetail(
    val transaction: Transaction,
    val account: Account?,
    val toAccount: Account? = null,
    val category: Category? = null
)
