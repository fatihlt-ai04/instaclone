package com.levent.instaclone

import android.app.Application // 🔥 Bu import çok önemli

// ... (Diğer Zego importları) ...

// 🔥 SINIF TANIMI BURASI OLMALI
class App : Application() {

    override fun onCreate() {
        super.onCreate()

        // ... (Zego init kodları) ...
    }

    // ... (onTerminate vs.) ...
}