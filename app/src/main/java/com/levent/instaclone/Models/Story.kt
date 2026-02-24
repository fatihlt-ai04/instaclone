package com.levent.instaclone.data.model

import kotlinx.serialization.Serializable

// Mevcut Story Sınıfı (Okuma için)
@Serializable
data class Story(
    val id: Long? = null,
    val created_at: String? = null,
    val user_id: String,
    val media_url: String,
    val media_type: String = "image",
    val caption: String? = null,
    val audio_url: String? = null, // 🔥 YENİ: Müzik Linki
    val music_name: String? = null // 🔥 YEN
)

// 🔥 YENİ EKLENEN SINIF (Yükleme için - ID yok)
@Serializable
data class StoryInsert(
    val user_id: String,
    val media_url: String,
    val media_type: String = "image",
    val caption: String? = null,
    val audio_url: String? = null ,// 🔥 YENİ: Müzik Linki
    val music_name: String? = null // 🔥 YEN
)