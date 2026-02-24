package com.levent.instaclone.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.levent.instaclone.R
import com.levent.instaclone.models.Comment
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class CommentAdapter(
    private val commentList: MutableList<Comment>,
    // Yorum silme fonksiyonu, CommentActivity'den alınır.
    private val onDeleteComment: suspend (String) -> Unit
) : RecyclerView.Adapter<CommentAdapter.CommentViewHolder>() {

    // Oturum açmış kullanıcının ID'si (Silme yetkisini kontrol etmek için kritik)
    private val currentUserId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id

    inner class CommentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgProfile: ImageView = itemView.findViewById(R.id.imgCommentProfile)
        val tvUsername: TextView = itemView.findViewById(R.id.tvCommentUsername)
        val tvContent: TextView = itemView.findViewById(R.id.tvCommentContent)
        val imgDelete: ImageView = itemView.findViewById(R.id.imgCommentDelete) // Silme ikonu
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_comment, parent, false) // item_comment.xml
        return CommentViewHolder(view)
    }

    override fun onBindViewHolder(holder: CommentViewHolder, position: Int) {
        val comment = commentList[position]
        val context = holder.itemView.context

        val username = comment.users?.full_name ?: "Bilinmeyen Kullanıcı"
        holder.tvUsername.text = username
        holder.tvContent.text = comment.content

        // Profil resmini yükle
        val profileUrl = comment.users?.profileImageUrl
        if (!profileUrl.isNullOrEmpty()) {
            Glide.with(context).load(profileUrl).into(holder.imgProfile)
        } else {
            holder.imgProfile.setImageResource(R.drawable.ic_profile)
        }

        // ===============================================
        // 🔥 YORUM SİLME GÜVENLİĞİ VE MANTIĞI
        // ===============================================

        // Sadece yorumu yapan kullanıcıya silme ikonunu göster
        if (comment.user_id == currentUserId) {
            holder.imgDelete.visibility = View.VISIBLE
            holder.imgDelete.setOnClickListener {
                // Silme işlemini Coroutine Scope içinde çağır
                holder.itemView.findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
                    onDeleteComment(comment.id)
                }
            }
        } else {
            holder.imgDelete.visibility = View.GONE
            holder.imgDelete.setOnClickListener(null)
        }
    }

    override fun getItemCount() = commentList.size
}