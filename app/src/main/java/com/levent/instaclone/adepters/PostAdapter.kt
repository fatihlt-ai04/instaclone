package com.levent.instaclone.adapters

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.levent.instaclone.R
import com.levent.instaclone.activities.CommentActivity
import com.levent.instaclone.models.Post
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class PostAdapter(
    private val postList: MutableList<Post>,   // Silme için MutableList ŞART
    private val onLikeClick: suspend (String) -> Unit,
    private val onUnlikeClick: suspend (String) -> Unit,
    private val onDeleteClick: suspend (String) -> Unit    // <-- SİLME FONKSİYONU EKLENDİ
) : RecyclerView.Adapter<PostAdapter.PostViewHolder>() {

    inner class PostViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val userNameText: TextView = itemView.findViewById(R.id.postUsername)
        val postImage: ImageView = itemView.findViewById(R.id.postImage)
        val captionText: TextView = itemView.findViewById(R.id.captionText)

        val imgLike: ImageView = itemView.findViewById(R.id.imgLike)
        val tvLikesCount: TextView = itemView.findViewById(R.id.tvLikesCount)

        val imgComment: ImageView = itemView.findViewById(R.id.imgComment)

        val imgMore: ImageView = itemView.findViewById(R.id.imgMore) // <-- ÜÇ NOKTA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_post, parent, false)
        return PostViewHolder(view)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        val post = postList[position]
        val context = holder.itemView.context

        holder.userNameText.text = post.users?.full_name ?: post.user_id
        holder.captionText.text = post.caption ?: ""

        Glide.with(context).load(post.imageUrl).into(holder.postImage)

        holder.tvLikesCount.text = "${post.likes_count} beğenme"

        if (post.is_liked) {
            holder.imgLike.setImageResource(R.drawable.ic_heart_filled)
            holder.imgLike.setColorFilter(context.getColor(R.color.red))
        } else {
            holder.imgLike.setImageResource(R.drawable.ic_heart_empty)
            holder.imgLike.setColorFilter(context.getColor(R.color.black))
        }

        holder.imgLike.setOnClickListener {
            holder.itemView.findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
                holder.imgLike.isEnabled = false

                if (post.is_liked) {
                    onUnlikeClick(post.id)
                } else {
                    onLikeClick(post.id)
                }

                holder.imgLike.isEnabled = true
            }
        }

        holder.imgComment.setOnClickListener {
            val intent = Intent(context, CommentActivity::class.java)
            intent.putExtra("POST_ID", post.id)
            context.startActivity(intent)
        }

        // ========================================
        // 🔥 ÜÇ NOKTA MENÜSÜ (SİLME)
        // ========================================
        holder.imgMore.setOnClickListener {

            val popup = PopupMenu(context, holder.imgMore)
            popup.menu.apply {
                add(0, 1, 0, "Sil")  // Menüye "Sil" ekleniyor
            }

            popup.setOnMenuItemClickListener { item ->
                if (item.itemId == 1) {

                    // Silme işlemi
                    holder.itemView.findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
                        onDeleteClick(post.id)

                        // RecyclerView'dan kaldır
                        postList.removeAt(position)
                        notifyItemRemoved(position)
                    }

                    true
                } else false
            }

            popup.show()
        }
    }

    override fun getItemCount() = postList.size
}
