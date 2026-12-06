package com.example.usergrocerymart.viewmodels

import android.app.Application
import android.content.Context.MODE_PRIVATE
import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.models.BestSeller
import com.example.usergrocerymart.models.Orders
import com.example.usergrocerymart.models.Product
import com.example.usergrocerymart.roomdb.CartProducts
import com.example.usergrocerymart.roomdb.CartProductsdb
import com.example.usergrocerymart.roomdb.Dao
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class UserViewModel(application: Application) : AndroidViewModel(application) {
    // Initialization
    val sharedPreference: SharedPreferences =
        application.getSharedPreferences("MY_PREF", MODE_PRIVATE)
    val dao: Dao = CartProductsdb.getdbinstance(application).dao()

    // Room DB
    suspend fun insertcartprod(products: CartProducts) {
        dao.insertcartprod(products)
    }

    suspend fun updatecartprod(products: CartProducts) {
        dao.updatecartprod(products)
    }

    suspend fun deletecartprod(productId: String) {
        dao.deletecartprod(productId)
    }

    fun getall(): LiveData<List<CartProducts>> {
        return dao.getallcartprod()
    }

    suspend fun deleteallcartprod() {
        dao.deleteallcartprod()
    }

    // Firebase Call
    fun fetchallprod(): Flow<List<Product>> = callbackFlow {
        val db = FirebaseDatabase.getInstance().getReference("Admin").child("All Products")
        val eventlistener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val products = ArrayList<Product>()
                for (product in snapshot.children) {
                    val prod = product.getValue(Product::class.java)
                    if (prod != null) {
                        products.add(prod)
                    }
                }
                trySend(products)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        db.addValueEventListener(eventlistener)
        awaitClose { db.removeEventListener(eventlistener) }
    }

    fun getAllOrders(): Flow<List<Orders>> = callbackFlow {
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        if (currentUid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val orderListeners = mutableMapOf<String, ValueEventListener>()
        val ordersById = mutableMapOf<String, Orders>()

        val indexRef = FirebaseDatabase.getInstance().getReference("OrdersByUser").child(currentUid)
        val indexListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val orderIds = snapshot.children.mapNotNull { it.key }.toSet()
                (orderListeners.keys - orderIds).forEach { orderId ->
                    FirebaseDatabase.getInstance().getReference("Admin/Orders").child(orderId)
                        .removeEventListener(orderListeners.remove(orderId)!!)
                    ordersById.remove(orderId)
                }
                orderIds.forEach { orderId ->
                    if (orderId !in orderListeners) {
                        val orderRef = FirebaseDatabase.getInstance().getReference("Admin/Orders").child(orderId)
                        val listener = object : ValueEventListener {
                            override fun onDataChange(orderSnapshot: DataSnapshot) {
                                val order = orderSnapshot.getValue(Orders::class.java)
                                if (order != null && order.orderingUserid == currentUid) {
                                    ordersById[orderId] = order
                                } else {
                                    ordersById.remove(orderId)
                                }
                                trySend(ordersById.values.sortedByDescending { it.orderdate?.toLongOrNull() ?: 0L })
                            }

                            override fun onCancelled(error: DatabaseError) {
                                close(error.toException())
                            }
                        }
                        orderListeners[orderId] = listener
                        orderRef.addValueEventListener(listener)
                    }
                }
                trySend(ordersById.values.sortedByDescending { it.orderdate?.toLongOrNull() ?: 0L })
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        indexRef.addValueEventListener(indexListener)
        awaitClose {
            indexRef.removeEventListener(indexListener)
            orderListeners.forEach { (orderId, listener) ->
                FirebaseDatabase.getInstance().getReference("Admin/Orders").child(orderId)
                    .removeEventListener(listener)
            }
            orderListeners.clear()
        }
    }

    fun saveuserAddress(Address: String, onComplete: (Boolean) -> Unit = {}) {
        val uid = mesg.getcurrentuserid()
        if (uid.isBlank()) {
            onComplete(false)
            return
        }
        FirebaseDatabase.getInstance().getReference("All Users").child("Users").child(uid)
            .child("userAddress").setValue(Address)
            .addOnCompleteListener { onComplete(it.isSuccessful) }
    }

    fun getuserAddress(callback: (String?) -> Unit) {
        val uid = mesg.getcurrentuserid()
        if (uid.isBlank()) {
            callback(null)
            return
        }
        val db = FirebaseDatabase.getInstance().getReference("All Users").child("Users")
            .child(uid).child("userAddress")
        db.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val address = snapshot.getValue(String::class.java)?.trim()
                    callback(address?.takeIf { it.isNotBlank() })
                } else {
                    callback(null)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                callback(null)
            }
        })
    }

    fun updateOrderAddress(orderId: String, address: String, onComplete: (Boolean) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        if (uid.isBlank() || orderId.isBlank() || address.isBlank()) { onComplete(false); return }
        val ref = FirebaseDatabase.getInstance().getReference("Admin/Orders").child(orderId)
        ref.runTransaction(object : Transaction.Handler {
            override fun doTransaction(data: MutableData): Transaction.Result {
                if (data.child("orderingUserid").getValue(String::class.java) != uid ||
                    data.child("orderstatus").getValue(Int::class.java) != 0) return Transaction.abort()
                data.child("userAddress").value = address
                return Transaction.success(data)
            }
            override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                onComplete(error == null && committed)
            }
        })
    }

    fun deleteCustomerOrder(orderId: String, onComplete: (Boolean) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        if (uid.isBlank() || orderId.isBlank()) { onComplete(false); return }
        FirebaseDatabase.getInstance().getReference("Admin/Orders").child(orderId)
            .runTransaction(object : Transaction.Handler {
                override fun doTransaction(data: MutableData): Transaction.Result {
                    val status = data.child("orderstatus").getValue(Int::class.java)
                    if (data.child("orderingUserid").getValue(String::class.java) != uid ||
                        status !in listOf(0, 3)) return Transaction.abort()
                    data.child("orderstatus").value = 4
                    return Transaction.success(data)
                }
                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                    onComplete(error == null && committed)
                }
            })
    }

    fun saveOrderedproducts(orders: Orders, onComplete: (Boolean) -> Unit = {}) {
        val orderId = orders.orderid
        if (orderId.isNullOrBlank()) {
            onComplete(false)
            return
        }
        val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        if (uid.isBlank() || orders.orderingUserid != uid || orders.orderstatus != 0) {
            onComplete(false)
            return
        }
        val updates = mapOf<String, Any>(
            "Admin/Orders/$orderId" to orders,
            "OrdersByUser/$uid/$orderId" to true
        )
        FirebaseDatabase.getInstance().reference.updateChildren(updates)
            .addOnCompleteListener { onComplete(it.isSuccessful) }
    }

    fun getcatprod(category: String): Flow<List<Product>> = callbackFlow {
        val db = FirebaseDatabase.getInstance().getReference("Admin")
            .child("ProductCategory/$category")
        val eventListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val products = ArrayList<Product>()
                for (product in snapshot.children) {
                    val prod = product.getValue(Product::class.java)
                    if (prod != null) {
                        products.add(prod)
                    }
                }
                trySend(products)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        db.addValueEventListener(eventListener)
        awaitClose {
            db.removeEventListener(eventListener)
        }
    }

    fun saveaddress(address: String) {
        saveuserAddress(address)
    }

    fun getOrderById(orderId: String): Flow<Orders?> = callbackFlow {
        val db = FirebaseDatabase.getInstance().getReference("Admin").child("Orders").child(orderId)
        val eventListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(Orders::class.java))
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        db.addValueEventListener(eventListener)
        awaitClose { db.removeEventListener(eventListener) }
    }

    fun getOrderedProducts(orderId: String): Flow<List<CartProducts>> = callbackFlow {
        val db =
            FirebaseDatabase.getInstance().getReference("Admin").child("Orders").child(orderId)
        val eventListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val order = snapshot.getValue(Orders::class.java)
                val orderList = order?.orderList
                trySend(orderList ?: emptyList())
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        db.addValueEventListener(eventListener)
        awaitClose { db.removeEventListener(eventListener) }
    }

    fun reserveStockForOrder(
        products: List<CartProducts>,
        onComplete: (Boolean) -> Unit
    ) {
        val requested = products
            .filter { it.Prod_id.isNotBlank() && (it.Prodcount ?: 0) > 0 }
            .groupBy { it.Prod_id }
            .mapValues { (_, items) -> items.sumOf { it.Prodcount ?: 0 } }
            .toList()

        if (requested.isEmpty()) {
            onComplete(false)
            return
        }

        val stockRoot = FirebaseDatabase.getInstance().getReference("Admin/All Products")
        fun reserveAt(index: Int) {
            if (index == requested.size) {
                onComplete(true)
                return
            }
            val (productId, quantity) = requested[index]
            stockRoot.child(productId).child("Prodstock")
                .runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val currentStock = currentData.getValue(Int::class.java)
                            ?: return Transaction.abort()
                        if (currentStock < quantity) return Transaction.abort()
                        currentData.value = currentStock - quantity
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(
                        error: DatabaseError?,
                        committed: Boolean,
                        currentData: DataSnapshot?
                    ) {
                        if (error != null) {
                            Log.e("UserViewModel", "Stock transaction error for $productId: ${error.message}")
                        }
                        if (!committed) {
                            onComplete(false)
                        } else {
                            reserveAt(index + 1)
                        }
                    }
                })
        }
        reserveAt(0)
    }

    // Shared Preferences
    fun savingCartItemcnt(itemCount: Int) {
        sharedPreference.edit().putInt("itemCount", maxOf(0, itemCount)).apply()
    }

    fun fetchcartitem(): MutableLiveData<Int> {
        val totalitemcnt = MutableLiveData<Int>()
        totalitemcnt.value = sharedPreference.getInt("itemCount", 0)
        return totalitemcnt
    }

    fun saveAddressstatus() {
        sharedPreference.edit().putBoolean("getAddress", true).apply()
    }

    fun hasSavedAddress(): Boolean {
        return sharedPreference.getBoolean("getAddress", false)
    }

    fun getaddressstatus(): MutableLiveData<Boolean> {
        val status = MutableLiveData<Boolean>()
        status.value = sharedPreference.getBoolean("getAddress", false)
        return status
    }

    fun getUserPhoneNumber(): String {
        return FirebaseAuth.getInstance().currentUser?.phoneNumber.orEmpty()
    }

    suspend fun clearLocalUserData() {
        dao.deleteallcartprod()
        sharedPreference.edit()
            .remove("itemCount")
            .remove("getAddress")
            .apply()
    }

    fun logOutUser() {
        FirebaseAuth.getInstance().signOut()
    }

    fun fetchProductType(): Flow<List<BestSeller>> = callbackFlow {
        val db = FirebaseDatabase.getInstance().getReference("Admin/ProductType")

        val eventListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val productTypeList = ArrayList<BestSeller>()
                for (productType in snapshot.children) {
                    val productTypeName = productType.key
                    val productList = ArrayList<Product>()

                    for (products in productType.children) {
                        val product = products.getValue(Product::class.java)
                        if (product != null) {
                            productList.add(product)
                        }
                    }
                    val bestSeller = BestSeller(productType = productTypeName, products = productList)
                    productTypeList.add(bestSeller)
                }
                trySend(productTypeList)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        db.addValueEventListener(eventListener)
        awaitClose { db.removeEventListener(eventListener) }
    }
}
