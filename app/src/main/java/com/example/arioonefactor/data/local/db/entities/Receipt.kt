package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Keep
@Entity
data class Receipt(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val receiptNumber: Int,
    val recNum: String,

    val sellerName: String = "",
    val sellerNIN: String = "",
    val sellerPhon: String = "",
    val sellerCN: String = "",
    val sellerIBAN: String = "",
    val sellerAddress: String = "",
    val sellerBusiness: String = "",

    val buyerId: Int = 0,
    val buyerName: String = "",
    val buyerPhon: String = "",
    val buyerDebt: Long = 0L,

    val totalAmount: Long = 0L,
    val paymentAmount: Long = 0L,
    val finalAmount: Long = 0L,
    val disCount: Long = 0L,
    val tax: Long = 0L,
    val wage: Long = 0L,

    val paymentMethod: String = "",

    val date: String,
    val createdAt: Long = System.currentTimeMillis(),

    val signatureBytes: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Receipt) return false
        return id == other.id &&
            receiptNumber == other.receiptNumber &&
            recNum == other.recNum &&
            sellerName == other.sellerName &&
            sellerNIN == other.sellerNIN &&
            sellerPhon == other.sellerPhon &&
            sellerCN == other.sellerCN &&
            sellerIBAN == other.sellerIBAN &&
            sellerAddress == other.sellerAddress &&
            sellerBusiness == other.sellerBusiness &&
            buyerId == other.buyerId &&
            buyerName == other.buyerName &&
            buyerPhon == other.buyerPhon &&
            buyerDebt == other.buyerDebt &&
            totalAmount == other.totalAmount &&
            paymentAmount == other.paymentAmount &&
            finalAmount == other.finalAmount &&
            disCount == other.disCount &&
            tax == other.tax &&
            wage == other.wage &&
            paymentMethod == other.paymentMethod &&
            date == other.date &&
            createdAt == other.createdAt &&
            (signatureBytes?.contentEquals(other.signatureBytes) ?: (other.signatureBytes == null))
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + receiptNumber.hashCode()
        result = 31 * result + recNum.hashCode()
        result = 31 * result + sellerName.hashCode()
        result = 31 * result + sellerNIN.hashCode()
        result = 31 * result + sellerPhon.hashCode()
        result = 31 * result + sellerCN.hashCode()
        result = 31 * result + sellerIBAN.hashCode()
        result = 31 * result + sellerAddress.hashCode()
        result = 31 * result + sellerBusiness.hashCode()
        result = 31 * result + buyerId.hashCode()
        result = 31 * result + buyerName.hashCode()
        result = 31 * result + buyerPhon.hashCode()
        result = 31 * result + buyerDebt.hashCode()
        result = 31 * result + totalAmount.hashCode()
        result = 31 * result + paymentAmount.hashCode()
        result = 31 * result + finalAmount.hashCode()
        result = 31 * result + disCount.hashCode()
        result = 31 * result + tax.hashCode()
        result = 31 * result + wage.hashCode()
        result = 31 * result + paymentMethod.hashCode()
        result = 31 * result + date.hashCode()
        result = 31 * result + createdAt.hashCode()
        result = 31 * result + (signatureBytes?.contentHashCode() ?: 0)
        return result
    }
}
