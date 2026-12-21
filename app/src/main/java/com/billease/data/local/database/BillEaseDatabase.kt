package com.billease.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.billease.data.local.dao.BillEaseDao
import com.billease.data.local.entity.BillEntity
import com.billease.data.local.entity.BillItemEntity
import com.billease.data.local.entity.CustomerEntity
import com.billease.data.local.entity.InvoiceCounterEntity
import com.billease.data.local.entity.ProductEntity
import com.billease.data.local.entity.ShopEntity

@Database(
    entities = [
        ShopEntity::class,
        CustomerEntity::class,
        ProductEntity::class,
        BillEntity::class,
        BillItemEntity::class,
        InvoiceCounterEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class BillEaseDatabase : RoomDatabase() {

    abstract fun billEaseDao(): BillEaseDao

    companion object {
        @Volatile
        private var INSTANCE: BillEaseDatabase? = null

        fun getInstance(context: Context): BillEaseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BillEaseDatabase::class.java,
                    "billease.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
