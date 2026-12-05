package com.example.usergrocerymart.fragments

import android.os.Build
import android.os.Bundle
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.usergrocerymart.CartListener
import com.example.usergrocerymart.Constants
import com.example.usergrocerymart.R
import com.example.usergrocerymart.adapters.AdapterBestseller
import com.example.usergrocerymart.adapters.AdapterProduct
import com.example.usergrocerymart.adapters.Adaptercat
import com.example.usergrocerymart.databinding.BsSeeAllBinding
import com.example.usergrocerymart.databinding.FragmentHomeBinding
import com.example.usergrocerymart.databinding.ItemViewprodBinding
import com.example.usergrocerymart.models.BestSeller
import com.example.usergrocerymart.models.Category
import com.example.usergrocerymart.models.Product
import com.example.usergrocerymart.roomdb.CartProducts
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.viewmodels.UserViewModel
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch
import kotlin.random.Random
import java.lang.ClassCastException


class HomeFragment : Fragment() {
    private lateinit var binding: FragmentHomeBinding
    private val viewModel : UserViewModel by viewModels()
    private lateinit var adapterBestseller: AdapterBestseller
    private lateinit var adapterHomeProducts: AdapterProduct
    private lateinit var allProductsAdapter: AdapterProduct
    private var latestProducts: List<Product> = emptyList()
    private var cartQuantities: Map<String, Int> = emptyMap()
    private var cartListener: CartListener? = null
    private val carouselHandler = Handler(Looper.getMainLooper())
    private val carouselRunnable = object : Runnable {
        override fun run() {
            val next = (binding.toppics.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager)
                ?.findFirstVisibleItemPosition()?.plus(1) ?: 0
            binding.toppics.smoothScrollToPosition(next)
            carouselHandler.postDelayed(this, 2500L)
        }
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding=FragmentHomeBinding.inflate(layoutInflater)
        setstatusbarcolor()
        navtosearch()
        onProfileBtnClicked()
        setallcategory()
        observeCartQuantities()
        fetchAndShowHomeProducts()

        return binding.root
    }

    private fun onProfileBtnClicked() {
        binding.userimg.setOnClickListener {
            findNavController().navigate(R.id.action_HomeFragment_to_profileFragment)
        }
    }
//    private fun fetchBestSeller() {
////        binding.shimmerViewContainer.visibility=View.VISIBLE
//        lifecycleScope.launch {
//            viewModel.fetchProductType().collect{
//                adapterBestseller=AdapterBestseller(::seeAllBtnClicked)
//                binding.toppics.adapter=adapterBestseller
//                adapterBestseller.differ.submitList(it)
////                binding.shimmerViewContainer.visibility=View.GONE
//            }
//
//        }
//    }


    private fun fetchAndShowHomeProducts() {
        lifecycleScope.launch {
            viewModel.fetchallprod().collect { products ->
                if (products.isEmpty()) return@collect
                latestProducts = products
                if (!::adapterHomeProducts.isInitialized) {
                    adapterHomeProducts = createProductAdapter()
                    binding.toppics.adapter = adapterHomeProducts
                    binding.toppics.itemAnimator = null
                    carouselHandler.removeCallbacks(carouselRunnable)
                    carouselHandler.postDelayed(carouselRunnable, 2500L)
                }
                submitHomeProducts()
            }
        }
    }

    private fun observeCartQuantities() {
        viewModel.getall().observe(viewLifecycleOwner) { cartList ->
            cartQuantities = cartList.associate { it.Prod_id to (it.Prodcount ?: 0) }
            submitHomeProducts()
        }
    }

    private fun submitHomeProducts() {
        if (latestProducts.isEmpty() || !::adapterHomeProducts.isInitialized) return
        val merged = latestProducts.shuffled(Random(7)).map { product ->
            product.copy(itemcount = cartQuantities[product.prod_id] ?: 0)
        }
        adapterHomeProducts.differ.submitList((merged + merged).take((merged.size * 2).coerceAtLeast(6)))
        if (!::allProductsAdapter.isInitialized) {
            allProductsAdapter = createProductAdapter()
            binding.allProducts.adapter = allProductsAdapter
            binding.allProducts.itemAnimator = null
        }
        allProductsAdapter.differ.submitList(buildList {
            repeat(5) { addAll(merged) }
        })
    }

    private fun createProductAdapter() = AdapterProduct(
        onaddbtnclick = ::onAddButtonClick,
        onincrementbtnclick = ::onIncrementButtonClicked,
        ondecreamentbtnclick = ::onDecrementButtonClicked
    )

    private fun onAddButtonClick(product: Product, productBinding: ItemViewprodBinding) {
        val stock = product.Prodstock ?: 0
        if (stock <= 0) {
            mesg.showtoast(requireContext(), "Out Of Stock")
            return
        }
        val count = (productBinding.prodcnt.text.toString().toIntOrNull() ?: 0) + 1
        product.itemcount = count
        productBinding.prodcnt.text = count.toString()
        productBinding.tvedit.visibility = View.GONE
        productBinding.llprodcnt.visibility = View.VISIBLE
        saveProductInRoom(product)
    }

    private fun onIncrementButtonClicked(product: Product, productBinding: ItemViewprodBinding) {
        val count = (productBinding.prodcnt.text.toString().toIntOrNull() ?: 0) + 1
        if (count > (product.Prodstock ?: 0)) {
            mesg.showtoast(requireContext(), "Out Of Stock")
            return
        }
        product.itemcount = count
        productBinding.prodcnt.text = count.toString()
        saveProductInRoom(product)
    }

