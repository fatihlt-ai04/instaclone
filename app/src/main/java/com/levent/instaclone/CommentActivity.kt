package com.levent.instaclone.activities

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.levent.instaclone.R
import com.levent.instaclone.adapters.CommentAdapter
import com.levent.instaclone.models.Comment
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.Columns // Gerekli JOIN sorgusu için
import kotlinx.coroutines.launch

class CommentActivity : AppCompatActivity() {

    private lateinit var rvComments: RecyclerView
    private lateinit var etCommentInput: EditText
    private lateinit var btnPostComment: Button

    private lateinit var commentAdapter: CommentAdapter
    private val commentList = mutableListOf<Comment>()

    private val client = SupabaseClientProvider.client
    private lateinit var postId: String // Yorumların yükleneceği gönderinin ID'si

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comment)

        // Gönderi ID'sini Intent'ten al
        postId = intent.getStringExtra("POST_ID") ?: run {
            Toast.makeText(this, "Gönderi bulunamadı.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        rvComments = findViewById(R.id.rvComments)
        etCommentInput = findViewById(R.id.etCommentInput)
        btnPostComment = findViewById(R.id.btnPostComment)

        setupRecyclerView()
        loadComments()

        btnPostComment.setOnClickListener {
            postComment()
        }
    }

    private fun setupRecyclerView() {
        rvComments.layoutManager = LinearLayoutManager(this)
        // Yorum silme mantığı için deleteComment fonksiyonunu adapter'a gönderiyoruz
        // Bu Activity, adaptörden gelen çağrıları yönetecek.
        commentAdapter = CommentAdapter(commentList, this::deleteComment)
        rvComments.adapter = commentAdapter
    }

    // 💬 YORUMLARI ÇEKME FONKSİYONU (SELECT)
    private fun loadComments() {
        lifecycleScope.launch {
            try {
                // 🎉 KRİTİK: Yorumları çekerken ilgili kullanıcı bilgilerini (users) JOIN ile çekiyoruz
                val response = client.postgrest["comments"]
                    .select(Columns.list("*, users(*)")) {
                        filter { eq("post_id", postId) } // Bu posta ait yorumları filtrele
                        order("created_at", Order.ASCENDING) // En eskiden yeniye sırala
                    }
                    .decodeList<Comment>()

                commentList.clear()
                commentList.addAll(response)
                commentAdapter.notifyDataSetChanged()

            } catch (e: Exception) {
                Toast.makeText(this@CommentActivity, "Yorumlar yüklenemedi: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    // 💬 YENİ YORUM GÖNDERME FONKSİYONU (INSERT)
    private fun postComment() {
        val content = etCommentInput.text.toString().trim()
        val currentUserId = client.auth.currentUserOrNull()?.id

        if (content.isBlank() || currentUserId == null) {
            Toast.makeText(this, "Yorum boş bırakılamaz.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                client.postgrest["comments"].insert(
                    mapOf(
                        "post_id" to postId,
                        "user_id" to currentUserId,
                        "content" to content
                    )
                )
                etCommentInput.setText("") // Yorum alanını temizle
                loadComments() // Yorum listesini yenile
                Toast.makeText(this@CommentActivity, "Yorum gönderildi!", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(this@CommentActivity, "Yorum gönderme hatası: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // 💬 YORUM SİLME FONKSİYONU (DELETE)
    suspend fun deleteComment(commentId: String) {
        // Bu fonksiyon adaptör tarafından zaten bir Coroutine scope içinde çağrılacaktır.
        try {
            client.postgrest["comments"]
                .delete {
                    // Yorumu silmek için sadece yorumun ID'sini filtrelemek yeterlidir,
                    // çünkü RLS (DELETE: auth.uid = user_id) güvenliği zaten sağlar.
                    filter { eq("id", commentId) }
                }
            Toast.makeText(this@CommentActivity, "Yorum silindi.", Toast.LENGTH_SHORT).show()
            loadComments() // Yorum listesini yenile
        } catch (e: Exception) {
            Toast.makeText(this@CommentActivity, "Silme hatası: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}