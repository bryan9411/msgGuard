package com.msgguard.alerts

import com.msgguard.model.AlertRecord
import com.msgguard.model.VerdictLevel
import java.io.File
import java.nio.file.Files
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertStoreTest {
    private val zone = ZoneId.of("Asia/Taipei")
    private val dir: File = Files.createTempDirectory("alerts").toFile()
    private val file = File(dir, AlertStore.FILE_NAME)

    private fun at(day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private var now = at(10, 9)
    private fun store() = AlertStore(file, clock = { now }, zone = zone)

    private fun record(id: Long, time: Long) = AlertRecord(
        id = id,
        sourceApp = "com.google.android.apps.messaging",
        time = time,
        level = VerdictLevel.SCAM,
        reason = "冒充郵局要求點連結",
        domain = "post-tw.top",
    )

    @After
    fun cleanup() {
        dir.deleteRecursively()
    }

    @Test
    fun addThenRead_returnsRecords_andPersists() {
        val store = store()
        store.add(record(1, at(10, 8)))
        store.add(record(2, at(10, 9)))

        assertEquals(listOf(1L, 2L), store.alerts.value.map { it.id })
        assertEquals(listOf(1L, 2L), store().today().map { it.id })
    }

    @Test
    fun sameIdTwice_keptOnce() {
        val store = store()
        store.add(record(1, at(10, 8)))
        store.add(record(1, at(10, 8)))
        assertEquals(1, store.today().size)
    }

    @Test
    fun acknowledge_marksOnlyThatRecord_andPersists() {
        val store = store()
        store.add(record(1, at(10, 8)))
        store.add(record(2, at(10, 9)))
        store.acknowledge(1)

        assertEquals(listOf(true, false), store.alerts.value.map { it.acknowledged })
        assertEquals(listOf(true, false), store().today().map { it.acknowledged })
    }

    @Test
    fun nextDay_listIsEmpty_andFileCleared() {
        val store = store()
        store.add(record(1, at(10, 23, 59)))

        now = at(11, 0, 1)
        assertTrue(store.today().isEmpty())
        assertTrue(store.alerts.value.isEmpty())
        assertEquals("[]", file.readText())
    }

    @Test
    fun nextDay_addDropsYesterday() {
        val store = store()
        store.add(record(1, at(10, 10)))

        now = at(11, 8)
        store.add(record(2, at(11, 8)))
        assertEquals(listOf(2L), store.today().map { it.id })
    }

    @Test
    fun storedJson_hasNoMessageText() {
        store().add(record(1, at(10, 8)))
        val json = file.readText()
        assertFalse(json.contains("\"text\""))
        assertFalse(json.contains("\"title\""))
        assertEquals(
            setOf("id", "sourceApp", "time", "level", "reason", "domain"),
            Regex("\"(\\w+)\":").findAll(json).map { it.groupValues[1] }.toSet(),
        )
    }

    @Test
    fun corruptFile_readsAsEmpty() {
        file.writeText("not json")
        assertTrue(store().today().isEmpty())
    }
}
