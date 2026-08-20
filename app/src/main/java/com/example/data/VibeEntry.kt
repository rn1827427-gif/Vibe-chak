package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vibe_entries")
data class VibeEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val dateString: String, // Format: YYYY-MM-DD
    val vibeScore: Int, // 1 (Rough) to 5 (Rad)
    val vibeLabel: String, // e.g. "Rad", "Good", "Chill", "Meh", "Rough"
    val vibeEmoji: String, // e.g. "🔥", "😊", "🧘", "😐", "🌧️"
    val energyLevel: Int = 3, // 1 (Low) to 5 (High)
    val activities: String = "", // Comma separated tags e.g. "Gym, Work, Music"
    val promptQuestion: String = "What made your vibe today?",
    val promptResponse: String = "",
    val note: String = "",
    val colorHex: Long = 0xFF6750A4
)
