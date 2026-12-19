// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "designs")
data class DesignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val contentType: String,
    val contentJson: String,
    val styleJson: String,
    val thumbnailPath: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "scan_history")
data class ScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val value: String,
    val format: String,
    val timestamp: Long
)

@Dao
interface DesignDao {
    @Query("SELECT * FROM designs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DesignEntity>>

    @Query("SELECT * FROM designs WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavorites(): Flow<List<DesignEntity>>

    @Query("SELECT * FROM designs WHERE id = :id")
    suspend fun findById(id: Long): DesignEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DesignEntity): Long

    @Update
    suspend fun update(entity: DesignEntity)

    @Delete
    suspend fun delete(entity: DesignEntity)

    @Query("DELETE FROM designs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM designs")
    suspend fun deleteAll()

    @Query("SELECT thumbnailPath FROM designs WHERE thumbnailPath IS NOT NULL")
    suspend fun listThumbnailPaths(): List<String>

    @Query("SELECT COUNT(*) FROM designs")
    suspend fun count(): Int
}

@Dao
interface ScanDao {
    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT 200")
    fun observeAll(): Flow<List<ScanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ScanEntity): Long

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_history")
    suspend fun clear()
}

@Database(entities = [DesignEntity::class, ScanEntity::class], version = 1, exportSchema = false)
abstract class JoQrDatabase : RoomDatabase() {
    abstract fun designDao(): DesignDao
    abstract fun scanDao(): ScanDao
}
