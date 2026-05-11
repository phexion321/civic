package com.example.civic

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

import android.widget.Button
import android.widget.EditText
import com.example.civic.ApiHelper
import com.loopj.android.http.RequestParams

class signin : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_signin)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 🔗 REDIRECT TO SIGNUP
        val tvCreateAccount = findViewById<TextView>(R.id.tvCreateAccount)
        tvCreateAccount.setOnClickListener {
            val intent = Intent(this, signup::class.java)
            startActivity(intent)
        }

        // signin verification implementation
        val email = findViewById<EditText>(R.id.email)
        val password = findViewById<EditText>(R.id.password)
        val signinButton = findViewById<Button>(R.id.signinBtn)

        signinButton.setOnClickListener {
            // get user details
            val data = RequestParams()
            data.put("email", email.text.toString())
            data.put("password", password.text.toString())

            // establishing connection
            val api_url = "https://kisiafungo.alwaysdata.net/api/signin"

            // making the signin request using post_login to save session
            val helper = ApiHelper(this)
            helper.post_login(api_url, data)
        }
    }
}
