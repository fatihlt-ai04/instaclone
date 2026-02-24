package com.levent.instaclone.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Comment(
    val id: String,
    val post_id: String, // Yorum yapılan gönderinin ID'si
    val user_id: String, // Yorumu yapan kişinin ID'si
    val content: String, // Yorum metni

    @SerialName("created_at")
    val created_at: String,

    // Yorumu yapan kişinin bilgileri (Relation olarak çekeceğiz)
    val users: UserInfo? = null
)