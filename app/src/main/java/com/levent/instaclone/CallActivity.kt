package com.levent.instaclone.activities

/* android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.levent.instaclone.R
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallConfig
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallFragment


class CallActivity : AppCompatActivity() {

    private lateinit var callID: String
    private lateinit var userID: String
    private lateinit var userName: String
    private var isVideo: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_call)

        // Intentten gelen değerleri al
        callID = intent.getStringExtra("callID") ?: return
        userID = intent.getStringExtra("userID") ?: return
        userName = intent.getStringExtra("userName") ?: "Kullanıcı"
        isVideo = intent.getBooleanExtra("isVideo", true)

        addCallFragment()
    }

    private fun addCallFragment() {
        val appID: Long = 1020786261    // Zego AppID
        val appSign: String = "73c62f8f09fa2e87899d8ee2e1c36609ae90b89e958956d880254809d9890681" // Zego AppSign

        // Arama tipi: video veya sesli
        val config = if (isVideo) {
            ZegoUIKitPrebuiltCallConfig.oneOnOneVideoCall()
        } else {
            ZegoUIKitPrebuiltCallConfig.oneOnOneVoiceCall()
        }

        val fragment = ZegoUIKitPrebuiltCallFragment.newInstance(
            appID, appSign, userID, userName, callID, config
        )

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commitNow()
    }
}*/
