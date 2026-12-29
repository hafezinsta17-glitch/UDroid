package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.BootLogEntry
import com.example.data.model.EnvironmentProfile
import com.example.data.model.RootfsImage
import kotlinx.coroutines.flow.Flow

@Dao
interface EnvironmentDao {
    @Query("SELECT * FROM environments ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<EnvironmentProfile>>

    @Query("SELECT * FROM environments WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<EnvironmentProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: EnvironmentProfile): Long

    @Update
    suspend fun update(profile: EnvironmentProfile)

    @Query("DELETE FROM environments WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface RootfsImageDao {
    @Query("SELECT * FROM rootfs_images ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<RootfsImage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(image: RootfsImage): Long

    @Query("DELETE FROM rootfs_images WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BootLogDao {
    @Query("SELECT * FROM boot_logs WHERE environmentId = :envId ORDER BY timestamp DESC LIMIT 100")
    fun observeForEnvironment(envId: Long): Flow<List<BootLogEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BootLogEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<BootLogEntry>)

    @Query("DELETE FROM boot_logs WHERE environmentId = :envId")
    suspend fun deleteForEnvironment(envId: Long)
}
