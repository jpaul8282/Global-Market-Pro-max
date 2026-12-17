package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for storing, querying, and managing locally validated IBAN & BIC payout destinations.
 */
@Dao
interface ValidatedBankDestinationDao {

    @Query("SELECT * FROM validated_bank_destinations ORDER BY lastUsedAt DESC, validatedAt DESC")
    fun getAllValidatedDestinations(): Flow<List<ValidatedBankDestinationEntity>>

    @Query("SELECT * FROM validated_bank_destinations WHERE iban = :iban AND swiftBic = :swiftBic LIMIT 1")
    suspend fun findByIbanAndBic(iban: String, swiftBic: String): ValidatedBankDestinationEntity?

    @Query("SELECT * FROM validated_bank_destinations WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ValidatedBankDestinationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDestination(destination: ValidatedBankDestinationEntity): Long

    @Update
    suspend fun updateDestination(destination: ValidatedBankDestinationEntity)

    @Query("DELETE FROM validated_bank_destinations WHERE id = :id")
    suspend fun deleteDestinationById(id: Long)

    @Query("DELETE FROM validated_bank_destinations")
    suspend fun clearAllDestinations()
}
