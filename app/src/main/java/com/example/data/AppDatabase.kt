package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        TransactionLogEntity::class,
        ScannedProductEntity::class,
        TransactionHistoryEntity::class,
        InventoryProductEntity::class,
        TerminalTransactionLogEntity::class,
        SalesTransactionEntity::class,
        PayoutWireEntity::class,
        ValidatedBankDestinationEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun transactionLogDao(): TransactionLogDao
    abstract fun scannedProductDao(): ScannedProductDao
    abstract fun transactionHistoryDao(): TransactionHistoryDao
    abstract fun salesTerminalDao(): SalesTerminalDao
    abstract fun inventoryProductDao(): InventoryProductDao
    abstract fun salesTransactionDao(): SalesTransactionDao
    abstract fun payoutWireDao(): PayoutWireDao
    abstract fun validatedBankDestinationDao(): ValidatedBankDestinationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `validated_bank_destinations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `label` TEXT NOT NULL,
                        `bankName` TEXT NOT NULL,
                        `accountHolderName` TEXT NOT NULL,
                        `iban` TEXT NOT NULL,
                        `swiftBic` TEXT NOT NULL,
                        `routingNumber` TEXT NOT NULL,
                        `country` TEXT NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `validatedAt` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_validated_bank_destinations_iban_swiftBic` ON `validated_bank_destinations` (`iban`, `swiftBic`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_validated_bank_destinations_lastUsedAt` ON `validated_bank_destinations` (`lastUsedAt`)"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "globalmarket_database"
                )
                    .addMigrations(MIGRATION_7_8)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
