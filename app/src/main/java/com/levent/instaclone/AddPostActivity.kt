package com.levent.instaclone.activities

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.levent.instaclone.databinding.ActivityAddPostBinding
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import java.util.UUID

class     AddPostActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddPostBinding
    private val client by lazy { SupabaseClientProvider.client }

    private var selectedImageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddPostBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Auth bilgilerinin hazır olduğundan emin ol
        lifecycleScope.launch {
            client.auth.loadFromStorage()
        }

        binding.selectImageBtn.setOnClickListener {
            pickImageFromGallery()
        }

        binding.uploadPostBtn.setOnClickListener {
            uploadPost()
        }
    }

    // ... (onActivityResult ve pickImageFromGallery metotları aynı kalır)

    // 📌 GALERİDEN RESİM SEÇME
    private fun pickImageFromGallery() {
        val intent = Intent(Intent.ACTION_PICK)
        intent.type = "image/*"
        startActivityForResult(intent, 101)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 101 && resultCode == Activity.RESULT_OK) {
            selectedImageUri = data?.data
            binding.previewImage.setImageURI(selectedImageUri)
        }
    }


    // 📌 POST YÜKLEME SÜRECİ
    private fun uploadPost() {
        val imageUri = selectedImageUri

        if (imageUri == null) {
            Toast.makeText(this, "Lütfen bir resim seç", Toast.LENGTH_SHORT).show()
            return
        }

        // 💡 İyileştirme 1: Yükleme başlarken butonu ve UI'ı devre dışı bırak
        setLoadingState(true)

        lifecycleScope.launch {

            try {
                // Kullanıcı ID al (loadFromStorage çağrısı onCreate'e taşındı)
                val user = client.auth.currentUserOrNull()
                if (user == null) {
                    Toast.makeText(this@AddPostActivity, "Giriş yapmalısın!", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val userId = user.id
                val caption = binding.captionEditText.text.toString()

                // ... (Storage ve Postgrest işlemleri)

                val bucket = client.storage.from("posts")
                val fileName = "${UUID.randomUUID()}.jpg"
                val inputStream = contentResolver.openInputStream(imageUri)
                val bytes = inputStream!!.readBytes()

                bucket.upload(fileName, bytes)

                val imageUrl = bucket.publicUrl(fileName)

                client.postgrest["posts"].insert(
                    mapOf(
                        "user_id" to userId,
                        "image_url" to imageUrl,
                        "caption" to caption
                    )
                )

                Toast.makeText(this@AddPostActivity, "Gönderi paylaşıldı!", Toast.LENGTH_SHORT).show()

                finish() // Geri dön (main’e)

            } catch (e: Exception) {
                // Hata durumunda da UI'ı tekrar etkinleştir
                setLoadingState(false)
                Toast.makeText(this@AddPostActivity, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    // 💡 İyileştirme 1 İçin Yardımcı Metot
    private fun setLoadingState(isLoading: Boolean) {
        // Yükleme sırasında butonu ve EditText'i devre dışı bırak
        binding.uploadPostBtn.isEnabled = !isLoading
        binding.captionEditText.isEnabled = !isLoading
        binding.selectImageBtn.isEnabled = !isLoading

        // Ekstra: Eğer loading ProgressBar'ınız varsa onu gösterip/gizleyebilirsiniz.
        // binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
    }
}