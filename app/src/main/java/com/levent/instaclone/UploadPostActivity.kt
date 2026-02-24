package com.levent.instaclone

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.levent.instaclone.databinding.ActivityUploadPostBinding
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.util.UUID

class UploadPostActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUploadPostBinding
    private var selectedImageUri: Uri? = null
    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUploadPostBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // RESİM SEÇME
        binding.selectImageBtn.setOnClickListener {
            pickImage.launch("image/*")
        }

        // PAYLAŞ BUTONU
        binding.uploadPostBtn.setOnClickListener {
            uploadPost()
        }
    }

    // Galeriden resim seçme
    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                selectedImageUri = uri
                Glide.with(this).load(uri).into(binding.previewImage)
            }
        }

    private fun uploadPost() {
        val caption = binding.captionEditText.text.toString().trim()

        if (selectedImageUri == null) {
            Toast.makeText(this, "Lütfen resim seç!", Toast.LENGTH_SHORT).show()
            return
        }

        scope.launch {
            try {
                val supabase = SupabaseClientProvider.client

                // KullanıcıID
                val userId = supabase.auth.currentUserOrNull()?.id
                if (userId == null) {
                    Toast.makeText(this@UploadPostActivity, "Giriş yapmalısın!", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                // STORAGE UPLOAD
                val fileName = "${UUID.randomUUID()}.jpg"

                val bytes = contentResolver.openInputStream(selectedImageUri!!)!!.readBytes()

                // !!! BU DOĞRU BUCKET ADI
                supabase.storage.from("posts").upload(
                    path = fileName,
                    data = bytes
                )

                // STORAGE PUBLIC URL
                val imageUrl = supabase.storage.from("posts").publicUrl(fileName)

                // POSTGRES TABLOSUNA EKLEME
                supabase.postgrest["posts"].insert(
                    mapOf(
                        "user_id" to userId,
                        "image_url" to imageUrl,
                        "caption" to caption
                    )
                )

                Toast.makeText(this@UploadPostActivity, "Paylaşıldı!", Toast.LENGTH_SHORT).show()
                finish()

            } catch (e: Exception) {
                Toast.makeText(this@UploadPostActivity, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
