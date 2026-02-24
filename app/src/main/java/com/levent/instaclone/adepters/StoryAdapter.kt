package com.levent.instaclone.adapters // Paket ismine dikkat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.levent.instaclone.R
import com.levent.instaclone.models.UserInfo // UserInfo modelin

class StoryAdapter(
    private val users: List<UserInfo>,
    private val onStoryClick: (String) -> Unit // Tıklanınca ID döner
) : RecyclerView.Adapter<StoryAdapter.StoryViewHolder>() {

    class StoryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgAvatar: ImageView = view.findViewById(R.id.imgStoryAvatar)
        val tvUsername: TextView = view.findViewById(R.id.tvStoryUsername)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_story, parent, false)
        return StoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: StoryViewHolder, position: Int) {
        val user = users[position]

        holder.tvUsername.text = user.username ?: "Kullanıcı"

        if (user.profileImageUrl != null) {
            Glide.with(holder.itemView.context)
                .load(user.profileImageUrl)
                .circleCrop()
                .into(holder.imgAvatar)
        }

        // Tıklanınca izleme ekranına git
        holder.itemView.setOnClickListener {
            onStoryClick(user.id)
        }
    }

    override fun getItemCount() = users.size
}