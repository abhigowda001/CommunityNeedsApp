package com.example.communityneedsapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigationView)
        val fabAdd = findViewById<FloatingActionButton>(R.id.fab_add)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        // 1. Set the default fragment (Home) when the app starts
        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
        }

        // 2. Handle Bottom Navigation clicks
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.nav_needs -> {
                    // This handles the new "Needs" tab you added
                    loadFragment(NeedsFragment())
                    true
                }
                R.id.nav_donations -> {
                    loadFragment(DonationsFragment())
                    true
                }
                R.id.nav_profile -> {
                    loadFragment(ProfileFragment())
                    true
                }
                R.id.nav_placeholder -> {
                    // Do nothing when clicking the gap under the Green Square
                    false
                }
                else -> false
            }
        }

        // 3. Keep the Floating Action Button logic
        fabAdd.setOnClickListener {
            startActivity(Intent(this, AddNeedActivity::class.java))
        }

        // 4. Logout Logic
        btnLogout.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    // 5. Helper function to swap fragments
    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}