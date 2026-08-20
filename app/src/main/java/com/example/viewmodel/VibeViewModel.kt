package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityImpact
import com.example.data.VibeDatabase
import com.example.data.VibeEntry
import com.example.data.VibeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class VibeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VibeRepository

    val allEntries: StateFlow<List<VibeEntry>>
    val todayEntry: StateFlow<VibeEntry?>

    // Draft check-in state
    private val _draftScore = MutableStateFlow(4)
    val draftScore = _draftScore.asStateFlow()

    private val _draftEnergy = MutableStateFlow(3)
    val draftEnergy = _draftEnergy.asStateFlow()

    private val _selectedActivities = MutableStateFlow<Set<String>>(emptySet())
    val selectedActivities = _selectedActivities.asStateFlow()

    private val _draftPrompt = MutableStateFlow(VibeRepository.PROMPTS.first())
    val draftPrompt = _draftPrompt.asStateFlow()

    private val _draftResponse = MutableStateFlow("")
    val draftResponse = _draftResponse.asStateFlow()

    private val _draftNote = MutableStateFlow("")
    val draftNote = _draftNote.asStateFlow()

    // History Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedMoodFilter = MutableStateFlow<Int?>(null) // null = all
    val selectedMoodFilter = _selectedMoodFilter.asStateFlow()

    // Filtered entries for History tab
    val filteredEntries: StateFlow<List<VibeEntry>>

    // Analytics
    val currentStreak: StateFlow<Int>
    val averageScore: StateFlow<Double>
    val activityImpacts: StateFlow<List<ActivityImpact>>

    init {
        val vibeDao = VibeDatabase.getDatabase(application).vibeDao()
        repository = VibeRepository(vibeDao)

        allEntries = repository.allEntries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        todayEntry = repository.getTodayEntryFlow().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

        currentStreak = allEntries.map { repository.calculateStreak(it) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

        averageScore = allEntries.map { entries ->
            if (entries.isEmpty()) 0.0 else entries.map { it.vibeScore }.average()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

        activityImpacts = allEntries.map { entries ->
            repository.calculateActivityImpacts(entries)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        filteredEntries = combine(allEntries, _searchQuery, _selectedMoodFilter) { entries, query, moodFilter ->
            entries.filter { entry ->
                val matchesMood = moodFilter == null || entry.vibeScore == moodFilter
                val matchesQuery = query.isBlank() ||
                        entry.note.contains(query, ignoreCase = true) ||
                        entry.promptResponse.contains(query, ignoreCase = true) ||
                        entry.activities.contains(query, ignoreCase = true) ||
                        entry.vibeLabel.contains(query, ignoreCase = true)
                matchesMood && matchesQuery
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Seed initial mock data if empty on first launch
        viewModelScope.launch {
            if (repository.getEntryCount() == 0) {
                seedSampleData()
            }
        }

        // Observe today's entry to sync draft if user has already checked in
        viewModelScope.launch {
            todayEntry.collect { entry ->
                if (entry != null) {
                    _draftScore.value = entry.vibeScore
                    _draftEnergy.value = entry.energyLevel
                    _selectedActivities.value = entry.activities.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                    _draftPrompt.value = entry.promptQuestion.ifBlank { VibeRepository.PROMPTS.first() }
                    _draftResponse.value = entry.promptResponse
                    _draftNote.value = entry.note
                }
            }
        }
    }

    fun setScore(score: Int) {
        _draftScore.value = score
    }

    fun setEnergy(energy: Int) {
        _draftEnergy.value = energy
    }

    fun toggleActivity(activityName: String) {
        val current = _selectedActivities.value.toMutableSet()
        if (current.contains(activityName)) {
            current.remove(activityName)
        } else {
            current.add(activityName)
        }
        _selectedActivities.value = current
    }

    fun setPrompt(prompt: String) {
        _draftPrompt.value = prompt
    }

    fun setResponse(response: String) {
        _draftResponse.value = response
    }

    fun setNote(note: String) {
        _draftNote.value = note
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setMoodFilter(mood: Int?) {
        _selectedMoodFilter.value = if (_selectedMoodFilter.value == mood) null else mood
    }

    fun saveTodayCheckIn() {
        viewModelScope.launch {
            val score = _draftScore.value
            val vibeType = VibeRepository.VIBE_TYPES.find { it.score == score }
                ?: VibeRepository.VIBE_TYPES[1]

            val todayStr = VibeRepository.getTodayDateString()
            val existing = todayEntry.value

            val entry = VibeEntry(
                id = existing?.id ?: 0,
                timestamp = System.currentTimeMillis(),
                dateString = todayStr,
                vibeScore = score,
                vibeLabel = vibeType.label,
                vibeEmoji = vibeType.emoji,
                energyLevel = _draftEnergy.value,
                activities = _selectedActivities.value.joinToString(", "),
                promptQuestion = _draftPrompt.value,
                promptResponse = _draftResponse.value,
                note = _draftNote.value,
                colorHex = vibeType.colorHex
            )

            repository.saveEntry(entry)
        }
    }

    fun deleteEntry(entry: VibeEntry) {
        viewModelScope.launch {
            repository.deleteEntry(entry)
        }
    }

    private suspend fun seedSampleData() {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()

        val sampleEntries = listOf(
            Triple(1, 5, "Rad" to "🔥"),
            Triple(2, 4, "Good" to "😊"),
            Triple(3, 4, "Good" to "😊"),
            Triple(4, 3, "Chill" to "🧘"),
            Triple(5, 5, "Rad" to "🔥"),
            Triple(6, 2, "Meh" to "😐"),
            Triple(7, 4, "Good" to "😊")
        )

        sampleEntries.forEach { (daysAgo, score, labelEmoji) ->
            val sampleCal = Calendar.getInstance()
            sampleCal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val dateStr = sdf.format(sampleCal.time)
            val vibeType = VibeRepository.VIBE_TYPES.find { it.score == score }
                ?: VibeRepository.VIBE_TYPES[1]

            val (activities, response, note) = when (daysAgo) {
                1 -> Triple("Workout, Friends, Music", "Finished a 5k run with Alex and listened to new indie tracks!", "Great energy overall!")
                2 -> Triple("Work / Study, Coffee / Tea, Reading", "Solved a tricky coding bug and enjoyed morning espresso.", "Productive vibe.")
                3 -> Triple("Nature Walk, Meditation, Good Meal", "Walked by the lake and cooked a homemade pasta.", "Peaceful evening.")
                4 -> Triple("Gaming, Movies", "Played chill coop games with friends.", "Cozy lowkey day.")
                5 -> Triple("Workout, Art / Craft, Music", "Created new artwork for my portfolio and jammed out.", "Peak creative high!")
                6 -> Triple("Work / Study", "Lots of meetings and rain outside.", "Felt a bit drained.")
                else -> Triple("Friends, Good Meal", "Dinner date at a cozy bistro.", "Nice vibe.")
            }

            val entry = VibeEntry(
                timestamp = sampleCal.timeInMillis,
                dateString = dateStr,
                vibeScore = score,
                vibeLabel = vibeType.label,
                vibeEmoji = vibeType.emoji,
                energyLevel = (3..5).random(),
                activities = activities,
                promptQuestion = VibeRepository.PROMPTS[(daysAgo - 1) % VibeRepository.PROMPTS.size],
                promptResponse = response,
                note = note,
                colorHex = vibeType.colorHex
            )
            repository.saveEntry(entry)
        }
    }
}
