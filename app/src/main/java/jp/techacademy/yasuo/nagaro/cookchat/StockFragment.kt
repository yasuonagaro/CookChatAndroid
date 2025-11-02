package jp.techacademy.yasuo.nagaro.cookchat

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import jp.techacademy.yasuo.nagaro.cookchat.databinding.DialogAddStockBinding
import jp.techacademy.yasuo.nagaro.cookchat.databinding.FragmentStockBinding
import java.text.SimpleDateFormat
import java.util.*

class StockFragment : Fragment() {

    private var _binding: FragmentStockBinding? = null
    private val binding get() = _binding!!

    private val args: StockFragmentArgs by navArgs()
    private val db = Firebase.firestore
    private var selectedDate: Calendar = Calendar.getInstance()
    private lateinit var adapter: StockAdapter
    private var stockListener: ListenerRegistration? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStockBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = StockAdapter { stock ->
            showDeleteStockDialog(stock)
        }
        binding.stockRecyclerView.layoutManager = LinearLayoutManager(context)
        binding.stockRecyclerView.adapter = adapter

        binding.fab.setOnClickListener {
            showAddStockDialog()
        }
    }

    override fun onStart() {
        super.onStart()
        startListeningForStockUpdates()
    }

    override fun onStop() {
        super.onStop()
        stockListener?.remove()
    }

    private fun startListeningForStockUpdates() {
        stockListener?.remove()
        stockListener = db.collection("groups").document(args.groupId)
            .collection("stock")
            .orderBy("expiryDate", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null || !isAdded) {
                    Log.w("StockFragment", "Listen failed.", e)
                    return@addSnapshotListener
                }
                val stocks = snapshots?.documents?.mapNotNull {
                    val stock = it.toObject(Stock::class.java)
                    stock?.copy(id = it.id)
                } ?: emptyList()
                adapter.submitList(stocks)
            }
    }

    private fun showAddStockDialog() {
        val dialogBinding = DialogAddStockBinding.inflate(layoutInflater)
        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.JAPAN)

        // Setup Spinner
        val units = listOf("個", "本", "g", "ml")
        val unitAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, units)
        dialogBinding.unitSpinner.adapter = unitAdapter

        dialogBinding.expiryDateEditText.setOnClickListener {
            val datePickerDialog = DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    selectedDate.set(year, month, dayOfMonth)
                    dialogBinding.expiryDateEditText.setText(dateFormat.format(selectedDate.time))
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
            )
            datePickerDialog.show()
        }

        AlertDialog.Builder(requireContext())
            .setTitle("食材を追加")
            .setView(dialogBinding.root)
            .setPositiveButton("追加") { _, _ ->
                val name = dialogBinding.stockNameEditText.text.toString()
                val quantity = dialogBinding.quantityEditText.text.toString()
                val unit = dialogBinding.unitSpinner.selectedItem.toString()

                if (name.isNotEmpty() && quantity.isNotEmpty()) {
                    addStock(name, quantity, unit, if (dialogBinding.expiryDateEditText.text.isNotEmpty()) selectedDate.time else null)
                } else {
                    Toast.makeText(context, "食材名と数量は必須です", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    private fun addStock(name: String, quantity: String, unit: String, expiryDate: Date?) {
        val stock = Stock(name = name, quantity = quantity, unit = unit, expiryDate = expiryDate)
        db.collection("groups").document(args.groupId)
            .collection("stock")
            .add(stock)
            .addOnSuccessListener {
                if (isAdded) Toast.makeText(context, "食材を追加しました", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showDeleteStockDialog(stock: Stock) {
        AlertDialog.Builder(requireContext())
            .setTitle("食材を削除")
            .setMessage("${stock.name} を削除しますか？")
            .setPositiveButton("削除") { _, _ ->
                deleteStock(stock)
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    private fun deleteStock(stock: Stock) {
        db.collection("groups").document(args.groupId)
            .collection("stock").document(stock.id)
            .delete()
            .addOnSuccessListener {
                if (isAdded) Toast.makeText(context, "${stock.name} を削除しました", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}