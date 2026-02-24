package com.levent.instaclone.utils // Veya senin ana paketin

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object DateUtils {

    fun formatTime(isoString: String?): String {
        if (isoString == null || isoString == "Şimdi") return "Şimdi"

        return try {
            // 1. Supabase'den gelen format (ISO 8601)
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            inputFormat.timeZone = TimeZone.getTimeZone("UTC") // Sunucu saati

            // 2. String'i Tarih nesnesine çevir
            val date = inputFormat.parse(isoString) ?: return ""

            // 3. İstediğimiz format (Sadece Saat ve Dakika)
            val outputFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            outputFormat.timeZone = TimeZone.getDefault() // Telefonun yerel saati

            outputFormat.format(date)
        } catch (e: Exception) {
            "" // Hata olursa boş göster
        }
    }
    // DateUtils.kt dosyanın içine, formatTime fonksiyonunun yanına ekle:

    fun getTimeAgo(isoString: String?): String {
        if (isoString == null || isoString == "Şimdi") return "Şimdi"

        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            inputFormat.timeZone = TimeZone.getTimeZone("UTC")

            val date = inputFormat.parse(isoString.replace("Z", ".000Z"))
            val diff = System.currentTimeMillis() - (date?.time ?: 0)

            if (diff <= 0) return "Şimdi"

            val seconds = diff / 1000
            val minutes = seconds / 60
            val hours = minutes / 60
            val days = hours / 24

            return when {
                seconds < 60 -> "${seconds}s"
                minutes < 60 -> "${minutes}m"
                hours < 24 -> "${hours}h"
                days < 30 -> "${days}d"
                else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
            }
        } catch (e: Exception) {
            "..."
        }
    }
}