package com.levent.instaclone.activities

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.levent.instaclone.InboxActivity
import com.levent.instaclone.ProfileActivity
import com.levent.instaclone.R
import com.levent.instaclone.StoryUploadActivity
import com.levent.instaclone.StoryViewerActivity
import com.levent.instaclone.adapters.PostAdapter
import com.levent.instaclone.adapters.StoryAdapter // 🔥 EKLENDİ
import com.levent.instaclone.models.Post
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import com.levent.instaclone.data.model.Story

class MainActivity : AppCompatActivity() {

    private val client by lazy { SupabaseClientProvider.client }

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: PostAdapter
    private val postList = mutableListOf<Post>()
    private var loadPostsJob: Job? = null

    // 🔥 YENİ: Arkadaşların hikayeleri için RecyclerView
    private lateinit var rvStories: RecyclerView
    private var hasActiveStory = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        lifecycleScope.launch {
            client.auth.loadFromStorage()

            val session = client.auth.currentSessionOrNull()
            if (session == null) {
                startActivity(Intent(this@MainActivity, LoginActivity::class.java))
                finish()
                return@launch
            }

            setupRecyclerView()
            setupBottomNavigation()
            setupToolbar()

            // Hikaye Kontrolleri
            checkMyStoryStatus()
            setupStoryViews()
            loadFriendsStories() // 🔥 YENİ: Arkadaşların hikayelerini yükle
        }
    }

    override fun onResume() {
        super.onResume()
        loadPosts()
        checkMyStoryStatus()
        loadFriendsStories() // Geri dönünce listeyi yenile
    }

    private fun setupToolbar() {
        val btnInbox = findViewById<ImageView>(R.id.btnInbox)
        btnInbox.setOnClickListener {
            val intent = Intent(this, InboxActivity::class.java)
            startActivity(intent)
        }
    }

    private fun setupStoryViews() {
        val myStoryImage = findViewById<ImageView>(R.id.myStoryImage)
        val addStoryIcon = findViewById<ImageView>(R.id.addStoryIcon)

        myStoryImage.setOnClickListener {
            if (hasActiveStory) {
                val intent = Intent(this, StoryViewerActivity::class.java)
                intent.putExtra("USER_ID", client.auth.currentUserOrNull()?.id)
                startActivity(intent)
            } else {
                val intent = Intent(this, StoryUploadActivity::class.java)
                startActivity(intent)
            }
        }

        addStoryIcon.setOnClickListener {
            val intent = Intent(this, StoryUploadActivity::class.java)
            startActivity(intent)
        }
    }

    private fun checkMyStoryStatus() {
        lifecycleScope.launch {
            val currentUserId = client.auth.currentUserOrNull()?.id ?: return@launch
            val myStoryImage = findViewById<ImageView>(R.id.myStoryImage)

            try {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.HOUR, -24)
                val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                isoFormat.timeZone = TimeZone.getTimeZone("UTC")
                val yesterday = isoFormat.format(calendar.time)

                val stories = client.postgrest.from("stories").select {
                    filter {
                        eq("user_id", currentUserId)
                        gt("created_at", yesterday)
                    }
                }.decodeList<Story>()

                if (stories.isNotEmpty()) {
                    myStoryImage.setBackgroundResource(R.drawable.bg_story_active)
                    hasActiveStory = true
                } else {
                    myStoryImage.setBackgroundResource(R.drawable.story_ring)
                    hasActiveStory = false
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // 🔥 YENİ FONKSİYON: ARKADAŞLARIN HİKAYELERİNİ ÇEK
    private fun loadFriendsStories() {
        // XML'den RecyclerView'ı bul
        rvStories = findViewById(R.id.rvStories)
        rvStories.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        lifecycleScope.launch {
            val currentUserId = client.auth.currentUserOrNull()?.id ?: return@launch

            try {
                // 1. Takip ettiklerimi bul
                val followingIds = client.postgrest.from("follows")
                    .select(Columns.list("following_id")) {
                        filter { eq("follower_id", currentUserId) }
                    }
                    .decodeList<Map<String, String>>()
                    .mapNotNull { it["following_id"] }

                if (followingIds.isEmpty()) return@launch

                // 2. Son 24 saat
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.HOUR, -24)
                val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                isoFormat.timeZone = TimeZone.getTimeZone("UTC")
                val yesterday = isoFormat.format(calendar.time)

                // 3. Hikayesi olanları bul (Benzersiz)
                val userIdsWithStories = client.postgrest.from("stories")
                    .select(Columns.list("user_id")) {
                        filter {
                            isIn("user_id", followingIds)
                            gt("created_at", yesterday)
                        }
                    }
                    .decodeList<Map<String, String>>()
                    .mapNotNull { it["user_id"] }
                    .distinct()

                if (userIdsWithStories.isEmpty()) return@launch

                // 4. Profil bilgilerini çek
                val users = client.postgrest.from("users")
                    .select {
                        filter { isIn("id", userIdsWithStories) }
                    }
                    .decodeList<com.levent.instaclone.models.UserInfo>()

                // 5. Adapter'a ver
                val storyAdapter = StoryAdapter(users) { tiklananUserId ->
                    val intent = Intent(this@MainActivity, StoryViewerActivity::class.java)
                    intent.putExtra("USER_ID", tiklananUserId)
                    startActivity(intent)
                }

                rvStories.adapter = storyAdapter

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.postsRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = PostAdapter(
            postList,
            this::likePost,
            this::unlikePost,
            this::deletePost
        )

        recyclerView.adapter = adapter
    }

    private fun loadPosts() {
        loadPostsJob?.cancel()

        val currentUserId = client.auth.currentUserOrNull()?.id ?: return

        loadPostsJob = lifecycleScope.launch {
            try {
                val following = client.postgrest["follows"]
                    .select(Columns.list("following_id")) {
                        filter { eq("follower_id", currentUserId) }
                    }
                    .decodeList<Map<String, String>>()
                    .mapNotNull { it["following_id"] }
                    .toMutableList()

                following.add(currentUserId)

                val response = client.postgrest["posts"].select(
                    Columns.list("*, users(*), likes(*)")
                ) {
                    filter { isIn("user_id", following) }
                    order("created_at", Order.DESCENDING)
                    limit(50)
                }

                val posts = response.decodeList<Post>()

                val finalPosts = posts.map { post ->
                    val isLiked = post.likes.any { it.user_id == currentUserId }
                    post.copy(
                        is_liked = isLiked,
                        likes_count = post.likes.size.toLong()
                    )
                }

                postList.clear()
                postList.addAll(finalPosts)
                adapter.notifyDataSetChanged()

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Akış yüklenemedi: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    suspend fun likePost(postId: String) {
        val userId = client.auth.currentUserOrNull()?.id ?: return
        try {
            client.postgrest["likes"].insert(
                mapOf("post_id" to postId, "user_id" to userId)
            )
            loadPosts()
        } catch (e: Exception) {
            Toast.makeText(this, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    suspend fun unlikePost(postId: String) {
        val userId = client.auth.currentUserOrNull()?.id ?: return
        try {
            client.postgrest["likes"].delete {
                filter {
                    eq("post_id", postId)
                    eq("user_id", userId)
                }
            }
            loadPosts()
        } catch (e: Exception) {
            Toast.makeText(this, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    suspend fun deletePost(postId: String) {
        try {
            client.postgrest["posts"].delete {
                filter {
                    eq("id", postId)
                }
            }
            loadPosts()
            Toast.makeText(this, "Gönderi silindi", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Silinirken hata: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // MainActivity.kt dosyasında bu fonksiyonu bul ve değiştir:

    private fun setupBottomNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_search -> {
                    startActivity(Intent(this, SearchActivity::class.java))
                    true
                }

                // 🔥 POST / REEL SEÇİMİ (Eski AddPost ve UploadReel'i birleştirir)
                R.id.nav_add -> {
                    // Yükleme ekranı açıldığında, Post mu Reel mi paylaşılacağını seçtiririz
                    startActivity(Intent(this, UploadSelectionActivity::class.java))
                    true
                }

                // Eğer menüde ayrı bir Reels ikonu varsa, onu izleme ekranına yönlendiririz.
                R.id.nav_reels -> {
                    startActivity(Intent(this, ReelsActivity::class.java))
                    true
                }

                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }
}