package com.rednote.ui.main.message

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.rednote.R
import com.rednote.data.model.message.ConversationVO
import com.rednote.databinding.ItemConversationBinding

class ConversationAdapter(
    private val onItemClick: (ConversationVO) -> Unit
) : ListAdapter<ConversationVO, ConversationAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemConversationBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemConversationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(getItem(position))
                }
            }
        }

        fun bind(item: ConversationVO) {
            binding.tvNickname.text = item.nickname
            binding.tvLastMessage.text = item.lastMessage
            binding.tvTime.text = item.time

            // 头像
            if (item.avatarUrl.isNullOrEmpty()) {
                binding.ivAvatar.setImageResource(R.drawable.ic_person) // Fallback
            } else {
                Glide.with(itemView.context)
                    .load(item.avatarUrl)
                    .placeholder(R.drawable.bg_circle_gray_translucent) // Skeleton
                    .error(R.drawable.ic_person)
                    .circleCrop()
                    .into(binding.ivAvatar)
            }

            // 未读红点
            if (item.unreadCount > 0) {
                binding.tvBadge.visibility = View.VISIBLE
                binding.tvBadge.text = if (item.unreadCount > 99) "99+" else item.unreadCount.toString()
            } else {
                binding.tvBadge.visibility = View.GONE
            }
        }
    }

    object DiffCallback : DiffUtil.ItemCallback<ConversationVO>() {
        override fun areItemsTheSame(oldItem: ConversationVO, newItem: ConversationVO): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ConversationVO, newItem: ConversationVO): Boolean {
            return oldItem == newItem
        }
    }
}
