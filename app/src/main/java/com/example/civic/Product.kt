package com.example.civic

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.loopj.android.http.AsyncHttpClient
import com.loopj.android.http.JsonHttpResponseHandler
import com.loopj.android.http.RequestParams
import org.json.JSONArray
import java.util.*

data class Product(
    val product_id: Int,
    val product_name: String,
    val product_description: String?,
    val product_cost: String?,
    val product_photo: String?,
    val username: String? = null,
    val created_at: String? = null,
    var likes_count: Int = 0,
    var isLiked: Boolean = false
)

class ProductAdapter(private var productList: List<Product>) :
    RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    private var filteredList: List<Product> = productList
    private var isMyReportsOnly: Boolean = false
    private var currentUsername: String? = null

    class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtName: TextView = itemView.findViewById(R.id.product_name)
        val txtDesc: TextView = itemView.findViewById(R.id.product_description)
        val imgProduct: ImageView = itemView.findViewById(R.id.product_photo)
        val txtTime: TextView = itemView.findViewById(R.id.issue_time)
        val btnLike: ImageButton = itemView.findViewById(R.id.btnLike)
        val btnShare: ImageButton = itemView.findViewById(R.id.btnShare)
        val txtLikes: TextView = itemView.findViewById(R.id.tvLikesCount)
        val txtReporter: TextView = itemView.findViewById(R.id.reporter_name)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.activity_singleissue, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = filteredList[position]
        holder.txtName.text = product.product_name
        
        // Show the description from product_cost if requested, otherwise use description field
        val displayDesc = if (!product.product_cost.isNullOrEmpty() && product.product_cost != "0") {
            product.product_cost
        } else {
            product.product_description ?: "No details provided"
        }
        holder.txtDesc.text = displayDesc
        
        holder.txtTime.text = product.created_at ?: ""
        holder.txtLikes.text = "${product.likes_count}"
        holder.txtReporter.text = "Reported by: ${product.username ?: "Anonymous"}"

        val context = holder.itemView.context
        if (product.isLiked) {
            holder.btnLike.setImageResource(R.drawable.ic_heart_filled)
            holder.btnLike.setColorFilter(context.getColor(R.color.primary))
        } else {
            holder.btnLike.setImageResource(R.drawable.ic_heart)
            holder.btnLike.setColorFilter(context.getColor(R.color.white))
        }
        
        val imageUrl = "https://kisiafungo.alwaysdata.net/static/images/${product.product_photo}"

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.ic_launcher_background)
            .into(holder.imgProduct)

        holder.btnLike.setOnClickListener {
            val prefs = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
            val username = prefs.getString("username", "Guest")
            
            if (username == "Guest") {
                Toast.makeText(context, "Please login to like", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val client = AsyncHttpClient(true, 80, 443)
            val params = RequestParams()
            params.put("product_id", product.product_id)
            params.put("username", username)
            
            if (product.isLiked) {
                product.isLiked = false
                product.likes_count--
                holder.btnLike.setImageResource(R.drawable.ic_heart)
                holder.btnLike.setColorFilter(context.getColor(R.color.white))
            } else {
                product.isLiked = true
                product.likes_count++
                holder.btnLike.setImageResource(R.drawable.ic_heart_filled)
                holder.btnLike.setColorFilter(context.getColor(R.color.primary))
            }
            holder.txtLikes.text = "${product.likes_count}"
            
            client.post("https://kisiafungo.alwaysdata.net/api/like_product", params, object : JsonHttpResponseHandler() {})
        }

        holder.btnShare.setOnClickListener {
            val shareMessage = """
                📢 Civic Report: ${product.product_name}
                📝 Description: $displayDesc
                ⏰ Time: ${product.created_at ?: "N/A"}
                👤 Reported by: ${product.username ?: "Anonymous"}
                
                Sent via Civic App.
            """.trimIndent()

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Civic Issue: ${product.product_name}")
                putExtra(Intent.EXTRA_TEXT, shareMessage)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share via"))
        }
    }

    override fun getItemCount(): Int = filteredList.size

    fun filter(query: String) {
        applyFilters(query)
    }

    fun showMyReports(username: String?, show: Boolean) {
        this.currentUsername = username
        this.isMyReportsOnly = show
        applyFilters("")
    }

    private fun applyFilters(query: String) {
        val lowerCaseQuery = query.lowercase(Locale.getDefault())
        
        filteredList = productList.filter { product ->
            val matchesQuery = if (lowerCaseQuery.isEmpty()) {
                true
            } else {
                product.product_name.lowercase(Locale.getDefault()).contains(lowerCaseQuery) ||
                (product.product_description?.lowercase(Locale.getDefault())?.contains(lowerCaseQuery) == true) ||
                (product.product_cost?.lowercase(Locale.getDefault())?.contains(lowerCaseQuery) == true)
            }
            
            val matchesUser = if (isMyReportsOnly) {
                // Fixed: case-insensitive and trimmed comparison for "My Reports"
                product.username?.trim()?.equals(currentUsername?.trim(), ignoreCase = true) == true
            } else {
                true
            }
            
            matchesQuery && matchesUser
        }
        notifyDataSetChanged()
    }

    companion object {
        fun fromJsonArray(jsonArray: JSONArray): List<Product> {
            val list = mutableListOf<Product>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Product(
                        product_id = obj.getInt("product_id"),
                        product_name = obj.getString("product_name"),
                        product_description = obj.optString("product_description", ""),
                        product_cost = obj.optString("product_cost", "0"),
                        product_photo = obj.optString("product_photo", ""),
                        username = if (obj.has("username")) obj.getString("username") else null,
                        created_at = if (obj.has("created_at")) obj.getString("created_at") else null,
                        likes_count = obj.optInt("likes_count", 0)
                    )
                )
            }
            return list
        }
    }
}
