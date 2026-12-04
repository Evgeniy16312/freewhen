package com.freewhen.data.calendar

import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceBusyBlock(
    val startAt: Instant,
    val endAt: Instant,
    val externalKey: String,
)

sealed class DeviceBusyReadResult {
    data class Success(val blocks: List<DeviceBusyBlock>) : DeviceBusyReadResult()
    /** Provider/permission/OEM failure — callers must not treat as "no busy". */
    data object Failed : DeviceBusyReadResult()
}

/**
 * Reads busy intervals from device calendars (incl. synced Google calendars).
 * Titles/notes are never read into MyTime — only time ranges.
 */
@Singleton
class DeviceCalendarBusyReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED

    fun readBusy(
        fromInclusive: Instant,
        toExclusive: Instant,
        maxBlocks: Int = MAX_BLOCKS,
    ): DeviceBusyReadResult {
        if (!hasPermission()) return DeviceBusyReadResult.Failed
        if (!toExclusive.isAfter(fromInclusive)) {
            return DeviceBusyReadResult.Success(emptyList())
        }

        val zone = ZoneId.systemDefault()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also { builder ->
            ContentUris.appendId(builder, fromInclusive.toEpochMilli())
            ContentUris.appendId(builder, toExclusive.toEpochMilli())
        }.build()

        val fullProjection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.AVAILABILITY,
            CalendarContract.Instances.STATUS,
            CalendarContract.Calendars.VISIBLE,
        )
        // No VISIBLE/STATUS columns — still keep ALL_DAY + AVAILABILITY for correct busy.
        val softProjection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.AVAILABILITY,
        )

        val filteredSelection = buildString {
            append(CalendarContract.Calendars.VISIBLE).append("=1")
            append(" AND (").append(CalendarContract.Instances.STATUS).append(" IS NULL")
            append(" OR ").append(CalendarContract.Instances.STATUS).append("!=?)")
        }
        val filteredArgs = arrayOf(CalendarContract.Events.STATUS_CANCELED.toString())

        val attempts = listOf(
            QuerySpec(fullProjection, filteredSelection, filteredArgs, filterInMemory = false),
            QuerySpec(fullProjection, selection = null, selectionArgs = null, filterInMemory = true),
            QuerySpec(softProjection, selection = null, selectionArgs = null, filterInMemory = false),
        )

        for (spec in attempts) {
            when (
                val outcome = queryBusy(
                    uri = uri,
                    projection = spec.projection,
                    selection = spec.selection,
                    selectionArgs = spec.selectionArgs,
                    fromInclusive = fromInclusive,
                    toExclusive = toExclusive,
                    zone = zone,
                    filterInMemory = spec.filterInMemory,
                )
            ) {
                is QueryOutcome.Ok -> {
                    return DeviceBusyReadResult.Success(
                        mergeOverlapping(outcome.blocks).take(maxBlocks.coerceAtLeast(1)),
                    )
                }
                QueryOutcome.Unsupported -> Unit
                QueryOutcome.Failed -> return DeviceBusyReadResult.Failed
            }
        }
        return DeviceBusyReadResult.Failed
    }

    private data class QuerySpec(
        val projection: Array<String>,
        val selection: String?,
        val selectionArgs: Array<String>?,
        val filterInMemory: Boolean,
    )

    private sealed class QueryOutcome {
        data class Ok(val blocks: List<DeviceBusyBlock>) : QueryOutcome()
        data object Unsupported : QueryOutcome()
        data object Failed : QueryOutcome()
    }

    private fun queryBusy(
        uri: Uri,
        projection: Array<String>,
        selection: String?,
        selectionArgs: Array<String>?,
        fromInclusive: Instant,
        toExclusive: Instant,
        zone: ZoneId,
        filterInMemory: Boolean,
    ): QueryOutcome {
        val raw = mutableListOf<DeviceBusyBlock>()
        return try {
            context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val idxEvent = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val idxCal = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_ID)
                val idxBegin = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val idxEnd = cursor.getColumnIndex(CalendarContract.Instances.END)
                if (idxEvent < 0 || idxCal < 0 || idxBegin < 0 || idxEnd < 0) {
                    return QueryOutcome.Unsupported
                }
                val idxAllDay = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val idxAvail = cursor.getColumnIndex(CalendarContract.Instances.AVAILABILITY)
                val idxStatus = cursor.getColumnIndex(CalendarContract.Instances.STATUS)
                val idxVisible = cursor.getColumnIndex(CalendarContract.Calendars.VISIBLE)
                while (cursor.moveToNext()) {
                    if (filterInMemory) {
                        if (idxVisible >= 0 && !cursor.isNull(idxVisible) && cursor.getInt(idxVisible) != 1) {
                            continue
                        }
                        if (idxStatus >= 0 && !cursor.isNull(idxStatus) &&
                            cursor.getInt(idxStatus) == CalendarContract.Events.STATUS_CANCELED
                        ) {
                            continue
                        }
                    }
                    val availability = when {
                        idxAvail < 0 || cursor.isNull(idxAvail) ->
                            CalendarContract.Events.AVAILABILITY_BUSY
                        else -> cursor.getInt(idxAvail)
                    }
                    if (availability == CalendarContract.Events.AVAILABILITY_FREE) continue
                    val beginMs = cursor.getLong(idxBegin)
                    val endMs = cursor.getLong(idxEnd)
                    if (endMs <= beginMs) continue
                    val allDay = idxAllDay >= 0 && !cursor.isNull(idxAllDay) && cursor.getInt(idxAllDay) == 1
                    val (start, end) = if (allDay) {
                        // CalendarContract stores all-day as UTC midnights; map to local days.
                        allDayLocalBounds(beginMs, endMs, zone)
                    } else {
                        Instant.ofEpochMilli(beginMs) to Instant.ofEpochMilli(endMs)
                    }
                    if (!end.isAfter(fromInclusive) || !start.isBefore(toExclusive)) continue
                    val eventId = cursor.getLong(idxEvent)
                    val calId = cursor.getLong(idxCal)
                    val key = buildString {
                        append("cal:").append(calId)
                        append(":evt:").append(eventId)
                        append(":b:").append(beginMs)
                        if (allDay) append(":allday")
                    }
                    raw.add(DeviceBusyBlock(startAt = start, endAt = end, externalKey = key))
                }
            } ?: return QueryOutcome.Failed
            QueryOutcome.Ok(raw)
        } catch (_: SecurityException) {
            QueryOutcome.Failed
        } catch (_: IllegalArgumentException) {
            QueryOutcome.Unsupported
        } catch (_: UnsupportedOperationException) {
            QueryOutcome.Unsupported
        }
    }

    private fun allDayLocalBounds(
        beginMs: Long,
        endMs: Long,
        zone: ZoneId,
    ): Pair<Instant, Instant> {
        val startDate = Instant.ofEpochMilli(beginMs).atZone(ZoneOffset.UTC).toLocalDate()
        val endExclusiveUtc = Instant.ofEpochMilli(endMs).atZone(ZoneOffset.UTC).toLocalDate()
        val days = (endExclusiveUtc.toEpochDay() - startDate.toEpochDay()).coerceAtLeast(1)
        val start = startDate.atStartOfDay(zone).toInstant()
        val end = startDate.plusDays(days).atStartOfDay(zone).toInstant()
        return start to end
    }

    private fun mergeOverlapping(blocks: List<DeviceBusyBlock>): List<DeviceBusyBlock> {
        if (blocks.isEmpty()) return emptyList()
        val sorted = blocks.sortedWith(compareBy({ it.startAt }, { it.endAt }, { it.externalKey }))
        val out = mutableListOf<DeviceBusyBlock>()
        var curStart = sorted.first().startAt
        var curEnd = sorted.first().endAt
        val curKeys = mutableListOf(sorted.first().externalKey)
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (!next.startAt.isAfter(curEnd)) {
                if (next.endAt.isAfter(curEnd)) curEnd = next.endAt
                curKeys.add(next.externalKey)
            } else {
                out.add(
                    DeviceBusyBlock(
                        startAt = curStart,
                        endAt = curEnd,
                        externalKey = stableKey(curStart, curEnd, curKeys),
                    ),
                )
                curStart = next.startAt
                curEnd = next.endAt
                curKeys.clear()
                curKeys.add(next.externalKey)
            }
        }
        out.add(
            DeviceBusyBlock(
                startAt = curStart,
                endAt = curEnd,
                externalKey = stableKey(curStart, curEnd, curKeys),
            ),
        )
        return out
    }

    private fun stableKey(start: Instant, end: Instant, keys: List<String>): String {
        if (keys.size == 1) return keys.first().take(512)
        val digest = MessageDigest.getInstance("SHA-256")
        keys.sorted().forEach { key ->
            digest.update(key.toByteArray(Charsets.UTF_8))
            digest.update(0)
        }
        val hex = digest.digest().joinToString("") { b ->
            "%02x".format(b.toInt() and 0xff)
        }.take(24)
        return "merged:${start.toEpochMilli()}:${end.toEpochMilli()}:$hex"
    }

    private companion object {
        const val MAX_BLOCKS = 500
    }
}
