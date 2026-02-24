package com.levent.instaclone.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(

    val id: String, // Supabase Auth UID'si ile eşleşir

    // 🎉 ZORUNLU EKLENTİ 1: users tablosunda NOT NULL olan alan
    val email: String,

    // 🎉 ZORUNLU EKLENTİ 2: users tablosunda NOT NULL olan alan
    @SerialName("created_at")
    val created_at: String, // Timestamptz string olarak okunur

    // --- Opsiyonel Alanlar (Boş bırakılabilir) ---
    @SerialName("full_name")
    val full_name: String?,

    @SerialName("username")
    val username: String?,

    val bio: String?,

    @SerialName("profile_image_url")
    val profile_image_url: String?
)