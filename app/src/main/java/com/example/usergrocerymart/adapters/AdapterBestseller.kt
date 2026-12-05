package com.example.usergrocerymart.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Adapter
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.usergrocerymart.databinding.ItemViewBestsellerBinding
import com.example.usergrocerymart.models.BestSeller

class AdapterBestseller(val seeAllBtnClicked: (BestSeller) -> Unit) : RecyclerView.Adapter<AdapterBestseller.BestSellerViewHolder>() {
    class BestSellerViewHolder(val binding: ItemViewBestsellerBinding) :
        RecyclerView.ViewHolder(binding.root)

    val diffUtil = object : DiffUtil.ItemCallback<BestSeller>() {
        override fun areItemsTheSame(oldItem: BestSeller, newItem: BestSeller): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: BestSeller, newItem: BestSeller): Boolean {
            return oldItem == newItem
        }

    }

    val differ = AsyncListDiffer(this, diffUtil)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BestSellerViewHolder {
        return BestSellerViewHolder(
            ItemViewBestsellerBinding.inflate(
                LayoutInflater.from(
                    parent.context
                ), parent, false
            )
        )
    }

    override fun getItemCount(): Int {
        return differ.currentList.size
    }

    override fun onBindViewHolder(holder: BestSellerViewHolder, position: Int) {
        val productType = differ.currentList[position]
        holder.binding.apply {
//            tvProduxtType.text=productType.productType
            tvTotalProducts.text = productType.products?.size.toString() +" "+ "products"

            val listOfIv = listOf(ivProduct1,ivProduct2,ivProduct3)

            val minimumSize = minOf(listOfIv.size,productType.products?.size!!)

            for(i in 0 until minimumSize){
                listOfIv[i].visibility= View.VISIBLE
                Glide.with(holder.itemView).load(productType.products[i].Prodimageuris?.get(0)).into(listOfIv[i])
            }
            if(productType.products.size>3){
                tvProductCount.visibility=View.VISIBLE
                tvProductCount.text="+"+(productType.products?.size!!).toString()
            }
        }

        holder.itemView.setOnClickListener {
            seeAllBtnClicked(productType)
        }
    }}