package com.example.communityneedsapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class LoginActivity : AppCompatActivity() {

    // ── Views ──────────────────────────────────────
    private lateinit var tilEmail: TextInputLayout
    private lateinit var etEmail: TextInputEditText
    private lateinit var tilPassword: TextInputLayout
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var btnGoogleSignIn: MaterialButton
    private lateinit var tvForgotPassword: TextView
    private lateinit var tvRegister: TextView
    private lateinit var tvError: TextView

    // ── Firebase ────────────────────────────────────
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    companion object {
        private const val RC_SIGN_IN = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ── If already logged in, go straight to MainActivity ──
        auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) {
            goToMain()
            return
        }

        setContentView(R.layout.activity_login)
        bindViews()
        setupGoogleSignIn()
        setupClickListeners()
    }

    private fun bindViews() {
        tilEmail        = findViewById(R.id.tilEmail)
        etEmail         = findViewById(R.id.etEmail)
        tilPassword     = findViewById(R.id.tilPassword)
        etPassword      = findViewById(R.id.etPassword)
        btnLogin        = findViewById(R.id.btnLogin)
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn)
        tvForgotPassword = findViewById(R.id.tvForgotPassword)
        tvRegister      = findViewById(R.id.tvRegister)
        tvError         = findViewById(R.id.tvError)
    }

    private fun setupGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    private fun setupClickListeners() {

        // ── Email / Password Login ──
        btnLogin.setOnClickListener {
            val email    = etEmail.text?.toString()?.trim() ?: ""
            val password = etPassword.text?.toString()?.trim() ?: ""

            if (!validateInputs(email, password)) return@setOnClickListener

            setLoading(true)
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    setLoading(false)
                    if (task.isSuccessful) {
                        goToMain()
                    } else {
                        showError(friendlyError(task.exception?.message))
                    }
                }
        }

        // ── UPDATED: Google Sign-In (Forces Account Picker) ──
        btnGoogleSignIn.setOnClickListener {
            // This clears the previous Google session so the pop-up appears
            googleSignInClient.signOut().addOnCompleteListener {
                val signInIntent = googleSignInClient.signInIntent
                startActivityForResult(signInIntent, RC_SIGN_IN)
            }
        }

        tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == RC_SIGN_IN) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            try {
                val account = task.getResult(ApiException::class.java)
                firebaseAuthWithGoogle(account.idToken!!)
            } catch (e: ApiException) {
                showError("Google sign-in failed: ${e.message}")
            }
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        setLoading(true)
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                setLoading(false)
                if (task.isSuccessful) {
                    goToMain()
                } else {
                    showError(friendlyError(task.exception?.message))
                }
            }
    }

    private fun validateInputs(email: String, password: String): Boolean {
        hideError()
        var valid = true
        if (email.isEmpty()) {
            tilEmail.error = "Email is required"
            valid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.error = "Enter a valid email"
            valid = false
        } else {
            tilEmail.error = null
        }

        if (password.isEmpty()) {
            tilPassword.error = "Password is required"
            valid = false
        } else if (password.length < 6) {
            tilPassword.error = "Password must be at least 6 characters"
            valid = false
        } else {
            tilPassword.error = null
        }
        return valid
    }

    private fun setLoading(loading: Boolean) {
        btnLogin.isEnabled = !loading
        btnGoogleSignIn.isEnabled = !loading
        btnLogin.text = if (loading) "Signing in..." else "SIGN IN"
    }

    private fun showError(message: String) {
        tvError.text = message
        tvError.visibility = View.VISIBLE
    }

    private fun hideError() {
        tvError.visibility = View.GONE
    }

    private fun friendlyError(raw: String?): String = when {
        raw == null                          -> "Something went wrong. Try again."
        raw.contains("password")            -> "Incorrect password. Please try again."
        raw.contains("no user")             -> "No account found. Please register first."
        raw.contains("badly formatted")     -> "Invalid email address."
        raw.contains("blocked")             -> "Too many attempts. Try again later."
        raw.contains("network")             -> "No internet connection."
        else                                 -> "Login failed. $raw"
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}