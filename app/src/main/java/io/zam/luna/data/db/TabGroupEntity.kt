package io.zam.luna.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tab_groups")
data class TabGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorHex: Long,
    val isCollapsed: Boolean = false,
    val sortOrder: Int = 0
)

@Dao
interface TabGroupDao {
    @Query("SELECT * FROM tab_groups ORDER BY sortOrder ASC, id ASC")
    fun getAll(): Flow<List<TabGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(group: TabGroupEntity): Long

    @Update
    suspend fun update(group: TabGroupEntity)

    @Query("UPDATE tab_groups SET isCollapsed = :collapsed WHERE id = :id")
    suspend fun setCollapsed(id: Long, collapsed: Boolean)

    @Query("DELETE FROM tab_groups WHERE id = :id")
    suspend fun deleteById(id: Long)
}
