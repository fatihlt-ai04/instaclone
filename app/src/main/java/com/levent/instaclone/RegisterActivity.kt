package com.levent.instaclone.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.levent.instaclone.R
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etUsername: EditText
    private lateinit var btnRegister: Button
    private lateinit var txtGoLogin: TextView

    private val client = SupabaseClientProvider.client

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etUsername = findViewById(R.id.etUsername)
        btnRegister = findViewById(R.id.btnRegister)
        txtGoLogin = findViewById(R.id.txtGoLogin)

        txtGoLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }

        btnRegister.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()
            val username = etUsername.text.toString().trim()

            if (email.isEmpty() || password.isEmpty() || username.isEmpty()) {
                Toast.makeText(this, "Boş alan bırakma!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    // 1. Supabase Auth'a Kayıt Ol
                    client.auth.signUpWith(Email) {
                        this.email = email
                        this.password = password
                    }

                    // 2. Oturum Aç (Session almak için)
                    client.auth.signInWith(Email) {
                        this.email = email
                        this.password = password
                    }

                    // 3. User ID'yi al
                    val userId = client.auth.currentSessionOrNull()?.user?.id
                        ?: throw Exception("Kullanıcı ID alınamadı!")

                    // 4. Profil Bilgilerini Kaydet (UPSERT)
                    // upsert: Varsa güncelle, yoksa ekle (En güvenli yöntem)
                    val userData = mapOf(
                        "id" to userId,
                        "email" to email,
                        "full_name" to username,
                        "username" to username,
                        "bio" to ""
                    )

                    // onConflict = "id" diyerek, çakışma durumunda güncelleme yapmasını sağlıyoruz
                    client.postgrest["users"].upsert(userData) {
                        onConflict = "id"
                    }

                    Toast.makeText(this@RegisterActivity, "Kayıt başarılı! ", Toast.LENGTH_LONG).show()

                    // Ana Sayfaya Git
                    startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                    finish()

                } catch (e: Exception) {
                    // Hata mesajını kullanıcı dostu hale getir
                    val msg = if (e.message?.contains("user_already_exists") == true) {
                        "Bu e-posta adresi zaten kayıtlı!"
                    } else if (e.message?.contains("violates row-level security") == true) {
                        "Kayıt hatası: Veritabanı izni yok."
                    } else {
                        "Hata: ${e.message}"
                    }
                    Toast.makeText(this@RegisterActivity, msg, Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            }
        }
    }
}