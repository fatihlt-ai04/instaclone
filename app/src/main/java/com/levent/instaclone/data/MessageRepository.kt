package com.levent.instaclone.database

import android.util.Log
// Model Importları
import com.levent.instaclone.data.model.DirectMessage
import com.levent.instaclone.data.model.DirectMessageInsert
import com.levent.instaclone.data.model.SohbetOgesi
import com.levent.instaclone.models.UserInfo

import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns // 🔥 BU IMPORT EKSİKTİ, EKLENDİ
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

class MessageRepository {

    private val client = SupabaseClientProvider.client
    // Realtime kanalı
    private val realtimeChannel = client.channel("public:direct_messages")

    // 📩 1. CANLI MESAJLARI GETİR (Chat Ekranı İçin)
    fun getMessagesFlow(otherUserId: String): Flow<List<DirectMessage>> {
        val currentUserId = client.auth.currentUserOrNull()?.id ?: return emptyFlow()

        return callbackFlow {
            suspend fun fetchMessages() {
                try {
                    val messages = client.postgrest.from("direct_messages")
                        .select {
                            filter {
                                or {
                                    and {
                                        eq("sender_id", currentUserId)
                                        eq("receiver_id", otherUserId)
                                    }
                                    and {
                                        eq("sender_id", otherUserId)
                                        eq("receiver_id", currentUserId)
                                    }
                                }
                            }
                            order("created_at", Order.ASCENDING)
                        }
                        .decodeList<DirectMessage>()

                    trySend(messages)
                } catch (e: Exception) {
                    Log.e("MsgRepo", "Mesaj çekme hatası: ${e.message}")
                }
            }

            // İlk veriyi çek
            fetchMessages()

            // Değişiklikleri dinle
            val changeFlow = realtimeChannel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "direct_messages"
            }

            val job = launch {
                changeFlow.collect {
                    fetchMessages()
                }
            }
            awaitClose { job.cancel() }
        }
    }

    // 🔄 2. SOHBET LİSTESİNİ GETİR (Inbox Ekranı İçin)
    suspend fun getRecentConversations(): List<SohbetOgesi> {
        val currentUserId = client.auth.currentUserOrNull()?.id ?: return emptyList()

        try {
            // Son mesajları çek
            val messages = client.postgrest.from("direct_messages")
                .select {
                    filter {
                        or {
                            eq("sender_id", currentUserId)
                            eq("receiver_id", currentUserId)
                        }
                    }
                    order("created_at", Order.DESCENDING)
                    limit(50)
                }
                .decodeList<DirectMessage>()

            val conversationMap = mutableMapOf<String, DirectMessage>()
            messages.forEach { msg ->
                val otherUserId = if (msg.sender_id == currentUserId) msg.receiver_id else msg.sender_id
                if (!conversationMap.containsKey(otherUserId)) {
                    conversationMap[otherUserId] = msg
                }
            }

            if (conversationMap.isEmpty()) return emptyList()

            val otherUserIds = conversationMap.keys.toList()
            val users = client.postgrest.from("users")
                .select {
                    filter {
                        isIn("id", otherUserIds)
                    }
                }
                .decodeList<UserInfo>()

            val sohbetListesi = users.map { user ->
                val lastMsg = conversationMap[user.id]

                // Resim kontrolü
                val gorunecekMesaj = if (lastMsg?.message_type == "image") {
                    "📷 Fotoğraf"
                } else {
                    lastMsg?.content ?: ""
                }

                SohbetOgesi(
                    kullaniciId = user.id,
                    kullaniciAdi = user.username ?: user.full_name ?: "Kullanıcı",
                    profilResmiUrl = user.profileImageUrl,
                    sonMesaj = gorunecekMesaj,
                    sonMesajZamani = ""
                )
            }
            return sohbetListesi

        } catch (e: Exception) {
            Log.e("MsgRepo", "Sohbet listesi hatası: ${e.message}")
            return emptyList()
        }
    }

    // 📤 3. MESAJ GÖNDER (Basit Metin)
    suspend fun sendMessage(content: String, receiverId: String) {
        val currentUserId = client.auth.currentUserOrNull()?.id ?: return

        // ID otomatik oluşsun diye DirectMessageInsert kullanıyoruz
        val newMessage = DirectMessageInsert(
            sender_id = currentUserId,
            receiver_id = receiverId,
            content = content,
            message_type = "text",
            is_read = false
        )

        try {
            client.postgrest.from("direct_messages").insert(newMessage)
        } catch (e: Exception) {
            Log.e("MsgRepo", "Mesaj gönderme hatası: ${e.message}")
            throw e
        }
    }

    // 🗑️ 4. TEK MESAJI SİL (Chat Ekranı - Uzun Basınca)
    suspend fun deleteMessage(messageId: Long) {
        try {
            client.postgrest.from("direct_messages").delete {
                filter {
                    eq("id", messageId)
                }
            }
        } catch (e: Exception) {
            Log.e("MsgRepo", "Silme hatası: ${e.message}")
            throw e
        }
    }

    // 🗑️ 5. TÜM SOHBETİ SİL (Inbox Ekranı - Uzun Basınca)
    suspend fun deleteConversation(otherUserId: String) {
        val currentUserId = client.auth.currentUserOrNull()?.id ?: return

        try {
            client.postgrest.from("direct_messages").delete {
                filter {
                    or {
                        and {
                            eq("sender_id", currentUserId)
                            eq("receiver_id", otherUserId)
                        }
                        and {
                            eq("sender_id", otherUserId)
                            eq("receiver_id", currentUserId)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("MsgRepo", "Sohbet silme hatası: ${e.message}")
            throw e
        }
    }

    // 👀 6. MESAJLARI GÖRÜLDÜ YAP
    suspend fun markMessagesAsRead(otherUserId: String) {
        val currentUserId = client.auth.currentUserOrNull()?.id ?: return

        try {
            // Şart: Gönderen "O" ise VE Alan "Ben" isem VE Okunmadıysa -> OKUNDU YAP
            client.postgrest.from("direct_messages").update(
                mapOf("is_read" to true)
            ) {
                filter {
                    eq("sender_id", otherUserId)
                    eq("receiver_id", currentUserId)
                    eq("is_read", false)
                }
            }
        } catch (e: Exception) {
            Log.e("MsgRepo", "Görüldü hatası: ${e.message}")
        }
    }

    // 👀 7. HİKAYEYİ GÖRENLERİ GETİR
    // 👀 HİKAYEYİ GÖRENLERİ GETİR
    suspend fun getStoryViewers(storyId: Long): List<com.levent.instaclone.models.UserInfo> {
        try {
            // 1. story_views tablosundan viewer_id'leri çek
            val viewRecords = client.postgrest.from("story_views")
                .select(Columns.list("viewer_id")) {
                    filter { eq("story_id", storyId) }
                }
                .decodeList<Map<String, String>>() // JSON Map olarak al

            // Sadece ID'leri listeye çevir
            val viewerIds = viewRecords.mapNotNull { it["viewer_id"] }

            // Eğer kimse görmediyse boş dön
            if (viewerIds.isEmpty()) return emptyList()

            // 2. Bu ID'lerin kullanıcı bilgilerini çek
            val users = client.postgrest.from("users")
                .select {
                    filter { isIn("id", viewerIds) }
                }
                .decodeList<com.levent.instaclone.models.UserInfo>()

            return users

        } catch (e: Exception) {
            Log.e("MsgRepo", "Görenler listesi hatası: ${e.message}")
            return emptyList()
        }
    }
}