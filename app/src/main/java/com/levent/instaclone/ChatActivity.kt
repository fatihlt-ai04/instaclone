package com.levent.instaclone

import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.levent.instaclone.adapter.ChatAdapter
import com.levent.instaclone.data.model.DirectMessage
import com.levent.instaclone.data.model.DirectMessageInsert
import com.levent.instaclone.database.AuthRepository
import com.levent.instaclone.database.MessageRepository
import com.levent.instaclone.supabase.SupabaseClientProvider
import com.zegocloud.uikit.prebuilt.call.invite.widget.ZegoSendCallInvitationButton
import com.zegocloud.uikit.service.defines.ZegoUIKitUser
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Collections

class ChatActivity : AppCompatActivity() {

    private lateinit var rvChat: RecyclerView
    private lateinit var etMessage: EditText
    private lateinit var btnSend: ImageView
    private lateinit var tvToolbarName: TextView
    private lateinit var imgToolbarAvatar: ImageView
    private lateinit var toolbar: Toolbar

    private lateinit var btnVideoCall: ZegoSendCallInvitationButton
    private lateinit var btnAudioCall: ZegoSendCallInvitationButton

    private lateinit var chatAdapter: ChatAdapter
    private val messageRepository = MessageRepository()
    private val authRepository = AuthRepository()
    private var targetUserId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        // Intent verilerini al
        targetUserId = intent.getStringExtra("HEDEF_KULLANICI_ID")
        val targetName = intent.getStringExtra("HEDEF_ISIM")

        if (targetUserId == null) {
            Toast.makeText(this, "Kullanıcı hatası!", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        initViews()
        setupZegoButtons()

        // Kullanıcı bilgilerini yükle
        tvToolbarName.text = targetName ?: "Yükleniyor..."
        loadUserInfo(targetUserId!!)

        setupRecyclerView()
        observeMessages()

        btnSend.setOnClickListener {
            val text = etMessage.text.toString().trim()
            if (text.isNotEmpty()) sendMessage(text)
        }
    }

    private fun initViews() {
        rvChat = findViewById(R.id.recyclerViewChat)
        etMessage = findViewById(R.id.etMessageInput)
        btnSend = findViewById(R.id.btnSend)
        tvToolbarName = findViewById(R.id.tvToolbarName)
        imgToolbarAvatar = findViewById(R.id.imgToolbarAvatar)
        toolbar = findViewById(R.id.toolbarChat)

        btnVideoCall = findViewById(R.id.btnVideoCall)
        btnAudioCall = findViewById(R.id.btnAudioCall)

        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupZegoButtons() {
        val hedefId = targetUserId ?: return

        // Sesli Arama Ayarı
        btnAudioCall.setIsVideoCall(false)
        btnAudioCall.setResourceID("zego_uikit_call")
        btnAudioCall.setInvitees(Collections.singletonList(ZegoUIKitUser(hedefId, hedefId)))

        // Görüntülü Arama Ayarı
        btnVideoCall.setIsVideoCall(true)
        btnVideoCall.setResourceID("zego_uikit_call")
        btnVideoCall.setInvitees(Collections.singletonList(ZegoUIKitUser(hedefId, hedefId)))
    }

    private fun setupRecyclerView() {
        val myId = authRepository.getCurrentUserId() ?: ""
        chatAdapter = ChatAdapter(myId) { mesaj -> showDeleteDialog(mesaj) }
        rvChat.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        rvChat.adapter = chatAdapter
    }

    private fun observeMessages() {
        lifecycleScope.launch {
            messageRepository.getMessagesFlow(targetUserId!!).collectLatest { messages ->
                chatAdapter.submitList(messages) {
                    if (messages.isNotEmpty()) rvChat.scrollToPosition(messages.size - 1)
                }
            }
        }
    }

    private fun sendMessage(text: String) {
        val currentUserId = authRepository.getCurrentUserId() ?: return
        etMessage.setText("")

        val yeniMesaj = DirectMessageInsert(
            sender_id = currentUserId,
            receiver_id = targetUserId!!,
            content = text,
            message_type = "text",
            is_read = false
        )

        lifecycleScope.launch {
            try {
                SupabaseClientProvider.client.postgrest
                    .from("direct_messages")
                    .insert(yeniMesaj)
            } catch (e: Exception) {
                Log.e("CHAT", "Hata: ${e.message}")
            }
        }
    }

    private fun loadUserInfo(userId: String) {
        lifecycleScope.launch {
            val user = authRepository.getUserById(userId)
            user?.let {
                tvToolbarName.text = it.username ?: "Kullanıcı"
                Glide.with(this@ChatActivity)
                    .load(it.profileImageUrl)
                    .placeholder(R.drawable.ic_user_placeholder)
                    .circleCrop()
                    .into(imgToolbarAvatar)
            }
        }
    }

    private fun showDeleteDialog(mesaj: DirectMessage) {
        AlertDialog.Builder(this)
            .setTitle("Mesajı Sil")
            .setMessage("Bu mesajı silmek istediğinize emin misiniz?")
            .setPositiveButton("Sil") { _, _ ->
                lifecycleScope.launch { messageRepository.deleteMessage(mesaj.id!!) }
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}