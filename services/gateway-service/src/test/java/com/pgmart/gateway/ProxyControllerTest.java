package com.pgmart.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

/** The gateway against a small real HTTP server that plays the three services. */
class ProxyControllerTest {

    private HttpServer service;
    private final List<String> seen = new ArrayList<>();
    private ProxyController gateway;

    @BeforeEach
    void startService() throws IOException {
        service = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        service.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            seen.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " body=" + body
                    + " auth=" + exchange.getRequestHeaders().getFirst("Authorization")
                    + " internal=" + exchange.getRequestHeaders().getFirst("X-Internal-Token"));
            byte[] answer = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(exchange.getRequestURI().getPath().equals("/api/orders") ? 201 : 200, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        service.start();
        String url = "http://127.0.0.1:" + service.getAddress().getPort();
        gateway = new ProxyController(new Routes(url, url, url), new RateLimiter(100, 100), 5, 0);
    }

    @AfterEach
    void stopService() {
        service.stop(0);
    }

    private static MockHttpServletRequest request(String method, String uri) {
        MockHttpServletRequest r = new MockHttpServletRequest(method, uri);
        r.setRequestURI(uri);
        r.setRemoteAddr("10.0.0.1");
        return r;
    }

    @Test
    void theRequestReachesTheServiceWithItsBodyQueryAndLoginToken() {
        MockHttpServletRequest request = request("POST", "/api/orders");
        request.setQueryString("a=1");
        request.addHeader("Authorization", "Bearer abc");
        request.addHeader("Content-Type", "application/json");

        ResponseEntity<byte[]> response = gateway.forward(request, "{\"x\":1}".getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(new String(response.getBody(), StandardCharsets.UTF_8)).isEqualTo("{\"ok\":true}");
        assertThat(seen).containsExactly("POST /api/orders?a=1 body={\"x\":1} auth=Bearer abc internal=null");
    }

    @Test
    void theInternalTokenFromOutsideIsDropped() {
        MockHttpServletRequest request = request("GET", "/api/books");
        request.addHeader("X-Internal-Token", "guess");

        gateway.forward(request, null);

        assertThat(seen).containsExactly("GET /api/books body= auth=null internal=null");
    }

    @Test
    void unknownAndInternalPathsAreNotForwarded() {
        assertThat(gateway.forward(request("POST", "/api/internal/stock/reserve"), null).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(seen).isEmpty();
    }

    @Test
    void aServiceThatIsDownGivesBadGateway() {
        service.stop(0);

        assertThat(gateway.forward(request("GET", "/api/books"), null).getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void tooManyRequestsGetTooManyRequests() {
        String url = "http://127.0.0.1:" + service.getAddress().getPort();
        ProxyController strict = new ProxyController(new Routes(url, url, url), new RateLimiter(1, 1), 5, 0);

        assertThat(strict.forward(request("GET", "/api/books"), null).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(strict.forward(request("GET", "/api/books"), null).getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void theClientIsTakenFromForwardedForAccordingToTheProxiesInFront() {
        MockHttpServletRequest request = request("GET", "/api/books");
        request.addHeader("X-Forwarded-For", "203.0.113.9, 130.176.1.1");

        assertThat(ProxyController.clientAddress(request, 1)).isEqualTo("203.0.113.9");
        assertThat(ProxyController.clientAddress(request, 0)).isEqualTo("130.176.1.1");
        assertThat(ProxyController.clientAddress(request("GET", "/api/books"), 1)).isEqualTo("10.0.0.1");
    }
}
