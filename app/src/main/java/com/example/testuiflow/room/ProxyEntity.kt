package com.example.testuiflow.room

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.testuiflow.model.AuthType

@Entity(
    tableName = "proxies",
    indices = [Index(value = ["name"]), Index(value = ["isActive"])]
)
data class ProxyEntity(
    @PrimaryKey val id: String,
    val name: String,
    val domain: String,
    val port: Int,
    val authType: AuthType,
    val username: String?,
    val password: String?,
    val enabled: Boolean,
    val isActive: Boolean,
)


class Converters {
    @TypeConverter
    fun authToString(a: AuthType): String = a.name
    @TypeConverter fun stringToAuth(s: String): AuthType = runCatching { AuthType.valueOf(s) }.getOrElse { AuthType.NONE }
}