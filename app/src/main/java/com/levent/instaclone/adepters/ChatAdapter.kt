package com.levent.instaclone.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.levent.instaclone.R
import com.levent.instaclone.data.model.DirectMessage
import com.levent.instaclone.utils.DateUtils
import com.bumptech.glide.load.engine.DiskCacheStrategy

class ChatAdapter(
    private val currentUserId: String,
    private val onMessageLongClick: (DirectMessage) -> Unit
) : ListAdapter<DirectMessage, ChatAdapter.MessageViewHolder>(MessageDiffCallback()) {

    inner class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        // --- ALAN (SOL TARAF) ---
        val layoutAlan: View = itemView.findViewById(R.id.layoutMesajAlan)
        val textAlan: TextView = itemView.findViewById(R.id.textMesajAlan)
        val imgAlan: ImageView = itemView.findViewById(R.id.imgMesajAlan)
        val profileAlan: ImageView = itemView.findViewById(R.id.imageProfileAlan)
        val timeAlan: TextView = itemView.findViewById(R.id.textSaatAlan)
        // 🔥 HİKAYE YANITI (SOL)
        val imgReplyAlan: ImageView = itemView.findViewById(R.id.imgReplyStoryAlan)

        // --- GÖNDEREN (SAĞ TARAF) ---
        val layoutGonderen: View = itemView.findViewById(R.id.layoutMesajGonderen)
        val textGonderen: TextView = itemView.findViewById(R.id.textMesajGonderen)
        val imgGonderen: ImageView = itemView.findViewById(R.id.imgMesajGonderen)
        val timeGonderen: TextView = itemView.findViewById(R.id.textSaatGonderen)
        // 🔥 HİKAYE YANITI (SAĞ)
        val imgReplyGonderen: ImageView = itemView.findViewById(R.id.imgReplyStoryGonderen)

        // Görüldü Yazısı
        val textGoruldu: TextView? = itemView.findViewById(R.id.textGoruldu)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_message, parent, false)
        return MessageViewHolder(view)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val mesaj = getItem(position)
        val benGonderdim = mesaj.sender_id == currentUserId
        val saatMetni = DateUtils.formatTime(mesaj.created_at)

        holder.itemView.setOnLongClickListener {
            if (benGonderdim) {
                onMessageLongClick(mesaj)
            }
            true
        }

        if (benGonderdim) {
            // ===========================
            // DURUM 1: BEN GÖNDERDİM (SAĞ)
            // ===========================

            holder.layoutAlan.visibility = View.GONE
            holder.profileAlan.visibility = View.GONE
            holder.layoutGonderen.visibility = View.VISIBLE

            // 1. HİKAYE YANITI KONTROLÜ
            if (mesaj.reply_story_url != null) {
                holder.imgReplyGonderen.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(mesaj.reply_story_url)
                    .centerCrop()
                    .into(holder.imgReplyGonderen)
            } else {
                holder.imgReplyGonderen.visibility = View.GONE
            }

            // 2. RESİM / YAZI KONTROLÜ
            if (mesaj.message_type == "image") {
                // --- RESİM MODU ---
                holder.imgGonderen.visibility = View.VISIBLE
                holder.textGonderen.visibility = View.GONE

                Glide.with(holder.itemView.context)
                    .load(mesaj.content)
                    .placeholder(R.drawable.bg_placeholder_gray)
                    .fitCenter()
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .dontAnimate()
                    .into(holder.imgGonderen)
            } else {
                // --- YAZI MODU ---
                holder.imgGonderen.visibility = View.GONE
                holder.textGonderen.visibility = View.VISIBLE
                holder.textGonderen.text = mesaj.content
            }

            // Saat
            holder.timeGonderen.text = saatMetni
            holder.timeGonderen.visibility = View.VISIBLE

            // Görüldü Bilgisi
            if (mesaj.is_read) {
                holder.textGoruldu?.visibility = View.VISIBLE
            } else {
                holder.textGoruldu?.visibility = View.GONE
            }

        } else {
            // ===========================
            // DURUM 2: O GÖNDERDİ (SOL)
            // ===========================

            holder.layoutGonderen.visibility = View.GONE
            holder.layoutAlan.visibility = View.VISIBLE
            holder.profileAlan.visibility = View.VISIBLE

            // 1. HİKAYE YANITI KONTROLÜ
            if (mesaj.reply_story_url != null) {
                holder.imgReplyAlan.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(mesaj.reply_story_url)
                    .centerCrop()
                    .into(holder.imgReplyAlan)
            } else {
                holder.imgReplyAlan.visibility = View.GONE
            }

            // 2. RESİM / YAZI KONTROLÜ
            if (mesaj.message_type == "image") {
                // --- RESİM MODU ---
                holder.imgAlan.visibility = View.VISIBLE
                holder.textAlan.visibility = View.GONE

                Glide.with(holder.itemView.context)
                    .load(mesaj.content)
                    .placeholder(R.drawable.bg_placeholder_gray)
                    .fitCenter()
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .dontAnimate()
                    .into(holder.imgAlan)
            } else {
                // --- YAZI MODU ---
                holder.imgAlan.visibility = View.GONE
                holder.textAlan.visibility = View.VISIBLE
                holder.textAlan.text = mesaj.content
            }

            // Saat
            holder.timeAlan.text = saatMetni
            holder.timeAlan.visibility = View.VISIBLE

            holder.textGoruldu?.visibility = View.GONE
        }
    }
}

class MessageDiffCallback : DiffUtil.ItemCallback<DirectMessage>() {
    override fun areItemsTheSame(oldItem: DirectMessage, newItem: DirectMessage): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: DirectMessage, newItem: DirectMessage): Boolean {
        return oldItem == newItem
    }
}