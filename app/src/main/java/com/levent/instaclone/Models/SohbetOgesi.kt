package com.levent.instaclone.data.model // 🔥 Paket ismine dikkat

data class SohbetOgesi(
    val kullaniciId: String,
    val kullaniciAdi: String,
    val profilResmiUrl: String?,
    val sonMesaj: String?,
    val sonMesajZamani: String?
)