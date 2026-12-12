package com.msgguard.alerts

import com.msgguard.model.AlertRecord
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Today's warnings, kept in a JSON file on the device only (no message text).
 * Records not from today (in [zone]) are dropped on every read and write.
 */
class AlertStore(
    private val file: File,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private val lock = Any()
    private val serializer = ListSerializer(AlertRecord.serializer())
    private val _alerts = MutableStateFlow<List<AlertRecord>>(emptyList())

    /** Today's alerts, oldest first. Call [today] to refresh after midnight. */
    val alerts: StateFlow<List<AlertRecord>> = _alerts.asStateFlow()

    init {
        today()
    }

    /** Reads today's alerts, dropping (and persisting the drop of) older ones. */
    fun today(): List<AlertRecord> = synchronized(lock) {
        val all = load()
        val kept = all.filter(::isToday)
        if (kept.size != all.size) save(kept)
        _alerts.value = kept
        kept
    }

    fun add(record: AlertRecord) = synchronized(lock) {
        val kept = load().filter(::isToday).filter { it.id != record.id }
        val updated = if (isToday(record)) kept + record else kept
        save(updated)
        _alerts.value = updated
    }

    /** Marks one alert as handled. */
    fun acknowledge(id: Long) = synchronized(lock) {
        val updated = load().filter(::isToday).map { if (it.id == id) it.copy(acknowledged = true) else it }
        save(updated)
        _alerts.value = updated
    }

    private fun isToday(record: AlertRecord): Boolean = dayOf(record.time) == dayOf(clock())

    private fun dayOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    private fun load(): List<AlertRecord> {
        if (!file.exists()) return emptyList()
        return try {
            json.decodeFromString(serializer, file.readText())
        } catch (_: IOException) {
            emptyList()
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    private fun save(records: List<AlertRecord>) {
        try {
            file.parentFile?.mkdirs()
            val tmp = File(file.path + ".tmp")
            tmp.writeText(json.encodeToString(serializer, records))
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
        } catch (_: IOException) {
            // Keep the in-memory list; the next write retries.
        }
    }

    companion object {
        const val FILE_NAME = "alerts-today.json"
        private val json = Json { ignoreUnknownKeys = true }
    }
}
