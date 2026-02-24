package com.levent.instaclone.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.levent.instaclone.R
import com.levent.instaclone.models.UserProfile
// 🎉 CRITICAL IMPORTS
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class UserAdapter(
    private val userList: List<UserProfile>,
    private val followingIdList: List<String>,
    private val onFollowClick: suspend (String) -> Unit,
    private val onUnfollowClick: suspend (String) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    inner class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvFullName: TextView = itemView.findViewById(R.id.tvUserFullName)
        val btnFollow: Button = itemView.findViewById(R.id.btnFollow)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = userList[position]
        val context = holder.itemView.context

        val isFollowing = followingIdList.contains(user.id)

        holder.tvFullName.text = user.full_name ?: user.username ?: "Bilinmeyen Kullanıcı"

        // İlk Durum Ayarı (Renklendirme)
        if (isFollowing) {
            holder.btnFollow.text = "Takibi Bırak"
            holder.btnFollow.setBackgroundColor(context.getColor(R.color.gray_dark))
        } else {
            holder.btnFollow.text = "Takip Et"
            holder.btnFollow.setBackgroundColor(context.getColor(R.color.blue))
        }

        // Tıklama ve Durum Güncelleme
        holder.btnFollow.setOnClickListener {
            // 🎉 HATA ÇÖZÜMÜ: launch ve findViewTreeLifecycleOwner sorunsuz çalışmalı
            holder.itemView.findViewTreeLifecycleOwner()?.lifecycleScope?.launch {

                holder.btnFollow.isEnabled = false

                if (holder.btnFollow.text == "Takip Et") {
                    onFollowClick(user.id)
                    holder.btnFollow.text = "Takibi Bırak"
                    holder.btnFollow.setBackgroundColor(context.getColor(R.color.gray_dark))

                } else {
                    onUnfollowClick(user.id)
                    holder.btnFollow.text = "Takip Et"
                    holder.btnFollow.setBackgroundColor(context.getColor(R.color.blue))
                }

                holder.btnFollow.isEnabled = true
            }
        }
    }

    override fun getItemCount() = userList.size
}