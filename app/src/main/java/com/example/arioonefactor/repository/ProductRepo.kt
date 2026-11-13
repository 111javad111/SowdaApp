package com.example.arioonefactor.repository

import android.util.Log
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.dao.ProductDao
import com.example.arioonefactor.data.local.db.entities.Buyer
import com.example.arioonefactor.data.local.db.entities.Product
import com.example.arioonefactor.data.local.db.entities.Seller
import java.lang.Exception
import javax.inject.Inject

class ProductRepo @Inject constructor(
    private val productDao: ProductDao,
    private val date: PersianDate
){

    fun getProducts() = productDao.getProducts()

    suspend fun getProduct(id: Int) = productDao.getProduct(id)


    fun getNowDate() =
        "${date.year}/${date.month}/${date.dayOfMonth}"
    fun getNowHour() =
        "${date.hour}:${date.minute}:${date.second}"


    suspend fun addProduct(product: Product) =
        try {
            val result = productDao.insertProduct(product)
            result > 0
        } catch (e: Exception) {
            Log.i("ROOM_ERROR", e.message.toString())
            false
        }

    suspend fun updateProduct(product: Product) = productDao.updateProduct(product)

    suspend fun deleteProduct(id: Int) = productDao.deleteProductById(id)

}