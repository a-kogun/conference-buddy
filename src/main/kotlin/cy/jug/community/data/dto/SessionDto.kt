package cy.jug.community.data.dto

import kotlinx.serialization.Serializable

/**
 * Raw shape of a session object returned by `GET /pwa/findSessionsByHall?hallName=...`.
 *
 * Talk slots carry [lectorName]/[coLectorName]/[talkDescription]; break/general slots omit them.
 * [hallName] echoes the requested hall. Times are ISO local date-times, e.g. `2026-06-03T10:00:00`.
 */
@Serializable
data class SessionDto(
    val id: Int,
    val title: String,
    val startTime: String,
    val endTime: String,
    val hallName: String? = null,
    val lectorName: String? = null,
    val coLectorName: String? = null,
    val talkDescription: String? = null,
)