    private fun onDecrementButtonClicked(product: Product, productBinding: ItemViewprodBinding) {
        val count = (productBinding.prodcnt.text.toString().toIntOrNull() ?: 0) - 1
        product.itemcount = count.coerceAtLeast(0)
        if (count > 0) {
            productBinding.prodcnt.text = count.toString()
            saveProductInRoom(product)
        } else {
            productBinding.tvedit.visibility = View.VISIBLE
            productBinding.llprodcnt.visibility = View.GONE
            productBinding.prodcnt.text = "0"
            viewLifecycleOwner.lifecycleScope.launch {
                viewModel.deletecartprod(product.prod_id.orEmpty())
            }
        }
    }

    private fun saveProductInRoom(product: Product) {
        val id = product.prod_id ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.insertcartprod(
                CartProducts(
                    Prod_id = id,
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
            )
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is CartListener) cartListener = context
        else throw ClassCastException("Please Implement Cart Listener")
    }

    override fun onDestroyView() {
        carouselHandler.removeCallbacks(carouselRunnable)
        super.onDestroyView()
    }

    private fun navtosearch() {
        binding.searchCV.setOnClickListener{
            findNavController().navigate(R.id.action_HomeFragment_to_searchFragment)
        }
    }

    private fun setallcategory() {
        val prodlist=ArrayList<Category>()
        for(i in 0  until Constants.allprodcaticon.size)
        {
            prodlist.add(Category(Constants.allprodcat[i], Constants.allprodcaticon[i]))
        }
        binding.categories.adapter=Adaptercat(prodlist , ::oncategoryiconclicked)
    }

   fun oncategoryiconclicked(category: Category) {
        val bundle = Bundle()
        bundle.putString("category", category.title)
        findNavController().navigate(R.id.action_HomeFragment_to_categoryFragment, bundle)
    }
//
//    fun seeAllBtnClicked(productType: BestSeller){
//        val bsSeeAllBinding= BsSeeAllBinding.inflate(LayoutInflater.from(requireContext()))
//        val bs= BottomSheetDialog(requireContext())
//        bs.setContentView(bsSeeAllBinding.root)
//
//        adapterBestseller= AdapterProduct(::onAddButtonClick,::onIncrementButtonClicked,::onDecrementButtonClicked)
//        bsSeeAllBinding.rvProducts.adapter=adapterBestseller
//        adapterBestseller.differ.submitList(productType.products)
//
//        bs.show()
//    }

//    private fun onIncrementButtonClicked(
//        product: Product,
//        productsBinding: ItemViewProductsBinding
//    ) {
//        var itemCountIncrement = productsBinding.tvProductCount.text.toString().toInt()
//        itemCountIncrement++
//
//        if (product.productStock!! + 1 > itemCountIncrement) {
//            productsBinding.tvProductCount.text = itemCountIncrement.toString()
//
//            cartListener?.showCartLayout(1)
//
//            product.itemCount = itemCountIncrement
//
//            lifecycleScope.launch {
//                ///saving item in shared pref
//                cartListener?.savingCartItemCount(1)
//                //saving item in room db
//                savedProductInRoomDb(product)
//                viewModel.updateItemCount(product, itemCountIncrement)
//
//
//            }
//        } else {
//            mesg.showToast(requireContext(), "Can't add more item of this")
//        }
//
//
//    }
//
//    private fun onDecrementButtonClicked(
//        product: Product,
//        productsBinding: ItemViewProductsBinding
//    ) {
//        var itemCountDecrement = productsBinding.tvProductCount.text.toString().toInt()
//
//        itemCountDecrement--
//
//        product.itemCount = itemCountDecrement
//
//        lifecycleScope.launch {
//            ///saving item in shared pref
//            cartListener?.savingCartItemCount(-1)
//            //saving item in room db
//            savepro(product)
//            viewModel.updateItemCount(product, itemCountDecrement)
//
//
//        }
//        if (itemCountDecrement > 0) {
//
//            productsBinding.tvProductCount.text = itemCountDecrement.toString()
//
//        } else {
//            lifecycleScope.launch {
//                viewModel.deleteCartProduct(product.productRandomId!!)
//            }
//            productsBinding.tvAdd.visibility = View.VISIBLE
//            productsBinding.llProductCount.visibility = View.GONE
//            productsBinding.tvProductCount.text = "0"
//        }
//        cartListener?.showCartLayout(-1)
//
//
//    }
//    private fun onAddButtonClick(product: Product, productsBinding: ItemViewprodBinding) {
//        productsBinding.lladdbtn.visibility = View.GONE
//        productsBinding.llprodcnt.visibility = View.VISIBLE
//
//        var itemCount = productsBinding.prodcnt.text.toString().toInt()
//        itemCount++
//        productsBinding.prodcnt.text = itemCount.toString()
//
//        cartListener?.showCartLayout(1)
//
//        product.itemCount = itemCount
//
//        lifecycleScope.launch {
//            ///saving item in shared pref
//            cartListener?.savingCartItemCount(1)
//            //saving item in room db
//            savedProductInRoomDb(product)
//            viewModel.updateItemCount(product, itemCount)
//
//        }
//
//
//    }

    private fun setstatusbarcolor(){
        activity?.window?.apply{
            val statusbarcolor= ContextCompat.getColor(requireContext(), R.color.teal)
            statusBarColor=statusbarcolor
            if(Build.VERSION.SDK_INT>= Build.VERSION_CODES.M){
                decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }
    }

}