package dev.cankolay.twodo.android.domain.model.api.note

import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

data class Note(
    val id: String,

    val title: String,
    val content: String,

    val createdAt: String,
    val updatedAt: String
)

val Note.updatedAtInstant: Instant?
    get() = try {
        OffsetDateTime.parse(updatedAt).toInstant()
    } catch (_: DateTimeParseException) {
        null
    }
