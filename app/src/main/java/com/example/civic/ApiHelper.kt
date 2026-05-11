package com.example.civic

import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.loopj.android.http.AsyncHttpClient
import com.loopj.android.http.JsonHttpResponseHandler
import com.loopj.android.http.RequestParams

import cz.msebera.android.httpclient.Header
import cz.msebera.android.httpclient.entity.StringEntity
import org.json.JSONArray
import org.json.JSONObject

class ApiHelper(var context: Context) {
    
    private fun getClient(): AsyncHttpClient {
        // fixNoName = true helps with some SSL certificate issues on AlwaysData
        val client = AsyncHttpClient(true, 80, 443)
        client.setConnectTimeout(60000) 
        client.setResponseTimeout(60000)
        client.setTimeout(60000)
        client.setEnableRedirects(true, true, true)
        client.setUserAgent("Mozilla/5.0 (Linux; Android 10)")
        return client
    }

    // POST
    fun post(api: String, params: RequestParams) {
        val client = getClient()
        
        Log.d("ApiHelper", "Posting to: $api with params: $params")

        client.post(api, params, object : JsonHttpResponseHandler() {
            override fun onSuccess(
                statusCode: Int,
                headers: Array<out Header>?,
                response: JSONObject?
            ) {
                Log.d("ApiHelper", "Success: $response")
                
                // Set the message based on user request for data submission
                val msg = if (api.contains("add_product")) {
                    "your data has been submitted"
                } else {
                    response?.optString("message") ?: "Operation successful"
                }

                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                
                // If it's a signup success, redirect to login
                if (api.contains("signup")) {
                    val intent = Intent(context, signin::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    context.startActivity(intent)
                }
            }

            override fun onFailure(
                statusCode: Int,
                headers: Array<out Header>?,
                responseString: String?,
                throwable: Throwable?
            ) {
                Log.e("ApiHelper", "Failure 1 - Error $statusCode: $responseString", throwable)
                val errorMsg = when {
                    statusCode == 0 -> "Connection Timeout. Please check your internet connection."
                    responseString != null -> "Error $statusCode: $responseString"
                    else -> "Connection Error: ${throwable?.message ?: "Unknown error"}"
                }
                Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
            }

            override fun onFailure(
                statusCode: Int,
                headers: Array<out Header>?,
                throwable: Throwable?,
                errorResponse: JSONObject?
            ) {
                Log.e("ApiHelper", "Failure 2 - Error $statusCode: $errorResponse", throwable)
                val msg = errorResponse?.optString("message") 
                    ?: (if (statusCode == 0) "Connection Timeout. Please try again." else "Error Occurred ($statusCode)")
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        })
    }

    // Requires Access Token
    fun post_login(api: String, params: RequestParams) {
        val client = getClient()

        client.post(api, params, object : JsonHttpResponseHandler() {
            override fun onSuccess(
                statusCode: Int,
                headers: Array<out Header>?,
                response: JSONObject?
            ) {
                val message = response?.optString("message")
                val user = response?.optJSONObject("user")
                if (user != null) {
                    val username = user.optString("username") ?: ""
                    val email = user.optString("email") ?: ""

                    // 🔐 Save to SharedPreferences
                    val prefs = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
                    val editor = prefs.edit()
                    editor.putString("username", username)
                    editor.putString("email", email)
                    editor.apply()

                    Toast.makeText(context, "Welcome $username", Toast.LENGTH_LONG).show()

                    // Redirect to Report Issue Form
                    val intent = Intent(context, reportissue::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    context.startActivity(intent)
                } else {
                    Toast.makeText(context, message ?: "Login failed", Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(
                statusCode: Int,
                headers: Array<out Header>?,
                responseString: String?,
                throwable: Throwable?
            ) {
                Log.e("ApiHelper", "Login Failure 1 - Error $statusCode: $responseString", throwable)
                val errorMsg = if (statusCode == 0) "Connection Timeout. Please check your internet." else "Login Error $statusCode"
                Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
            }

            override fun onFailure(
                statusCode: Int,
                headers: Array<out Header>?,
                throwable: Throwable?,
                errorResponse: JSONObject?
            ) {
                Log.e("ApiHelper", "Login Failure 2 - Error $statusCode: $errorResponse", throwable)
                val msg = errorResponse?.optString("message") 
                    ?: (if (statusCode == 0) "Connection Timeout. Check your internet." else "Error $statusCode")
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        })
    }

    fun loadProducts(
        url: String, 
        recyclerView: RecyclerView, 
        progressBar: ProgressBar? = null,
        onSuccessCallback: (() -> Unit)? = null
    ) {
        progressBar?.visibility = View.VISIBLE
        val layoutManager = LinearLayoutManager(context)
        recyclerView.layoutManager = layoutManager
        val client = getClient()

        client.get(context, url, null, "application/json", object : JsonHttpResponseHandler() {
            override fun onSuccess(
                statusCode: Int,
                headers: Array<out Header>?,
                response: JSONArray
            ) {
                progressBar?.visibility = View.GONE
                val productList = ProductAdapter.fromJsonArray(response)
                val adapter = ProductAdapter(productList)
                recyclerView.adapter = adapter
                onSuccessCallback?.invoke()
            }

            override fun onFailure(
                statusCode: Int,
                headers: Array<out Header>?,
                responseString: String?,
                throwable: Throwable?
            ) {
                progressBar?.visibility = View.GONE
                val msg = if (statusCode == 0) "Timeout loading reports" else "Failed to load reports ($statusCode)"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }

            override fun onFailure(
                statusCode: Int,
                headers: Array<out Header>?,
                throwable: Throwable?,
                errorResponse: JSONObject?
            ) {
                progressBar?.visibility = View.GONE
                Toast.makeText(context, "Failed to load reports", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // GET
    fun get(api: String, callBack: CallBack) {
        val client = getClient()
        // GET to API
        client.get(context, api, null, "application/json",
            object : JsonHttpResponseHandler() {
                // When a JSON array is Returned
                override fun onSuccess(
                    statusCode: Int,
                    headers: Array<out Header>?,
                    response: JSONArray
                ) {
                    // Push the response to Callback Interface
                    callBack.onSuccess(response)
                }

                override fun onSuccess(
                    statusCode: Int,
                    headers: Array<out Header>?,
                    response: JSONObject?
                ) {
                    // Push the response to Callback Interface
                    callBack.onSuccess(response)
                }

                override fun onFailure(
                    statusCode: Int,
                    headers: Array<out Header>?,
                    responseString: String?,
                    throwable: Throwable?
                ) {
                    callBack.onFailure(responseString)
                }
            })
    }

    interface CallBack {
        fun onSuccess(result: JSONArray?)
        fun onSuccess(result: JSONObject?)
        fun onFailure(result: String?)
    }
}
