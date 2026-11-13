package com.example.arioonefactor.utils

import androidx.compose.ui.graphics.vector.ImageVector

data class PurchasePackage(
    val title: String,
    val sku: String,
    val description: String
)



data class HomeCart(
    val icon: ImageVector,
    val description: String,
    val count: Int = 0,
    val rout: String
)


