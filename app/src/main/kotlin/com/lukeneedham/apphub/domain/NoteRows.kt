package com.lukeneedham.apphub.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.float
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** A note as the columns of the provider (a map of column to value) and back. Never throws: a row that cannot be read is null. */
object NoteRows {
    fun toRow(note: FeedbackNote): Map<String, Any?> = mapOf(
        NoteColumns.id to note.id,
        NoteColumns.appId to note.appId,
        NoteColumns.repo to note.repo,
        NoteColumns.prNumber to note.prNumber,
        NoteColumns.branch to note.branch,
        NoteColumns.build to note.build,
        NoteColumns.route to note.route,
        NoteColumns.text to note.text,
        NoteColumns.components to componentsToJson(note.components),
        NoteColumns.createdAt to note.createdAt,
        NoteColumns.status to statusName(note.status),
        NoteColumns.device to note.device?.let(::deviceToJson),
    )

    fun fromRow(row: Map<String, Any?>): FeedbackNote? {
        val id = row[NoteColumns.id] as? String ?: return null
        val repo = row[NoteColumns.repo] as? String ?: return null
        return FeedbackNote(
            id = id,
            appId = row[NoteColumns.appId] as? String ?: "",
            repo = repo,
            prNumber = (row[NoteColumns.prNumber] as? Number)?.toInt(),
            branch = row[NoteColumns.branch] as? String,
            build = row[NoteColumns.build] as? String ?: "",
            route = row[NoteColumns.route] as? String ?: "",
            text = row[NoteColumns.text] as? String ?: "",
            components = componentsFromJson(row[NoteColumns.components] as? String),
            createdAt = (row[NoteColumns.createdAt] as? Number)?.toLong() ?: 0L,
            status = statusOf(row[NoteColumns.status] as? String),
            device = deviceFromJson(row[NoteColumns.device] as? String),
        )
    }

    fun statusName(status: FeedbackStatus): String = status.name.lowercase()

    /** A status this build does not know is read as `open`, so a note never vanishes from the list. */
    fun statusOf(name: String?): FeedbackStatus =
        FeedbackStatus.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: FeedbackStatus.Open

    fun componentsToJson(components: List<FeedbackComponent>): String =
        JsonArray(components.map { componentToJson(it) }).toString()

    fun componentsFromJson(json: String?): List<FeedbackComponent> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            Json.parseToJsonElement(json).jsonArray.mapNotNull { runCatching { componentFromJson(it.jsonObject) }.getOrNull() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun deviceToJson(device: FeedbackDevice): String = JsonObject(
        mapOf(
            "densityDpi" to JsonPrimitive(device.densityDpi),
            "densityScale" to JsonPrimitive(device.densityScale),
            "fontScale" to JsonPrimitive(device.fontScale),
            "screenWidthPx" to JsonPrimitive(device.screenWidthPx),
            "screenHeightPx" to JsonPrimitive(device.screenHeightPx),
            "screenWidthDp" to JsonPrimitive(device.screenWidthDp),
            "screenHeightDp" to JsonPrimitive(device.screenHeightDp),
            "orientation" to JsonPrimitive(device.orientation),
            "theme" to nullable(device.theme),
            "locale" to nullable(device.locale),
            "layoutDirection" to JsonPrimitive(device.layoutDirection),
            "manufacturer" to nullable(device.manufacturer),
            "model" to nullable(device.model),
            "apiLevel" to (device.apiLevel?.let { JsonPrimitive(it) } ?: JsonNull),
        ),
    ).toString()

    /** Null for no device, and for one that cannot be read: the note is still listed. */
    fun deviceFromJson(json: String?): FeedbackDevice? {
        if (json.isNullOrBlank()) return null
        return try {
            val obj = Json.parseToJsonElement(json).jsonObject
            FeedbackDevice(
                densityDpi = obj.getValue("densityDpi").jsonPrimitive.int,
                densityScale = obj.getValue("densityScale").jsonPrimitive.float,
                fontScale = obj.getValue("fontScale").jsonPrimitive.float,
                screenWidthPx = obj.getValue("screenWidthPx").jsonPrimitive.int,
                screenHeightPx = obj.getValue("screenHeightPx").jsonPrimitive.int,
                screenWidthDp = obj.getValue("screenWidthDp").jsonPrimitive.int,
                screenHeightDp = obj.getValue("screenHeightDp").jsonPrimitive.int,
                orientation = obj.getValue("orientation").jsonPrimitive.content,
                theme = text(obj, "theme"),
                locale = text(obj, "locale"),
                layoutDirection = obj.getValue("layoutDirection").jsonPrimitive.content,
                manufacturer = text(obj, "manufacturer"),
                model = text(obj, "model"),
                apiLevel = obj["apiLevel"]?.jsonPrimitive?.intOrNull,
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun componentToJson(component: FeedbackComponent) = JsonObject(
        mapOf(
            "index" to JsonPrimitive(component.index),
            "path" to JsonArray(component.path.map { JsonPrimitive(it) }),
            "role" to nullable(component.role),
            "text" to nullable(component.text),
            "contentDescription" to nullable(component.contentDescription),
            "siblingIndex" to JsonPrimitive(component.siblingIndex),
            "bounds" to JsonObject(
                mapOf(
                    "left" to JsonPrimitive(component.bounds.left),
                    "top" to JsonPrimitive(component.bounds.top),
                    "right" to JsonPrimitive(component.bounds.right),
                    "bottom" to JsonPrimitive(component.bounds.bottom),
                ),
            ),
            "componentImage" to nullable(component.componentImage),
            "screenImage" to nullable(component.screenImage),
            "screenImageScale" to JsonPrimitive(component.screenImageScale),
            "componentImageScale" to JsonPrimitive(component.componentImageScale),
            "componentImageTitle" to nullable(component.componentImageTitle),
            "screenImageTitle" to nullable(component.screenImageTitle),
        ),
    )

    private fun componentFromJson(json: JsonObject): FeedbackComponent {
        val bounds = json["bounds"]?.jsonObject
        return FeedbackComponent(
            index = json["index"]?.jsonPrimitive?.int ?: 0,
            path = json["path"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
            role = text(json, "role"),
            text = text(json, "text"),
            contentDescription = text(json, "contentDescription"),
            siblingIndex = json["siblingIndex"]?.jsonPrimitive?.intOrNull ?: 0,
            bounds = FeedbackBounds(
                left = bounds?.get("left")?.jsonPrimitive?.intOrNull ?: 0,
                top = bounds?.get("top")?.jsonPrimitive?.intOrNull ?: 0,
                right = bounds?.get("right")?.jsonPrimitive?.intOrNull ?: 0,
                bottom = bounds?.get("bottom")?.jsonPrimitive?.intOrNull ?: 0,
            ),
            componentImage = text(json, "componentImage"),
            screenImage = text(json, "screenImage"),
            screenImageScale = json["screenImageScale"]?.jsonPrimitive?.floatOrNull ?: 1f,
            componentImageScale = json["componentImageScale"]?.jsonPrimitive?.floatOrNull ?: 1f,
            componentImageTitle = text(json, "componentImageTitle"),
            screenImageTitle = text(json, "screenImageTitle"),
        )
    }

    private fun nullable(value: String?) = if (value == null) JsonNull else JsonPrimitive(value)

    private fun text(json: JsonObject, key: String): String? = json[key]?.jsonPrimitive?.contentOrNull
}
