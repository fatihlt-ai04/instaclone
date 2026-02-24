package com.levent.instaclone.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Post(
    val id: String,
    val user_id: String,

    @SerialName("image_url")
    val imageUrl: String,

    val caption: String? = null,

    @SerialName("created_at")
    val createdAt: String,

    // İlişkili kullanıcı bilgisi
    val users: UserInfo? = null,

    // Supabase’den gelen likes(*)
    val likes: List<LikeInfo> = emptyList(),

    // Hesaplanan alanlar
    val is_liked: Boolean = false,
    val likes_count: Long = 0

)



@Serializable
data class LikeInfo(
    val id: String,
    val user_id: String,
    val post_id: String
)
