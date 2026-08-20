package com.example.data

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ActivityOption(
    val name: String,
    val emoji: String,
    val category: String
)

data class VibeType(
    val score: Int,
    val label: String,
    val emoji: String,
    val colorHex: Long,
    val description: String
)

data class ActivityImpact(
    val activityName: String,
    val emoji: String,
    val count: Int,
    val averageScore: Double
)

class VibeRepository(private val vibeDao: VibeDao) {

    val allEntries: Flow<List<VibeEntry>> = vibeDao.getAllEntries()

    fun getTodayEntryFlow(): Flow<VibeEntry?> {
        val todayStr = getTodayDateString()
        return vibeDao.getEntryForDate(todayStr)
    }

    suspend fun saveEntry(entry: VibeEntry): Long {
        return vibeDao.insertEntry(entry)
    }

    suspend fun deleteEntry(entry: VibeEntry) {
        vibeDao.deleteEntry(entry)
    }

    suspend fun deleteEntryById(id: Int) {
        vibeDao.deleteEntryById(id)
    }

    suspend fun getEntryCount(): Int {
        return vibeDao.getEntryCount()
    }

    companion object {
        fun getTodayDateString(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            return sdf.format(Date())
        }

        fun formatDateDisplay(dateString: String): String {
            return try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val date = sdf.parse(dateString) ?: return dateString
                val today = sdf.format(Date())
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val yesterday = sdf.format(cal.time)

                when (dateString) {
                    today -> "Today"
                    yesterday -> "Yesterday"
                    else -> {
                        val outFormat = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
                        outFormat.format(date)
                    }
                }
            } catch (e: Exception) {
                dateString
            }
        }

        val VIBE_TYPES = listOf(
            VibeType(5, "Rad", "🔥", 0xFFFF6B6B, "On top of the world! Energized and thriving."),
            VibeType(4, "Good", "😊", 0xFFFFA07A, "Feeling great, positive, and content."),
            VibeType(3, "Chill", "🧘", 0xFF4ECDC4, "Calm, steady, at peace with the flow."),
            VibeType(2, "Meh", "😐", 0xFF95A5A6, "A bit flat, uninspired, or indifferent."),
            VibeType(1, "Rough", "🌧️", 0xFF5C6B73, "Tough day, low energy or feeling stressed.")
        )

        val DEFAULT_ACTIVITIES = listOf(
            ActivityOption("Workout", "🏃", "Health"),
            ActivityOption("Work / Study", "💼", "Productivity"),
            ActivityOption("Friends", "👥", "Social"),
            ActivityOption("Music", "🎵", "Leisure"),
            ActivityOption("Reading", "📖", "Leisure"),
            ActivityOption("Gaming", "🎮", "Leisure"),
            ActivityOption("Nature Walk", "🌿", "Health"),
            ActivityOption("Meditation", "🧘", "Mind"),
            ActivityOption("Good Meal", "🥗", "Health"),
            ActivityOption("Art / Craft", "🎨", "Creative"),
            ActivityOption("Movies", "🍿", "Leisure"),
            ActivityOption("Deep Sleep", "😴", "Health"),
            ActivityOption("Shopping", "🛍️", "Life"),
            ActivityOption("Travel", "✈️", "Life"),
            ActivityOption("Family Time", "🏠", "Social")
        )

        val PROMPTS = listOf(
            "What made your vibe peak today?",
            "What shifted your energy for the better?",
            "What are you grateful for right now?",
            "How did you take care of yourself today?",
            "What brought a smile to your face today?",
            "What challenged you and how did you overcome it?"
        )
    }

    // Calculate current consecutive logging streak in days
    fun calculateStreak(entries: List<VibeEntry>): Int {
        if (entries.isEmpty()) return 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val loggedDates = entries.map { it.dateString }.toSet()

        var streak = 0
        val cal = Calendar.getInstance()

        // Check today first, if not logged today check starting yesterday
        val todayStr = sdf.format(cal.time)
        if (!loggedDates.contains(todayStr)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterdayStr = sdf.format(cal.time)
            if (!loggedDates.contains(yesterdayStr)) {
                return 0
            }
        }

        while (true) {
            val dateStr = sdf.format(cal.time)
            if (loggedDates.contains(dateStr)) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    // Calculate top activities correlated with high vibe scores
    fun calculateActivityImpacts(entries: List<VibeEntry>): List<ActivityImpact> {
        if (entries.isEmpty()) return emptyList()

        val activityMap = mutableMapOf<String, MutableList<Int>>()
        val emojiMap = mutableMapOf<String, String>()

        // Map activities from options
        DEFAULT_ACTIVITIES.forEach { emojiMap[it.name] = it.emoji }

        entries.forEach { entry ->
            if (entry.activities.isNotBlank()) {
                val tags = entry.activities.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                tags.forEach { tag ->
                    activityMap.getOrPut(tag) { mutableListOf() }.add(entry.vibeScore)
                }
            }
        }

        return activityMap.map { (name, scores) ->
            val emoji = emojiMap[name] ?: "✨"
            val avg = scores.average()
            ActivityImpact(name, emoji, scores.size, avg)
        }.sortedByDescending { it.averageScore }
    }
}
