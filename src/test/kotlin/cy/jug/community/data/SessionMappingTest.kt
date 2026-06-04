package cy.jug.community.data

import cy.jug.community.data.dto.SessionDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionMappingTest {

    private val json = Json { ignoreUnknownKeys = true }

    // Representative slices of GET /pwa/findSessionsByHall for each hall: a shared break (same id
    // 44 in both halls) plus one talk unique to each hall.
    private val hallA = """
        [
          {"id":44,"title":"Registration & Coffee","startTime":"2026-06-03T08:00:00","endTime":"2026-06-03T09:30:00","hallName":"Hall A"},
          {"id":252,"title":"Learning modern Java the playful way","hallName":"Hall A","lectorName":"Piotr Przybył","coLectorName":"Marit van Dijk","talkDescription":"Staying up to date...","startTime":"2026-06-03T10:00:00","endTime":"2026-06-03T10:50:00"}
        ]
    """.trimIndent()

    private val hallB = """
        [
          {"id":44,"title":"Registration & Coffee","startTime":"2026-06-03T08:00:00","endTime":"2026-06-03T09:30:00","hallName":"Hall B"},
          {"id":253,"title":"Practical MCP Security in Action","hallName":"Hall B","lectorName":"Some Speaker","startTime":"2026-06-03T10:00:00","endTime":"2026-06-03T10:50:00"}
        ]
    """.trimIndent()

    private fun loadAllHalls(): List<SessionDto> =
        json.decodeFromString<List<SessionDto>>(hallA) + json.decodeFromString<List<SessionDto>>(hallB)

    @Test
    fun `deserializes talk and break fields`() {
        val talk = json.decodeFromString<List<SessionDto>>(hallA).first { it.id == 252 }
        assertEquals("Piotr Przybył", talk.lectorName)
        assertEquals("Marit van Dijk", talk.coLectorName)
        assertEquals("Hall A", talk.hallName)
    }

    @Test
    fun `merge dedups shared slots across halls`() {
        val sessions = mergeSessions(loadAllHalls())
        // 3 distinct ids: shared break 44 + talk 252 + talk 253.
        assertEquals(3, sessions.size)

        val registration = sessions.first { it.id == 44 }
        assertEquals(setOf("Hall A", "Hall B"), registration.halls)
        assertTrue("registration is a non-talk slot", registration.isBreak)
    }

    @Test
    fun `merge keeps talk details and single hall`() {
        val talk = mergeSessions(loadAllHalls()).first { it.id == 252 }
        assertEquals("Piotr Przybył", talk.speaker)
        assertEquals("Piotr Przybył & Marit van Dijk", talk.speakerLine)
        assertEquals(setOf("Hall A"), talk.halls)
        assertFalse(talk.isBreak)
    }

    @Test
    fun `merge sorts by start time`() {
        val sessions = mergeSessions(loadAllHalls())
        val starts = sessions.map { it.start.toString() }
        assertEquals(starts.sorted(), starts)
    }
}
