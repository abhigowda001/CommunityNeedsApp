package com.example.communityneedsapp

import java.util.Date

data class Need(
    var title: String = "",
    var description: String = "",
    var targetCost: Double = 0.0,
    var currentRaised: Double = 0.0, // <-- Make sure this line is here!
    var priority: String = "",
    var userId: String = "",
    var images: List<String> = emptyList(),
    var createdAt: Date? = null,
    var status: String = "open"
)