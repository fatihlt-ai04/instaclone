package com.levent.instaclone.data.model

import kotlinx.serialization.Serializable

// Mevcut Sınıfın
@Serializable
data class DirectMessage(
    val id: Long? = null,
    val created_at: String? = null,
    val sender_id: String,
    val receiver_id: String,
    val content: String? = null,
    val message_type: String = "text",
    val is_read: Boolean = false,
    val reply_story_url: String? = null // 🔥 YENİ EKLENEN
)

// 🔥 YENİ EKLENEN SINIF (Burası eksikse hata verir)
@Serializable
data class DirectMessageInsert(
    val sender_id: String,
    val receiver_id: String,
    val content: String? = null,
    val message_type: String = "text",
    val is_read: Boolean = false,
    val reply_story_url: String? = null // 🔥 YENİ EKLENEN
)