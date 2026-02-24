package com.levent.instaclone

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.levent.instaclone.data.model.StoryInsert
import com.levent.instaclone.database.AuthRepository
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream

class StoryUploadActivity : AppCompatActivity() {

    // Görünümler
    private lateinit var imgPreview: ImageView
    private lateinit var etCaption: EditText
    private lateinit var btnUpload: FloatingActionButton
    private lateinit var progressBar: ProgressBar
    private lateinit var btnClose: ImageView
    private lateinit var tvOverlayText: TextView

    // Ana Kapsayıcı (Ekran görüntüsü almak için)
    private lateinit var rootContainer: View

    private lateinit var layoutSelection: LinearLayout
    private lateinit var layoutTools: LinearLayout
    private lateinit var layoutSend: LinearLayout

    private lateinit var btnStickers: ImageView
    private lateinit var btnDraw: ImageView
    private lateinit var btnText: ImageView
    private lateinit var btnSave: ImageView
    private lateinit var btnMusic: ImageView

    private lateinit var btnSelectGallery: ImageView
    private lateinit var btnSelectCamera: ImageView

    private var imageUri: Uri? = null
    private var audioUri: Uri? = null
    private var audioName: String? = null
    private var mediaPlayer: MediaPlayer? = null
    private var tempCameraUri: Uri? = null

    // Yazı Taşıma Değişkenleri
    private var dX = 0f
    private var dY = 0f

    private val authRepository = AuthRepository()

