package com.levent.instaclone.activities

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.levent.instaclone.R
import com.levent.instaclone.supabase.SupabaseClientProvider
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallService
import com.zegocloud.uikit.prebuilt.call.invite.ZegoUIKitPrebuiltCallInvitationConfig
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch
import java.lang.invoke.MethodHandles.constant

class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var txtGoRegister: TextView

    private val client = SupabaseClientProvider.client

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        txtGoRegister = findViewById(R.id.txtGoRegister)

        txtGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Email ve şifre boş olamaz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    // ✅ SUPABASE LOGIN
                    client.auth.signInWith(Email) {
                        this.email = email
                        this.password = password
                    }

                    // ✅ SUPABASE USER ID
                    val userId = client.auth.currentUserOrNull()?.id
                    if (userId == null) {
                        Toast.makeText(this@LoginActivity, "Kullanıcı ID alınamadı", Toast.LENGTH_SHORT).show()
                        return@launch
                    }

                    // ✅ ZEGO INIT (ÇOK ÖNEMLİ)
                    ZegoUIKitPrebuiltCallService.init(
                        application,
                        constant.AppID.toLong(),
                        constant.AppSign,
                        userId,
                        userId,
                        ZegoUIKitPrebuiltCallInvitationConfig()
                    )

                    // ✅ DEVAM
                    startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                    finish()

                } catch (e: Exception) {
                    Toast.makeText(
                        this@LoginActivity,
                        "Hata: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}
