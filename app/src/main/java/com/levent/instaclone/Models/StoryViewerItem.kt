package com.levent.instaclone.data.model

import com.levent.instaclone.models.UserInfo

data class StoryViewerItem(
    val user: UserInfo,
    val isLiked: Boolean = false // Beğenip beğenmediğini tutar
)