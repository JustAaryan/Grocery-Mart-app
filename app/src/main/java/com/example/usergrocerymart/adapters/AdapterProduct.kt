package com.example.usergrocerymart.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.ViewHolder
import com.denzcoskun.imageslider.models.SlideModel
import com.example.usergrocerymart.FilteringProducts
import com.example.usergrocerymart.databinding.ItemViewprodBinding
import com.example.usergrocerymart.models.Product

class AdapterProduct(
    val onaddbtnclick: (Product, ItemViewprodBinding) -> Unit,
    val onincrementbtnclick : (Product, ItemViewprodBinding) -> Unit,
    val ondecreamentbtnclick : (Product, ItemViewprodBinding) -> Unit
) : RecyclerView.Adapter<AdapterProduct.ProductViewHolder>(),Filterable{
    class ProductViewHolder (val binding: ItemViewprodBinding) : ViewHolder(binding.root) {

    }

    val diffutil = object : DiffUtil.ItemCallback<Product>(){
        override fun areItemsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem.prod_id == newItem.prod_id
        }

        override fun areContentsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem == newItem
        }

    }
    val differ = AsyncListDiffer(this,diffutil)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        return ProductViewHolder(ItemViewprodBinding.inflate(LayoutInflater.from(parent.context),parent,false))
    }

    override fun getItemCount(): Int {
        return differ.currentList.size
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = differ.currentList[position]

        holder.binding.apply {
            val imageList = ArrayList<SlideModel>()
            val prodImage = product.Prodimageuris.orEmpty()
            for (uri in prodImage) {
                if (!uri.isNullOrBlank()) {
                    imageList.add(SlideModel(uri))
                }
            }
            imageslider.setImageList(imageList)
            tvprodtitle.text = product.Prodtitle.orEmpty()
            val quantityprod = "${product.Prodqty ?: ""}${product.Produnit.orEmpty()}"
            tvprodqty.text = quantityprod
            tvprodprice.text = "Rs ${product.Prodprice ?: 0}"

            val itemCount = product.itemcount ?: 0
            val stock = product.Prodstock ?: 0
            if (itemCount > 0) {
                prodcnt.text = itemCount.toString()
                tvedit.visibility = View.GONE
                llprodcnt.visibility = View.VISIBLE
            } else {
                prodcnt.text = "0"
                tvedit.visibility = View.VISIBLE
                llprodcnt.visibility = View.GONE
                tvedit.alpha = if (stock > 0) 1.0f else 0.45f
            }

            tvedit.setOnClickListener {
                onaddbtnclick(product, this)
            }
            incrementcnt.setOnClickListener {
                llprodcnt.animate().scaleX(1.08f).scaleY(1.08f).setDuration(100L).withEndAction {
                    llprodcnt.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                }.start()
                onincrementbtnclick(product, this)
            }
            decrementcnt.setOnClickListener {
                llprodcnt.animate().alpha(0.7f).setDuration(80L).withEndAction {
                    llprodcnt.animate().alpha(1f).setDuration(120L).start()
                }.start()
                ondecreamentbtnclick(product, this)
            }
        }
    }

    var originallist = ArrayList<Product>()
    var onFilterResult: ((Int) -> Unit)? = null
    var filteringProducts: FilteringProducts? = null

    override fun getFilter(): Filter {
        if (filteringProducts == null) {
            filteringProducts = FilteringProducts(this)
        }
        return filteringProducts!!
    }
}