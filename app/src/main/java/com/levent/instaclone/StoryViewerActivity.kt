package com.levent.instaclone

import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog // 🔥 Silme diyaloğu için
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.levent.instaclone.utils.DateUtils

// Importlar
import com.levent.instaclone.data.model.Story
import com.levent.instaclone.data.model.StoryLikeInsert
import com.levent.instaclone.data.model.StoryViewInsert
import com.levent.instaclone.data.model.DirectMessageInsert
import com.levent.instaclone.database.AuthRepository
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import android.util.Log
import android.media.MediaPlayer

class StoryViewerActivity : AppCompatActivity() {

    // Görünümler
    private lateinit var imgStory: ImageView
    private lateinit var imgAvatar: ImageView
    private lateinit var tvUsername: TextView
    private lateinit var tvTime: TextView
    private lateinit var tvCaption: TextView
    private lateinit var storiesProgressView: LinearLayout

    // Alt Paneller
    private lateinit var layoutFriendView: LinearLayout
    private lateinit var layoutMyView: LinearLayout
    private lateinit var btnStoryInsights: LinearLayout
    private lateinit var btnLikeStory: ImageView
    private lateinit var etReply: EditText

    // 🔥 YENİ: Daha Fazla (Silme) Butonu
    private lateinit var btnMoreOptions: LinearLayout

    private val authRepository = AuthRepository()
    private var userId: String? = null
    private var currentUserId: String? = null
    private var timer: CountDownTimer? = null

