package com.example.usergrocerymart.fragments

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.usergrocerymart.CartListener
import com.example.usergrocerymart.R
import com.example.usergrocerymart.adapters.AdapterProduct
import com.example.usergrocerymart.databinding.FragmentSearchBinding
import com.example.usergrocerymart.databinding.ItemViewprodBinding
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.models.Product
import com.example.usergrocerymart.roomdb.CartProducts
import com.example.usergrocerymart.viewmodels.UserViewModel
import kotlinx.coroutines.launch
import java.lang.ClassCastException


class SearchFragment : Fragment() {
    val viewModel: UserViewModel by viewModels()
    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapterProduct: AdapterProduct
    private var cartListener: CartListener? = null
    private var latestProducts: List<Product> = emptyList()
    private var cartQuantities: Map<String, Int> = emptyMap()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        setupRecyclerView()
        observeCartQuantities()
        getallrpoducts()
        searchproducts()
        backtohome()
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupRecyclerView() {
        adapterProduct = AdapterProduct(
            ::onaddbtnclick,
            ::onincrementbtnclick,
            ::ondecreamentbtnclick
        )
        adapterProduct.onFilterResult = { count ->
            _binding?.let { b ->
                if (count == 0) {
                    b.rvproducts.visibility = View.GONE
                    b.tvtext.visibility = View.VISIBLE
                    b.tvtext.text = if (latestProducts.isEmpty()) {
                        "No Products Are Added Yet"
                    } else {
                        "No matching products found"
                    }
                } else {
                    b.rvproducts.visibility = View.VISIBLE
                    b.tvtext.visibility = View.GONE
                }
            }
        }
        binding.rvproducts.adapter = adapterProduct
    }

    private fun observeCartQuantities() {
        viewModel.getall().observe(viewLifecycleOwner) { cartList ->
            cartQuantities = cartList.associate { it.Prod_id to (it.Prodcount ?: 0) }
            syncProductsAndFilter()
        }
    }

    private fun syncProductsAndFilter() {
        val merged = latestProducts.map { prod ->
            prod.copy(itemcount = cartQuantities[prod.prod_id] ?: 0)
        }
        adapterProduct.originallist = ArrayList(merged)
        val query = binding.searchEt.text?.toString()?.trim().orEmpty()
        if (query.isNotEmpty()) {
            adapterProduct.filter.filter(query)
        } else {
            adapterProduct.differ.submitList(merged)
            binding.rvproducts.visibility = if (merged.isEmpty()) View.GONE else View.VISIBLE
            binding.tvtext.visibility = if (merged.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun searchproducts() {
        binding.searchEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim().orEmpty()
                adapterProduct.filter.filter(query)
            }

            override fun afterTextChanged(p0: Editable?) {}
        })
    }

    private fun backtohome() {
        binding.backBtn.setOnClickListener {
            findNavController().navigate(R.id.action_searchFragment_to_HomeFragment)
        }
    }

    private fun getallrpoducts() {
        binding.shimmerViewContainer.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.fetchallprod().collect { products ->
                latestProducts = products
                syncProductsAndFilter()
                binding.shimmerViewContainer.visibility = View.GONE
            }
        }
    }

    private fun onincrementbtnclick(product: Product, productBinding: ItemViewprodBinding) {
        val stock = product.Prodstock ?: 0
        var itemcntinc = productBinding.prodcnt.text.toString().toIntOrNull() ?: 0
        itemcntinc++
        if (itemcntinc <= stock) {
            productBinding.prodcnt.text = itemcntinc.toString()
            product.itemcount = itemcntinc
            saveprodinroomdb(product)
        } else {
            mesg.showtoast(requireContext(), "Out Of Stock")
        }
    }

    private fun ondecreamentbtnclick(product: Product, productBinding: ItemViewprodBinding) {
        var itemcntdec = productBinding.prodcnt.text.toString().toIntOrNull() ?: 0
        itemcntdec--
        product.itemcount = maxOf(0, itemcntdec)
        if (itemcntdec > 0) {
            productBinding.prodcnt.text = itemcntdec.toString()
            saveprodinroomdb(product)
        } else {
            val prodId = product.prod_id ?: return
            viewLifecycleOwner.lifecycleScope.launch {
                viewModel.deletecartprod(prodId)
            }
            productBinding.tvedit.visibility = View.VISIBLE
            productBinding.llprodcnt.visibility = View.GONE
            productBinding.prodcnt.text = "0"
        }
    }

    private fun onaddbtnclick(product: Product, productBinding: ItemViewprodBinding) {
        val stock = product.Prodstock ?: 0
        if (stock <= 0) {
            mesg.showtoast(requireContext(), "Out Of Stock")
            return
        }
        productBinding.tvedit.visibility = View.GONE
        productBinding.llprodcnt.visibility = View.VISIBLE
        var itemcnt = productBinding.prodcnt.text.toString().toIntOrNull() ?: 0
        itemcnt++
        productBinding.prodcnt.text = itemcnt.toString()
        product.itemcount = itemcnt
        saveprodinroomdb(product)
    }

    private fun saveprodinroomdb(product: Product) {
        val prodId = product.prod_id ?: return
        val cartproduct = CartProducts(
            Prod_id = prodId,
            Prodtitle = product.Prodtitle,
            Prodcat = product.Prodcat,
            Prodcount = product.itemcount,
            Prod_img = product.Prodimageuris?.firstOrNull().orEmpty(),
            Prodqty = "${product.Prodqty ?: ""}${product.Produnit.orEmpty()}",
            Prodstock = product.Prodstock,
            Prodprice = "Rs${product.Prodprice ?: 0}",
            admin_uid = product.admin_uid,
            Prodtype = product.Prodtype
        )
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.insertcartprod(cartproduct)
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is CartListener) {
            cartListener = context
        } else {
            throw ClassCastException("Please Implement Cart Listener")
        }
    }
}