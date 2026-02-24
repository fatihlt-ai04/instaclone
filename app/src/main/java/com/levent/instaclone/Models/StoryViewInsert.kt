package com.levent.instaclone.data.model

import kotlinx.serialization.Serializable

@Serializable
data class StoryViewInsert(
    val story_id: Long,
    val viewer_id: String
)