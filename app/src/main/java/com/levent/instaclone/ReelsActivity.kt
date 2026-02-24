package com.levent.instaclone.activities

import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.levent.instaclone.R
import com.levent.instaclone.adapters.ReelActionListener
import com.levent.instaclone.adapters.ReelsAdapter
import com.levent.instaclone.data.ReelRepository
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReelsActivity : AppCompatActivity(), ReelActionListener {

    private lateinit var viewPager: ViewPager2
    private lateinit var reelsAdapter: ReelsAdapter
    private val client = SupabaseClientProvider.client
    private lateinit var reelRepository: ReelRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reels)

        reelRepository = ReelRepository(client)

        viewPager = findViewById(R.id.viewPagerReels)
        viewPager.orientation = ViewPager2.ORIENTATION_VERTICAL

        loadReels()

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)

                reelsAdapter.stopAllVideos()

                val recyclerView = viewPager.getChildAt(0) as? RecyclerView

                viewPager.post {
                    val viewHolder = recyclerView?.findViewHolderForAdapterPosition(position)

                    if (viewHolder is ReelsAdapter.ReelViewHolder) {

                        reelsAdapter.initializeAndPlayVideo(
                            position = position,
                            context = this@ReelsActivity,
                            playerView = viewHolder.playerView
                        )
                    }
                }
            }
        })
    }

    private fun loadReels() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                // ReelRepository'den verileri çekiyoruz
                val response = reelRepository.fetchReels()

                val mutableResponse = response.toMutableList()
                reelsAdapter = ReelsAdapter(mutableResponse, this@ReelsActivity)
                viewPager.adapter = reelsAdapter

                if (response.isNotEmpty()) {
                    // İlk videoyu başlatma mantığı
                    viewPager.post {
                        val recyclerView = viewPager.getChildAt(0) as? RecyclerView
                        val viewHolder = recyclerView?.findViewHolderForAdapterPosition(0)

                        if (viewHolder is ReelsAdapter.ReelViewHolder) {
                            reelsAdapter.initializeAndPlayVideo(
                                position = 0,
                                context = this@ReelsActivity,
                                playerView = viewHolder.playerView
                            )
                        }
                    }
                }

            } catch (e: Exception) {
                Log.e("ReelsActivity", "Reels yüklenemedi: ${e.message}")
                Toast.makeText(this@ReelsActivity, "Reels yüklenirken hata oluştu: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // 💖 Beğenme Tıklaması İşlemi
    override fun onLikeClicked(reelId: String, currentLikes: Long, isCurrentlyLiked: Boolean, position: Int) {
        val userId = client.auth.currentUserOrNull()?.id ?: run {
            Toast.makeText(this, "Beğenmek için giriş yapmalısınız.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                // Supabase'de beğeniyi ekle/kaldır
                val liked = reelRepository.toggleLike(reelId, userId)

                // UI Güncellemesi
                val newLikesCount = if (liked) currentLikes + 1 else currentLikes - 1

                // Adapter listesindeki Reel objesini hem sayı hem de isLiked durumu ile güncelle
                reelsAdapter.reels[position] = reelsAdapter.reels[position].copy(
                     likes_count = newLikesCount,
                    is_liked = liked // İkon durumunu günceller
                )

                Toast.makeText(this@ReelsActivity, if (liked) "Beğenildi!" else "Beğeni Kaldırıldı.", Toast.LENGTH_SHORT).show()
                reelsAdapter.notifyItemChanged(position)

            } catch (e: Exception) {
                val errorMessage = e.message ?: "Bilinmeyen bir hata oluştu."
                Log.e("ReelsActivity", "Beğeni hatası: $errorMessage", e)
                Toast.makeText(this@ReelsActivity, "Beğenme işlemi başarısız: $errorMessage", Toast.LENGTH_LONG).show()
            }
        }
    }

    // 💬 Yorum Tıklaması İşlemi
    override fun onCommentClicked(reelId: String) {
        val userId = client.auth.currentUserOrNull()?.id ?: run {
            Toast.makeText(this, "Yorum yapmak için giriş yapmalısınız.", Toast.LENGTH_SHORT).show()
            return
        }

        showCommentDialog(reelId, userId)
    }

    // Yorum Girişi için Dialog Açma
    private fun showCommentDialog(reelId: String, userId: String) {
        val input = EditText(this).apply {
            hint = "Yorumunuzu buraya yazın..."
            setSingleLine(false)
            maxLines = 5
        }

        AlertDialog.Builder(this)
            .setTitle("Yorum Yap")
            .setView(input)
            .setPositiveButton("Gönder", DialogInterface.OnClickListener { dialog, _ ->
                val commentContent = input.text.toString().trim()
                if (commentContent.isNotEmpty()) {
                    postComment(reelId, userId, commentContent)
                } else {
                    Toast.makeText(this, "Yorum boş bırakılamaz.", Toast.LENGTH_SHORT).show()
                }
            })
            .setNegativeButton("İptal", DialogInterface.OnClickListener { dialog, _ ->
                dialog.cancel()
            })
            .show()
    }

    // Yorumu Supabase'e Gönderme
    private fun postComment(reelId: String, userId: String, content: String) {
        lifecycleScope.launch {
            try {
                // Supabase'e yorumu ekle
                reelRepository.addComment(reelId, userId, content)

                Toast.makeText(this@ReelsActivity, "Yorumunuz gönderildi!", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                val errorMessage = e.message ?: "Bilinmeyen bir hata oluştu."
                Log.e("ReelsActivity", "Yorum gönderme hatası: $errorMessage", e)
                Toast.makeText(this@ReelsActivity, "Yorum gönderilemedi: $errorMessage", Toast.LENGTH_LONG).show()
            }
        }
    }


    override fun onPause() {
        super.onPause()
        reelsAdapter.stopAllVideos()
    }

    override fun onDestroy() {
        super.onDestroy()
        reelsAdapter.stopAllVideos()
    }
}