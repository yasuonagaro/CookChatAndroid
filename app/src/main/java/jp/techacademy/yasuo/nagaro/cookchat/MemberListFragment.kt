package jp.techacademy.yasuo.nagaro.cookchat

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import jp.techacademy.yasuo.nagaro.cookchat.databinding.FragmentMemberListBinding

class MemberListFragment : Fragment() {

    private var _binding: FragmentMemberListBinding? = null
    private val binding get() = _binding!!

    private val args: MemberListFragmentArgs by navArgs()
    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private lateinit var adapter: MemberAdapter
    private var groupListener: ListenerRegistration? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMemberListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = MemberAdapter(auth.currentUser?.uid ?: "") { member ->
            showDeleteMemberDialog(member)
        }
        binding.memberRecyclerView.layoutManager = LinearLayoutManager(context)
        binding.memberRecyclerView.adapter = adapter

        binding.fab.setOnClickListener {
            showInviteDialog()
        }
    }

    override fun onStart() {
        super.onStart()
        startListeningForGroupUpdates()
    }

    override fun onStop() {
        super.onStop()
        groupListener?.remove()
    }

    private fun startListeningForGroupUpdates() {
        groupListener?.remove()
        groupListener = db.collection("groups").document(args.groupId)
            .addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null || !snapshot.exists() || !isAdded) {
                    Log.w("MemberListFragment", "Listen failed.", e)
                    return@addSnapshotListener
                }

                val ownerId = snapshot.getString("owner")
                adapter.groupOwnerId = ownerId
                binding.fab.isVisible = auth.currentUser?.uid == ownerId

                val memberUids = snapshot.get("members") as? List<String>
                if (memberUids.isNullOrEmpty()) {
                    adapter.submitList(emptyList())
                } else {
                    loadMembers(memberUids)
                }
            }
    }

    private fun loadMembers(memberUids: List<String>) {
        db.collection("users").whereIn("uid", memberUids).get()
            .addOnSuccessListener { querySnapshot ->
                if (isAdded) {
                    val members = querySnapshot.toObjects(Member::class.java)
                    adapter.submitList(members)
                }
            }
    }

    private fun showInviteDialog() {
        val editText = EditText(context)
        AlertDialog.Builder(requireContext())
            .setTitle("メンバーを招待")
            .setMessage("招待するユーザーのメールアドレスを入力してください")
            .setView(editText)
            .setPositiveButton("招待") { _, _ ->
                inviteMember(editText.text.toString())
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    private fun inviteMember(email: String) {
        if (email.isEmpty()) return
        db.collection("users").whereEqualTo("email", email).get()
            .addOnSuccessListener { querySnapshot ->
                if (!isAdded) return@addOnSuccessListener
                if (querySnapshot.isEmpty) {
                    Toast.makeText(context, "ユーザーが見つかりません", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                val userToInvite = querySnapshot.documents.first().toObject(Member::class.java)
                userToInvite?.uid?.let { uid ->
                    db.collection("groups").document(args.groupId)
                        .update("members", FieldValue.arrayUnion(uid))
                        .addOnSuccessListener {
                            if (isAdded) Toast.makeText(context, "メンバーを招待しました", Toast.LENGTH_SHORT).show()
                        }
                }
            }
    }

    private fun showDeleteMemberDialog(member: Member) {
        AlertDialog.Builder(requireContext())
            .setTitle("メンバーを削除")
            .setMessage("${member.name} をグループから削除しますか？")
            .setPositiveButton("削除") { _, _ ->
                deleteMember(member)
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    private fun deleteMember(member: Member) {
        db.collection("groups").document(args.groupId)
            .update("members", FieldValue.arrayRemove(member.uid))
            .addOnSuccessListener {
                if (isAdded) Toast.makeText(context, "${member.name} を削除しました", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}