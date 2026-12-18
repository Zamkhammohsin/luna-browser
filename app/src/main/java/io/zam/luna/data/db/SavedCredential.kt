package io.zam.luna.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "credentials")
data class SavedCredential(
    @PrimaryKey val guid: String,
    val origin: String,
    val formActionOrigin: String = "",
    val httpRealm: String = "",
    val username: String,
    val encryptedPassword: String,
    val updatedAt: Long = System.currentTimeMillis()
)
