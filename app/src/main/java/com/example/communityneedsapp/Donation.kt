package com.example.communityneedsapp

import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Date

@IgnoreExtraProperties // This prevents crashes if there are extra fields
data class Donation(
    val donorId: String = "",
    val donorName: String? = null, // This is the new field
    val amount: Double = 0.0,
    val target: String = "",
    val createdAt: Long = 0
)