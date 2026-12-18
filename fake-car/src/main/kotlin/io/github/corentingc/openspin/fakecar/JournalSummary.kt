// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.fakecar

import io.github.corentingc.openspin.protocol.MessageType
import io.github.corentingc.openspin.protocol.TouchAction
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Turns a journal of thousands of lines into one screen of text: milestones, message counts, and
 * a few samples of each undocumented message per test step.
 */
object JournalSummary {
    private const val MAX_SAMPLES = 4
        const val MAX_TOUCHES = 12

    fun of(lines: Sequence<String>): String {
        val entries = lines.filter { it.isNotBlank() }
            .mapNotNull { line -> runCatching { Json.parseToJsonElement(line).jsonObject }.getOrNull() }
            .toList()
        val notes = mutableListOf<String>()
        val counts = sortedMapOf<String, Int>()
        val samples = linkedMapOf<String, MutableList<String>>()
        val touches = linkedMapOf<String, MutableList<String>>()
        var step = "start"
        for (entry in entries) {
            val kind = entry.text("kind")
            if (kind != null) {
                if (kind == "step") step = entry.text("name") ?: step
                notes += "${entry.text("ms")} ms  $kind  ${details(entry)}".trimEnd()
                continue
            }
            val type = entry["type"]?.jsonPrimitive?.intOrNull ?: continue
            val direction = if (entry.text("dir") == "in") "car→phone" else "phone→car"
            counts.merge("$direction  %3d %s".format(type, MessageType.nameOf(type)), 1, Int::plus)
            if (type == MessageType.TOUCH) touches.getOrPut(step) { mutableListOf() } += touch(entry.text("hex"))
            if (MessageType.isKnown(type)) continue
            samples.getOrPut("type $type, step $step") { mutableListOf() } += entry.text("hex").orEmpty()
        }
        return buildString {
            section("Milestones", notes)
            section("Messages", counts.map { (label, count) -> "$label × $count" })
            section("Touches by step", touches.map { (label, all) ->
                "$label × ${all.size}: ${all.take(MAX_TOUCHES).joinToString("  ")}"
            })
            section("Undocumented messages", samples.map { (label, all) ->
                "$label × ${all.size}: ${all.distinct().take(MAX_SAMPLES).joinToString("  ")}"
            })
        }.trimEnd()
    }

    /** "down 60,73"; the raw bytes when the layout is not the known one. */
    private fun touch(hex: String?): String {
        val bytes = hex.orEmpty().chunked(2).mapNotNull { it.toIntOrNull(16) }
        if (bytes.size < 6 || bytes[0] != 1) return hex.orEmpty()
        val action = TouchAction.of(bytes[1])?.name?.lowercase() ?: return hex.orEmpty()
        return "$action ${bytes[2] or (bytes[3] shl 8)},${bytes[4] or (bytes[5] shl 8)}"
    }

    private fun details(entry: JsonObject) = entry
        .filterKeys { it != "ms" && it != "kind" }
        .map { (key, value) -> "$key=${value.jsonPrimitive.contentOrNull}" }
        .joinToString(" ")

    private fun JsonObject.text(key: String) = this[key]?.jsonPrimitive?.contentOrNull

    private fun StringBuilder.section(title: String, rows: List<String>) {
        appendLine("## $title")
        if (rows.isEmpty()) appendLine("(none)") else rows.forEach(::appendLine)
        appendLine()
    }
}
