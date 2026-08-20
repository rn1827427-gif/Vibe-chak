package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.VibeDao
import com.example.data.VibeDatabase
import com.example.data.VibeEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var db: VibeDatabase
  private lateinit var dao: VibeDao

  @Before
  fun createDb() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, VibeDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    dao = db.vibeDao()
  }

  @After
  @Throws(IOException::class)
  fun closeDb() {
    db.close()
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Vibe Check", appName)
  }

  @Test
  fun `insert and retrieve vibe entry`() = runBlocking {
    val entry = VibeEntry(
      dateString = "2026-08-14",
      vibeScore = 5,
      vibeLabel = "Rad",
      vibeEmoji = "🔥",
      energyLevel = 4,
      activities = "Exercise, Creative, Reading",
      promptQuestion = "What made you smile today?",
      promptResponse = "Finished a great workout session!",
      note = "Feeling energized",
      colorHex = 0xFFFF6B6B
    )

    val id = dao.insertEntry(entry)
    assertTrue(id > 0)

    val entries = dao.getAllEntries().first()
    assertEquals(1, entries.size)
    assertEquals("Rad", entries[0].vibeLabel)
    assertEquals("Exercise, Creative, Reading", entries[0].activities)
    assertEquals("Finished a great workout session!", entries[0].promptResponse)

    val fetchedByDate = dao.getEntryForDate("2026-08-14").first()
    assertNotNull(fetchedByDate)
    assertEquals(5, fetchedByDate?.vibeScore)
  }

  @Test
  fun `viewmodel saves and retrieves daily mood entries`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>() as android.app.Application
    val viewModel = com.example.viewmodel.VibeViewModel(context)

    viewModel.setScore(5)
    viewModel.setEnergy(4)
    viewModel.toggleActivity("Workout")
    viewModel.toggleActivity("Reading")
    viewModel.setPrompt("What made you smile today?")
    viewModel.setResponse("Great progress on my goals!")
    viewModel.setNote("Positive vibe all day.")

    viewModel.saveTodayCheckIn()

    // Wait for the flow to emit
    kotlinx.coroutines.delay(200)

    val today = viewModel.todayEntry.value
    assertNotNull(today)
    assertEquals(5, today?.vibeScore)
    assertEquals("What made you smile today?", today?.promptQuestion)
    assertEquals("Great progress on my goals!", today?.promptResponse)
    assertEquals("Positive vibe all day.", today?.note)
    assertTrue(today?.activities?.contains("Workout") == true)
    assertTrue(today?.activities?.contains("Reading") == true)
  }
}

