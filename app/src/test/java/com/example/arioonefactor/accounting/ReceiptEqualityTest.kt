package com.example.arioonefactor.accounting

import com.example.arioonefactor.data.local.db.entities.Receipt
import org.junit.Assert.*
import org.junit.Test

class ReceiptEqualityTest {
    private val receipt = Receipt(id = 1, receiptNumber = 1, recNum = "INV-1405-0001", date = "1405/02/05", createdAt = 10, signatureBytes = byteArrayOf(1, 2))
    @Test fun financialUpdatesAreNotSwallowedByStateFlow() {
        assertNotEquals(receipt, receipt.copy(paymentAmount = 50))
        assertNotEquals(receipt, receipt.copy(finalAmount = 100))
        assertNotEquals(receipt, receipt.copy(buyerName = "updated"))
    }
    @Test fun signaturesCompareByContent() {
        val identical = receipt.copy(signatureBytes = byteArrayOf(1, 2))
        assertEquals(receipt, identical)
        assertEquals(receipt.hashCode(), identical.hashCode())
        assertNotEquals(receipt, receipt.copy(signatureBytes = byteArrayOf(1, 3)))
        assertNotEquals(receipt, receipt.copy(signatureBytes = null))
    }
}
