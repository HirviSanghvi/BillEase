package com.billease.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.billease.data.local.entity.BillEntity
import com.billease.data.local.entity.BillItemEntity
import com.billease.data.local.entity.BillWithItems
import com.billease.data.local.entity.CustomerEntity
import com.billease.data.local.entity.InvoiceCounterEntity
import com.billease.data.local.entity.ProductEntity
import com.billease.data.local.entity.ShopEntity
import com.billease.data.local.entity.SyncStatus
import com.billease.data.local.entity.TransactionStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface BillEaseDao {

    // --- Shop ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShop(shop: ShopEntity)

    @Query("SELECT * FROM shops WHERE shopId = :shopId LIMIT 1")
    fun observeShopById(shopId: String): Flow<ShopEntity?>

    @Query("SELECT * FROM shops LIMIT 1")
    fun observeShop(): Flow<ShopEntity?>

    @Query("SELECT * FROM shops LIMIT 1")
    suspend fun getShop(): ShopEntity?

    // --- Customers ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Query("SELECT * FROM customers WHERE shopId = :shopId ORDER BY name ASC")
    fun observeCustomers(shopId: String): Flow<List<CustomerEntity>>

    // --- Products ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Query("SELECT * FROM products WHERE shopId = :shopId ORDER BY name ASC")
    fun observeProducts(shopId: String): Flow<List<ProductEntity>>

    // --- Invoice Counter ---
    @Query("SELECT lastSequence FROM invoice_counters WHERE shopId = :shopId AND financialYear = :financialYear")
    suspend fun getLastSequence(shopId: String, financialYear: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCounter(counter: InvoiceCounterEntity)

    // --- Bills & Items ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillItems(items: List<BillItemEntity>)

    @Update
    suspend fun updateBill(bill: BillEntity)

    @Transaction
    suspend fun saveBillAtomically(
        bill: BillEntity,
        items: List<BillItemEntity>,
        financialYear: String,
        sequenceUsed: Int
    ) {
        upsertCounter(InvoiceCounterEntity(bill.shopId, financialYear, sequenceUsed))
        insertBill(bill)
        insertBillItems(items)
    }

    @Transaction
    @Query("SELECT * FROM bills WHERE billId = :billId")
    suspend fun getBillWithItems(billId: String): BillWithItems?

    @Transaction
    @Query("SELECT * FROM bills WHERE shopId = :shopId ORDER BY invoiceDate DESC")
    fun observeAllBills(shopId: String): Flow<List<BillWithItems>>

    @Transaction
    @Query(
        """
        SELECT * FROM bills
        WHERE shopId = :shopId
          AND invoiceDate BETWEEN :startMillis AND :endMillis
        ORDER BY invoiceDate DESC
        """
    )
    fun observeBillsInRange(
        shopId: String,
        startMillis: Long,
        endMillis: Long
    ): Flow<List<BillWithItems>>

    @Query(
        """
        SELECT * FROM bills
        WHERE shopId = :shopId
          AND (invoiceNumber LIKE '%' || :query || '%'
               OR customerName LIKE '%' || :query || '%'
               OR customerPhone LIKE '%' || :query || '%')
        ORDER BY invoiceDate DESC
        """
    )
    fun searchBills(shopId: String, query: String): Flow<List<BillEntity>>

    @Query(
        """
        UPDATE bills
        SET transactionStatus = :status,
            updatedAt = :updatedAt,
            syncStatus = :syncStatus
        WHERE billId = :billId
        """
    )
    suspend fun updateBillStatus(
        billId: String,
        status: String = TransactionStatus.CANCELLED,
        updatedAt: Long = System.currentTimeMillis(),
        syncStatus: String = SyncStatus.PENDING
    )

    @Query("SELECT * FROM bills WHERE syncStatus != :syncedStatus")
    suspend fun getPendingSyncBills(syncedStatus: String = SyncStatus.SYNCED): List<BillEntity>
}
