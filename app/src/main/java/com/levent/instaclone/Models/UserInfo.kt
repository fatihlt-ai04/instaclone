// models/UserInfo.kt
package com.levent.instaclone.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserInfo(
    val id: String, // EKLENDİ
    val username: String? = null, // ✨ EKLENDİ!
    @SerialName("full_name")
    val full_name: String?,
    val email: String? = null, // Varsa email'i de ekleyelim
    val bio: String? = null,

    @SerialName("profile_image_url")
    val profileImageUrl: String?
)