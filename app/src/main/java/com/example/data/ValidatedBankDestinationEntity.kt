package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity storing locally validated Bank Wire destinations (ISO 13616 IBAN + ISO 9362 BIC)
 * so merchants can quickly select and reuse verified payout destinations offline.
 */
@Entity(
    tableName = "validated_bank_destinations",
    indices = [
        Index(value = ["iban", "swiftBic"], unique = true),
        Index(value = ["lastUsedAt"])
    ]
)
data class ValidatedBankDestinationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "label")
    val label: String,

    @ColumnInfo(name = "bankName")
    val bankName: String,

    @ColumnInfo(name = "accountHolderName")
    val accountHolderName: String,

    @ColumnInfo(name = "iban")
    val iban: String,

    @ColumnInfo(name = "swiftBic")
    val swiftBic: String,

    @ColumnInfo(name = "routingNumber")
    val routingNumber: String = "",

    @ColumnInfo(name = "country")
    val country: String = "Netherlands",

    @ColumnInfo(name = "currencyCode")
    val currencyCode: String = "EUR",

    @ColumnInfo(name = "usageCount")
    val usageCount: Int = 1,

    @ColumnInfo(name = "validatedAt")
    val validatedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "lastUsedAt")
    val lastUsedAt: Long = System.currentTimeMillis()
)
