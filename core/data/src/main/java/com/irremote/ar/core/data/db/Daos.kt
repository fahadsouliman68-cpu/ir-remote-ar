package com.irremote.ar.core.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {

    @Query("SELECT * FROM devices ORDER BY favorite DESC, sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices WHERE id = :id")
    fun observeById(id: Long): Flow<DeviceEntity?>

    @Query("SELECT * FROM devices WHERE id = :id")
    suspend fun findById(id: Long): DeviceEntity?

    @Query("SELECT * FROM devices")
    suspend fun all(): List<DeviceEntity>

    @Query("SELECT MAX(sortOrder) FROM devices")
    suspend fun maxSortOrder(): Int?

    @Insert
    suspend fun insert(device: DeviceEntity): Long

    @Update
    suspend fun update(device: DeviceEntity)

    @Delete
    suspend fun delete(device: DeviceEntity)

    @Query("DELETE FROM devices WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CustomCodeDao {

    @Query("SELECT * FROM custom_codes WHERE deviceId = :deviceId")
    suspend fun forDevice(deviceId: Long): List<CustomCodeEntity>

    @Query("SELECT * FROM custom_codes WHERE deviceId = :deviceId AND button = :button LIMIT 1")
    suspend fun find(deviceId: Long, button: String): CustomCodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(code: CustomCodeEntity)

    @Query("DELETE FROM custom_codes WHERE deviceId = :deviceId")
    suspend fun deleteForDevice(deviceId: Long)
}

@Dao
interface ImportedCodeDao {

    @Query("SELECT * FROM imported_codes")
    suspend fun all(): List<ImportedCodeEntity>

    @Insert
    suspend fun insertAll(codes: List<ImportedCodeEntity>)

    @Query("DELETE FROM imported_codes")
    suspend fun clear()
}
