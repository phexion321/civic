package com.example.civic

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.civic.ApiHelper

class MainActivity : AppCompatActivity() {

    private var isFilteredByMe = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val btnAllReports = findViewById<Button>(R.id.btnAllReports)
        val btnMyReports = findViewById<Button>(R.id.btnMyReports)
        val tvDashboardTitle = findViewById<TextView>(R.id.tvDashboardTitle)

        updateUI()

        // 🔘 REPORT ISSUE BUTTON
        val btnReport = findViewById<Button>(R.id.btnReportIssue)
        btnReport.setOnClickListener {
            val prefs = getSharedPreferences("user_session", Context.MODE_PRIVATE)
            val username = prefs.getString("username", "Guest")
            if (username == "Guest") {
                startActivity(Intent(this, signin::class.java))
            } else {
                startActivity(Intent(this, reportissue::class.java))
            }
        }

        // 🔍 SEARCH BAR
        val searchView = findViewById<SearchView>(R.id.searchView)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                val adapter = recyclerView.adapter as? ProductAdapter
                adapter?.filter(newText ?: "")
                return true
            }
        })

        // 🌍 FILTER: ALL REPORTS
        btnAllReports.setOnClickListener {
            isFilteredByMe = false
            val adapter = recyclerView.adapter as? ProductAdapter
            adapter?.showMyReports(null, false)
            tvDashboardTitle.text = getString(R.string.civic_dashboard)
            updateFilterButtonStates()
        }

        // 👤 FILTER: MY REPORTS
        btnMyReports.setOnClickListener {
            val prefs = getSharedPreferences("user_session", Context.MODE_PRIVATE)
            val username = prefs.getString("username", "Guest")
            
            if (username == "Guest") {
                Toast.makeText(this, "Please login to see your reports", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, signin::class.java))
            } else {
                isFilteredByMe = true
                val adapter = recyclerView.adapter as? ProductAdapter
                adapter?.showMyReports(username, true)
                tvDashboardTitle.text = "My Dashboard"
                updateFilterButtonStates()
            }
        }

        // 🚪 LOGOUT BUTTON
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        btnLogout.setOnClickListener {
            val prefs = getSharedPreferences("user_session", Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
            
            isFilteredByMe = false
            tvDashboardTitle.text = getString(R.string.civic_dashboard)
            
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
            updateUI() 
        }
    }

    private fun updateFilterButtonStates() {
        val btnAllReports = findViewById<Button>(R.id.btnAllReports)
        val btnMyReports = findViewById<Button>(R.id.btnMyReports)
        
        if (isFilteredByMe) {
            btnMyReports.setBackgroundColor(getColor(R.color.accent))
            btnMyReports.setTextColor(getColor(R.color.primary))
            btnAllReports.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            btnAllReports.setTextColor(getColor(R.color.white))
        } else {
            btnAllReports.setBackgroundColor(getColor(R.color.accent))
            btnAllReports.setTextColor(getColor(R.color.primary))
            btnMyReports.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            btnMyReports.setTextColor(getColor(R.color.white))
        }
    }

    private fun updateUI() {
        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        val progressBar = findViewById<ProgressBar>(R.id.progress)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val filterLayout = findViewById<LinearLayout>(R.id.filterLayout)
        val tvDashboardTitle = findViewById<TextView>(R.id.tvDashboardTitle)
        
        val prefs = getSharedPreferences("user_session", Context.MODE_PRIVATE)
        val username = prefs.getString("username", "Guest")
        
        tvWelcome.text = "Welcome, $username"
        
        if (username == "Guest") {
            btnLogout.visibility = View.GONE
            filterLayout.visibility = View.GONE
            isFilteredByMe = false
            tvDashboardTitle.text = getString(R.string.civic_dashboard)
        } else {
            btnLogout.visibility = View.VISIBLE
            filterLayout.visibility = View.VISIBLE
        }

        updateFilterButtonStates()

        val api_url = "https://kisiafungo.alwaysdata.net/api/get_product_details"
        val helper = ApiHelper(applicationContext)
        helper.loadProducts(api_url, recyclerView, progressBar) {
            if (isFilteredByMe && username != "Guest") {
                val adapter = recyclerView.adapter as? ProductAdapter
                adapter?.showMyReports(username, true)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateUI()
    }
}
