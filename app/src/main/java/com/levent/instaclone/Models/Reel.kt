package com.levent.instaclone.models

import kotlinx.serialization.Serializable

@Serializable
data class Reel(
    val id: String,
    val user_id: String,
    val video_url: String,
    val caption: String?,
    val created_at: String,
    // Supabase'den join ile gelen kullanıcı bilgisi
    val users: UserInfo? = null,
    // 🔥 Reels Activity'de güncelleyeceğimiz alanlar:
    val likes: List<LikeInfo> = emptyList(),

    // Hesaplanan alanlar
    val is_liked: Boolean = false,
    val likes_count: Long = 0
)

