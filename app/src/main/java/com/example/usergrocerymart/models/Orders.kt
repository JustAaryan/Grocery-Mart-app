package com.example.usergrocerymart.models

import com.example.usergrocerymart.roomdb.CartProducts

data class Orders(
    val orderid: String? = null,
    val orderList: List<CartProducts>? = null,
    val userAddress: String? = null,
    val orderdate: String? = null,
    val orderstatus: Int ? = 0,
    val orderingUserid: String? = null,
    val grandTotal: Int? = null
)
