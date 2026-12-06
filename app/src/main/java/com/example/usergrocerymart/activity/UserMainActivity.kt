package com.example.usergrocerymart.activity

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import com.example.usergrocerymart.CartListener
import com.example.usergrocerymart.R
import com.example.usergrocerymart.adapters.AdapterCartproducts
import com.example.usergrocerymart.databinding.ActivityUserMainBinding
import com.example.usergrocerymart.databinding.BsCartprodBinding
import com.example.usergrocerymart.location.LocationRepository
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.roomdb.CartProducts
import com.example.usergrocerymart.viewmodels.UserViewModel
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch

class UserMainActivity : AppCompatActivity(), CartListener {
    private lateinit var binding: ActivityUserMainBinding
    private val viewModel: UserViewModel by viewModels()
    private var cartProductsList: List<CartProducts> = emptyList()
    private var adapterCartproducts: AdapterCartproducts? = null
    private var cartBottomSheet: BottomSheetDialog? = null
    private var bsCartprodBinding: BsCartprodBinding? = null

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            LocationRepository.captureAndSave(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        getallcartprod()
        oncartclicked()
        onnextbtnclick()
        setupBottomNavigation()
        requestAndCaptureLocation()
        if (savedInstanceState == null) {
            handleNavigationIntent(intent)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun setupBottomNavigation() {
        val navController = (supportFragmentManager
            .findFragmentById(R.id.fragmentContainerView) as? NavHostFragment)
            ?.navController ?: return
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (item.itemId == R.id.ordersFragment) {
                startActivity(Intent(this, OrderPlaceActivity::class.java))
                return@setOnItemSelectedListener true
            }
            if (navController.currentDestination?.id != item.itemId) {
                navController.navigate(item.itemId)
            }
            true
        }
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.bottomNavigation.menu.findItem(destination.id)?.isChecked = true
            val showCart = destination.id !in setOf(R.id.profileFragment, R.id.ordersFragment)
            binding.llcart.visibility = if (showCart && cartProductsList.sumOf { it.Prodcount ?: 0 } > 0) View.VISIBLE else View.GONE
        }
    }

    private fun handleNavigationIntent(intent: Intent?) {
        if (intent?.getStringExtra("navigate_to") == "order_detail") {
            val orderId = intent.getStringExtra("orderId").orEmpty()
            val status = intent.getIntExtra("status", 0)
            if (orderId.isNotBlank()) {
                val navHostFragment = supportFragmentManager
                    .findFragmentById(R.id.fragmentContainerView) as? NavHostFragment
                val bundle = Bundle().apply {
                    putString("orderId", orderId)
                    putInt("status", status)
                }
                navHostFragment?.navController?.navigate(R.id.orderDetailFragment, bundle)
            }
        }
    }

    private fun requestAndCaptureLocation() {
        if (LocationRepository.hasForegroundPermission(this)) {
            LocationRepository.captureAndSave(this)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun onnextbtnclick() {
        binding.btnnext.setOnClickListener {
            if (cartProductsList.isEmpty()) {
                mesg.showtoast(this, "Your cart is empty")
                return@setOnClickListener
            }
            startActivity(Intent(this, OrderPlaceActivity::class.java))
        }
    }

    private fun getallcartprod() {
        viewModel.getall().observe(this) { products ->
            cartProductsList = products
            val totalCount = products.sumOf { it.Prodcount ?: 0 }
            viewModel.savingCartItemcnt(totalCount)

            if (totalCount > 0) {
                binding.llcart.animate().alpha(1f).translationY(0f).setDuration(280L).start()
                binding.llcart.visibility = View.VISIBLE
                binding.tvnoofprodcnt.text = totalCount.toString()
            } else {
                binding.llcart.animate().alpha(0f).translationY(binding.llcart.height.toFloat()).setDuration(220L).withEndAction {
                    binding.llcart.visibility = View.GONE
                }.start()
                binding.tvnoofprodcnt.text = "0"
                cartBottomSheet?.dismiss()
            }

            adapterCartproducts?.differ?.submitList(products)
            bsCartprodBinding?.tvnoofprodcnt?.text = totalCount.toString()
        }
    }

    override fun oncartclicked() {
        binding.llitemcart.setOnClickListener {
            val sheetBinding = BsCartprodBinding.inflate(LayoutInflater.from(this))
            val bs = BottomSheetDialog(this)
            bs.setContentView(sheetBinding.root)
            bsCartprodBinding = sheetBinding
            cartBottomSheet = bs

            sheetBinding.tvnoofprodcnt.text = binding.tvnoofprodcnt.text
            sheetBinding.btnnext.setOnClickListener {
                if (cartProductsList.isEmpty()) {
                    mesg.showtoast(this, "Your cart is empty")
                    return@setOnClickListener
                }
                bs.dismiss()
                startActivity(Intent(this, OrderPlaceActivity::class.java))
            }

            val adapter = AdapterCartproducts(
                onIncrementClick = { item ->
                    val current = item.Prodcount ?: 0
                    val stock = item.Prodstock ?: 0
                    if (current + 1 <= stock) {
                        lifecycleScope.launch {
                            viewModel.insertcartprod(item.copy(Prodcount = current + 1))
                        }
                    } else {
                        mesg.showtoast(this, "Out Of Stock")
                    }
                },
                onDecrementClick = { item ->
                    val current = item.Prodcount ?: 0
                    val updated = current - 1
                    lifecycleScope.launch {
                        if (updated > 0) {
                            viewModel.insertcartprod(item.copy(Prodcount = updated))
                        } else {
                            viewModel.deletecartprod(item.Prod_id)
                        }
                    }
                }
            )
            adapterCartproducts = adapter
            sheetBinding.rvproditemsbs.adapter = adapter
            adapter.differ.submitList(cartProductsList)

            bs.setOnDismissListener {
                if (cartBottomSheet === bs) {
                    cartBottomSheet = null
                    bsCartprodBinding = null
                    adapterCartproducts = null
                }
            }
            bs.show()
        }
    }

    override fun hidecartlayout() {
        binding.llcart.visibility = View.GONE
        binding.tvnoofprodcnt.text = "0"
    }

    override fun showcartlayout(itemcnt: Int) {
        val prevcnt = binding.tvnoofprodcnt.text.toString().toIntOrNull() ?: 0
        val updatedcnt = maxOf(0, prevcnt + itemcnt)
        if (updatedcnt > 0) {
            binding.llcart.visibility = View.VISIBLE
            binding.tvnoofprodcnt.text = updatedcnt.toString()
        } else {
            binding.llcart.visibility = View.GONE
            binding.tvnoofprodcnt.text = "0"
        }
    }

    override fun savingCartItem(itemcnt: Int) {
        val totalCount = cartProductsList.sumOf { it.Prodcount ?: 0 }
        viewModel.savingCartItemcnt(totalCount)
    }
}