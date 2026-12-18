package io.zam.luna.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorite_sites")
data class FavoriteSiteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val url: String,
    val sortOrder: Int = 0
)

@Dao
interface FavoriteSiteDao {
    @Query("SELECT * FROM favorite_sites ORDER BY sortOrder ASC, id ASC")
    fun getAll(): Flow<List<FavoriteSiteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(site: FavoriteSiteEntity): Long

    @Update
    suspend fun update(site: FavoriteSiteEntity)

    @Query("DELETE FROM favorite_sites WHERE id = :id")
    suspend fun deleteById(id: Long)
}
