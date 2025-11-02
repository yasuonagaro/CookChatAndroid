package jp.techacademy.yasuo.nagaro.cookchat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import jp.techacademy.yasuo.nagaro.cookchat.databinding.ItemMemberBinding

class MemberAdapter(
    private val currentUserId: String,
    private val onDeleteClick: (Member) -> Unit
) : ListAdapter<Member, MemberAdapter.MemberViewHolder>(MemberDiffCallback()) {

    var groupOwnerId: String? = null

    class MemberViewHolder(val binding: ItemMemberBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val binding = ItemMemberBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MemberViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        val member = getItem(position)
        holder.binding.memberNameTextView.text = member.name

        if (currentUserId == groupOwnerId && member.uid != currentUserId) {
            holder.binding.deleteMemberButton.visibility = View.VISIBLE
            holder.binding.deleteMemberButton.setOnClickListener {
                onDeleteClick(member)
            }
        } else {
            holder.binding.deleteMemberButton.visibility = View.GONE
        }
    }
}

class MemberDiffCallback : DiffUtil.ItemCallback<Member>() {
    override fun areItemsTheSame(oldItem: Member, newItem: Member): Boolean {
        return oldItem.uid == newItem.uid
    }

    override fun areContentsTheSame(oldItem: Member, newItem: Member): Boolean {
        return oldItem == newItem
    }
}
