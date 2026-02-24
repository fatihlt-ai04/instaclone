package com.levent.instaclone

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog // 🔥 EKLENDİ (Silme kutucuğu için)
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.levent.instaclone.adapter.InboxAdapter
import com.levent.instaclone.data.model.SohbetOgesi
import com.levent.instaclone.database.AuthRepository
import com.levent.instaclone.database.MessageRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class InboxActivity : AppCompatActivity() {

    private lateinit var etSearchUser: EditText
    private lateinit var rvChatList: RecyclerView
    private lateinit var tvNoChats: TextView

    private lateinit var tvCurrentUser: TextView
    private lateinit var btnBack: ImageView

    private lateinit var inboxAdapter: InboxAdapter
    private val authRepository = AuthRepository()
    private val messageRepository = MessageRepository()

    private var searchJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inbox)

        // 1. Görünümleri Tanımla
        etSearchUser = findViewById(R.id.etSearchUser)
        rvChatList = findViewById(R.id.rvChatList)
        tvNoChats = findViewById(R.id.tvNoChats)
        tvCurrentUser = findViewById(R.id.tvCurrentUser)
        btnBack = findViewById(R.id.btnBack)

        // 2. Geri Butonuna Tıklayınca Çık
        btnBack.setOnClickListener {
            finish()
        }

        setupRecyclerView()
        setupSearchListener()

        loadMyProfile()
    }

    override fun onResume() {
        super.onResume()
        if (etSearchUser.text.toString().isEmpty()) {
            loadRecentChats()
        }
    }

    private fun loadMyProfile() {
        lifecycleScope.launch {
            val myId = authRepository.getCurrentUserId() ?: return@launch
            val myProfile = authRepository.getUserById(myId)

            if (myProfile != null) {
                tvCurrentUser.text = myProfile.username ?: myProfile.full_name ?: "Ben"
            }
        }
    }

    // 🔥 GÜNCELLENEN KISIM: Adapter artık 2 fonksiyon alıyor
    private fun setupRecyclerView() {
        inboxAdapter = InboxAdapter(
            onSohbetTiklandi = { secilenOge ->
                // Normal Tık: Sohbeti Aç
                val intent = Intent(this, ChatActivity::class.java)
                intent.putExtra("HEDEF_KULLANICI_ID", secilenOge.kullaniciId)
                intent.putExtra("HEDEF_ISIM", secilenOge.kullaniciAdi)
                startActivity(intent)
            },
            onSohbetUzunTiklandi = { secilenOge ->
                // 🔥 Uzun Tık: Silme Kutusunu Göster
                showDeleteConversationDialog(secilenOge)
            }
        )

        rvChatList.apply {
            layoutManager = LinearLayoutManager(this@InboxActivity)
            adapter = inboxAdapter
        }
    }

    // 🔥 YENİ: SOHBET SİLME DİYALOĞU
    private fun showDeleteConversationDialog(sohbet: SohbetOgesi) {
        AlertDialog.Builder(this)
            .setTitle("Sohbeti Sil")
            .setMessage("${sohbet.kullaniciAdi} ile olan tüm konuşmalar silinecek. Emin misin?")
            .setPositiveButton("Sil") { _, _ ->
                deleteFullConversation(sohbet)
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    // 🔥 YENİ: VERİTABANINDAN SİLME VE LİSTEYİ YENİLEME
    private fun deleteFullConversation(sohbet: SohbetOgesi) {
        lifecycleScope.launch {
            try {
                // Repository'deki silme fonksiyonunu çağır
                messageRepository.deleteConversation(sohbet.kullaniciId)

                Toast.makeText(this@InboxActivity, "Sohbet silindi", Toast.LENGTH_SHORT).show()

                // Başarılı olursa listeyi yenile
                loadRecentChats()

            } catch (e: Exception) {
                Toast.makeText(this@InboxActivity, "Silinemedi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupSearchListener() {
        etSearchUser.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().trim()
                searchJob?.cancel()

                searchJob = lifecycleScope.launch {
                    delay(500)
                    if (query.isNotEmpty()) {
                        searchUsers(query)
                    } else {
                        loadRecentChats()
                    }
                }
            }
        })
    }

    private fun loadRecentChats() {
        lifecycleScope.launch {
            tvNoChats.visibility = View.GONE
            val chats = messageRepository.getRecentConversations()

            if (chats.isNotEmpty()) {
                inboxAdapter.submitList(chats)
                rvChatList.visibility = View.VISIBLE
                tvNoChats.visibility = View.GONE
            } else {
                inboxAdapter.submitList(emptyList())
                tvNoChats.visibility = View.VISIBLE
                tvNoChats.text = "Henüz mesajınız yok."
            }
        }
    }

    private fun searchUsers(query: String) {
        lifecycleScope.launch {
            tvNoChats.visibility = View.VISIBLE
            tvNoChats.text = "Aranıyor..."
            rvChatList.visibility = View.GONE

            val bulunanKullanicilar = authRepository.searchUsers(query)

            if (bulunanKullanicilar.isEmpty()) {
                tvNoChats.text = "Kullanıcı bulunamadı."
                tvNoChats.visibility = View.VISIBLE
                rvChatList.visibility = View.GONE
            } else {
                val sohbetListesi = bulunanKullanicilar.map { user ->
                    SohbetOgesi(
                        kullaniciId = user.id,
                        kullaniciAdi = user.username ?: user.full_name ?: "İsimsiz",
                        profilResmiUrl = user.profileImageUrl,
                        sonMesaj = "Mesaj göndermek için dokun",
                        sonMesajZamani = ""
                    )
                }
                inboxAdapter.submitList(sohbetListesi)
                rvChatList.visibility = View.VISIBLE
                tvNoChats.visibility = View.GONE
            }
        }
    }
}