package io.zam.luna.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CredentialDao {
    @Query("SELECT * FROM credentials ORDER BY updatedAt DESC")
    fun getAll(): Flow<List<SavedCredential>>

    @Query("SELECT * FROM credentials ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<SavedCredential>

    @Query("SELECT * FROM credentials WHERE origin = :origin OR origin LIKE '%' || :host || '%' ORDER BY updatedAt DESC")
    suspend fun findForOrigin(origin: String, host: String): List<SavedCredential>

    @Query("SELECT * FROM credentials WHERE origin = :origin AND username = :username LIMIT 1")
    suspend fun findExact(origin: String, username: String): SavedCredential?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(credential: SavedCredential)

    @Query("DELETE FROM credentials WHERE guid = :guid")
    suspend fun deleteByGuid(guid: String)

    @Query("DELETE FROM credentials")
    suspend fun clear()
}
