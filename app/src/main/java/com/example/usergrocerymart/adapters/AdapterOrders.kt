package com.example.usergrocerymart.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.usergrocerymart.R
import com.example.usergrocerymart.databinding.ItemViewOrdersBinding
import com.example.usergrocerymart.models.OrderItems
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdapterOrders(
    val context: Context,
    val onOrderItemViewClicked: (OrderItems) -> Unit,
    val isEditMode: () -> Boolean = { false },
    val onEditOrder: (OrderItems) -> Unit = {},
    val onDeleteOrder: (OrderItems) -> Unit = {}
) : RecyclerView.Adapter<AdapterOrders.OrdersViewHolder>() {
    class OrdersViewHolder(val binding: ItemViewOrdersBinding) : RecyclerView.ViewHolder(binding.root)

    val diffUtil = object : DiffUtil.ItemCallback<OrderItems>() {
        override fun areItemsTheSame(oldItem: OrderItems, newItem: OrderItems): Boolean {
            return oldItem.orderId == newItem.orderId
        }

        override fun areContentsTheSame(oldItem: OrderItems, newItem: OrderItems): Boolean {
            return oldItem == newItem
        }
    }

    val differ = AsyncListDiffer(this, diffUtil)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrdersViewHolder {
        return OrdersViewHolder(
            ItemViewOrdersBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun getItemCount(): Int {
        return differ.currentList.size
    }

    override fun onBindViewHolder(holder: OrdersViewHolder, position: Int) {
        val order = differ.currentList[position]
        holder.binding.apply {
            tvOrderTitle.text = order.itemTitle.orEmpty()
            tvOrderDate.text = formatDate(order.itemDate)
            tvOrderAmount.text = "Rs ${order.itemPrice ?: 0}"
            when (order.itemStatus) {
                0 -> {
                    tvOrderStatus.text = "Ordered"
                    tvOrderStatus.backgroundTintList =
                        ContextCompat.getColorStateList(context, R.color.red)
                }

                1 -> {
                    tvOrderStatus.text = "Received"
                    tvOrderStatus.backgroundTintList =
                        ContextCompat.getColorStateList(context, R.color.blue)
                }

                2 -> {
                    tvOrderStatus.text = "Dispatched"
                    tvOrderStatus.backgroundTintList =
                        ContextCompat.getColorStateList(context, R.color.orange)
                }

                3 -> {
                    tvOrderStatus.text = "Delivered"
                    tvOrderStatus.backgroundTintList =
                        ContextCompat.getColorStateList(context, R.color.teal)
                }
            }
        }
        val editMode = isEditMode()
        holder.binding.orderActions.visibility = if (editMode) android.view.View.VISIBLE else android.view.View.GONE
        holder.binding.btnEditOrder.visibility = if (order.itemStatus == 0) android.view.View.VISIBLE else android.view.View.GONE
        holder.binding.btnEditOrder.setOnClickListener { onEditOrder(order) }
        holder.binding.btnDeleteOrder.setOnClickListener { onDeleteOrder(order) }
        holder.itemView.setOnClickListener {
            if (!editMode) onOrderItemViewClicked(order)
        }
    }

    private fun formatDate(rawDate: String?): String {
        val millis = rawDate?.toLongOrNull() ?: return rawDate.orEmpty()
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }
}