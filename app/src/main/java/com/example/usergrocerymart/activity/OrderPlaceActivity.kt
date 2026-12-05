package com.example.usergrocerymart.activity

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.usergrocerymart.R
import com.example.usergrocerymart.adapters.AdapterCartproducts
import com.example.usergrocerymart.databinding.ActivityOrderPlaceBinding
import com.example.usergrocerymart.databinding.AddressLayoutBinding
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.models.Orders
import com.example.usergrocerymart.roomdb.CartProducts
import com.example.usergrocerymart.viewmodels.UserViewModel
import kotlinx.coroutines.launch

class OrderPlaceActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOrderPlaceBinding
    private lateinit var adapterCartproducts: AdapterCartproducts
    private val viewModel: UserViewModel by viewModels()
    private var currentCartList: List<CartProducts> = emptyList()
    private var isPlacingOrder = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderPlaceBinding.inflate(layoutInflater)
        setContentView(binding.root)
        adapterCartproducts = AdapterCartproducts()
        binding.rvproditems.adapter = adapterCartproducts
        getallcartprod()
        setstatusbarcolor()
        backtousrmainactivity()
        onplaceorderclicked()
    }

    private fun orderaccepted(orderId: String) {
        val intent = Intent(this, OrderacceptedActivity::class.java)
        intent.putExtra("orderId", orderId)
        startActivity(intent)
        finish()
    }

    private fun onplaceorderclicked() {
        binding.btnnext.setOnClickListener {
            if (isPlacingOrder) return@setOnClickListener
            if (currentCartList.isEmpty()) {
                mesg.showtoast(this, "Your cart is empty")
                return@setOnClickListener
            }

            if (viewModel.hasSavedAddress()) {
                isPlacingOrder = true
                binding.btnnext.isEnabled = false
                mesg.showdialog(this, "Checking address...")
                viewModel.getuserAddress { address ->
                    if (!address.isNullOrBlank()) {
                        placeOrder(address)
                    } else {
                        mesg.hidedialog()
                        isPlacingOrder = false
                        binding.btnnext.isEnabled = true
                        showAddressDialog()
                    }
                }
            } else {
                showAddressDialog()
            }
        }
    }

    private fun showAddressDialog() {
        val addressLayoutBinding = AddressLayoutBinding.inflate(LayoutInflater.from(this))
        val alertDialog = AlertDialog.Builder(this)
            .setView(addressLayoutBinding.root)
            .create()
        alertDialog.show()

        addressLayoutBinding.btnAdd.setOnClickListener {
            val userPIN = addressLayoutBinding.textfeildPINCODE.text?.toString()?.trim().orEmpty()
            val userPhoneno = addressLayoutBinding.textfeildPhoneNo.text?.toString()?.trim().orEmpty()
            val userState = addressLayoutBinding.textfeildState.text?.toString()?.trim().orEmpty()
            val userDistrict = addressLayoutBinding.textfeilddistrict.text?.toString()?.trim().orEmpty()
            val userAddress = addressLayoutBinding.textfeildTole.text?.toString()?.trim().orEmpty()

            if (userPIN.isBlank() || userPhoneno.length != 10 || !userPhoneno.all { it.isDigit() } ||
                userState.isBlank() || userDistrict.isBlank() || userAddress.isBlank()
            ) {
                mesg.showtoast(this, "Please fill all address fields and a 10-digit phone number")
                return@setOnClickListener
            }

            val formattedAddress = "$userPIN,$userDistrict($userState),$userAddress,$userPhoneno"
            isPlacingOrder = true
            binding.btnnext.isEnabled = false
            mesg.showdialog(this, "Saving address...")

            viewModel.saveuserAddress(formattedAddress) { saved ->
                if (saved) {
                    viewModel.saveAddressstatus()
                    alertDialog.dismiss()
                    placeOrder(formattedAddress)
                } else {
                    mesg.hidedialog()
                    isPlacingOrder = false
                    binding.btnnext.isEnabled = true
                    mesg.showtoast(this, "Failed to save address. Please try again.")
                }
            }
        }
    }

    private fun placeOrder(address: String) {
        val cartSnapshot = currentCartList
        if (cartSnapshot.isEmpty()) {
            mesg.hidedialog()
            isPlacingOrder = false
            binding.btnnext.isEnabled = true
            mesg.showtoast(this, "Your cart is empty")
            return
        }

        val orderId = mesg.returnRandomID()
        val order = Orders(
            orderid = orderId,
            orderList = cartSnapshot,
            userAddress = address,
            orderdate = System.currentTimeMillis().toString(),
            orderstatus = 0,
            orderingUserid = mesg.getcurrentuserid(),
            grandTotal = calculateGrandTotal(cartSnapshot)
        )

        mesg.showdialog(this, "Checking stock...")
        viewModel.reserveStockForOrder(cartSnapshot) { stockReserved ->
            if (stockReserved) {
                mesg.showdialog(this, "Placing your order...")
                viewModel.saveOrderedproducts(order) { success ->
                    if (success) {
                        lifecycleScope.launch {
                            viewModel.deleteallcartprod()
                            viewModel.savingCartItemcnt(0)
                            mesg.hidedialog()
                            orderaccepted(orderId)
                        }
                    } else {
                        mesg.hidedialog()
                        isPlacingOrder = false
                        binding.btnnext.isEnabled = true
                        Log.e("OrderPlaceActivity", "Failed to save order $orderId after stock reservation")
                        mesg.showtoast(this, "Could not place order. Please try again.")
                    }
                }
            } else {
                mesg.hidedialog()
                isPlacingOrder = false
                binding.btnnext.isEnabled = true
                mesg.showtoast(this, "Some items are out of stock. Please update your cart.")
            }
        }
    }

    private fun backtousrmainactivity() {
        binding.tborderfrag.setNavigationOnClickListener {
            startActivity(Intent(this, UserMainActivity::class.java))
            finish()
        }
    }

    private fun getallcartprod() {
        viewModel.getall().observe(this) { cartProductsList ->
            currentCartList = cartProductsList
            adapterCartproducts.differ.submitList(cartProductsList)

            var subtotal = 0
            for (product in cartProductsList) {
                val price = product.Prodprice
                    ?.replace(",", "")
                    ?.replace(Regex("[^0-9.]"), "")
                    ?.toBigDecimalOrNull()
                    ?.toInt() ?: 0
                val itemcnt = product.Prodcount?.coerceAtLeast(0) ?: 0
                subtotal += price * itemcnt
            }
            binding.tvsubtotal.text = "Rs $subtotal"

            val deliveryCharge = if (subtotal in 1 until 150) 80 else 0
            binding.deliverychargetv.text = if (deliveryCharge > 0) "Rs $deliveryCharge" else "Free"
            binding.tvgrandtotal.text = "Rs ${subtotal + deliveryCharge}"
        }
    }

    private fun calculateGrandTotal(products: List<CartProducts>): Int {
        val subtotal = products.sumOf { product ->
            val price = product.Prodprice?.replace(",", "")?.replace(Regex("[^0-9.]"), "")?.toBigDecimalOrNull()?.toInt() ?: 0
            price * (product.Prodcount?.coerceAtLeast(0) ?: 0)
        }
        return subtotal + if (subtotal in 1 until 150) 80 else 0
    }

    private fun setstatusbarcolor() {
        window?.apply {
            val statusbarcolor = ContextCompat.getColor(this@OrderPlaceActivity, R.color.teal)
            statusBarColor = statusbarcolor
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }
    }
}
