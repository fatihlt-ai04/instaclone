package com.levent.instaclone.data.model

import kotlinx.serialization.Serializable

@Serializable
data class CallSession(
    val id: Long? = null,
    val created_at: String? = null,
    val caller_id: String,
    val receiver_id: String,
    val channel_id: String, // ZegoCloud Room ID
    val status: String = "ringing",
    val ended_at: String? = null
)