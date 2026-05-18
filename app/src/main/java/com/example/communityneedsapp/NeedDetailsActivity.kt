package com.example.communityneedsapp

import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class NeedDetailsActivity : AppCompatActivity() {

    // View declarations matching your XML
    private lateinit var ivDetailImage: ImageView
    private lateinit var btnBack: ImageButton
    private lateinit var tvTitle: TextView
    private lateinit var tvDesc: TextView
    private lateinit var tvCost: TextView
    private lateinit var btnSupport: Button

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_need_details)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 1. Initialize Views (Matches your XML exactly)
        ivDetailImage = findViewById(R.id.ivDetailImage)
        btnBack = findViewById(R.id.btnBackDetail)
        tvTitle = findViewById(R.id.tvDetailTitle)
        tvDesc = findViewById(R.id.tvDetailDesc)
        tvCost = findViewById(R.id.tvDetailCost)
        btnSupport = findViewById(R.id.btnSupport)

        // 2. Load Data from Intent (Passed from the list)
        val needTitle = intent.getStringExtra("NEED_TITLE") ?: "Unknown Need"
        val needDesc = intent.getStringExtra("NEED_DESC") ?: "No description provided."
        val needCost = intent.getStringExtra("NEED_COST") ?: "₹0"

        tvTitle.text = needTitle
        tvDesc.text = needDesc
        tvCost.text = "Target: $needCost"

        // 3. Back Button logic
        btnBack.setOnClickListener { finish() }

        // 4. Support Button logic
        btnSupport.setOnClickListener {
            processDonation(needTitle)
        }
    }

    private fun processDonation(target: String) {
        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(this, "Login required", Toast.LENGTH_SHORT).show()
            return
        }

        // This saves your name (Rocky) directly to the donation record
        val donationData = hashMapOf(
            "donorId" to user.uid,
            "donorName" to user.displayName,
            "amount" to 500.0, // Hardcoded for now, or get from an EditText
            "target" to target,
            "createdAt" to System.currentTimeMillis()
        )

        db.collection("donations")
            .add(donationData)
            .addOnSuccessListener {
                Toast.makeText(this, "Thank you, ${user.displayName}! ❤️", Toast.LENGTH_LONG).show()
                finish() // Go back after donating
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}