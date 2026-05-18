package com.example.communityneedsapp

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class DonationsFragment : Fragment() {

    private lateinit var tvTotalRaised: TextView
    private lateinit var rvDonations: RecyclerView
    private lateinit var adapter: DonationAdapter
    private val donationList = mutableListOf<Donation>()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_donations, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvTotalRaised = view.findViewById(R.id.tvTotalRaised)
        rvDonations = view.findViewById(R.id.rvDonations)

        rvDonations.layoutManager = LinearLayoutManager(requireContext())
        adapter = DonationAdapter(donationList)
        rvDonations.adapter = adapter

        fetchImpactStats()
        fetchDonationHistory()
    }

    private fun fetchImpactStats() {
        db.collection("donations")
            .addSnapshotListener { value, error ->
                if (error != null) return@addSnapshotListener

                if (value != null) {
                    var totalImpact = 0.0
                    for (doc in value.documents) {
                        val amount = doc.getDouble("amount") ?: 0.0
                        totalImpact += amount
                    }
                    tvTotalRaised.text = "₹${totalImpact.toInt()}"
                }
            }
    }

    private fun fetchDonationHistory() {
        // We use a SnapshotListener to keep the list updated in real-time
        db.collection("donations")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    Log.e("FIRESTORE", "Error: ${error.message}")
                    return@addSnapshotListener
                }

                if (value != null) {
                    val tempDonationList = mutableListOf<Donation>()
                    val documents = value.documents

                    if (documents.isEmpty()) {
                        donationList.clear()
                        adapter.notifyDataSetChanged()
                        return@addSnapshotListener
                    }

                    var fetchedCount = 0

                    for (doc in documents) {
                        val donation = doc.toObject(Donation::class.java)
                        if (donation != null) {
                            // Step: Fetch the Name from the 'users' collection using donorId
                            db.collection("users").document(donation.donorId).get()
                                .addOnSuccessListener { userDoc ->
                                    val donorRealName = userDoc.getString("name") ?: "Unknown User"

                                    // Update the donation object with the real name
                                    // This requires the donorName field in your Donation.kt file
                                    val donationWithName = donation.copy(donorName = donorRealName)
                                    tempDonationList.add(donationWithName)

                                    fetchedCount++
                                    // Only update the UI once all names for the current snapshot are fetched
                                    if (fetchedCount == documents.size) {
                                        donationList.clear()
                                        donationList.addAll(tempDonationList)
                                        // Sort again by time to ensure order is preserved during async fetches
                                        donationList.sortByDescending { it.createdAt }
                                        adapter.notifyDataSetChanged()
                                    }
                                }
                                .addOnFailureListener {
                                    fetchedCount++
                                    tempDonationList.add(donation)
                                    if (fetchedCount == documents.size) {
                                        donationList.clear()
                                        donationList.addAll(tempDonationList)
                                        adapter.notifyDataSetChanged()
                                    }
                                }
                        } else {
                            fetchedCount++
                        }
                    }
                }
            }
    }
}