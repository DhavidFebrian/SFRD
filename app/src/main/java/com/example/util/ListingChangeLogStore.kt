package com.example.util

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ListingChangeLogEntry(
    val timestampMillis: Long,
    val source: String,
    val summary: String,
    val addedLines: List<String> = emptyList(),
    val removedLines: List<String> = emptyList()
) {
    fun formattedDateTime(): String {
        val sdf = SimpleDateFormat("EEEE, dd MMM yyyy • HH:mm:ss", Locale("id", "ID"))
        return sdf.format(Date(timestampMillis))
    }
}

object ListingChangeLogStore {
    private const val PREFS_NAME = "listing_change_log_prefs"
    private const val MAX_ENTRIES_PER_LISTING = 30

    private fun logsKey(listingId: String) = "logs_${listingId.trim()}"
    private fun lastWebSnapshotKey(listingId: String) = "last_web_${listingId.trim()}"
    private fun lastCaptionSnapshotKey(listingId: String) = "last_caption_${listingId.trim()}"

    fun getLogs(context: Context, listingId: String): List<ListingChangeLogEntry> {
        val cleanId = listingId.trim()
        if (cleanId.isBlank()) return emptyList()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(logsKey(cleanId), null) ?: return emptyList()
        return parseLogsJson(rawJson)
    }

    fun recordWebsiteSnapshotIfChanged(
        context: Context,
        listingId: String,
        scrapedTitle: String,
        rawDesc: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ListingChangeLogEntry> {
        val cleanId = listingId.trim()
        val normalizedNew = buildNormalizedSnapshot(scrapedTitle, rawDesc)
        if (cleanId.isBlank() || normalizedNew.isBlank()) return getLogs(context, cleanId)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previous = prefs.getString(lastWebSnapshotKey(cleanId), null)

        if (previous == null) {
            val initialEntry = ListingChangeLogEntry(
                timestampMillis = nowMillis,
                source = "Website Listing",
                summary = "Snapshot awal deskripsi website tercatat (${normalizedNew.lines().size} baris)."
            )
            val updated = prependAndSave(context, cleanId, initialEntry)
            prefs.edit().putString(lastWebSnapshotKey(cleanId), normalizedNew).apply()
            return updated
        }

        if (previous != normalizedNew) {
            val (added, removed) = computeLineDiff(previous, normalizedNew)
            val summary = buildDiffSummary("Perubahan deskripsi website", added, removed)
            val entry = ListingChangeLogEntry(
                timestampMillis = nowMillis,
                source = "Website Listing",
                summary = summary,
                addedLines = added,
                removedLines = removed
            )
            val updated = prependAndSave(context, cleanId, entry)
            prefs.edit().putString(lastWebSnapshotKey(cleanId), normalizedNew).apply()
            return updated
        }

        return getLogs(context, cleanId)
    }

    fun recordCaptionChange(
        context: Context,
        listingId: String,
        source: String,
        previousCaption: String?,
        newCaption: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ListingChangeLogEntry> {
        val cleanId = listingId.trim()
        val normalizedNew = newCaption.trim()
        if (cleanId.isBlank() || normalizedNew.isBlank()) return getLogs(context, cleanId)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val baseline = (previousCaption?.takeIf { it.isNotBlank() }
            ?: prefs.getString(lastCaptionSnapshotKey(cleanId), null))
            ?.trim()

        if (baseline != null && baseline == normalizedNew) {
            return getLogs(context, cleanId)
        }

        val entry = if (baseline == null) {
            ListingChangeLogEntry(
                timestampMillis = nowMillis,
                source = source,
                summary = "Caption disimpan (${normalizedNew.lines().size} baris)."
            )
        } else {
            val (added, removed) = computeLineDiff(baseline, normalizedNew)
            ListingChangeLogEntry(
                timestampMillis = nowMillis,
                source = source,
                summary = buildDiffSummary("Perubahan caption", added, removed),
                addedLines = added,
                removedLines = removed
            )
        }

        val updated = prependAndSave(context, cleanId, entry)
        prefs.edit().putString(lastCaptionSnapshotKey(cleanId), normalizedNew).apply()
        return updated
    }

    internal fun buildNormalizedSnapshot(title: String, rawDesc: String): String {
        val cleanTitle = title.replace("<[^>]*>".toRegex(), "").trim()
        val cleanBody = rawDesc
            .replace("(?i)<br\\s*/?>".toRegex(), "\n")
            .replace("(?i)</p>".toRegex(), "\n")
            .replace("<[^>]*>".toRegex(), "")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        return buildString {
            if (cleanTitle.isNotBlank()) {
                append(cleanTitle)
                if (cleanBody.isNotBlank()) append("\n")
            }
            append(cleanBody)
        }.trim()
    }

    internal fun computeLineDiff(oldText: String, newText: String): Pair<List<String>, List<String>> {
        val oldLines = oldText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val newLines = newText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val oldSet = oldLines.toSet()
        val newSet = newLines.toSet()
        val added = newLines.filter { it !in oldSet }.distinct()
        val removed = oldLines.filter { it !in newSet }.distinct()
        return added to removed
    }

    private fun buildDiffSummary(prefix: String, added: List<String>, removed: List<String>): String {
        return when {
            added.isNotEmpty() && removed.isNotEmpty() ->
                "$prefix: +${added.size} baris baru, -${removed.size} baris diubah/dihapus."
            added.isNotEmpty() ->
                "$prefix: +${added.size} baris ditambahkan."
            removed.isNotEmpty() ->
                "$prefix: -${removed.size} baris dihapus."
            else ->
                "$prefix (urutan/spasi diperbarui)."
        }
    }

    private fun prependAndSave(
        context: Context,
        cleanId: String,
        newEntry: ListingChangeLogEntry
    ): List<ListingChangeLogEntry> {
        val current = getLogs(context, cleanId)
        val updated = (listOf(newEntry) + current).take(MAX_ENTRIES_PER_LISTING)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(logsKey(cleanId), serializeLogsJson(updated)).apply()
        return updated
    }

    private fun serializeLogsJson(entries: List<ListingChangeLogEntry>): String {
        val arr = JSONArray()
        for (entry in entries) {
            val obj = JSONObject().apply {
                put("timestampMillis", entry.timestampMillis)
                put("source", entry.source)
                put("summary", entry.summary)
                put("addedLines", JSONArray(entry.addedLines))
                put("removedLines", JSONArray(entry.removedLines))
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseLogsJson(rawJson: String): List<ListingChangeLogEntry> {
        return try {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val added = mutableListOf<String>()
                    val addedArr = obj.optJSONArray("addedLines")
                    if (addedArr != null) {
                        for (j in 0 until addedArr.length()) added.add(addedArr.optString(j))
                    }
                    val removed = mutableListOf<String>()
                    val removedArr = obj.optJSONArray("removedLines")
                    if (removedArr != null) {
                        for (j in 0 until removedArr.length()) removed.add(removedArr.optString(j))
                    }
                    add(
                        ListingChangeLogEntry(
                            timestampMillis = obj.optLong("timestampMillis", 0L),
                            source = obj.optString("source", "Perubahan"),
                            summary = obj.optString("summary", ""),
                            addedLines = added,
                            removedLines = removed
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
