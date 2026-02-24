package com.levent.instaclone

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.levent.instaclone.supabase.SupabaseClientProvider
import com.levent.instaclone.models.UserProfile
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import java.io.InputStream
import android.util.Log
import java.util.UUID

class EditProfileActivity : AppCompatActivity() {

    private lateinit var imageProfile: ImageView
    private lateinit var editFullName: EditText
    private lateinit var editBio: EditText
    private lateinit var btnChangePhoto: Button
    private lateinit var btnSave: Button

    private lateinit var editEmail: EditText
    private lateinit var editOldPassword: EditText
    private lateinit var editNewPassword: EditText

    private var selectedImageBytes: ByteArray? = null
    private val PICK_IMAGE = 200

    private val client = SupabaseClientProvider.client

    // 🔥 Supabase Public URL fonksiyonu
    private fun getPublicImageUrl(filename: String) =
        "https://mfuldypythtziqjmlyes.supabase.co/storage/v1/object/public/avatars/$filename"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        imageProfile = findViewById(R.id.imageProfile)
        editFullName = findViewById(R.id.editFullName)
        editBio = findViewById(R.id.editBio)
        btnChangePhoto = findViewById(R.id.btnChangePhoto)
        btnSave = findViewById(R.id.btnSave)

        editEmail = findViewById(R.id.editEmail)
        editOldPassword = findViewById(R.id.editOldPassword)
        editNewPassword = findViewById(R.id.editNewPassword)

        loadUserProfile()

        btnChangePhoto.setOnClickListener { pickImage() }
        btnSave.setOnClickListener { lifecycleScope.launch { saveProfile() } }
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        startActivityForResult(intent, PICK_IMAGE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE && resultCode == Activity.RESULT_OK && data != null) {
            val uri: Uri = data.data!!
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            selectedImageBytes = inputStream?.readBytes()
            val bitmap = BitmapFactory.decodeByteArray(selectedImageBytes, 0, selectedImageBytes!!.size)
            imageProfile.setImageBitmap(bitmap)
        }
    }

    private fun loadUserProfile() {
        val user = client.auth.currentUserOrNull() ?: return
        val uid = user.id

        lifecycleScope.launch {
            try {
                val profile = client.postgrest["users"]
                    .select { filter { eq("id", uid) } }
                    .decodeSingle<UserProfile>()

                editFullName.setText(profile.full_name ?: "")
                editBio.setText(profile.bio ?: "")
                editEmail.setText(user.email ?: "")

                val photo = profile.profile_image_url
                if (!photo.isNullOrEmpty()) {
                    Glide.with(this@EditProfileActivity)
                        .load(photo)
                        .into(imageProfile)
                }
            } catch (e: Exception) {
                Toast.makeText(this@EditProfileActivity, "Profil bilgisi alınamadı!", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    private suspend fun saveProfile() {
        val user = client.auth.currentUserOrNull() ?: return
        val uid = user.id

        val newEmail = editEmail.text.toString()
        val oldPassword = editOldPassword.text.toString()
        val newPassword = editNewPassword.text.toString()

        var imageUrl: String? = null
        var filename: String? = null

        try {
            // AUTH Güncelleme
            var needsAuthUpdate = false
            var finalNewPassword: String? = null

            if (newEmail != user.email) needsAuthUpdate = true
            if (newPassword.isNotEmpty()) {
                if (oldPassword.isEmpty()) {
                    Toast.makeText(this, "Eski şifreyi girmeden şifre değiştirilemez!", Toast.LENGTH_LONG).show()
                    return
                }
                finalNewPassword = newPassword
                needsAuthUpdate = true
            }
            if (needsAuthUpdate) {
                client.auth.updateUser {
                    email = if (newEmail != user.email) newEmail else null
                    password = finalNewPassword
                }
            }

            // FOTOĞRAF YÜKLEME
            if (selectedImageBytes != null) {
                val storage = client.storage.from("avatars")
                filename = "$uid.jpg"
                storage.upload(filename, selectedImageBytes!!) { upsert = true }
                imageUrl = getPublicImageUrl(filename)
                Log.d("ProfileDebug", "Public URL → $imageUrl")
            }

            // POSTGRES GÜNCELLEME
            client.postgrest["users"].update({
                set("full_name", editFullName.text.toString())
                set("bio", editBio.text.toString())
                if (imageUrl != null) set("profile_image_url", imageUrl)
            }) { filter { eq("id", uid) } }

            Toast.makeText(this, "Profil başarıyla güncellendi!", Toast.LENGTH_SHORT).show()
            finish()

        } catch (e: Exception) {
            Log.e("ProfileDebug", "HATA: ${e.message}")
            Toast.makeText(this, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }
}
