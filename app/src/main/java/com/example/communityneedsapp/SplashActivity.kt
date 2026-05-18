package com.example.communityneedsapp

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // 2000 milliseconds = 2 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                checkUserStatus()
            } catch (e: Exception) {
                // This will tell us if the transition itself is failing
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }, 2000)
    }

    private fun checkUserStatus() {
        val currentUser = FirebaseAuth.getInstance().currentUser

        val intent = if (currentUser != null) {
            // Use this@SplashActivity to be explicit about the context
            Intent(this@SplashActivity, MainActivity::class.java)
        } else {
            Intent(this@SplashActivity, LoginActivity::class.java)
        }

        startActivity(intent)
        finish() // Closes SplashActivity so it's removed from the backstack
    }
}