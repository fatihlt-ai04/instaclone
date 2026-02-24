package com.levent.instaclone.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.levent.instaclone.R
import com.levent.instaclone.models.Reel // Reel modelini kullanıyoruz
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import java.util.UUID
import java.time.Instant // 💡 created_at için gerekli import

class UploadReelActivity : AppCompatActivity() {

    private lateinit var etCaption: EditText
    private lateinit var btnSelectVideo: Button
    private lateinit var btnUpload: Button
    private var videoUri: Uri? = null
    private val client = SupabaseClientProvider.client

    private val videoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            videoUri = it
            btnSelectVideo.text = "Video Seçildi. Paylaşabilirsiniz."
            btnUpload.visibility = View.VISIBLE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_upload_reel)

        etCaption = findViewById(R.id.etCaption)
        btnSelectVideo = findViewById(R.id.btnSelectVideo)
        btnUpload = findViewById(R.id.btnUpload)
        btnUpload.visibility = View.GONE

        btnSelectVideo.setOnClickListener {
            videoPicker.launch("video/*")
        }

        btnUpload.setOnClickListener {
            uploadReel()
        }
    }

    private fun uploadReel() {
        if (videoUri == null) {
            Toast.makeText(this, "Lütfen bir video seçin.", Toast.LENGTH_SHORT).show()
            return
        }
        val currentUserId = client.auth.currentUserOrNull()?.id
        if (currentUserId == null) {
            Toast.makeText(this, "Giriş yapmalısınız.", Toast.LENGTH_SHORT).show()
            return
        }

        btnUpload.isEnabled = false
        Toast.makeText(this, "Reel yükleniyor...", Toast.LENGTH_LONG).show()

        lifecycleScope.launch {
            try {
                val reelId = UUID.randomUUID().toString()
                val fileName = "$reelId.mp4"
                val bucketName = "reels"

                // 1. Storage'a Yükle
                val videoBytes = contentResolver.openInputStream(videoUri!!)?.use { it.readBytes() }
                if (videoBytes == null) throw Exception("Video dosyası okunamadı.")

                client.storage.from(bucketName).upload(fileName, videoBytes)
                val publicUrl = client.storage.from(bucketName).publicUrl(fileName)

                // 2. Veritabanına Kaydet
                // 🔥 KRİTİK DÜZELTME: Modeldeki (Reel.kt) alan isimleri kullanılmalı
                val reel = Reel(
                    id = reelId,
                    // Hata düzeltildi: userId yerine user_id kullanıldı
                    user_id = currentUserId,
                    // Hata düzeltildi: videoUrl yerine video_url kullanıldı
                    video_url = publicUrl,
                    caption = etCaption.text.toString().takeIf { it.isNotEmpty() },
                    // Hata düzeltildi: created_at alanı eklendi (UUID ile aynı anı kullanabiliriz)
                    created_at = Instant.now().toString()

                    // NOT: Eğer Reel modelinizde likesCount ve isLiked alanları varsa,
                    // onlar için de başlangıç değerlerini (0, false) burada geçmeniz gerekir.
                )

                client.postgrest.from("reels").insert(reel)

                Toast.makeText(this@UploadReelActivity, "Reel başarıyla paylaşıldı!", Toast.LENGTH_LONG).show()
                finish()

            } catch (e: Exception) {
                Toast.makeText(this@UploadReelActivity, "Yükleme hatası: ${e.message}", Toast.LENGTH_LONG).show()
                btnUpload.isEnabled = true
            }
        }
    }
}