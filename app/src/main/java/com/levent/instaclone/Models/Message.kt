// models/Message.kt

package com.levent.instaclone.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable





@Serializable
data class Message(
    val id: String,
    val conversation_id: String,
    val sender_id: String,
    val message: String,
    val created_at: String? = null
)
