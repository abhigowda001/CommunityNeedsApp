package com.example.communityneedsapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.util.UUID

class AddNeedActivity : AppCompatActivity() {

    private val GEMINI_API_KEY = "AIzaSyCQ5X1kyhErQl2Ay4u-7axaL3yKPLsR-sc"

    // Views
    private lateinit var etNeedTitle: EditText
    private lateinit var btnGenerateAi: Button
    private lateinit var progressBarAi: ProgressBar
    private lateinit var etDescription: EditText
    private lateinit var etTargetCost: EditText
    private lateinit var btnAiEstimate: Button
    private lateinit var btnPriorityLow: Button
    private lateinit var btnPriorityMedium: Button
    private lateinit var btnPriorityHigh: Button
    private lateinit var layoutUploadArea: LinearLayout
    private lateinit var layoutPhotoThumbnails: LinearLayout
    private lateinit var layoutSuccess: LinearLayout
    private lateinit var btnPostNeed: Button

    private val selectedPhotos = mutableListOf<Uri>()
    private var selectedPriority = ""

    // Firebase
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            if (selectedPhotos.size < 3) {
                selectedPhotos.add(it)
                updatePhotoThumbnails()
            } else {
                Toast.makeText(this, "Maximum 3 photos allowed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_need)
        bindViews()
        setupClickListeners()
    }

    private fun bindViews() {
        etNeedTitle = findViewById(R.id.etNeedTitle)
        btnGenerateAi = findViewById(R.id.btnGenerateAi)
        progressBarAi = findViewById(R.id.progressBarAi)
        etDescription = findViewById(R.id.etNeedDescription)
        etTargetCost = findViewById(R.id.etTargetCost)
        btnAiEstimate = findViewById(R.id.btnAiEstimate)
        btnPriorityLow = findViewById(R.id.btnPriorityLow)
        btnPriorityMedium = findViewById(R.id.btnPriorityMedium)
        btnPriorityHigh = findViewById(R.id.btnPriorityHigh)
        layoutUploadArea = findViewById(R.id.layoutUploadArea)
        layoutPhotoThumbnails = findViewById(R.id.layoutPhotoThumbnails)
        layoutSuccess = findViewById(R.id.layoutSuccess)
        btnPostNeed = findViewById(R.id.btnPostNeed)
    }

    private fun setupClickListeners() {
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        // --- GEMINI AI GENERATE DESCRIPTION ---
        btnGenerateAi.setOnClickListener {
            val title = etNeedTitle.text.toString().trim()
            if (title.isEmpty()) {
                Toast.makeText(this, "Please enter a Need Title first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            toggleAiLoading(true, btnGenerateAi)

            lifecycleScope.launch(Dispatchers.IO) {
                val promptText = "You are helping a rural school in India write a charity donation request. Write a professional, heartfelt 3-sentence description for a school need regarding: '$title'."
                try {
                    val response = RetrofitClient.instance.generateDescription(GEMINI_API_KEY, GeminiRequest(listOf(Content(listOf(Part(promptText))))))
                    val generatedText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    withContext(Dispatchers.Main) {
                        toggleAiLoading(false, btnGenerateAi)
                        generatedText?.let { etDescription.setText(it.trim()) }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        toggleAiLoading(false, btnGenerateAi)
                        Toast.makeText(this@AddNeedActivity, "AI Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // --- GEMINI AI ESTIMATE COST ---
        btnAiEstimate.setOnClickListener {
            val title = etNeedTitle.text.toString().trim()
            if (title.isEmpty()) return@setOnClickListener
            toggleAiLoading(true, btnAiEstimate)

            lifecycleScope.launch(Dispatchers.IO) {
                val promptText = "Estimate realistic average cost in INR for: '$title'. Respond with ONLY a raw integer number."
                try {
                    val response = RetrofitClient.instance.generateDescription(GEMINI_API_KEY, GeminiRequest(listOf(Content(listOf(Part(promptText))))))
                    val amount = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.replace(Regex("[^0-9]"), "")
                    withContext(Dispatchers.Main) {
                        toggleAiLoading(false, btnAiEstimate)
                        amount?.let {
                            etTargetCost.setText(it)
                            btnAiEstimate.text = "💰 AI Estimated: ₹$it"
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        toggleAiLoading(false, btnAiEstimate)
                    }
                }
            }
        }

        // --- POST NEED TO FIREBASE ---
        btnPostNeed.setOnClickListener {
            if (validateForm()) {
                saveNeedToFirebase()
            }
        }

        btnPriorityLow.setOnClickListener { selectPriority("Low") }
        btnPriorityMedium.setOnClickListener { selectPriority("Medium") }
        btnPriorityHigh.setOnClickListener { selectPriority("High") }
        layoutUploadArea.setOnClickListener { pickPhoto() }
    }

    private fun saveNeedToFirebase() {
        val title = etNeedTitle.text.toString().trim()
        val desc = etDescription.text.toString().trim()
        val cost = etTargetCost.text.toString().toDoubleOrNull() ?: 0.0

        // FIXED: Renamed to currentUserId for clarity
        val currentUserId = auth.currentUser?.uid ?: "anonymous"

        btnPostNeed.isEnabled = false
        btnPostNeed.text = "Uploading..."

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val imageUrls = mutableListOf<String>()

                // 1. Upload Photos to Storage
                selectedPhotos.forEach { uri ->
                    val fileName = "needs/${UUID.randomUUID()}.jpg"
                    val ref = storage.reference.child(fileName)
                    ref.putFile(uri).await()
                    val downloadUrl = ref.downloadUrl.await()
                    imageUrls.add(downloadUrl.toString())
                }

                // 2. Save Data to Firestore
                val needData = hashMapOf(
                    "title" to title,
                    "description" to desc,
                    "targetCost" to cost,
                    "currentRaised" to 0.0,
                    "priority" to selectedPriority,

                    // FIXED: Changed "schoolUid" to "userId" so ProfileFragment can find it
                    "userId" to currentUserId,

                    "images" to imageUrls,
                    "createdAt" to com.google.firebase.Timestamp.now(),
                    "status" to "open"
                )

                db.collection("needs").add(needData).await()

                withContext(Dispatchers.Main) {
                    layoutSuccess.visibility = View.VISIBLE
                    Toast.makeText(this@AddNeedActivity, "Need Posted Successfully!", Toast.LENGTH_LONG).show()
                    android.os.Handler(mainLooper).postDelayed({ finish() }, 2000)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    btnPostNeed.isEnabled = true
                    btnPostNeed.text = "POST NEED"
                    Toast.makeText(this@AddNeedActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun toggleAiLoading(loading: Boolean, button: Button) {
        progressBarAi.visibility = if (loading) View.VISIBLE else View.GONE
        button.isEnabled = !loading
    }

    private fun selectPriority(priority: String) {
        selectedPriority = priority
        listOf(btnPriorityLow, btnPriorityMedium, btnPriorityHigh).forEach {
            it.setBackgroundResource(R.drawable.bg_priority_unselected)
        }
        val selectedBtn = when (priority) {
            "Low" -> btnPriorityLow
            "Medium" -> btnPriorityMedium
            else -> btnPriorityHigh
        }
        selectedBtn.setBackgroundResource(R.drawable.bg_priority_selected)
    }

    private fun pickPhoto() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(permission), 100)
        } else {
            photoPickerLauncher.launch("image/*")
        }
    }

    private fun updatePhotoThumbnails() {
        layoutPhotoThumbnails.removeAllViews()
        layoutPhotoThumbnails.visibility = if (selectedPhotos.isEmpty()) View.GONE else View.VISIBLE
        layoutUploadArea.visibility = if (selectedPhotos.size >= 3) View.GONE else View.VISIBLE

        selectedPhotos.forEachIndexed { index, uri ->
            val imageView = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(150, 150).apply { marginEnd = 10 }
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            Glide.with(this).load(uri).into(imageView)
            layoutPhotoThumbnails.addView(imageView)
        }
    }

    private fun validateForm(): Boolean {
        if (etNeedTitle.text.isBlank() || etDescription.text.isBlank() || etTargetCost.text.isBlank() || selectedPriority.isBlank()) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }
}