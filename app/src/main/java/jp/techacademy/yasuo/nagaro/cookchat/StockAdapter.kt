package jp.techacademy.yasuo.nagaro.cookchat

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import jp.techacademy.yasuo.nagaro.cookchat.databinding.ItemStockBinding
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class StockAdapter(
    private val onDeleteClick: (Stock) -> Unit
) : ListAdapter<Stock, StockAdapter.StockViewHolder>(StockDiffCallback()) {

    class StockViewHolder(val binding: ItemStockBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StockViewHolder {
        val binding = ItemStockBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return StockViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StockViewHolder, position: Int) {
        val stock = getItem(position)
        holder.binding.stockNameTextView.text = stock.name
        holder.binding.quantityTextView.text = "数量: ${stock.quantity} ${stock.unit}"
        holder.binding.expiryDateTextView.text =
            stock.expiryDate?.let { "賞味期限: " + SimpleDateFormat("yyyy/MM/dd", Locale.JAPAN).format(it) } ?: "賞味期限: なし"

        // Highlight if expiry date is within 3 days
        val cardColor = stock.expiryDate?.let {
            val diff = it.time - Calendar.getInstance().timeInMillis
            if (TimeUnit.MILLISECONDS.toDays(diff) <= 3) {
                Color.parseColor("#FFEBEE") // Light Red
            } else {
                Color.WHITE
            }
        } ?: Color.WHITE
        holder.binding.stockCardView.setCardBackgroundColor(cardColor)

        holder.binding.deleteStockButton.setOnClickListener {
            onDeleteClick(stock)
        }
    }
}

class StockDiffCallback : DiffUtil.ItemCallback<Stock>() {
    override fun areItemsTheSame(oldItem: Stock, newItem: Stock): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Stock, newItem: Stock): Boolean {
        return oldItem == newItem
    }
}
