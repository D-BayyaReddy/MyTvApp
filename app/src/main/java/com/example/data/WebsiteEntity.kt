package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "websites")
data class WebsiteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val iconUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun getEffectiveIconUrl(): String {
        if (!iconUrl.isNullOrBlank()) {
            return iconUrl
        }
        return try {
            val uri = java.net.URI(url)
            val host = uri.host ?: url
            val cleanHost = if (host.startsWith("www.")) host.removePrefix("www.") else host
            "https://www.google.com/s2/favicons?domain=$cleanHost&sz=128"
        } catch (_: Exception) {
            "https://www.google.com/s2/favicons?domain=$url&sz=128"
        }
    }
}
