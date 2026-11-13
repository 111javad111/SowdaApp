package com.example.arioonefactor.utils



data class ReceiptItemUi (
    val receiptId: Int? = null,
    val productName: String,
    val type: String,
    val quantity: Float,
    val unitPrice: Long,
    val totalPrice: Long,
    val profit: Long = 0L
)


data class CardTabItem(
    val id: Int,
    val title: String,
    val cardText: String,
    val description: String
)

