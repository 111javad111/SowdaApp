package com.example.arioonefactor.navigation

sealed class Screens(val rout: String) {
    object Login: Screens(rout = "login")
    object AdminDashboard : Screens("adminDashboard")
    object CustomerList : Screens("customerList")
    object CustomerDetails : Screens("customerDetails")
    object AccountDetails : Screens("accountDetails")
    object AddCustomer : Screens("addCustomer")
    object UpdateCustomer : Screens("updateCustomer")
    object ProductList : Screens("productList")
    object ProductDetails : Screens("ProductDetails")
    object AddProduct : Screens("addProduct")
    object UpdateProduct : Screens("updateProduct")
    object Setting : Screens("setting")
    object Receipts: Screens("receipts")
    object CreateInvoice : Screens("createInvoice")
    object ReceiptPreview: Screens("invoicePreview")
    object SellChart: Screens("sellChart")
    object Splash: Screens("splash")

    object CashBook : Screens("cashBook")

    object BusinessPurchases : Screens("businessPurchases")
    object PurchaseReminders : Screens("purchaseReminders")

    object Guide : Screens("guide")
}
