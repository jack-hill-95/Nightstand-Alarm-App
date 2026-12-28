package com.example.alarm.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmDaoTest {

    private lateinit var database: AlarmDatabase
    private lateinit var dao: AlarmDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AlarmDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.alarmDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun createAlarmEntity(
        id: Long = 0,
        hour: Int = 7,
        minute: Int = 0,
        daysOfWeek: String = "",
        label: String = "Morning",
        isEnabled: Boolean = true,
        fadeDurationSeconds: Int = 60,
        targetVolume: Float = 0.8f,
        soundUri: String = "content://alarm/default",
        whiteNoiseEnabled: Boolean = false,
        whiteNoiseDurationMinutes: Int = 30,
        isVibrateEnabled: Boolean = true,
        snoozeDurationMinutes: Int = 10
    ) = AlarmEntity(
        id = id,
        hour = hour,
        minute = minute,
        daysOfWeek = daysOfWeek,
        label = label,
        isEnabled = isEnabled,
        fadeDurationSeconds = fadeDurationSeconds,
        targetVolume = targetVolume,
        soundUri = soundUri,
        whiteNoiseEnabled = whiteNoiseEnabled,
        whiteNoiseDurationMinutes = whiteNoiseDurationMinutes,
        isVibrateEnabled = isVibrateEnabled,
        snoozeDurationMinutes = snoozeDurationMinutes
    )

    @Test
    fun insertAlarm_andGetAlarmById_persistsAllFields() = runBlocking {
        val entity = createAlarmEntity(
            hour = 6,
            minute = 45,
            daysOfWeek = "1,2,3,4,5",
            label = "Work",
            isEnabled = true,
            fadeDurationSeconds = 120,
            targetVolume = 0.9f,
            soundUri = "content://alarm/chime",
            whiteNoiseEnabled = true,
            whiteNoiseDurationMinutes = 45,
            isVibrateEnabled = false,
            snoozeDurationMinutes = 5
        )

        val insertedId = dao.insertAlarm(entity)
        assertTrue(insertedId > 0)

        val loaded = dao.getAlarmById(insertedId)
        assertNotNull(loaded)
        assertEquals(entity.copy(id = insertedId), loaded)
    }

    @Test
    fun getAlarmById_missingId_returnsNull() = runBlocking {
        assertNull(dao.getAlarmById(999L))
    }

    @Test
    fun insertAlarm_withExistingId_replacesRow() = runBlocking {
        val id = dao.insertAlarm(createAlarmEntity(label = "Original", hour = 7, minute = 0))

        dao.insertAlarm(createAlarmEntity(id = id, label = "Replaced", hour = 8, minute = 30))

        val loaded = dao.getAlarmById(id)
        assertEquals("Replaced", loaded?.label)
        assertEquals(8, loaded?.hour)
        assertEquals(30, loaded?.minute)
        assertEquals(1, dao.getAllAlarms().first().size)
    }

    @Test
    fun getAllAlarms_emptyDatabase_returnsEmptyList() = runBlocking {
        assertTrue(dao.getAllAlarms().first().isEmpty())
    }

    @Test
    fun getAllAlarms_ordersByHourAndMinuteAscending() = runBlocking {
        dao.insertAlarm(createAlarmEntity(hour = 9, minute = 15, label = "Late"))
        dao.insertAlarm(createAlarmEntity(hour = 6, minute = 30, label = "Earliest"))
        dao.insertAlarm(createAlarmEntity(hour = 9, minute = 0, label = "Nine"))
        dao.insertAlarm(createAlarmEntity(hour = 6, minute = 45, label = "Second"))

        val alarms = dao.getAllAlarms().first()
        assertEquals(listOf("Earliest", "Second", "Nine", "Late"), alarms.map { it.label })
    }

    @Test
    fun getEnabledAlarms_returnsOnlyEnabledAlarms() = runBlocking {
        val enabledId1 = dao.insertAlarm(createAlarmEntity(label = "Enabled 1", isEnabled = true))
        dao.insertAlarm(createAlarmEntity(label = "Disabled", isEnabled = false))
        val enabledId2 = dao.insertAlarm(createAlarmEntity(label = "Enabled 2", isEnabled = true))

        val enabledAlarms = dao.getEnabledAlarms()
        assertEquals(setOf(enabledId1, enabledId2), enabledAlarms.map { it.id }.toSet())
    }

    @Test
    fun updateAlarm_persistsChanges() = runBlocking {
        val id = dao.insertAlarm(createAlarmEntity(hour = 7, minute = 0, label = "Old", isEnabled = true))
        val updated = createAlarmEntity(
            id = id,
            hour = 8,
            minute = 15,
            label = "Updated",
            isEnabled = false,
            daysOfWeek = "6,7"
        )

        dao.updateAlarm(updated)

        assertEquals(updated, dao.getAlarmById(id))
    }

    @Test
    fun deleteAlarm_removesOnlyTargetAlarm() = runBlocking {
        val idToDelete = dao.insertAlarm(createAlarmEntity(label = "Delete Me"))
        val idToKeep = dao.insertAlarm(createAlarmEntity(label = "Keep Me"))

        val target = dao.getAlarmById(idToDelete)!!
        dao.deleteAlarm(target)

        assertNull(dao.getAlarmById(idToDelete))
        assertNotNull(dao.getAlarmById(idToKeep))
        assertEquals(1, dao.getAllAlarms().first().size)
    }

    @Test
    fun setAlarmEnabled_togglesFlagWithoutModifyingOtherFields() = runBlocking {
        val original = createAlarmEntity(hour = 7, minute = 20, label = "Weekday", isEnabled = true)
        val id = dao.insertAlarm(original)

        dao.setAlarmEnabled(id, false)
        val disabled = dao.getAlarmById(id)
        assertNotNull(disabled)
        assertFalse(disabled!!.isEnabled)
        assertEquals(original.copy(id = id, isEnabled = false), disabled)

        dao.setAlarmEnabled(id, true)
        val reEnabled = dao.getAlarmById(id)
        assertNotNull(reEnabled)
        assertTrue(reEnabled!!.isEnabled)
        assertEquals(original.copy(id = id, isEnabled = true), reEnabled)
    }
}