    // Çoklu Hikaye ve Müzik Değişkenleri
    private var storyList: List<Story> = emptyList()
    private var currentStoryIndex = 0
    private var progressBars = mutableListOf<ProgressBar>()
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_story_viewer)

        userId = intent.getStringExtra("USER_ID")
        currentUserId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id

        if (userId == null || currentUserId == null) {
            finish()
            return
        }

        initViews()
        loadStories()
    }

    private fun initViews() {
        imgStory = findViewById(R.id.imgStory)
        imgAvatar = findViewById(R.id.imgAvatar)
        tvUsername = findViewById(R.id.tvUsername)
        tvTime = findViewById(R.id.tvTime)
        tvCaption = findViewById(R.id.tvCaption)
        storiesProgressView = findViewById(R.id.storiesProgressView)

        layoutFriendView = findViewById(R.id.layoutFriendView)
        layoutMyView = findViewById(R.id.layoutMyView)
        btnStoryInsights = findViewById(R.id.btnStoryInsights)
        btnLikeStory = findViewById(R.id.btnLikeStory)
        etReply = findViewById(R.id.etReply)

        // 🔥 Daha Fazla (Silme) Butonunu Bağla
        btnMoreOptions = findViewById(R.id.btnMoreOptions)

        findViewById<View>(R.id.touchNext).setOnClickListener { nextStory() }
        findViewById<View>(R.id.touchPrevious).setOnClickListener { previousStory() }

        btnStoryInsights.setOnClickListener {
            val currentStory = storyList.getOrNull(currentStoryIndex)
            if (currentStory != null) {
                timer?.cancel()
                val bottomSheet = ViewersBottomSheet(currentStory.id!!)
                bottomSheet.show(supportFragmentManager, "ViewersSheet")
            }
        }

        // 🔥 SİLME BUTONUNA TIKLAMA
        btnMoreOptions.setOnClickListener {
            val currentStory = storyList.getOrNull(currentStoryIndex)
            if (currentStory != null) {
                timer?.cancel() // Süreyi durdur
                showOptionsDialog(currentStory.id!!) // Menüyü aç
            }
        }

        btnLikeStory.setOnClickListener {
            val currentStory = storyList.getOrNull(currentStoryIndex)
            if (currentStory != null) likeStory(currentStory.id!!)
        }

        etReply.setOnEditorActionListener { v, _, _ ->
            val text = v.text.toString().trim()
            if (text.isNotEmpty()) {
                replyToStory(text)
                etReply.setText("")
                true
            } else false
        }
    }

    private fun loadStories() {
        lifecycleScope.launch {
            try {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.HOUR, -24)
                val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                isoFormat.timeZone = TimeZone.getTimeZone("UTC")
                val yesterday = isoFormat.format(calendar.time)

                val stories = SupabaseClientProvider.client.postgrest.from("stories")
                    .select {
                        filter {
                            eq("user_id", userId!!)
                            gt("created_at", yesterday)
                        }
                        order("created_at", io.github.jan.supabase.postgrest.query.Order.ASCENDING)
                    }.decodeList<Story>()

                if (stories.isNotEmpty()) {
                    storyList = stories
                    currentStoryIndex = 0

                    loadUserInfo(userId!!)
                    setupProgressBars()
                    startStory()
                } else {
                    Toast.makeText(this@StoryViewerActivity, "Hikaye yok", Toast.LENGTH_SHORT).show()
                    finish()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                finish()
            }
        }
    }

    private fun setupProgressBars() {
        storiesProgressView.removeAllViews()
        progressBars.clear()

        for (i in storyList.indices) {
            val pBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            params.setMargins(5, 0, 5, 0)
            pBar.layoutParams = params
            pBar.progressDrawable = getDrawable(R.drawable.progress_story_white)
            pBar.max = 100
            pBar.progress = 0

            storiesProgressView.addView(pBar)
            progressBars.add(pBar)
        }
    }

    private fun startStory() {
        if (currentStoryIndex < 0 || currentStoryIndex >= storyList.size) {
            finish()
            return
        }

        val story = storyList[currentStoryIndex]

        Glide.with(this).load(story.media_url).into(imgStory)
        tvCaption.text = story.caption ?: ""

        if (story.audio_url != null) {
            playStoryMusic(story.audio_url)
            var timeText = DateUtils.getTimeAgo(story.created_at)
            if (story.music_name != null) {
                timeText += "  |  🎵 ${story.music_name}"
            }
            tvTime.text = timeText
        } else {
            stopMusic()
            tvTime.text = DateUtils.getTimeAgo(story.created_at)
        }

        if (userId == currentUserId) {
            layoutMyView.visibility = View.VISIBLE
            layoutFriendView.visibility = View.GONE
        } else {
            layoutMyView.visibility = View.GONE
            layoutFriendView.visibility = View.VISIBLE
            markStoryAsViewed(story.id!!)
        }

        for (i in 0 until storyList.size) {
            if (i < currentStoryIndex) progressBars[i].progress = 100
            else if (i > currentStoryIndex) progressBars[i].progress = 0
        }

        startTimer(5000)
    }

    // 🔥 SİLME SEÇENEKLERİ DİYALOĞU
    private fun showOptionsDialog(storyId: Long) {
        val options = arrayOf("Sil", "İptal")

        AlertDialog.Builder(this)
            .setTitle("Hikaye Seçenekleri")
            .setItems(options) { dialog, which ->
                if (which == 0) { // "Sil" seçildi
                    deleteStory(storyId)
                } else {
                    // "İptal" seçildi, süreyi devam ettir
                    startTimer(5000)
                }
            }
            .setOnDismissListener {
                // Menü kapanınca bir şey yapmaya gerek yok
            }
            .show()
    }

    // 🔥 SİLME İŞLEMİ
    private fun deleteStory(storyId: Long) {
        lifecycleScope.launch {
            try {
                SupabaseClientProvider.client.postgrest.from("stories").delete {
                    filter { eq("id", storyId) }
                }

                Toast.makeText(this@StoryViewerActivity, "Hikaye silindi.", Toast.LENGTH_SHORT).show()

                // Silince activity'i kapat (veya sonrakine geç)
                finish()

            } catch (e: Exception) {
                Toast.makeText(this@StoryViewerActivity, "Silinemedi: ${e.message}", Toast.LENGTH_SHORT).show()
                startTimer(5000) // Hata olursa devam et
            }
        }
    }

    private fun playStoryMusic(url: String) {
        stopMusic()
        try {
            mediaPlayer = android.media.MediaPlayer().apply {
                setDataSource(url)
                prepareAsync()
                setOnPreparedListener { start() }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopMusic() {
        mediaPlayer?.release()
        mediaPlayer = null
    }

    private fun nextStory() {
        timer?.cancel()
        if (currentStoryIndex < progressBars.size) progressBars[currentStoryIndex].progress = 100
        currentStoryIndex++
        if (currentStoryIndex < storyList.size) startStory() else finish()
    }

    private fun previousStory() {
        timer?.cancel()
        if (currentStoryIndex < progressBars.size) progressBars[currentStoryIndex].progress = 0
        if (currentStoryIndex > 0) {
            currentStoryIndex--
            progressBars[currentStoryIndex].progress = 0
            startStory()
        } else {
            startStory()
        }
    }

    private fun startTimer(durationMillis: Long) {
        timer?.cancel()
        val currentProgressBar = progressBars.getOrNull(currentStoryIndex)

        timer = object : CountDownTimer(durationMillis, 50) {
            override fun onTick(millisUntilFinished: Long) {
                val progress = ((durationMillis - millisUntilFinished) * 100 / durationMillis).toInt()
                currentProgressBar?.progress = progress
            }
            override fun onFinish() {
                currentProgressBar?.progress = 100
                nextStory()
            }
        }.start()
    }

    private fun likeStory(storyId: Long) {
        val currentUserId = authRepository.getCurrentUserId() ?: return
        lifecycleScope.launch {
            try {
                val likeData = StoryLikeInsert(story_id = storyId, user_id = currentUserId)
                SupabaseClientProvider.client.postgrest.from("story_likes").insert(likeData)
                Toast.makeText(this@StoryViewerActivity, "Hikaye beğenildi! ❤️", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@StoryViewerActivity, "Zaten beğenildi.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 🔥 HİKAYEYE CEVAP VERME FONKSİYONU (Düzeltilmiş)
    private fun replyToStory(text: String) {
        val currentUserId = authRepository.getCurrentUserId() ?: return

        // Güvenli null kontrolü ile URL'yi al
        val currentStoryUrlSafe = if (storyList.isNotEmpty() && currentStoryIndex < storyList.size) {
            storyList[currentStoryIndex].media_url
        } else {
            null
        }

        lifecycleScope.launch {
            try {
                // 🔥 DÜZELTME: DirectMessageInsert sınıfını tam paket yoluyla veya import ile kullandığından emin ol
                val message = com.levent.instaclone.data.model.DirectMessageInsert(
                    sender_id = currentUserId,
                    receiver_id = userId!!, // Hikaye sahibinin ID'si
                    content = text,
                    message_type = "text",
                    is_read = false,
                    reply_story_url = currentStoryUrlSafe // URL'yi buraya ekliyoruz
                )

                // Veritabanına ekle
                SupabaseClientProvider.client.postgrest.from("direct_messages").insert(message)

                Toast.makeText(this@StoryViewerActivity, "Yanıt gönderildi", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                e.printStackTrace()
                // Hata mesajını loglayalım ki ne olduğunu görelim
                Log.e("StoryReply", "Hata: ${e.message}")
                Toast.makeText(this@StoryViewerActivity, "Gönderilemedi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun markStoryAsViewed(storyId: Long) {
        lifecycleScope.launch {
            try {
                val viewData = StoryViewInsert(story_id = storyId, viewer_id = currentUserId!!)
                SupabaseClientProvider.client.postgrest.from("story_views").insert(viewData)
            } catch (e: Exception) {}
        }
    }

    private fun loadUserInfo(id: String) {
        lifecycleScope.launch {
            try {
                val user = authRepository.getUserById(id)
                user?.let {
                    tvUsername.text = it.username ?: it.full_name ?: "Kullanıcı"
                    if (it.profileImageUrl != null) {
                        Glide.with(this@StoryViewerActivity).load(it.profileImageUrl).circleCrop().into(imgAvatar)
                        val imgSmall = findViewById<ImageView>(R.id.imgMySmallAvatar)
                        if (imgSmall != null) {
                            Glide.with(this@StoryViewerActivity).load(it.profileImageUrl).circleCrop().into(imgSmall)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onDestroy() {
        stopMusic()
        timer?.cancel()
        super.onDestroy()
    }
}