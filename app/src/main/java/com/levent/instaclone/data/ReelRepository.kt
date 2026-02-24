package com.levent.instaclone.data

import com.levent.instaclone.models.Reel
 // 🔥 Yeni import!
import com.levent.instaclone.models.LikeInfo
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.result.PostgrestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ReelRepository(private val client: SupabaseClient) {

    private val REEL_ID_COLUMN = "post_id"
    private val LIKES_TABLE = "likes"
    private val COMMENTS_TABLE = "comments"

    suspend fun fetchReels(): List<Reel> = withContext(Dispatchers.IO) {
        val response = client.postgrest["reels"]
            .select(columns = Columns.raw("*, users(id, username, full_name, profile_image_url)")) {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Reel>()

        return@withContext response
    }

    /**
     * Reel'i beğenme veya beğeniyi kaldırma (Toggle).
     * @return Eğer beğeni eklendiyse (true), kaldırıldıysa (false).
     */
    suspend fun toggleLike(reelId: String, userId: String): Boolean = withContext(Dispatchers.IO) {
        // 1. Kullanıcının bu Reel'i daha önce beğenip beğenmediğini kontrol et
        val existingLikesList = client.postgrest[LIKES_TABLE]
            .select(columns = Columns.list("id")) { // Sadece ID sütununu çek
                filter {
                    eq("user_id", userId)
                    eq(REEL_ID_COLUMN, reelId)
                }
                limit(1)
            }
            .decodeList<LikeInfo>() // 🔥 DÜZELTME: LikeCheck modelini kullanıyoruz

        // Listenin boş olup olmadığını kontrol et
        if (existingLikesList.isNotEmpty()) {
            // 2. Beğeni zaten varsa -> Sil (Un-Like)
            client.postgrest[LIKES_TABLE].delete {
                filter {
                    eq("user_id", userId)
                    eq(REEL_ID_COLUMN, reelId)
                }
            }
            return@withContext false // Beğeni kaldırıldı
        } else {
            // 3. Beğeni yoksa -> Ekle (Like)
            val likeData = mapOf(
                "user_id" to userId,
                REEL_ID_COLUMN to reelId
                // created_at alanını Supabase otomatik doldurmalı
            )
            client.postgrest[LIKES_TABLE].insert(likeData)
            return@withContext true // Beğeni eklendi
        }
    }

    /**
     * Yeni yorum ekleme.
     */
    suspend fun addComment(reelId: String, userId: String, content: String): PostgrestResult = withContext(Dispatchers.IO) {
        val commentData = mapOf(
            "user_id" to userId,
            REEL_ID_COLUMN to reelId,
            "content" to content
        )

        return@withContext client.postgrest[COMMENTS_TABLE].insert(commentData)
    }
}