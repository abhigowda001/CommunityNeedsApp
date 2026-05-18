package com.example.communityneedsapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth

class ForgotPasswordActivity : AppCompatActivity() {

    // ── Views ──────────────────────────────────────
    private lateinit var tilEmail: TextInputLayout
    private lateinit var etEmail: TextInputEditText
    private lateinit var btnResetPassword: MaterialButton
    private lateinit var tvBackToLogin: TextView
    private lateinit var tvError: TextView
    private lateinit var layoutSuccess: LinearLayout
    private lateinit var tvSuccessEmail: TextView

    // ── Firebase ───────────────────────────────────
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)
        bindViews()
        setupClickListeners()
    }

    // ────────────────────────────────────────────────
    private fun bindViews() {
        tilEmail         = findViewById(R.id.tilEmail)
        etEmail          = findViewById(R.id.etEmail)
        btnResetPassword = findViewById(R.id.btnResetPassword)
        tvBackToLogin    = findViewById(R.id.tvBackToLogin)
        tvError          = findViewById(R.id.tvError)
        layoutSuccess    = findViewById(R.id.layoutSuccess)
        tvSuccessEmail   = findViewById(R.id.tvSuccessEmail)
    }

    // ────────────────────────────────────────────────
    private fun setupClickListeners() {

        btnResetPassword.setOnClickListener {
            val email = etEmail.text?.toString()?.trim() ?: ""

            // Validate
            if (email.isEmpty()) {
                tilEmail.error = "Please enter your email address"
                return@setOnClickListener
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tilEmail.error = "Enter a valid email address"
                return@setOnClickListener
            }
            tilEmail.error = null
            hideError()

            setLoading(true)

            // ── Firebase sends the reset email ──
            auth.sendPasswordResetEmail(email)
                .addOnCompleteListener { task ->
                    setLoading(false)
                    if (task.isSuccessful) {
                        // Show success state
                        showSuccess(email)
                    } else {
                        val msg = task.exception?.message ?: ""
                        showError(
                            when {
                                msg.contains("no user")  -> "No account found with this email."
                                msg.contains("network")  -> "No internet connection."
                                else                     -> "Failed to send email. Please try again."
                            }
                        )
                    }
                }
        }

        tvBackToLogin.setOnClickListener {
            // Navigate back to Login
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
        }
    }

    // ── Show success card ────────────────────────────
    private fun showSuccess(email: String) {
        layoutSuccess.visibility = View.VISIBLE
        tvSuccessEmail.text =
            "A reset link was sent to $email\n\nCheck your inbox (and spam folder). " +
                    "Click the link to set a new password."

        btnResetPassword.text = "Email Sent ✓"
        btnResetPassword.isEnabled = false
        etEmail.isEnabled = false
    }

    // ── UI Helpers ───────────────────────────────────
    private fun setLoading(loading: Boolean) {
        btnResetPassword.isEnabled = !loading
        btnResetPassword.text = if (loading) "Sending..." else "SEND RESET LINK"
    }

    private fun showError(message: String) {
        tvError.text = message
        tvError.visibility = View.VISIBLE
    }

    private fun hideError() {
        tvError.visibility = View.GONE
    }
}