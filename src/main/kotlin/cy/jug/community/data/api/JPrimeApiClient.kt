package cy.jug.community.data.api

import cy.jug.community.data.dto.SessionDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

/**
 * Thin HTTP client for the public jPrime PWA endpoint.
 *
 * The conference exposes no documented API; the only public JSON endpoint used by the official
 * Flutter PWA is `GET /pwa/findSessionsByHall?hallName=...`, which returns the full per-hall agenda
 * (talks include speaker + abstract). See the `jprime-data-api` project note for details.
 */
class JPrimeApiClient(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val httpClient: HttpClient = defaultHttpClient(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /** Fetches all sessions scheduled in [hallName] (e.g. "Hall A"). */
    suspend fun fetchSessionsByHall(hallName: String): List<SessionDto> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(hallName, StandardCharsets.UTF_8)
        val request = HttpRequest.newBuilder()
            .uri(URI.create("$baseUrl/pwa/findSessionsByHall?hallName=$encoded"))
            .timeout(Duration.ofSeconds(20))
            .header("Accept", "application/json")
            .GET()
            .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            error("jPrime API returned HTTP ${response.statusCode()} for hall '$hallName'")
        }
        json.decodeFromString<List<SessionDto>>(response.body())
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://jprime.io"

        /** Real hall/track names accepted by the endpoint; an unknown hall returns only shared slots. */
        val HALLS = listOf("Hall A", "Hall B", "Workshops")

        private fun defaultHttpClient(): HttpClient =
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build()
    }
}
