package jp.techacademy.yasuo.nagaro.cookchat

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.*
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import jp.techacademy.yasuo.nagaro.cookchat.databinding.DialogEditGroupBinding
import jp.techacademy.yasuo.nagaro.cookchat.databinding.FragmentChatBinding

class ChatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!

    private val args: ChatFragmentArgs by navArgs()
    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private lateinit var adapter: MessageAdapter
    private var currentUserName: String? = null
    private var group: Group? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true) // This line enables the options menu for this fragment
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = MessageAdapter { message ->
            onReactionClick(message)
        }
        binding.messageRecyclerView.adapter = adapter
        val layoutManager = LinearLayoutManager(context)
        layoutManager.stackFromEnd = true
        binding.messageRecyclerView.layoutManager = layoutManager

        binding.sendButton.isEnabled = false // Disable initially

(activity as? AppCompatActivity)?.supportActionBar?.title = args.groupName

        fetchCurrentUserName()
        fetchGroupDetails()
        loadMessages()

        binding.sendButton.setOnClickListener {
            sendMessage()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_chat, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_edit_group -> {
                showEditGroupDialog()
                true
            }
            R.id.action_members -> {
                val action = ChatFragmentDirections.actionChatFragmentToMemberListFragment(args.groupId)
                findNavController().navigate(action)
                true
            }
            R.id.action_stock -> {
                val action = ChatFragmentDirections.actionChatFragmentToStockFragment(args.groupId)
                findNavController().navigate(action)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun fetchCurrentUserName() {
        val user = auth.currentUser
        if (user != null) {
            db.collection("users").document(user.uid).get()
                .addOnSuccessListener { document ->
                    if (isAdded && document != null) {
                        currentUserName = document.getString("name")
                        binding.sendButton.isEnabled = currentUserName != null
                    }
                }
                .addOnFailureListener {
                    if (isAdded) {
                        Toast.makeText(context, "ユーザー情報の取得に失敗しました", Toast.LENGTH_SHORT).show()
                        binding.sendButton.isEnabled = false
                    }
                }
        }
    }

    private fun loadMessages() {
        db.collection("groups").document(args.groupId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w("ChatFragment", "Listen failed.", e)
                    return@addSnapshotListener
                }
                if (isAdded) {
                    val messages = snapshots?.documents?.mapNotNull {
                        val message = it.toObject(Message::class.java)
                        message?.copy(id = it.id)
                    } ?: emptyList()

                    adapter.submitList(messages) {
                        binding.messageRecyclerView.scrollToPosition(messages.size - 1)
                    }
                }
            }
    }

    private fun sendMessage() {
        val text = binding.messageEditText.text.toString().trim()
        val user = auth.currentUser
        
        if (text.isEmpty() || user == null || currentUserName == null) {
            Toast.makeText(context, "メッセージを送信できません", Toast.LENGTH_SHORT).show()
            return
        }

        val message = Message(
            text = text,
            senderId = user.uid,
            senderName = currentUserName!!
        )

        db.collection("groups").document(args.groupId)
            .collection("messages")
            .add(message)
            .addOnSuccessListener {
                if (isAdded) {
                    binding.messageEditText.text.clear()
                }
            }
            .addOnFailureListener { e ->
                if (isAdded) {
                    Log.w("ChatFragment", "Error adding document", e)
                    Toast.makeText(context, "送信に失敗しました", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun onReactionClick(message: Message) {
        db.collection("groups").document(args.groupId)
            .collection("messages").document(message.id)
            .update("reactions", FieldValue.increment(1))
    }

    private fun fetchGroupDetails() {
        db.collection("groups").document(args.groupId).get()
            .addOnSuccessListener { document ->
                if (document != null && isAdded) {
                    group = document.toObject(Group::class.java)?.copy(id = document.id)
                }
            }
    }

    private fun showEditGroupDialog() {
        val currentGroup = group ?: return
        val dialogBinding = DialogEditGroupBinding.inflate(layoutInflater)
        dialogBinding.groupNameEditText.setText(currentGroup.name)

        if (auth.currentUser?.uid == currentGroup.owner) {
            dialogBinding.deleteGroupButton.visibility = View.VISIBLE
        }

        val editDialog = AlertDialog.Builder(requireContext())
            .setTitle("グループを編集")
            .setView(dialogBinding.root)
            .setPositiveButton("保存") { _, _ ->
                val newName = dialogBinding.groupNameEditText.text.toString()
                if (newName.isNotEmpty()) {
                    updateGroupName(newName)
                }
            }
            .setNegativeButton("キャンセル", null)
            .create()

        dialogBinding.deleteGroupButton.setOnClickListener {
            editDialog.dismiss()
            showDeleteConfirmationDialog()
        }

        editDialog.show()
    }

    private fun updateGroupName(newName: String) {
        db.collection("groups").document(args.groupId)
            .update("name", newName)
            .addOnSuccessListener {
                if (isAdded) {
                    Toast.makeText(context, "グループ名を更新しました", Toast.LENGTH_SHORT).show()
                    (activity as? AppCompatActivity)?.supportActionBar?.title = newName
                    group = group?.copy(name = newName)
                }
            }
    }

    private fun showDeleteConfirmationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("グループを削除")
            .setMessage("本当にこのグループを削除しますか？メッセージや食材ストッカーもすべて削除され、元に戻すことはできません。")
            .setPositiveButton("削除") { _, _ ->
                deleteGroup()
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    private fun deleteGroup() {
        db.collection("groups").document(args.groupId)
            .delete()
            .addOnSuccessListener {
                if (isAdded) {
                    Toast.makeText(requireContext(), "グループを削除しました", Toast.LENGTH_SHORT).show()
                    findNavController().navigate(R.id.action_chatFragment_to_groupListFragment)
                }
            }
            .addOnFailureListener {
                if (isAdded) {
                    Toast.makeText(requireContext(), "グループの削除に失敗しました", Toast.LENGTH_SHORT).show()
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}