package com.example.civic

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.civic.ApiHelper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.loopj.android.http.RequestParams
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class reportissue : AppCompatActivity() {

    private lateinit var categorySpinner: Spinner
    private lateinit var locationInput: EditText
    private lateinit var phoneInput: EditText
    private lateinit var descriptionInput: EditText
    private lateinit var uploadButton: Button
    private lateinit var submitButton: Button
    private lateinit var selectedFileText: TextView
    private lateinit var btnRefreshLocation: ImageButton

    private var fileUri: Uri? = null
    private var currentPhotoPath: String? = null
    private var selectedCategory: String = ""
    
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    companion object {
        const val PICK_MEDIA = 1001
        const val REQUEST_IMAGE_CAPTURE = 1002
        const val LOCATION_PERMISSION_REQUEST_CODE = 1003
        const val CAMERA_PERMISSION_REQUEST_CODE = 1004
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 🔒 CHECK SESSION
        val prefs = getSharedPreferences("user_session", Context.MODE_PRIVATE)
        val username = prefs.getString("username", "Guest")
        if (username == "Guest") {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, signin::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_reportissue)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // UI CONNECT
        categorySpinner = findViewById(R.id.categorySpinner)
        locationInput = findViewById(R.id.locationInput)
        phoneInput = findViewById(R.id.phoneInput)
        descriptionInput = findViewById(R.id.descriptionInput)
        uploadButton = findViewById(R.id.uploadButton)
        submitButton = findViewById(R.id.submitButton)
        selectedFileText = findViewById(R.id.selectedFileText)
        btnRefreshLocation = findViewById(R.id.btnRefreshLocation)
        
        // Request location automatically on start
        requestLocation()

        btnRefreshLocation.setOnClickListener {
            Toast.makeText(this, "Refreshing location...", Toast.LENGTH_SHORT).show()
            requestLocation()
        }

        // CATEGORY LIST
        val categories = arrayOf(
            "Select Category",
            "Water",
            "Electricity",
            "Roads",
            "Security",
            "Garbage"
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )

        categorySpinner.adapter = adapter

        categorySpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    selectedCategory = categories[position]
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

        // UPLOAD BUTTON (Opens Camera)
        uploadButton.setOnClickListener {
            checkCameraPermissionAndLaunch()
        }

        // SUBMIT BUTTON
        submitButton.setOnClickListener {
            submitReport()
        }

    }

    private fun checkCameraPermissionAndLaunch() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_REQUEST_CODE
            )
        } else {
            dispatchTakePictureIntent()
        }
    }

    private fun requestLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val geocoder = Geocoder(this, Locale.getDefault())
                try {
                    val addresses: List<Address>? = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    if (addresses != null && addresses.isNotEmpty()) {
                        val address = addresses[0].getAddressLine(0)
                        locationInput.setText("$address (${location.latitude}, ${location.longitude})")
                    } else {
                        locationInput.setText("${location.latitude}, ${location.longitude}")
                    }
                } catch (e: Exception) {
                    locationInput.setText("${location.latitude}, ${location.longitude}")
                }
            } else {
                Toast.makeText(this, "Unable to get current location. Make sure GPS is on.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    requestLocation()
                } else {
                    Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show()
                }
            }
            CAMERA_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    dispatchTakePictureIntent()
                } else {
                    Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun dispatchTakePictureIntent() {
        val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        
        // Ensure there's a camera activity to handle the intent
        if (takePictureIntent.resolveActivity(packageManager) == null) {
             // On Android 11+ this might return null unless <queries> is in manifest
             // But usually it's safe to just start it and catch exception
        }

        // Create the File where the photo should go
        val photoFile: File? = try {
            createImageFile()
        } catch (ex: IOException) {
            Toast.makeText(this, "Error creating image file", Toast.LENGTH_SHORT).show()
            null
        }
        
        // Continue only if the File was successfully created
        photoFile?.also {
            val photoURI: Uri = FileProvider.getUriForFile(
                this,
                "com.example.civic.provider",
                it
            )
            fileUri = photoURI
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
            try {
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE)
            } catch (e: Exception) {
                Toast.makeText(this, "Could not open camera: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {
        // Create an image file name
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(
            "JPEG_${timeStamp}_",
            ".jpg",
            storageDir
        ).apply {
            currentPhotoPath = absolutePath
        }
    }

    // =========================
    // SUBMIT REPORT
    // =========================
    private fun submitReport() {

        val location = locationInput.text.toString()
        val description = descriptionInput.text.toString()
        val phone = phoneInput.text.toString()

        if (selectedCategory == "Select Category" ||
            location.isEmpty() ||
            description.isEmpty() ||
            phone.isEmpty()
        ) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val apiHelper = ApiHelper(this)

        val prefs = getSharedPreferences("user_session", Context.MODE_PRIVATE)
        val username = prefs.getString("username", "Anonymous")

        val params = RequestParams()
        params.put("product_name", selectedCategory)

        params.put("product_cost", location)
        params.put("product_description", description)
        params.put("username", username)
        params.put("phone", phone)
        
        // Add file if exists
        currentPhotoPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                // Fix: use "product_photo" to match database column
                params.put("product_photo", file)
            }
        }


        apiHelper.post(
            "https://kisiafungo.alwaysdata.net/api/add_product",
            params
        )

        Toast.makeText(this, "Sending report...", Toast.LENGTH_SHORT).show()

        // RESET FORM
        locationInput.text.clear()
        phoneInput.text.clear()
        descriptionInput.text.clear()
        categorySpinner.setSelection(0)
        selectedFileText.text = "No file selected"
        fileUri = null
        currentPhotoPath = null
        
        // Re-request location for next report
        requestLocation()
    }

    // HANDLE CAMERA RESULT
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == Activity.RESULT_OK) {
            selectedFileText.text = "Photo captured successfully"
        } else if (requestCode == PICK_MEDIA && resultCode == Activity.RESULT_OK) {
            fileUri = data?.data
            selectedFileText.text = "File selected"
        } else {
            Toast.makeText(this, "Action cancelled", Toast.LENGTH_SHORT).show()
        }
    }
}
