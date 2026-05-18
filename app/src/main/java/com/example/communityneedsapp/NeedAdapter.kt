package com.example.communityneedsapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

interface OnDeleteClickListener {
    fun onDeleteClick(need: Need)
}

class NeedAdapter(
    private val needs: MutableList<Need>,
    private val showDelete: Boolean = false,
    private val deleteListener: OnDeleteClickListener? = null
) : RecyclerView.Adapter<NeedAdapter.NeedViewHolder>() {

    class NeedViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivNeedImage)
        val title: TextView = view.findViewById(R.id.tvTitle)
        val desc: TextView = view.findViewById(R.id.tvDescription)
        val cost: TextView = view.findViewById(R.id.tvCost)
        val priority: TextView = view.findViewById(R.id.tvPriority)
        val ivDelete: ImageView = view.findViewById(R.id.ivDelete)
        val btnDonate: Button = view.findViewById(R.id.btnDonate)

        val tvProgressText: TextView = view.findViewById(R.id.tvProgressText)
        val pbFundProgress: ProgressBar = view.findViewById(R.id.pbFundProgress)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NeedViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_need, parent, false)
        return NeedViewHolder(view)
    }

    override fun onBindViewHolder(holder: NeedViewHolder, position: Int) {
        val need = needs[position]
        holder.title.text = need.title
        holder.desc.text = need.description
        holder.cost.text = "Target: ₹${need.targetCost.toInt()}"
        holder.priority.text = need.priority.uppercase()

        // Handle Visibility for Profile Fragment vs Home Fragment
        if (showDelete) {
            holder.ivDelete.visibility = View.VISIBLE
            holder.ivDelete.setOnClickListener { deleteListener?.onDeleteClick(need) }
            holder.btnDonate.visibility = View.GONE
        } else {
            holder.ivDelete.visibility = View.GONE
            holder.btnDonate.visibility = View.VISIBLE
        }

        // Image Loading
        if (need.images.isNotEmpty()) {
            Glide.with(holder.itemView.context).load(need.images[0]).into(holder.ivImage)
        }

        // Priority Coloring
        when (need.priority.lowercase()) {
            "high" -> holder.priority.setTextColor(android.graphics.Color.RED)
            "medium" -> holder.priority.setTextColor(android.graphics.Color.parseColor("#FFA500"))
            "low" -> holder.priority.setTextColor(android.graphics.Color.GREEN)
        }

        // Progress Calculation
        val raised = need.currentRaised
        val target = need.targetCost
        holder.tvProgressText.text = "₹${raised.toInt()} / ₹${target.toInt()} Raised"

        val progressPercentage = if (target > 0) ((raised / target) * 100).toInt() else 0
        holder.pbFundProgress.progress = if (progressPercentage > 100) 100 else progressPercentage

        // Button State Logic
        if (raised >= target && target > 0) {
            holder.btnDonate.text = "Fully Funded 💚"
            holder.btnDonate.isEnabled = false
            holder.btnDonate.setBackgroundColor(android.graphics.Color.GRAY)
        } else {
            holder.btnDonate.text = "Donate ₹500"
            holder.btnDonate.isEnabled = true
            holder.btnDonate.setBackgroundColor(android.graphics.Color.parseColor("#326B4D"))
        }

        // DONATION LOGIC
        holder.btnDonate.setOnClickListener {
            val user = FirebaseAuth.getInstance().currentUser
            if (user == null) {
                Toast.makeText(holder.itemView.context, "Please login to donate", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // --- THE FIX: Create a safe name to prevent "null" ---
            val safeName = if (user.displayName.isNullOrBlank()) "Hero" else user.displayName

            holder.btnDonate.isEnabled = false
            holder.btnDonate.text = "Processing..."

            val db = FirebaseFirestore.getInstance()

            if (need.createdAt != null) {
                // Find the specific post in Firestore
                db.collection("needs")
                    .whereEqualTo("userId", need.userId)
                    .whereEqualTo("createdAt", need.createdAt)
                    .get()
                    .addOnSuccessListener { documents ->

                        if (documents.isEmpty) {
                            Toast.makeText(holder.itemView.context, "Post not found.", Toast.LENGTH_SHORT).show()
                            holder.btnDonate.isEnabled = true
                            holder.btnDonate.text = "Donate ₹500"
                            return@addOnSuccessListener
                        }

                        for (doc in documents) {
                            // 1. Update the need's raised amount
                            db.collection("needs").document(doc.id)
                                .update("currentRaised", FieldValue.increment(500.0))
                                .addOnSuccessListener {

                                    // 2. CREATE THE DONATION RECEIPT
                                    val receipt = hashMapOf(
                                        "donorId" to user.uid,
                                        "donorName" to safeName, // Saves the actual name or "Hero"
                                        "target" to need.title, // Matches Donation.kt model
                                        "amount" to 500.0,
                                        "createdAt" to System.currentTimeMillis() // Saves as Long for compatibility
                                    )

                                    db.collection("donations").add(receipt)

                                    // 3. Update the Toast to use the safe name
                                    Toast.makeText(holder.itemView.context, "🎉 ₹500 Donated! Thank you, $safeName! ❤️", Toast.LENGTH_SHORT).show()

                                    // 4. Update UI locally for instant feedback
                                    need.currentRaised += 500.0
                                    notifyItemChanged(position)
                                }
                                .addOnFailureListener {
                                    Toast.makeText(holder.itemView.context, "Update failed.", Toast.LENGTH_SHORT).show()
                                    holder.btnDonate.isEnabled = true
                                    holder.btnDonate.text = "Donate ₹500"
                                }
                        }
                    }
                    .addOnFailureListener {
                        holder.btnDonate.isEnabled = true
                        holder.btnDonate.text = "Donate ₹500"
                    }
            }
        }
    }

    override fun getItemCount() = needs.size
}