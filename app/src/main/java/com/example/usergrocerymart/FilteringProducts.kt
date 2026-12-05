package com.example.usergrocerymart

import android.widget.Filter
import com.example.usergrocerymart.adapters.AdapterProduct
import com.example.usergrocerymart.models.Product

import java.util.Locale

class FilteringProducts(
    val adapter: AdapterProduct
) : Filter() {
    override fun performFiltering(constraint: CharSequence?): FilterResults {
        val result = FilterResults()
        val sourceList = adapter.originallist
        if (!constraint.isNullOrBlank()) {
            val filteredList = ArrayList<Product>()
            val query = constraint.toString().trim().uppercase(Locale.getDefault())
            for (product in sourceList) {
                if (product.Prodtitle?.uppercase(Locale.getDefault())?.contains(query) == true ||
                    product.Prodcat?.uppercase(Locale.getDefault())?.contains(query) == true ||
                    product.Prodprice?.toString()?.contains(query) == true ||
                    product.Prodtype?.uppercase(Locale.getDefault())?.contains(query) == true
                ) {
                    filteredList.add(product)
                }
            }
            result.values = filteredList
            result.count = filteredList.size
        } else {
            result.values = ArrayList(sourceList)
            result.count = sourceList.size
        }
        return result
    }

    override fun publishResults(constraint: CharSequence?, result: FilterResults?) {
        @Suppress("UNCHECKED_CAST")
        val filtered = (result?.values as? List<Product>) ?: emptyList()
        adapter.differ.submitList(filtered) {
            adapter.onFilterResult?.invoke(filtered.size)
        }
    }
}