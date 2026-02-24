/*package com.levent.instaclone.utils

import androidx.appcompat.app.AppCompatActivity
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallConfig
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallFragment
import com.levent.instaclone.R
object ZegoInitializer {
    const val APP_ID: Long = 1020786261  // Senin Zego AppID
    const val APP_SIGN = "73c62f8f09fa2e87899d8ee2e1c36609ae90b89e958956d880254809d9890681"

    fun joinRoom(userID: String, userName: String, callID: String, isVideo: Boolean, activity: AppCompatActivity) {
        val config = if (isVideo) {
            ZegoUIKitPrebuiltCallConfig.oneOnOneVideoCall()
        } else {
            ZegoUIKitPrebuiltCallConfig.oneOnOneVoiceCall()
        }

        val fragment = ZegoUIKitPrebuiltCallFragment.newInstance(
            APP_ID, APP_SIGN, userID, userName, callID, config
        )

        activity.supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commitNow()
    }
}*/
