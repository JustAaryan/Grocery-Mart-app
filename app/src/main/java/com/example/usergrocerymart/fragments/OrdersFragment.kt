package com.example.usergrocerymart.fragments

import android.os.Build
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.usergrocerymart.R
import com.example.usergrocerymart.adapters.AdapterOrders
import com.example.usergrocerymart.databinding.FragmentOrdersBinding
import com.example.usergrocerymart.models.OrderItems
import com.example.usergrocerymart.viewmodels.UserViewModel
import kotlinx.coroutines.launch


class OrdersFragment : Fragment() {

    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!
    private val viewmodel: UserViewModel by viewModels()
    private lateinit var adapterOrder: AdapterOrders

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrdersBinding.inflate(inflater, container, false)
        adapterOrder = AdapterOrders(requireContext(), ::onOrderItemViewClicked)
        binding.rvOrders.adapter = adapterOrder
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
}