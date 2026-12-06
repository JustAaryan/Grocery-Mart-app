package com.example.usergrocerymart.fragments

import android.os.Build
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.usergrocerymart.R
import com.example.usergrocerymart.adapters.AdapterOrders
import com.example.usergrocerymart.databinding.AddressBookBinding
import com.example.usergrocerymart.databinding.FragmentOrdersBinding
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.models.OrderItems
import com.example.usergrocerymart.viewmodels.UserViewModel
import kotlinx.coroutines.launch


class OrdersFragment : Fragment() {

    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!
    private val viewmodel: UserViewModel by viewModels()
    private lateinit var adapterOrder: AdapterOrders
    private var editMode = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrdersBinding.inflate(inflater, container, false)
        adapterOrder = AdapterOrders(
            requireContext(),
            ::onOrderItemViewClicked,
            isEditMode = { editMode },
            onEditOrder = ::editOrderAddress,
            onDeleteOrder = ::confirmDeleteOrder
        )
        binding.rvOrders.adapter = adapterOrder
        binding.btnEditOrders.setOnClickListener {
            editMode = !editMode
            binding.btnEditOrders.text = if (editMode) "Done" else "Edit"
            adapterOrder.notifyDataSetChanged()
        }
        getAllOrders()
        setstatusbarcolor()
        onBackButtonClicked()
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun getAllOrders() {
        binding.shimmerViewContainerOrders.visibility = View.VISIBLE
        binding.tvText.visibility = View.GONE
        viewLifecycleOwner.lifecycleScope.launch {
            viewmodel.getAllOrders().collect { orderList ->
                if (orderList.isNotEmpty()) {
                    val orderedList = ArrayList<OrderItems>()
                    for (orders in orderList) {
                        val titleParts = ArrayList<String>()
                        var subtotal = 0

                        orders.orderList?.forEach { product ->
                            val price = product.Prodprice?.replace(",", "")?.replace(Regex("[^0-9.]"), "")?.toBigDecimalOrNull()?.toInt() ?: 0
                            val itemCount = product.Prodcount?.coerceAtLeast(0) ?: 0
                            subtotal += price * itemCount
                            val label = product.Prodtitle ?: product.Prodcat.orEmpty()
                            if (label.isNotBlank()) {
                                titleParts.add("${itemCount}x $label")
                            }
                        }

                        val totalPrice = orders.grandTotal ?: if (subtotal in 1 until 150) subtotal + 80 else subtotal

                        val orderedItems = OrderItems(
                            orderId = orders.orderid,
                            itemDate = orders.orderdate,
                            itemStatus = orders.orderstatus,
                            itemTitle = titleParts.joinToString(", ").ifBlank { "Order #${orders.orderid.orEmpty()}" },
                            itemPrice = totalPrice,
                            userAddress = orders.userAddress
                        )
                        orderedList.add(orderedItems)
                    }

                    adapterOrder.differ.submitList(orderedList)
                    binding.shimmerViewContainerOrders.visibility = View.GONE
                    binding.tvText.visibility = View.GONE
                } else {
                    adapterOrder.differ.submitList(emptyList())
                    binding.shimmerViewContainerOrders.visibility = View.GONE
                    binding.tvText.visibility = View.VISIBLE
                }
            }
        }
    }

    fun onOrderItemViewClicked(orderItems: OrderItems) {
        val bundle = Bundle()
        bundle.putInt("status", orderItems.itemStatus ?: 0)
        bundle.putString("orderId", orderItems.orderId)
        bundle.putString("userAddress", orderItems.userAddress)

        findNavController().navigate(R.id.action_ordersFragment_to_orderDetailFragment, bundle)
    }

    private fun onBackButtonClicked() {
        binding.tbSearchFragment.setNavigationOnClickListener {
            findNavController().navigate(R.id.action_ordersFragment_to_profileFragment)
        }
    }

    private fun setstatusbarcolor() {
        activity?.window?.apply {
            val statusbarcolor = ContextCompat.getColor(requireContext(), R.color.teal)
            statusBarColor = statusbarcolor
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }
    }

    private fun editOrderAddress(orderItems: OrderItems) {
        if (orderItems.itemStatus != 0) {
            mesg.showtoast(requireContext(), "Only pending orders can have their address edited")
            return
        }
        val addressLayoutBinding = AddressBookBinding.inflate(LayoutInflater.from(requireContext()))
        addressLayoutBinding.etAddress.setText(orderItems.userAddress.orEmpty())
        addressLayoutBinding.tilAddress.isEnabled = true
        addressLayoutBinding.etAddress.isEnabled = true

        val alertDialog = AlertDialog.Builder(requireContext())
            .setView(addressLayoutBinding.root)
            .create()
        alertDialog.show()

        addressLayoutBinding.btnEdit.setOnClickListener {
            addressLayoutBinding.tilAddress.isEnabled = true
            addressLayoutBinding.etAddress.isEnabled = true
            addressLayoutBinding.etAddress.requestFocus()
        }
        addressLayoutBinding.btnSave.setOnClickListener {
            val updatedAddress = addressLayoutBinding.etAddress.text?.toString()?.trim().orEmpty()
            if (updatedAddress.isBlank()) {
                mesg.showtoast(requireContext(), "Please enter a valid address")
                return@setOnClickListener
            }
            viewmodel.updateOrderAddress(orderItems.orderId.orEmpty(), updatedAddress) { saved ->
                if (saved) {
                    alertDialog.dismiss()
                    mesg.showtoast(requireContext(), "Order address updated")
                } else {
                    mesg.showtoast(requireContext(), "Failed to update order address")
                }
            }
        }
    }

    private fun confirmDeleteOrder(orderItems: OrderItems) {
        if (orderItems.itemStatus != 0) {
            mesg.showtoast(requireContext(), "Only pending orders can be cancelled")
            return
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Cancel Order")
            .setMessage("Are you sure you want to cancel this order?")
            .setPositiveButton("Yes") { dialog, _ ->
                dialog.dismiss()
                viewmodel.deleteCustomerOrder(orderItems.orderId.orEmpty()) { success ->
                    if (success) {
                        mesg.showtoast(requireContext(), "Order cancelled")
                    } else {
                        mesg.showtoast(requireContext(), "Failed to cancel order")
                    }
                }
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
}