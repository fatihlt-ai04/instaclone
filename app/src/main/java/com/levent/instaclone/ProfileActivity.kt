package com.levent.instaclone

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.levent.instaclone.adapters.ProfilePostAdapter
import com.levent.instaclone.models.Post
import com.levent.instaclone.models.UserInfo
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns // 🔥 BU IMPORT EKLENDİ
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch
// Dosyanın en tepesine ekle
import com.levent.instaclone.R
class ProfileActivity : AppCompatActivity() {

    private lateinit var imgProfile: ImageView
    private lateinit var tvUserName: TextView
    private lateinit var tvPosts: TextView
    private lateinit var tvFollowers: TextView
    private lateinit var tvFollowing: TextView
    private lateinit var btnEdit: Button
    private lateinit var tvBio: TextView
    private lateinit var rvProfilePosts: RecyclerView

    private val client = SupabaseClientProvider.client

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        imgProfile = findViewById(R.id.imgProfile)
        tvUserName = findViewById(R.id.tvUserName)
        tvPosts = findViewById(R.id.tvPosts)
        tvFollowers = findViewById(R.id.tvFollowers)
        tvFollowing = findViewById(R.id.tvFollowing)
        btnEdit = findViewById(R.id.btnEditProfile)
        tvBio = findViewById(R.id.tvBio)

        rvProfilePosts = findViewById(R.id.rvProfilePosts)
        rvProfilePosts.layoutManager = GridLayoutManager(this, 3)

        btnEdit.setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        lifecycleScope.launch {
            client.auth.loadFromStorage()
            loadProfile()
            val userId = client.auth.currentUserOrNull()?.id
            if (userId != null) {
                loadProfileCounts(userId)
                loadMyPosts(userId)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            loadProfile()
            val userId = client.auth.currentUserOrNull()?.id
            if (userId != null) {
                loadProfileCounts(userId)
                loadMyPosts(userId)
            }
        }
    }

    private suspend fun loadProfile() {
        val user = client.auth.currentUserOrNull()
        if (user == null) {
            tvUserName.text = "Kullanıcı"
            return
        }

        val uid = user.id

        try {
            val profile = client.postgrest["users"]
                .select { filter { eq("id", uid) } }
                .decodeSingle<UserInfo>()

            tvUserName.text = profile.full_name ?: "Kullanıcı"
            tvBio.text = profile.bio ?: "Biyografi henüz eklenmedi."

            if (!profile.profileImageUrl.isNullOrEmpty()) {
                Glide.with(this)
                    .load(profile.profileImageUrl)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .circleCrop()
                    .into(imgProfile)
            } else {
                imgProfile.setImageResource(R.drawable.ic_launcher_foreground)
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun loadMyPosts(userId: String) {
        try {
            val myPosts = client.postgrest.from("posts")
                .select {
                    filter { eq("user_id", userId) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Post>()

            val adapter = ProfilePostAdapter(myPosts) { post ->
                // Tıklama işlemi
            }
            rvProfilePosts.adapter = adapter

            tvPosts.text = "${myPosts.size}\nGönderi"

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 🔥 DÜZELTİLEN SAYAÇ FONKSİYONU (head parametresi kaldırıldı)
    private suspend fun loadProfileCounts(uid: String) {
        try {
            // 1. TAKİPÇİ SAYISI
            // head = true yerine, sadece "id" kolonunu seçiyoruz (Hız için) ve countOrNull kullanıyoruz.
            val followersCount = client.postgrest.from("follows")
                .select(columns = Columns.list("id")) {
                    count(Count.EXACT)
                    filter { eq("following_id", uid) }
                }.countOrNull() ?: 0

            tvFollowers.text = "$followersCount\nTakipçi"


            // 2. TAKİP ETTİKLERİM
            val followingCount = client.postgrest.from("follows")
                .select(columns = Columns.list("id")) {
                    count(Count.EXACT)
                    filter { eq("follower_id", uid) }
                }.countOrNull() ?: 0

            tvFollowing.text = "$followingCount\nTakip"

        } catch (e: Exception) {
            e.printStackTrace()
            tvFollowers.text = "0\nTakipçi"
            tvFollowing.text = "0\nTakip"
        }
    }
}