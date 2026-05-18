package com.example.communityneedsapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DonationAdapter(private val donationList: List<Donation>) :
    RecyclerView.Adapter<DonationAdapter.DonationViewHolder>() {

    class DonationViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDetail: TextView = view.findViewById(R.id.tvDonationDetail)
        val tvTarget: TextView = view.findViewById(R.id.tvDonationTarget)
        val tvAmount: TextView = view.findViewById(R.id.tvDonationAmount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DonationViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_donation, parent, false)
        return DonationViewHolder(view)
    }

    override fun onBindViewHolder(holder: DonationViewHolder, position: Int) {
        val donation = donationList[position]

        // Logic to determine the display name
        val displayName = if (!donation.donorName.isNullOrEmpty()) {
            // Use the real name from Firestore (e.g., Rocky)
            donation.donorName
        } else {
            // Fallback to Short ID if name isn't fetched yet
            val shortId = if (donation.donorId.length > 4) donation.donorId.takeLast(4) else donation.donorId
            "User ...$shortId"
        }

        // Set the text to the UI
        holder.tvDetail.text = "$displayName donated"

        // Using needTitle or target based on your data class
        // Change it to this:
        holder.tvTarget.text = "to ${donation.target}"
        holder.tvAmount.text = "+₹${donation.amount.toInt()}"
    }

    override fun getItemCount() = donationList.size
}