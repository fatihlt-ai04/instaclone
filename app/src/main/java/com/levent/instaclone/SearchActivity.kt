package com.levent.instaclone.activities

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.levent.instaclone.R
import com.levent.instaclone.models.UserProfile
import com.levent.instaclone.adapters.UserAdapter
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
// SearchActivity.kt dosyasının en üst kısmına ekleyin
import io.github.jan.supabase.postgrest.query.Columns
// Not: Hata veren tüm PostgrestFilterBuilder importları kaldırılmıştır.

class SearchActivity : AppCompatActivity() {

    private lateinit var etSearch: EditText
    private lateinit var rvUsers: RecyclerView
    private lateinit var userAdapter: UserAdapter
    private val userList = mutableListOf<UserProfile>()
    private var followingIdList = listOf<String>() // Takip listesi

    private val client = SupabaseClientProvider.client
    private var searchJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        etSearch = findViewById(R.id.etSearch)
        rvUsers = findViewById(R.id.rvUsers)

        setupRecyclerView()
        setupSearchListener()

        searchUsers("")
    }

    private fun setupRecyclerView() {
        rvUsers.layoutManager = LinearLayoutManager(this)
        userAdapter = UserAdapter(userList, followingIdList, this::followUser, this::unfollowUser)
        rvUsers.adapter = userAdapter
    }

    private fun setupSearchListener() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                searchJob?.cancel()
                searchJob = lifecycleScope.launch {
                    delay(400)
                    searchUsers(s.toString())
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    // 🔥 KULLANICI ARAMA FONKSİYONU
    private fun searchUsers(query: String) {
        if (query.isBlank()) {
            userList.clear()
            userAdapter.notifyDataSetChanged()
            return
        }

        lifecycleScope.launch {
            try {
                val currentUserId = client.auth.currentUserOrNull()?.id ?: return@launch

                // 1. KRİTİK: Güncel Takip Listesini Çek
                // 🎉 DÜZELTME: Columns.list() sarmalayıcısı ile hata çözülür
                val followingResponse = client.postgrest["follows"]
                    .select(Columns.list("following_id")) {
                        filter { eq("follower_id", currentUserId) }
                    }
                    .decodeList<Map<String, String>>()

                followingIdList = followingResponse.mapNotNull { it["following_id"] }

                // 2. Arama Sonuçlarını Çek
                val response = client.postgrest["users"]
                    .select() {
                        // Arama Sonuçları Filtreleme Bloğu
                        filter {
                            ilike("full_name", "%$query%") // Final olarak ilike/iLike kabul edilmeli
                            neq("id", currentUserId) // Kendimizi hariç tutuyoruz (Not Equal)

                        }
                        order("full_name", Order.ASCENDING)
                    }
                    .decodeList<UserProfile>()

                userList.clear()
                userList.addAll(response)
                setupRecyclerView()
                userAdapter.notifyDataSetChanged()

            } catch (e: Exception) {
                Toast.makeText(this@SearchActivity, "Arama hatası: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    // ===========================================
    // 🔥 TAKİP SİSTEMİ FONKSİYONLARI
    // ===========================================

    suspend fun followUser(targetUserId: String) {
        val currentUserId = client.auth.currentUserOrNull()?.id ?: return

        try {
            client.postgrest["follows"].insert(
                mapOf("follower_id" to currentUserId, "following_id" to targetUserId)
            )
            Toast.makeText(this, "Takip edildi!", Toast.LENGTH_SHORT).show()
            searchUsers(etSearch.text.toString())
        } catch (e: Exception) {
            Toast.makeText(this, "Takip hatası: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    suspend fun unfollowUser(targetUserId: String) {
        val currentUserId = client.auth.currentUserOrNull()?.id ?: return

        try {
            client.postgrest["follows"]
                .delete {
                    filter {
                        // RLS'e uygun tek tek filtreleme
                        eq("follower_id", currentUserId)
                        eq("following_id", targetUserId)
                    }
                }
            Toast.makeText(this, "Takip bırakıldı.", Toast.LENGTH_SHORT).show()
            searchUsers(etSearch.text.toString())
        } catch (e: Exception) {
            Toast.makeText(this, "Takibi bırakma hatası: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}