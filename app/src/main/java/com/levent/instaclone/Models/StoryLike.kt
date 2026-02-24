package com.levent.instaclone.data.model

import kotlinx.serialization.Serializable

@Serializable
data class StoryLikeInsert(
    val story_id: Long,
    val user_id: String
)