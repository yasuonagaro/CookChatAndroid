package jp.techacademy.yasuo.nagaro.cookchat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import java.text.SimpleDateFormat
import java.util.*

private const val VIEW_TYPE_SENT = 1
private const val VIEW_TYPE_RECEIVED = 2

class MessageAdapter(
    private val onReactionClick: (Message) -> Unit
) : ListAdapter<Message, RecyclerView.ViewHolder>(MessageDiffCallback()) {

    private val auth = Firebase.auth

    override fun getItemViewType(position: Int): Int {
        val message = getItem(position)
        return if (message.senderId == auth.currentUser?.uid) {
            VIEW_TYPE_SENT
        } else {
            VIEW_TYPE_RECEIVED
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_SENT) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_message_sent, parent, false)
            SentMessageViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_message_received, parent, false)
            ReceivedMessageViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = getItem(position)
        if (holder.itemViewType == VIEW_TYPE_SENT) {
            (holder as SentMessageViewHolder).bind(message, onReactionClick)
        } else {
            (holder as ReceivedMessageViewHolder).bind(message, onReactionClick)
        }
    }

    class SentMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val messageTextView: TextView = itemView.findViewById(R.id.messageTextView)
        private val timestampTextView: TextView = itemView.findViewById(R.id.timestampTextView)
        private val reactionButton: Button = itemView.findViewById(R.id.reactionButton)
        private val reactionCountTextView: TextView = itemView.findViewById(R.id.reactionCountTextView)

        fun bind(message: Message, onReactionClick: (Message) -> Unit) {
            messageTextView.text = message.text
            timestampTextView.text =
                message.timestamp?.let { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.JAPAN).format(it) } ?: ""
            reactionCountTextView.text = message.reactions.toString()
            reactionButton.setOnClickListener { onReactionClick(message) }
        }
    }

    class ReceivedMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val messageTextView: TextView = itemView.findViewById(R.id.messageTextView)
        private val timestampTextView: TextView = itemView.findViewById(R.id.timestampTextView)
        private val senderNameTextView: TextView = itemView.findViewById(R.id.senderNameTextView)
        private val reactionButton: Button = itemView.findViewById(R.id.reactionButton)
        private val reactionCountTextView: TextView = itemView.findViewById(R.id.reactionCountTextView)

        fun bind(message: Message, onReactionClick: (Message) -> Unit) {
            messageTextView.text = message.text
            timestampTextView.text =
                message.timestamp?.let { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.JAPAN).format(it) } ?: ""
            senderNameTextView.text = message.senderName
            reactionCountTextView.text = message.reactions.toString()
            reactionButton.setOnClickListener { onReactionClick(message) }
        }
    }
}

class MessageDiffCallback : DiffUtil.ItemCallback<Message>() {
    override fun areItemsTheSame(oldItem: Message, newItem: Message): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Message, newItem: Message): Boolean {
        return oldItem == newItem
    }
}
