package com.example.communityneedsapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    // ── Views ──────────────────────────────────────
    private lateinit var btnRoleAlumni: LinearLayout
    private lateinit var btnRoleHeadmaster: LinearLayout
    private lateinit var tvRoleAlumniLabel: TextView
    private lateinit var tvRoleHeadmasterLabel: TextView
    private lateinit var tilName: TextInputLayout
    private lateinit var etName: TextInputEditText
    private lateinit var tilEmail: TextInputLayout
    private lateinit var etEmail: TextInputEditText
    private lateinit var tilPhone: TextInputLayout
    private lateinit var etPhone: TextInputEditText
    private lateinit var tilPassword: TextInputLayout
    private lateinit var etPassword: TextInputEditText
    private lateinit var tilConfirmPassword: TextInputLayout
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var btnRegister: MaterialButton
    private lateinit var tvLogin: TextView
    private lateinit var tvError: TextView

    // ── State ─────────────────────────────────────
    private var selectedRole = "alumni"   // default

    // ── Firebase ───────────────────────────────────
    private val auth = FirebaseAuth.getInstance()
    private val db   = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        bindViews()
        setupRoleSelector()
        setupClickListeners()
    }

    // ────────────────────────────────────────────────
    private fun bindViews() {
        btnRoleAlumni        = findViewById(R.id.btnRoleAlumni)
        btnRoleHeadmaster    = findViewById(R.id.btnRoleHeadmaster)
        tvRoleAlumniLabel    = findViewById(R.id.tvRoleAlumniLabel)
        tvRoleHeadmasterLabel = findViewById(R.id.tvRoleHeadmasterLabel)
        tilName              = findViewById(R.id.tilName)
        etName               = findViewById(R.id.etName)
        tilEmail             = findViewById(R.id.tilEmail)
        etEmail              = findViewById(R.id.etEmail)
        tilPhone             = findViewById(R.id.tilPhone)
        etPhone              = findViewById(R.id.etPhone)
        tilPassword          = findViewById(R.id.tilPassword)
        etPassword           = findViewById(R.id.etPassword)
        tilConfirmPassword   = findViewById(R.id.tilConfirmPassword)
        etConfirmPassword    = findViewById(R.id.etConfirmPassword)
        btnRegister          = findViewById(R.id.btnRegister)
        tvLogin              = findViewById(R.id.tvLogin)
        tvError              = findViewById(R.id.tvError)
    }

    // ── Role Selector (Alumni / Headmaster) ──────────
    private fun setupRoleSelector() {
        btnRoleAlumni.setOnClickListener     { selectRole("alumni") }
        btnRoleHeadmaster.setOnClickListener { selectRole("headmaster") }
        selectRole("alumni")  // default
    }

    private fun selectRole(role: String) {
        selectedRole = role

        // Visual toggle — selected = filled green, unselected = outlined
        val greenBg  = Color.parseColor("#2D6A4F")
        val whiteBg  = Color.parseColor("#FFFFFF")
        val greenText = Color.parseColor("#2D6A4F")
        val whiteText = Color.parseColor("#FFFFFF")

        if (role == "alumni") {
            btnRoleAlumni.setBackgroundColor(greenBg)
            btnRoleHeadmaster.setBackgroundColor(whiteBg)
            tvRoleAlumniLabel.setTextColor(whiteText)
            tvRoleHeadmasterLabel.setTextColor(greenText)
        } else {
            btnRoleHeadmaster.setBackgroundColor(greenBg)
            btnRoleAlumni.setBackgroundColor(whiteBg)
            tvRoleHeadmasterLabel.setTextColor(whiteText)
            tvRoleAlumniLabel.setTextColor(greenText)
        }
    }

    // ── Button Listeners ──────────────────────────────
    private fun setupClickListeners() {

        btnRegister.setOnClickListener {
            val name            = etName.text?.toString()?.trim() ?: ""
            val email           = etEmail.text?.toString()?.trim() ?: ""
            val phone           = etPhone.text?.toString()?.trim() ?: ""
            val password        = etPassword.text?.toString()?.trim() ?: ""
            val confirmPassword = etConfirmPassword.text?.toString()?.trim() ?: ""

            if (!validateInputs(name, email, password, confirmPassword)) return@setOnClickListener

            setLoading(true)

            // Step 1: Create Firebase Auth user
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val uid = auth.currentUser?.uid ?: ""

                        // Step 2: Save extra user info to Firestore
                        val userDoc = hashMapOf(
                            "uid"       to uid,
                            "name"      to name,
                            "email"     to email,
                            "phone"     to phone,
                            "role"      to selectedRole,        // "alumni" or "headmaster"
                            "createdAt" to com.google.firebase.Timestamp.now(),
                            "totalDonated" to 0.0,
                            "pledgeCount"  to 0
                        )

                        db.collection("users")
                            .document(uid)
                            .set(userDoc)
                            .addOnSuccessListener {
                                setLoading(false)
                                // Send email verification
                                auth.currentUser?.sendEmailVerification()
                                goToMain()
                            }
                            .addOnFailureListener { e ->
                                setLoading(false)
                                showError("Account created but profile save failed: ${e.message}")
                            }

                    } else {
                        setLoading(false)
                        showError(friendlyError(task.exception?.message))
                    }
                }
        }

        tvLogin.setOnClickListener {
            finish() // go back to LoginActivity
        }
    }

    // ── Validation ───────────────────────────────────
    private fun validateInputs(
        name: String,
        email: String,
        password: String,
        confirmPassword: String
    ): Boolean {
        hideError()
        var valid = true

        if (name.isEmpty()) {
            tilName.error = "Full name is required"
            valid = false
        } else { tilName.error = null }

        if (email.isEmpty()) {
            tilEmail.error = "Email is required"
            valid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.error = "Enter a valid email address"
            valid = false
        } else { tilEmail.error = null }

        if (password.isEmpty()) {
            tilPassword.error = "Password is required"
            valid = false
        } else if (password.length < 6) {
            tilPassword.error = "Password must be at least 6 characters"
            valid = false
        } else { tilPassword.error = null }

        if (confirmPassword != password) {
            tilConfirmPassword.error = "Passwords do not match"
            valid = false
        } else { tilConfirmPassword.error = null }

        return valid
    }

    // ── UI Helpers ───────────────────────────────────
    private fun setLoading(loading: Boolean) {
        btnRegister.isEnabled = !loading
        btnRegister.text = if (loading) "Creating account..." else "CREATE ACCOUNT"
    }

    private fun showError(message: String) {
        tvError.text = message
        tvError.visibility = View.VISIBLE
    }

    private fun hideError() {
        tvError.visibility = View.GONE
    }

    private fun friendlyError(raw: String?): String = when {
        raw == null                          -> "Registration failed. Please try again."
        raw.contains("already in use")      -> "This email is already registered. Try signing in."
        raw.contains("badly formatted")     -> "Invalid email address."
        raw.contains("weak-password")       -> "Password is too weak. Use at least 6 characters."
        raw.contains("network")             -> "No internet connection."
        else                                 -> "Registration failed. $raw"
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finishAffinity()  // clears back stack — user can't go back to register
    }
}