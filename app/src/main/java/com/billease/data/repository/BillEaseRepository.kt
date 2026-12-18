package com.billease.data.repository

import com.billease.data.local.dao.BillEaseDao
import com.billease.data.local.entity.BillEntity
import com.billease.data.local.entity.BillItemEntity
import com.billease.data.local.entity.BillWithItems
import com.billease.data.local.entity.CustomerEntity
import com.billease.data.local.entity.ProductEntity
import com.billease.data.local.entity.ShopEntity
import com.billease.data.local.entity.TransactionStatus
import com.billease.domain.calculator.BillCalculator
import com.billease.domain.calculator.InvoiceNumberGenerator
import com.billease.domain.calculator.LineItemInput
import com.billease.domain.calculator.TaxMode
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.util.UUID

/**
 * Single repository layer exposing Room data and atomic bill creation.
 * Room is always the primary source of truth (offline-first).
 */
class BillEaseRepository(private val dao: BillEaseDao) {

    // --- Shop ---
    fun observeShop(): Flow<ShopEntity?> = dao.observeShop()
    suspend fun getShop(): ShopEntity? = dao.getShop()
    suspend fun saveShop(shop: ShopEntity) = dao.upsertShop(shop)

    // --- Customers & Products ---
    fun observeCustomers(shopId: String): Flow<List<CustomerEntity>> = dao.observeCustomers(shopId)
    suspend fun saveCustomer(customer: CustomerEntity) = dao.upsertCustomer(customer)

    fun observeProducts(shopId: String): Flow<List<ProductEntity>> = dao.observeProducts(shopId)
    suspend fun saveProduct(product: ProductEntity) = dao.upsertProduct(product)

    // --- Bills ---
    fun observeAllBills(shopId: String): Flow<List<BillWithItems>> = dao.observeAllBills(shopId)

    fun observeBillsInRange(
        shopId: String,
        startMillis: Long,
        endMillis: Long
    ): Flow<List<BillWithItems>> = dao.observeBillsInRange(shopId, startMillis, endMillis)

    fun searchBills(shopId: String, query: String): Flow<List<BillEntity>> =
        dao.searchBills(shopId, query)

    suspend fun getBillWithItems(billId: String): BillWithItems? = dao.getBillWithItems(billId)

    suspend fun cancelBill(billId: String) =
        dao.updateBillStatus(billId = billId, status = TransactionStatus.CANCELLED)

    /**
     * Calculates totals with [BillCalculator], allocates the next sequential
     * invoice number for the current Indian financial year, and saves the
     * bill and all its items atomically inside a Room transaction.
     */
    suspend fun createAndSaveBill(
        shopId: String,
        items: List<LineItemInput>,
        taxMode: TaxMode,
        paymentMethod: String,
        paymentStatus: String,
        customerId: String? = null,
        customerName: String? = null,
        customerPhone: String? = null,
        billDiscountAmount: BigDecimal = BigDecimal.ZERO,
        invoiceDateMillis: Long = System.currentTimeMillis()
    ): BillWithItems {
        val calc = BillCalculator.calculate(
            items = items,
            taxMode = taxMode,
            billDiscountAmount = billDiscountAmount
        )

        val financialYear = InvoiceNumberGenerator.financialYearLabel(invoiceDateMillis)
        val nextSequence = (dao.getLastSequence(shopId, financialYear) ?: 0) + 1
        val invoiceNumber = InvoiceNumberGenerator.format(financialYear, nextSequence)
        val billId = UUID.randomUUID().toString()

        val billEntity = BillEntity(
            billId = billId,
            shopId = shopId,
            customerId = customerId,
            customerName = customerName?.takeIf { it.isNotBlank() },
            customerPhone = customerPhone?.takeIf { it.isNotBlank() },
            invoiceNumber = invoiceNumber,
            invoiceDate = invoiceDateMillis,
            subtotal = calc.subtotal.toPlainString(),
            discountTotal = calc.totalDiscount.toPlainString(),
            taxableAmount = calc.taxableAmount.toPlainString(),
            cgstTotal = calc.cgstTotal.toPlainString(),
            sgstTotal = calc.sgstTotal.toPlainString(),
            igstTotal = calc.igstTotal.toPlainString(),
            taxTotal = calc.taxTotal.toPlainString(),
            roundOff = calc.roundOff.toPlainString(),
            grandTotal = calc.finalPayableAmount.toPlainString(),
            paymentMethod = paymentMethod,
            paymentStatus = paymentStatus,
            invoiceType = taxMode.name
        )

        val itemEntities = calc.items.map { item ->
            BillItemEntity(
                billItemId = UUID.randomUUID().toString(),
                billId = billId,
                itemDescription = item.description,
                quantity = item.quantity.toPlainString(),
                unitPrice = item.unitPrice.toPlainString(),
                discountAmount = item.discountAmount.toPlainString(),
                taxableAmount = item.taxableAmount.toPlainString(),
                gstRatePercent = item.gstRatePercent.toPlainString(),
                cgstAmount = item.cgstAmount.toPlainString(),
                sgstAmount = item.sgstAmount.toPlainString(),
                igstAmount = item.igstAmount.toPlainString(),
                taxAmount = item.taxAmount.toPlainString(),
                lineTotal = item.lineTotal.toPlainString()
            )
        }

        dao.saveBillAtomically(
            bill = billEntity,
            items = itemEntities,
            financialYear = financialYear,
            sequenceUsed = nextSequence
        )

        return BillWithItems(bill = billEntity, items = itemEntities)
    }
}
