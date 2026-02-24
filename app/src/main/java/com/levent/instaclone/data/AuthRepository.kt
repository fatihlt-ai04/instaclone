package com.levent.instaclone.database

import android.util.Log
import com.levent.instaclone.models.UserInfo
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.auth.auth

class AuthRepository {

    private val client = SupabaseClientProvider.client

    // 🔍 Kullanıcı Arama Fonksiyonu
    suspend fun searchUsers(query: String): List<UserInfo> {
        return try {
            client.postgrest.from("users")
                .select {
                    filter {
                        ilike("username", "%$query%")
                    }
                }
                .decodeList<UserInfo>()

        } catch (e: Exception) {
            Log.e("AuthRepo", "Kullanıcı arama hatası: ${e.message}")
            emptyList()
        }
    }

    // 🆔 ID'den Kullanıcı Bilgisi Getir
    suspend fun getUserById(userId: String): UserInfo? {
        return try {
            client.postgrest.from("users")
                .select {
                    filter {
                        eq("id", userId)
                    }
                }
                .decodeSingleOrNull<UserInfo>()

        } catch (e: Exception) {
            Log.e("AuthRepo", "Kullanıcı getirme hatası: ${e.message}")
            null
        }
    }

    // 👤 Şu an giriş yapmış kullanıcının ID'sini al
    fun getCurrentUserId(): String? {
        return client.auth.currentUserOrNull()?.id
    }

    // 🔥 EKLENDİ: Şu anki kullanıcının adını (veya e-postasını) al
    fun getCurrentUserName(): String? {
        // ZegoCloud'da kullanıcı adını göstermek için kullanılır.
        // Supabase oturumundan kullanıcının e-posta adresini alıyoruz ve @ işaretinden sonrasını kesiyoruz.
        return client.auth.currentUserOrNull()?.email?.substringBefore('@') ?: "Mevcut Kullanıcı"
    }
}