package io.github.aamir2020.horizons.horizons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HorizonsClientTests {
    private HttpServer server;
    private ExecutorService executor;
    private final LinkedBlockingQueue<CapturedRequest> capturedRequests = new LinkedBlockingQueue<>();

    @BeforeEach
    void startServer() throws IOException {
        executor = Executors.newSingleThreadExecutor();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(executor);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        executor.shutdownNow();
    }

    @Test
    void returnsARawSuccessResponseAndSendsEncodedAllowListedParameters() throws Exception {
        respondWith(200, fixture("vector-success.json"));
        HorizonsClient client = createClient(Duration.ofSeconds(1));

        HorizonsClientResult result = client.fetchVectors(request("499&EPHEM_TYPE=OBSERVER"));

        var success = assertInstanceOf(HorizonsClientResult.Success.class, result);
        assertEquals(fixture("vector-success.json"), success.body());

        CapturedRequest captured = capturedRequests.take();
        Map<String, List<String>> parameters = toParameters(captured.rawQuery());
        assertEquals("horizons-client-test/1.0", captured.userAgent());
        assertEquals(List.of("499&EPHEM_TYPE=OBSERVER"), parameters.get("COMMAND"));
        assertEquals(List.of("VECTORS"), parameters.get("EPHEM_TYPE"));
        assertEquals(List.of("YES"), parameters.get("CSV_FORMAT"));
    }

    @Test
    void representsAnHttpFailureSeparatelyFromASuccessfulResponse() throws Exception {
        respondWith(503, fixture("vector-error.json"));
        HorizonsClient client = createClient(Duration.ofSeconds(1));

        HorizonsClientResult result = client.fetchVectors(request("499"));

        var failure = assertInstanceOf(HorizonsClientResult.HttpFailure.class, result);
        assertEquals(503, failure.statusCode());
        assertEquals(fixture("vector-error.json"), failure.body());
    }

    @Test
    void representsATransportFailureSeparatelyFromAnHttpFailure() {
        HorizonsClient client = createClient(Duration.ofMillis(250));
        server.stop(0);

        HorizonsClientResult result = client.fetchVectors(request("499"));

        assertInstanceOf(HorizonsClientResult.TransportFailure.class, result);
    }

    private HorizonsClient createClient(Duration connectTimeout) {
        var properties = new HorizonsClientProperties(
                URI.create("http://" + server.getAddress().getHostString()
                        + ":" + server.getAddress().getPort() + "/api/horizons.api"),
                "horizons-client-test/1.0",
                connectTimeout,
                Duration.ofSeconds(1));
        var restClient = new HorizonsClientConfiguration().horizonsRestClient(properties);
        return new HorizonsClient(restClient, new HorizonsQueryMapper());
    }

    @Test
    void encodesLookupAsOneSearchParameter() throws Exception {
        server.createContext("/api/horizons_lookup.api", exchange -> {
            capturedRequests.add(new CapturedRequest(exchange.getRequestURI().getRawQuery(),
                    exchange.getRequestHeaders().getFirst("User-Agent")));
            send(exchange, 200, "{}");
        });
        String query = "2004 MN4+&group=ast";
        var result = createClient(Duration.ofSeconds(1)).lookup(query);
        assertInstanceOf(HorizonsClientResult.Success.class, result);
        assertEquals(Map.of("sstr", List.of(query), "format", List.of("json")),
                toParameters(capturedRequests.take().rawQuery()));
    }

    private HorizonsVectorRequest request(String target) {
        return new HorizonsVectorRequest(
                target,
                "500@0",
                new HorizonsEpochSelection.Explicit(
                        List.of(Instant.parse("2027-01-01T00:00:00Z"))));
    }

    private void respondWith(int status, String body) {
        server.createContext("/api/horizons.api", exchange -> {
            capturedRequests.add(new CapturedRequest(
                    exchange.getRequestURI().getRawQuery(),
                    exchange.getRequestHeaders().getFirst("User-Agent")));
            send(exchange, status, body);
        });
    }

    private void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var responseBody = exchange.getResponseBody()) {
            responseBody.write(bytes);
        }
    }

    private String fixture(String name) throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/fixtures/horizons/" + name)) {
            if (stream == null) {
                throw new IllegalStateException("Missing fixture: " + name);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private Map<String, List<String>> toParameters(String rawQuery) {
        Map<String, List<String>> parameters = new LinkedHashMap<>();
        for (String parameter : rawQuery.split("&")) {
            String[] parts = parameter.split("=", 2);
            String key = urlDecode(parts[0]);
            String value = parts.length == 1 ? "" : urlDecode(parts[1]);
            parameters.computeIfAbsent(key, ignored -> new ArrayList<>()).add(value);
        }
        return parameters;
    }

    private String urlDecode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private record CapturedRequest(String rawQuery, String userAgent) {
    }
}
