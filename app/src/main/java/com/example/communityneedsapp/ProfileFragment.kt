package com.example.communityneedsapp

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class ProfileFragment : Fragment() {

    private lateinit var rvMyNeeds: RecyclerView
    private lateinit var adapter: NeedAdapter
    private val myNeedsList = mutableListOf<Need>()

    private lateinit var tvPostCount: TextView
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileStatus: TextView
    private lateinit var tvRole: TextView // Added for the Role box

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Initialize Views
        rvMyNeeds = view.findViewById(R.id.rvMyNeeds)
        tvPostCount = view.findViewById(R.id.tvPostCount)
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileStatus = view.findViewById(R.id.tvProfileStatus)
        tvRole = view.findViewById(R.id.tvRole) // Ensure this ID exists in your XML

        rvMyNeeds.layoutManager = LinearLayoutManager(requireContext())

        // 2. Setup adapter with Delete functionality
        adapter = NeedAdapter(myNeedsList, showDelete = true, object : OnDeleteClickListener {
            override fun onDeleteClick(need: Need) {
                showDeleteDialog(need)
            }
        })

        rvMyNeeds.adapter = adapter

        // 3. Load User Data
        fetchUserProfile()
        fetchMyNeeds()
    }

    private fun fetchUserProfile() {
        val currentUser = auth.currentUser ?: return
        val uid = currentUser.uid

        // IMMEDIATE UPDATE: Use Google Profile data while Firestore loads
        tvProfileName.text = currentUser.displayName ?: "User"

        // SYNC FROM FIRESTORE: Get "Rocky", "Alumni", etc.
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    // Update Name from DB (e.g., "Rocky")
                    val dbName = document.getString("name")
                    if (!dbName.isNullOrEmpty()) {
                        tvProfileName.text = dbName
                    }

                    // Update Role from DB (e.g., "alumni")
                    val dbRole = document.getString("role")
                    if (!dbRole.isNullOrEmpty()) {
                        tvRole.text = dbRole.replaceFirstChar { it.uppercase() }
                    }
                } else {
                    // If user document doesn't exist yet, create it
                    saveUserToFirestore(currentUser)
                }
            }

        // DYNAMIC LEVEL: Based on donation amounts
        db.collection("donations")
            .whereEqualTo("donorId", uid)
            .addSnapshotListener { value, error ->
                if (error != null || value == null) return@addSnapshotListener

                var totalDonated = 0.0
                for (doc in value.documents) {
                    totalDonated += doc.getDouble("amount") ?: 0.0
                }

                val rank = when {
                    totalDonated >= 5000 -> "👑 Gold Donor"
                    totalDonated >= 1500 -> "✨ Silver Donor"
                    totalDonated > 0 -> "🌱 Bronze Donor"
                    else -> "New Supporter"
                }

                tvProfileStatus.text = "Level: $rank"
            }
    }

    private fun saveUserToFirestore(user: com.google.firebase.auth.FirebaseUser) {
        val userData = hashMapOf(
            "name" to user.displayName,
            "email" to user.email,
            "uid" to user.uid,
            "role" to "user", // Default role
            "totalDonated" to 0
        )
        db.collection("users").document(user.uid).set(userData)
    }

    private fun fetchMyNeeds() {
        val currentUserId = auth.currentUser?.uid ?: return

        db.collection("needs")
            .whereEqualTo("userId", currentUserId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                if (error != null || value == null) return@addSnapshotListener

                myNeedsList.clear()
                for (doc in value.documents) {
                    val need = doc.toObject(Need::class.java)
                    if (need != null) myNeedsList.add(need)
                }
                adapter.notifyDataSetChanged()

                if (::tvPostCount.isInitialized) {
                    tvPostCount.text = myNeedsList.size.toString()
                }
            }
    }

    private fun showDeleteDialog(need: Need) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Post")
            .setMessage("Are you sure? This action cannot be undone.")
            .setPositiveButton("Delete") { dialog, _ ->
                deleteFromFirebase(need)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun deleteFromFirebase(need: Need) {
        if (need.createdAt == null) return

        db.collection("needs")
            .whereEqualTo("userId", need.userId)
            .whereEqualTo("createdAt", need.createdAt)
            .get()
            .addOnSuccessListener { documents ->
                for (doc in documents) {
                    db.collection("needs").document(doc.id).delete()
                        .addOnSuccessListener {
                            Toast.makeText(requireContext(), "Deleted 🗑️", Toast.LENGTH_SHORT).show()
                            val position = myNeedsList.indexOf(need)
                            if (position != -1) {
                                myNeedsList.removeAt(position)
                                adapter.notifyItemRemoved(position)
                                tvPostCount.text = myNeedsList.size.toString()
                            }
                        }
                }
            }
    }
}