    private val audioPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            audioUri = it
            audioName = getFileName(it)
            playPreviewMusic(it)
            Toast.makeText(this, "Seçildi: $audioName", Toast.LENGTH_SHORT).show()
        }
    }

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { showEditMode(it) }
    }
    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && tempCameraUri != null) showEditMode(tempCameraUri!!)
    }
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) openCamera()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_story_upload)

        // Root view'i bul (Ekran görüntüsü için)
        rootContainer = findViewById(android.R.id.content)

        val uriString = intent.getStringExtra("IMAGE_URI")
        if (uriString != null) {
            imageUri = Uri.parse(uriString)
            showEditMode(imageUri!!)
        }

        initViews()

        if (imageUri == null) {
            showSelectionMode()
        }
    }

    private fun initViews() {
        imgPreview = findViewById(R.id.imgStoryPreview)
        etCaption = findViewById(R.id.etCaption)
        btnUpload = findViewById(R.id.btnUploadStory)
        progressBar = findViewById(R.id.progressBarUpload)
        btnClose = findViewById(R.id.btnClose)
        tvOverlayText = findViewById(R.id.tvOverlayText)

        layoutSelection = findViewById(R.id.layoutSelection)
        layoutTools = findViewById(R.id.layoutTools)
        layoutSend = findViewById(R.id.layoutSend)

        btnSelectGallery = findViewById(R.id.btnSelectGallery)
        btnSelectCamera = findViewById(R.id.btnSelectCamera)

        btnStickers = findViewById(R.id.btnStickers)
        btnDraw = findViewById(R.id.btnDraw)
        btnText = findViewById(R.id.btnText)
        btnSave = findViewById(R.id.btnSave)
        btnMusic = findViewById(R.id.btnMusic)

        btnClose.setOnClickListener { finish() }

        // 🔥 GÜNCELLENDİ: Paylaş Butonu
        btnUpload.setOnClickListener { uploadStory() }

        btnSelectGallery.setOnClickListener { galleryLauncher.launch("image/*") }
        btnSelectCamera.setOnClickListener { checkCameraPermission() }

        btnMusic.setOnClickListener { audioPicker.launch("audio/*") }

        // 🔥 GÜNCELLENDİ: Yazı Ekleme
        btnText.setOnClickListener {
            val dialog = AddTextDialogFragment()
            dialog.setOnTextAddedListener { text ->
                tvOverlayText.text = text
                tvOverlayText.visibility = View.VISIBLE
                // Yazı eklenince hareket özelliğini aç
                makeViewMoveable(tvOverlayText)
            }
            dialog.show(supportFragmentManager, "AddText")
        }

        btnSave.setOnClickListener { saveToGallery() }

        btnStickers.setOnClickListener { Toast.makeText(this, "Yakında...", Toast.LENGTH_SHORT).show() }
        btnDraw.setOnClickListener { Toast.makeText(this, "Yakında...", Toast.LENGTH_SHORT).show() }
    }

    // 🔥 YENİ: YAZIYI PARMAKLA TAŞIMA FONKSİYONU
    private fun makeViewMoveable(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    dX = v.x - event.rawX
                    dY = v.y - event.rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    v.animate()
                        .x(event.rawX + dX)
                        .y(event.rawY + dY)
                        .setDuration(0)
                        .start()
                }
                else -> return@setOnTouchListener false
            }
            true
        }
    }

    // 🔥 YENİ: EKRAN GÖRÜNTÜSÜNÜ ALMA (RESİM + YAZI BİRLEŞTİRME)
    private fun getBitmapFromView(view: View): Bitmap {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        return bitmap
    }

    // 🔥 GÜNCELLENMİŞ YÜKLEME FONKSİYONU
    private fun uploadStory() {
        if (imageUri == null) return
        val currentUserId = authRepository.getCurrentUserId() ?: return

        progressBar.visibility = View.VISIBLE
        btnUpload.isEnabled = false
        Toast.makeText(this, "Hikaye oluşturuluyor...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch(Dispatchers.Main) {
            try {
                // 1. EKRANI TEMİZLE (Butonları Gizle)
                layoutTools.visibility = View.GONE
                layoutSend.visibility = View.GONE
                btnClose.visibility = View.GONE

                // Kısa bir bekleme (UI güncellensin diye)
                // (Normalde post.run kullanılabilir ama basitlik için devam edelim)

                // 2. RESİM VE YAZIYI TEK BİR FOTOĞRAF OLARAK ÇEK
                val combinedBitmap = getBitmapFromView(window.decorView.rootView)

                // 3. ESKİ HALİNE GETİR (Butonları Göster)
                layoutTools.visibility = View.VISIBLE
                layoutSend.visibility = View.VISIBLE
                btnClose.visibility = View.VISIBLE

                // 4. Bitmap'i Byte Dizisine Çevir
                val stream = ByteArrayOutputStream()
                combinedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
                val finalBytes = stream.toByteArray()

                // 5. SUPABASE'E YÜKLE (IO Thread)
                withContext(Dispatchers.IO) {
                    val fileName = "${System.currentTimeMillis()}.jpg"
                    val bucketName = "stories"

                    // Birleştirilmiş resmi yükle
                    SupabaseClientProvider.client.storage.from(bucketName).upload(fileName, finalBytes)
                    val publicImageUrl = SupabaseClientProvider.client.storage.from(bucketName).publicUrl(fileName)

                    // Müzik varsa yükle
                    var publicAudioUrl: String? = null
                    if (audioUri != null) {
                        val audioFileName = "audio_${System.currentTimeMillis()}.mp3"
                        val audioBytes = contentResolver.openInputStream(audioUri!!)?.use { it.readBytes() }
                        if (audioBytes != null) {
                            SupabaseClientProvider.client.storage.from(bucketName).upload(audioFileName, audioBytes)
                            publicAudioUrl = SupabaseClientProvider.client.storage.from(bucketName).publicUrl(audioFileName)
                        }
                    }

                    // Veritabanına Kaydet
                    val story = StoryInsert(
                        user_id = currentUserId,
                        media_url = publicImageUrl, // Artık yazılı resmin URL'si
                        media_type = "image",
                        caption = etCaption.text.toString().takeIf { it.isNotEmpty() },
                        audio_url = publicAudioUrl,
                        music_name = audioName
                    )

                    SupabaseClientProvider.client.postgrest.from("stories").insert(story)
                }

                Toast.makeText(this@StoryUploadActivity, "Hikaye Paylaşıldı! 🎉", Toast.LENGTH_LONG).show()
                finish()

            } catch (e: Exception) {
                progressBar.visibility = View.GONE
                btnUpload.isEnabled = true
                // Hata olursa arayüzü düzelt
                layoutTools.visibility = View.VISIBLE
                layoutSend.visibility = View.VISIBLE
                btnClose.visibility = View.VISIBLE
                Toast.makeText(this@StoryUploadActivity, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    // ... Diğer yardımcı fonksiyonlar (Galeri, Müzik, İzinler) aynen kalıyor ...
    private fun saveToGallery() {
        if (imageUri == null) {
            Toast.makeText(this, "Kaydedilecek resim yok", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val inputStream = contentResolver.openInputStream(imageUri!!)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()
            val filename = "InstaClone_${System.currentTimeMillis()}.jpg"
            var fos: OutputStream? = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
                }
                val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                fos = resolver.openOutputStream(imageUri!!)
            } else {
                val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val image = File(imagesDir, filename)
                fos = java.io.FileOutputStream(image)
            }
            if (fos != null) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos)
                fos.close()
                Toast.makeText(this, "Galeriye kaydedildi! 📸", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Hata: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playPreviewMusic(uri: Uri) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(applicationContext, uri)
                prepare()
                start()
                isLooping = true
            }
            Toast.makeText(this, "Müzik eklendi 🎵", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Müzik çalınamadı", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = contentResolver.query(uri, null, null, null, null)
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if(index >= 0) result = cursor.getString(index)
                }
            } finally { cursor?.close() }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != -1) result = result?.substring(cut!! + 1)
        }
        return result ?: "Bilinmeyen Şarkı"
    }

    private fun showSelectionMode() {
        imgPreview.visibility = View.GONE
        layoutTools.visibility = View.GONE
        layoutSend.visibility = View.GONE
        tvOverlayText.visibility = View.GONE
        layoutSelection.visibility = View.VISIBLE
    }

    private fun showEditMode(uri: Uri) {
        imageUri = uri
        Glide.with(this).load(uri).into(imgPreview)
        layoutSelection.visibility = View.GONE
        imgPreview.visibility = View.VISIBLE
        layoutTools.visibility = View.VISIBLE
        layoutSend.visibility = View.VISIBLE
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) openCamera()
        else permissionLauncher.launch(Manifest.permission.CAMERA)
    }
    private fun openCamera() {
        val fileName = "story_${System.currentTimeMillis()}.jpg"
        val file = File(cacheDir, fileName)
        tempCameraUri = FileProvider.getUriForFile(this, "com.levent.instaclone.provider", file)
        cameraLauncher.launch(tempCameraUri!!)
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
    }
}