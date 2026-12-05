package com.example.usergrocerymart.fragments

import android.content.res.ColorStateList
import android.graphics.Color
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
import com.example.usergrocerymart.adapters.AdapterCartproducts
import com.example.usergrocerymart.databinding.FragmentOrderDetailBinding
import com.example.usergrocerymart.viewmodels.UserViewModel
import kotlinx.coroutines.launch

class OrderDetailFragment : Fragment() {

    private var _binding: FragmentOrderDetailBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapterCartProducts: AdapterCartproducts
    private val viewmodel: UserViewModel by viewModels()
    private var status = 0
    private var orderId = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrderDetailBinding.inflate(inflater, container, false)
        adapterCartProducts = AdapterCartproducts()
        binding.rvProductItems.adapter = adapterCartProducts

        getValues()
        settingStatus()
        onBackButtonClicked()
        setstatusbarcolor()
        observeOrderLive()
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun observeOrderLive() {
        if (orderId.isBlank()) return
        viewLifecycleOwner.lifecycleScope.launch {
            viewmodel.getOrderById(orderId).collect { order ->
                if (order != null) {
                    status = order.orderstatus ?: status
                    settingStatus()
                    adapterCartProducts.differ.submitList(order.orderList.orEmpty())
                    val total = order.grandTotal ?: order.orderList.orEmpty().sumOf { item ->
                        val price = item.Prodprice?.replace(",", "")?.replace(Regex("[^0-9.]"), "")?.toBigDecimalOrNull()?.toInt() ?: 0
                        price * (item.Prodcount?.coerceAtLeast(0) ?: 0)
                    }
                    binding.tvOrderGrandTotal.text = "Grand Total: Rs $total"
                }
            }
        }
    }

    private fun settingStatus() {
        val defaultGray = ColorStateList.valueOf(Color.parseColor("#6b6464"))
        listOf(binding.iv1, binding.iv2, binding.iv3, binding.iv4, binding.view1, binding.view2, binding.view3)
            .forEach { it.backgroundTintList = defaultGray }

        val statusToViews = mapOf(
            0 to listOf(binding.iv1),
            1 to listOf(binding.iv1, binding.iv2, binding.view1),
            2 to listOf(binding.iv1, binding.iv2, binding.view1, binding.iv3, binding.view2),
            3 to listOf(
                binding.iv1,
                binding.iv2,
                binding.view1,
                binding.iv3,
                binding.view2,
                binding.iv4,
                binding.view3
            )
        )

        val viewsToTint = statusToViews.getOrDefault(status, emptyList())
        val activeTint = ContextCompat.getColorStateList(requireContext(), R.color.blue)
        for (view in viewsToTint) {
            view.backgroundTintList = activeTint
        }
    }

    private fun getValues() {
        status = arguments?.getInt("status", 0) ?: 0
        orderId = arguments?.getString("orderId").orEmpty()
    }

    private fun onBackButtonClicked() {
        binding.tbOrderDetailFragment.setNavigationOnClickListener {
            findNavController().navigate(R.id.action_orderDetailFragment_to_ordersFragment)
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