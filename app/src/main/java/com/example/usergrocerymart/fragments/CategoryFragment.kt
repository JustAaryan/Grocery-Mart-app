package com.example.usergrocerymart.fragments

import android.content.Context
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
import com.example.usergrocerymart.CartListener
import com.example.usergrocerymart.R
import com.example.usergrocerymart.adapters.AdapterProduct
import com.example.usergrocerymart.databinding.FragmentCategoryBinding
import com.example.usergrocerymart.databinding.ItemViewprodBinding
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.models.Product
import com.example.usergrocerymart.roomdb.CartProducts
import com.example.usergrocerymart.viewmodels.UserViewModel
import kotlinx.coroutines.launch
import java.lang.ClassCastException


class CategoryFragment : Fragment() {
    private var _binding: FragmentCategoryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: UserViewModel by viewModels()
    private lateinit var adapterProduct: AdapterProduct
    private var category: String? = null
    private var cartListener: CartListener? = null
    private var latestProducts: List<Product> = emptyList()
    private var cartQuantities: Map<String, Int> = emptyMap()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCategoryBinding.inflate(inflater, container, false)
        setstatusbarcolor()
        getcategoryprod()
        settoolbartitle()
        setupRecyclerView()
        observeCartQuantities()
        onsearchmenuclicked()
        fetchcatprod()
        onbackbtnclicked()
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupRecyclerView() {
        adapterProduct = AdapterProduct(::onaddbtnclick, ::onincrementbtnclick, ::ondecreamentbtnclick)
        binding.rvProducts.adapter = adapterProduct
    }

    private fun observeCartQuantities() {
        viewModel.getall().observe(viewLifecycleOwner) { cartList ->
            cartQuantities = cartList.associate { it.Prod_id to (it.Prodcount ?: 0) }
            submitMergedProducts()
        }
    }

    private fun submitMergedProducts() {
        val merged = latestProducts.map { prod ->
            prod.copy(itemcount = cartQuantities[prod.prod_id] ?: 0)
        }
        adapterProduct.differ.submitList(merged)
    }

    private fun onbackbtnclicked() {
        binding.tbsearchfrag.setNavigationOnClickListener {
            findNavController().navigate(R.id.action_categoryFragment_to_HomeFragment)
        }
    }

    private fun onsearchmenuclicked() {
        binding.tbsearchfrag.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.searchMenu -> {
                    findNavController().navigate(R.id.action_categoryFragment_to_searchFragment)
                    true
                }
                else -> false
            }
        }
    }

    private fun fetchcatprod() {
        val cat = category
        if (cat.isNullOrBlank()) {
            binding.shimmerViewContainer.visibility = View.GONE
            binding.rvProducts.visibility = View.GONE
            binding.tvtext.visibility = View.VISIBLE
            return
        }
        binding.shimmerViewContainer.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getcatprod(cat).collect { products ->
                latestProducts = products
                if (products.isEmpty()) {
                    binding.rvProducts.visibility = View.GONE
                    binding.tvtext.visibility = View.VISIBLE
                } else {
                    binding.rvProducts.visibility = View.VISIBLE
                    binding.tvtext.visibility = View.GONE
                }
                submitMergedProducts()
                binding.shimmerViewContainer.visibility = View.GONE
            }
        }
    }

    private fun settoolbartitle() {
        binding.tbsearchfrag.title = category.orEmpty()
    }

    private fun getcategoryprod() {
        category = arguments?.getString("category")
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