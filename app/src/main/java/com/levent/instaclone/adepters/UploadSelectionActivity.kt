package com.levent.instaclone.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.levent.instaclone.R

class UploadSelectionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_upload_selection)

        val btnPost = findViewById<Button>(R.id.btnSelectPost)
        val btnReel = findViewById<Button>(R.id.btnSelectReel)

        // 1. GÖNDERİ (POST) YÜKLEME
        btnPost.setOnClickListener {
            // Normal fotoğraf/yazı paylaşım ekranına git
            startActivity(Intent(this, AddPostActivity::class.java))
            finish()
        }

        // 2. REELS (VİDEO) YÜKLEME
        btnReel.setOnClickListener {
            // Video yükleme/açıklama ekranına git
            startActivity(Intent(this, UploadReelActivity::class.java))
            finish()
        }
    }
}