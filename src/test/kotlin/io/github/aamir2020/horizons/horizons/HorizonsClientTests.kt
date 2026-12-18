package io.github.aamir2020.horizons.horizons

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import kotlin.test.assertEquals
import kotlin.test.assertIs

class HorizonsClientTests {
    private lateinit var server: HttpServer
    private lateinit var executor: ExecutorService
    private val capturedRequests = LinkedBlockingQueue<CapturedRequest>()

    @BeforeEach
    fun startServer() {
        executor = Executors.newSingleThreadExecutor()
        server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        server.executor = executor
        server.start()
    }

    @AfterEach
    fun stopServer() {
        server.stop(0)
        executor.shutdownNow()
    }

    @Test
    fun `returns a raw success response and sends encoded allow-listed parameters`() {
        server.respondWith(200, fixture("vector-success.json"))
        val client = createClient()

        val result =
            client.fetchVectors(
                request(target = "499&EPHEM_TYPE=OBSERVER"),
            )

        val success = assertIs<HorizonsClientResult.Success>(result)
        assertEquals(fixture("vector-success.json"), success.body)

        val captured = capturedRequests.take()
        val parameters = captured.rawQuery.toParameters()
        assertEquals("horizons-client-test/1.0", captured.userAgent)
        assertEquals(listOf("499&EPHEM_TYPE=OBSERVER"), parameters["COMMAND"])
        assertEquals(listOf("VECTORS"), parameters["EPHEM_TYPE"])
        assertEquals(listOf("YES"), parameters["CSV_FORMAT"])
    }

    @Test
    fun `represents an HTTP failure separately from a successful response`() {
        server.respondWith(503, fixture("vector-error.json"))
        val client = createClient()

        val result = client.fetchVectors(request())

        val failure = assertIs<HorizonsClientResult.HttpFailure>(result)
        assertEquals(503, failure.statusCode)
        assertEquals(fixture("vector-error.json"), failure.body)
    }

    @Test
    fun `represents a transport failure separately from an HTTP failure`() {
        val client = createClient(connectTimeout = Duration.ofMillis(250))
        server.stop(0)

        val result = client.fetchVectors(request())

        assertIs<HorizonsClientResult.TransportFailure>(result)
    }

    private fun createClient(connectTimeout: Duration = Duration.ofSeconds(1)): HorizonsClient {
        val properties =
            HorizonsClientProperties(
                baseUrl = URI.create("http://${server.address.hostString}:${server.address.port}/api/horizons.api"),
                userAgent = "horizons-client-test/1.0",
                connectTimeout = connectTimeout,
                readTimeout = Duration.ofSeconds(1),
            )
        val restClient = HorizonsClientConfiguration().horizonsRestClient(properties)

        return HorizonsClient(restClient, HorizonsQueryMapper())
    }

    private fun request(target: String = "499"): HorizonsVectorRequest =
        HorizonsVectorRequest(
            target = target,
            center = "500@0",
            epochs = HorizonsEpochSelection.Explicit(listOf(Instant.parse("2027-01-01T00:00:00Z"))),
        )

    private fun HttpServer.respondWith(
        status: Int,
        body: String,
    ) {
        createContext("/api/horizons.api") { exchange ->
            capturedRequests +=
                CapturedRequest(
                    rawQuery = exchange.requestURI.rawQuery,
                    userAgent = exchange.requestHeaders.getFirst("User-Agent"),
                )
            exchange.send(status, body)
        }
    }

    private fun HttpExchange.send(
        status: Int,
        body: String,
    ) {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        responseHeaders.add("Content-Type", "application/json")
        sendResponseHeaders(status, bytes.size.toLong())
        responseBody.use { it.write(bytes) }
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/fixtures/horizons/$name"))
            .readText()

    private fun String.toParameters(): Map<String, List<String>> =
        split('&')
            .map { parameter -> parameter.split('=', limit = 2) }
            .groupBy(
                keySelector = { parts -> parts[0].urlDecode() },
                valueTransform = { parts -> parts.getOrElse(1) { "" }.urlDecode() },
            )

    private fun String.urlDecode(): String = URLDecoder.decode(this, StandardCharsets.UTF_8)

    private data class CapturedRequest(
        val rawQuery: String,
        val userAgent: String,
    )
}
