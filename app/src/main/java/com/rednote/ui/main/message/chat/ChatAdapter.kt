package com.rednote.ui.main.message.chat

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.rednote.R
import com.rednote.data.model.message.MessageVO
import com.rednote.databinding.ItemChatMsgLeftBinding
import com.rednote.databinding.ItemChatMsgRightBinding

class ChatAdapter : ListAdapter<MessageVO, RecyclerView.ViewHolder>(DiffCallback) {

    companion object {
        const val TYPE_LEFT = 0
        const val TYPE_RIGHT = 1
    }

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position).isSelf) TYPE_RIGHT else TYPE_LEFT
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_LEFT) {
            val binding = ItemChatMsgLeftBinding.inflate(inflater, parent, false)
            LeftViewHolder(binding)
        } else {
            val binding = ItemChatMsgRightBinding.inflate(inflater, parent, false)
            RightViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = getItem(position)
        if (holder is LeftViewHolder) {
            holder.bind(item)
        } else if (holder is RightViewHolder) {
            holder.bind(item)
        }
    }

    class LeftViewHolder(private val binding: ItemChatMsgLeftBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: MessageVO) {
            binding.tvContent.text = item.content
            if (item.senderAvatar.isNullOrEmpty()) {
                binding.ivAvatar.setImageResource(R.drawable.ic_person)
            } else {
                Glide.with(itemView.context)
                    .load(item.senderAvatar)
                    .circleCrop()
                    .into(binding.ivAvatar)
            }
        }
    }

    class RightViewHolder(private val binding: ItemChatMsgRightBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: MessageVO) {
            binding.tvContent.text = item.content
            if (item.senderAvatar.isNullOrEmpty()) {
                binding.ivAvatar.setImageResource(R.drawable.ic_person)
            } else {
                Glide.with(itemView.context)
                    .load(item.senderAvatar)
                    .circleCrop()
                    .into(binding.ivAvatar)
            }
        }
    }

    object DiffCallback : DiffUtil.ItemCallback<MessageVO>() {
        override fun areItemsTheSame(oldItem: MessageVO, newItem: MessageVO): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: MessageVO, newItem: MessageVO): Boolean {
            return oldItem == newItem
        }
    }
}
