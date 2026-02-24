package com.levent.instaclone.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.levent.instaclone.R
import com.levent.instaclone.models.Reel
import com.bumptech.glide.Glide
import com.google.android.exoplayer2.audio.AudioAttributes
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.ui.PlayerView
import com.google.android.exoplayer2.C

// GÜNCELLENMİŞ Arayüz Tanımı
interface ReelActionListener {
    fun onLikeClicked(reelId: String, currentLikes: Long, isCurrentlyLiked: Boolean, position: Int)
    fun onCommentClicked(reelId: String)
}


class ReelsAdapter(
    val reels: MutableList<Reel>,
    private val actionListener: ReelActionListener
) : RecyclerView.Adapter<ReelsAdapter.ReelViewHolder>() {

    private val playerMap = mutableMapOf<Int, ExoPlayer>()

    inner class ReelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val playerView: PlayerView = itemView.findViewById(R.id.videoPlayerView)
        val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        val tvCaption: TextView = itemView.findViewById(R.id.tvCaption)
        val tvLikeCount: TextView = itemView.findViewById(R.id.tvLikeCount)
        val imgAvatar: ImageView = itemView.findViewById(R.id.imgUserAvatar)

        val btnLikeReel: ImageView = itemView.findViewById(R.id.btnLikeReel)
        val btnCommentReel: ImageView = itemView.findViewById(R.id.btnCommentReel)

        fun bind(reel: Reel) {
            tvUsername.text = reel.users?.username ?: "Bilinmeyen Kullanıcı"
            tvCaption.text = reel.caption ?: ""
            tvLikeCount.text = reel.likes_count.toString()

            reel.users?.profileImageUrl?.let { url ->
                // Glide ile profil fotoğrafını yükle
                Glide.with(itemView.context).load(url).circleCrop().into(imgAvatar)
            }

            // 🔥 KRİTİK DÜZELTME: İKON DURUMUNU GÜNCELLE
            // Boş kalp ikonu olarak XML'inizdeki 'ic_heart' veya 'ic_heart_border' kullanılmalıdır.
            if (reel.is_liked) {
                // Beğenilmişse: Dolu kalp
                btnLikeReel.setImageResource(R.drawable.ic_heart_filled)
            } else {
                // Beğenilmemişse: Boş kalp için ic_heart kullanıyoruz (XML'inizdeki başlangıç değeri)
                btnLikeReel.setImageResource(R.drawable.ic_heart)
            }

            // BUTON TIKLAMA DİNLEYİCİLERİ
            btnLikeReel.setOnClickListener {
                actionListener.onLikeClicked(
                    reel.id,
                    reel.likes_count,
                    reel.is_liked, // Mevcut beğeni durumunu iletiyoruz
                    bindingAdapterPosition
                )
            }

            btnCommentReel.setOnClickListener {
                actionListener.onCommentClicked(reel.id)
            }
        }

        fun releasePlayer() {
            playerView.player?.release()
            playerView.player = null
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReelViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_reel, parent, false)
        return ReelViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReelViewHolder, position: Int) {
        holder.bind(reels[position])
    }

    override fun onViewDetachedFromWindow(holder: ReelViewHolder) {
        super.onViewDetachedFromWindow(holder)
        holder.releasePlayer()
        playerMap.remove(holder.bindingAdapterPosition)
    }

    fun initializeAndPlayVideo(position: Int, context: Context, playerView: PlayerView) {
        if (position < 0 || position >= reels.size) return

        val reel = reels[position]
        stopAllVideos()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val player = ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttributes, true)
            .build()

        player.volume = 1f

        playerView.player = player
        playerView.useController = false

        val mediaItem = MediaItem.fromUri(reel.video_url)
        player.setMediaItem(mediaItem)
        player.prepare()
        player.repeatMode = ExoPlayer.REPEAT_MODE_ONE
        player.play()

        playerMap[position] = player
    }

    fun stopAllVideos() {
        playerMap.values.forEach { it.stop() }
        playerMap.values.forEach { it.release() }
        playerMap.clear()
    }

    override fun getItemCount() = reels.size
}