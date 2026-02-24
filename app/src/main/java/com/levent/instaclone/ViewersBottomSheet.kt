package com.levent.instaclone

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.levent.instaclone.data.model.StoryLikeInsert
import com.levent.instaclone.database.MessageRepository
import com.levent.instaclone.models.UserInfo
import com.levent.instaclone.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ViewersBottomSheet(private val storyId: Long) : BottomSheetDialogFragment() {

    private val repository = MessageRepository()
    private val currentUserId: String? = SupabaseClientProvider.client.auth.currentUserOrNull()?.id

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_viewers, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rvList = view.findViewById<RecyclerView>(R.id.rvViewers)
        val tvEmpty = view.findViewById<TextView>(R.id.tvEmptyViewers)
        rvList.layoutManager = LinearLayoutManager(context)

        CoroutineScope(Dispatchers.IO).launch {
            val viewers = repository.getStoryViewers(storyId)
            val likedIds = getStoryLikes(storyId).toMutableList()

            withContext(Dispatchers.Main) {
                if (viewers.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    tvEmpty.text = "Henüz kimse görmedi."
                } else {
                    tvEmpty.visibility = View.GONE
                    rvList.adapter = ViewerAdapter(viewers, likedIds, storyId, currentUserId)
                }
            }
        }
    }

    private suspend fun getStoryLikes(storyId: Long): List<String> {
        return try {
            val likes = SupabaseClientProvider.client.postgrest
                .from("story_likes")
                .select {
                    filter { eq("story_id", storyId) }
                }
                .decodeList<StoryLikeInsert>()
            likes.map { it.user_id }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private class ViewerAdapter(
        private val viewers: List<UserInfo>,
        private val likedIds: MutableList<String>,
        private val storyId: Long,
        private val currentUserId: String?
    ) : RecyclerView.Adapter<ViewerAdapter.ViewerHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewerHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_viewer, parent, false)
            return ViewerHolder(view)
        }

        override fun onBindViewHolder(holder: ViewerHolder, position: Int) {
            val user = viewers[position]
            holder.name.text = user.username ?: "Kullanıcı"

            user.profileImageUrl?.let { url ->
                Glide.with(holder.itemView).load(url).circleCrop().into(holder.img)
            }

            updateLikeIcon(holder, user.id)

            // Toggle like / unlike
            holder.likeIcon.setOnClickListener {
                currentUserId ?: return@setOnClickListener

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (likedIds.contains(user.id)) {
                            // Beğeniyi geri al
                            SupabaseClientProvider.client.postgrest
                                .from("story_likes")
                                .delete {
                                    filter { eq("story_id", storyId); eq("user_id", user.id) }
                                }
                            likedIds.remove(user.id)
                        } else {
                            // Beğen
                            val likeData = StoryLikeInsert(story_id = storyId, user_id = user.id)
                            SupabaseClientProvider.client.postgrest
                                .from("story_likes")
                                .insert(likeData)
                            likedIds.add(user.id)
                        }

                        withContext(Dispatchers.Main) {
                            updateLikeIcon(holder, user.id)
                        }

                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }

        private fun updateLikeIcon(holder: ViewerHolder, userId: String) {
            if (likedIds.contains(userId)) {
                holder.likeIcon.setImageResource(R.drawable.ic_like_filled)
            } else {
                holder.likeIcon.setImageResource(R.drawable.ic_like_outline)
            }
        }

        override fun getItemCount() = viewers.size

        class ViewerHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val img: ImageView = itemView.findViewById(R.id.imgViewerAvatar)
            val name: TextView = itemView.findViewById(R.id.tvViewerName)
            val likeIcon: ImageView = itemView.findViewById(R.id.imgViewerLike)
        }
    }
}
