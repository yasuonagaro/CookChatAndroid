package jp.techacademy.yasuo.nagaro.cookchat

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.*
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import jp.techacademy.yasuo.nagaro.cookchat.databinding.FragmentGroupListBinding

class GroupListFragment : Fragment() {

    private var _binding: FragmentGroupListBinding? = null
    private val binding get() = _binding!!

    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private lateinit var adapter: GroupAdapter
    private var groupListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGroupListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = GroupAdapter { group ->
            val action = GroupListFragmentDirections.actionGroupListFragmentToChatFragment(group.id, group.name)
            findNavController().navigate(action)
        }
        binding.groupRecyclerView.adapter = adapter
        binding.groupRecyclerView.layoutManager = LinearLayoutManager(context)

        binding.fab.setOnClickListener {
            showCreateGroupDialog()
        }
    }

    override fun onStart() {
        super.onStart()
        loadGroups()
    }

    override fun onStop() {
        super.onStop()
        groupListener?.remove()
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_group_list, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                showLogoutDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("ログアウト")
            .setMessage("ログアウトしますか？")
            .setPositiveButton("はい") { _, _ ->
                auth.signOut()
                findNavController().navigate(R.id.loginFragment)
            }
            .setNegativeButton("いいえ", null)
            .show()
    }

    private fun showCreateGroupDialog() {
        val context = this.context ?: return
        val editText = EditText(context)
        AlertDialog.Builder(context)
            .setTitle("新しいグループを作成")
            .setView(editText)
            .setPositiveButton("作成") { _, _ ->
                val groupName = editText.text.toString()
                if (groupName.isNotEmpty()) {
                    createGroup(groupName)
                }
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    private fun createGroup(groupName: String) {
        val currentUser = auth.currentUser ?: return
        val group = hashMapOf(
            "name" to groupName,
            "members" to listOf(currentUser.uid),
            "owner" to currentUser.uid
        )

        db.collection("groups")
            .add(group)
            .addOnSuccessListener {
                Toast.makeText(context, "グループを作成しました", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "グループの作成に失敗しました: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun loadGroups() {
        val currentUser = auth.currentUser ?: return
        groupListener?.remove() // Remove any existing listener

        groupListener = db.collection("groups")
            .whereArrayContains("members", currentUser.uid)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w("GroupListFragment", "Listen failed.", e)
                    return@addSnapshotListener
                }

                val groups = snapshots?.map {
                    Group(it.id, it.getString("name") ?: "", it.getString("owner") ?: "")
                } ?: emptyList()
                
                adapter.submitList(groups)
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}