package cy.jug.community.data.scrape

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.thisLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

/**
 * Scrapes server-rendered jPrime pages for data the JSON endpoint doesn't expose — currently the
 * per-session links on `/agenda/{id}`. Results are cached for the IDE session since pages are static.
 */
@Service(Service.Level.APP)
class JPrimeScraper {
    private val baseUrl: String = "https://jprime.io"
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()
    private val cache = ConcurrentHashMap<Int, SessionLinks>()

    suspend fun sessionLinks(sessionId: Int): SessionLinks = withContext(Dispatchers.IO) {
        cache[sessionId]?.let { return@withContext it }
        val links = runCatching { parseSessionLinks(fetch("/agenda/$sessionId"), baseUrl) }
            .getOrElse {
                thisLogger().warn("Failed to scrape links for session $sessionId", it)
                SessionLinks.EMPTY
            }
            .withExampleMaterialsFallback()
        cache[sessionId] = links
        links
    }

    private fun fetch(path: String): String {
        val request = HttpRequest.newBuilder()
            .uri(URI.create("$baseUrl$path"))
            .timeout(Duration.ofSeconds(20))
            .header("Accept", "text/html")
            .GET()
            .build()
        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) error("HTTP ${response.statusCode()} for $path")
        return response.body()
    }

    companion object {
        fun getInstance(): JPrimeScraper = service()
    }
}
