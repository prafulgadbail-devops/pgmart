package com.pgmart.gateway;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Collections;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The single entry for /api: picks the service for the path, passes the request on as it is (method,
 * body, headers, query) and returns the answer. Login tokens are checked by each service, not here.
 */
@RestController
public class ProxyController {

    private static final Logger log = LoggerFactory.getLogger(ProxyController.class);

    /** Headers that belong to one connection only, or that the JDK client sets itself. */
    private static final Set<String> SKIP = Set.of("connection", "keep-alive", "transfer-encoding", "te", "trailer",
            "upgrade", "proxy-authorization", "proxy-authenticate", "host", "content-length", "expect");

    /** Only services may send this one, so it is dropped from anything that arrives from outside. */
    private static final String INTERNAL_TOKEN = "x-internal-token";

    private final Routes routes;
    private final RateLimiter limiter;
    private final HttpClient http;
    private final Duration timeout;
    private final int proxyHops;

    public ProxyController(Routes routes, RateLimiter limiter,
                           @Value("${app.timeout-seconds:30}") long timeoutSeconds,
                           @Value("${app.proxy-hops:1}") int proxyHops) {
        this.proxyHops = proxyHops;
        this.routes = routes;
        this.limiter = limiter;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
        this.http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(3)).build();
    }

    @RequestMapping("/api/**")
    public ResponseEntity<byte[]> forward(HttpServletRequest request, @RequestBody(required = false) byte[] body) {
        String path = request.getRequestURI();
        var upstream = routes.upstream(path);
        if (upstream.isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found");
        }
        String client = clientAddress(request, proxyHops);
        if (!limiter.allow(client, path)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).header(HttpHeaders.RETRY_AFTER, "60")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json("TOO_MANY_REQUESTS", "Too many requests. Please wait a minute and try again."));
        }

        String query = request.getQueryString();
        HttpRequest.Builder out = HttpRequest.newBuilder(URI.create(upstream.get() + path + (query == null ? "" : "?" + query)))
                .timeout(timeout)
                .method(request.getMethod(), body == null || body.length == 0
                        ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body));
        for (String name : Collections.list(request.getHeaderNames())) {
            String lower = name.toLowerCase();
            if (!SKIP.contains(lower) && !lower.equals(INTERNAL_TOKEN) && !lower.equals("x-forwarded-for")) {
                for (String value : Collections.list(request.getHeaders(name))) {
                    out.header(name, value);
                }
            }
        }
        out.header("X-Forwarded-For", client);
        out.header("X-Forwarded-Proto", request.getScheme());

        try {
            HttpResponse<byte[]> in = http.send(out.build(), HttpResponse.BodyHandlers.ofByteArray());
            HttpHeaders headers = new HttpHeaders();
            in.headers().map().forEach((name, values) -> {
                if (!SKIP.contains(name.toLowerCase())) {
                    headers.addAll(name, values);
                }
            });
            return new ResponseEntity<>(in.body(), headers, HttpStatus.valueOf(in.statusCode()));
        } catch (HttpTimeoutException e) {
            log.warn("{} {} timed out", request.getMethod(), path);
            return error(HttpStatus.GATEWAY_TIMEOUT, "UPSTREAM_TIMEOUT", "The store is slow right now. Please try again.");
        } catch (IOException e) {
            log.warn("{} {} could not reach {}: {}", request.getMethod(), path, upstream.get(), e.getMessage());
            return error(HttpStatus.BAD_GATEWAY, "UPSTREAM_DOWN", "The store is not reachable right now. Please try again.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return error(HttpStatus.BAD_GATEWAY, "UPSTREAM_DOWN", "The store is not reachable right now. Please try again.");
        }
    }

    /**
     * The client is the address in X-Forwarded-For that our own proxies wrote. Each proxy adds the address it
     * received the request from at the end, so with CloudFront in front of the load balancer the client is
     * second from the end (proxyHops = 1); with the load balancer alone it is the last one (proxyHops = 0).
     */
    static String clientAddress(HttpServletRequest request, int proxyHops) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            String[] parts = forwarded.split(",");
            return parts[Math.max(0, parts.length - 1 - proxyHops)].trim();
        }
        return request.getRemoteAddr();
    }

    private static ResponseEntity<byte[]> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(json(code, message));
    }

    private static byte[] json(String code, String message) {
        return ("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}").getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }
}
