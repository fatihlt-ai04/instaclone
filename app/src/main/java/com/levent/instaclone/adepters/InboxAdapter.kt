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
import com.levent.instaclone.data.model.SohbetOgesi

class InboxAdapter(
    private val onSohbetTiklandi: (SohbetOgesi) -> Unit,
    // 🔥 YENİ: Uzun tıklama (Silme) için fonksiyon
    private val onSohbetUzunTiklandi: (SohbetOgesi) -> Unit
) : ListAdapter<SohbetOgesi, InboxAdapter.InboxViewHolder>(SohbetDiffCallback()) {

    inner class InboxViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgProfile: ImageView = itemView.findViewById(R.id.imgProfile)
        private val tvName: TextView = itemView.findViewById(R.id.tvRecipientName)
        private val tvLastMsg: TextView = itemView.findViewById(R.id.tvLastMessage)
        private val tvTime: TextView = itemView.findViewById(R.id.tvLastMessageTime)
        private val viewBlueDot: View? = itemView.findViewById(R.id.viewBlueDot)

        fun bind(item: SohbetOgesi) {
            tvName.text = item.kullaniciAdi
            tvLastMsg.text = item.sonMesaj ?: "Mesaj yok"
            tvTime.text = item.sonMesajZamani ?: ""
            viewBlueDot?.visibility = View.GONE

            if (item.profilResmiUrl != null) {
                Glide.with(itemView.context)
                    .load(item.profilResmiUrl)
                    .circleCrop()
                    .into(imgProfile)
            } else {
                imgProfile.setImageResource(R.drawable.ic_launcher_foreground)
            }

            // Normal Tıklama (Sohbete Git)
            itemView.setOnClickListener {
                onSohbetTiklandi(item)
            }

            // 🔥 UZUN TIKLAMA (SOHBETİ SİL)
            itemView.setOnLongClickListener {
                onSohbetUzunTiklandi(item)
                true
            }
        }
    }

    // ... (onCreateViewHolder ve diğer kısımlar aynı) ...
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InboxViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_conversation_row, parent, false)
        return InboxViewHolder(view)
    }

    override fun onBindViewHolder(holder: InboxViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
// ... (DiffCallback aynı) ...
class SohbetDiffCallback : DiffUtil.ItemCallback<SohbetOgesi>() {
    override fun areItemsTheSame(oldItem: SohbetOgesi, newItem: SohbetOgesi): Boolean {
        return oldItem.kullaniciId == newItem.kullaniciId
    }

    override fun areContentsTheSame(oldItem: SohbetOgesi, newItem: SohbetOgesi): Boolean {
        return oldItem == newItem
    }
}