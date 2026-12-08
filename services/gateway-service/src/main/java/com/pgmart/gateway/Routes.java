package com.pgmart.gateway;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Which service owns which /api path. Only the paths listed here are forwarded, so /internal/*
 * (service to service) and anything unknown can never be reached through the gateway.
 */
@Component
public class Routes {

    private record Route(String prefix, String upstream) {
    }

    private final List<Route> routes;

    public Routes(@Value("${app.routes.user-url}") String user,
                  @Value("${app.routes.catalog-url}") String catalog,
                  @Value("${app.routes.order-url}") String order) {
        this.routes = List.of(
                new Route("/api/auth", trim(user)),
                new Route("/api/users", trim(user)),
                new Route("/api/topics", trim(catalog)),
                new Route("/api/books", trim(catalog)),
                new Route("/api/wishlist", trim(catalog)),
                new Route("/api/admin/books", trim(catalog)),
                new Route("/api/orders", trim(order)),
                new Route("/api/notifications", trim(order)),
                new Route("/api/payments", trim(order)),
                new Route("/api/admin/orders", trim(order)));
    }

    /** Base address of the service for this path, if the path is one the gateway forwards. */
    public Optional<String> upstream(String path) {
        for (Route r : routes) {
            if (path.equals(r.prefix()) || path.startsWith(r.prefix() + "/")) {
                return Optional.of(r.upstream());
            }
        }
        return Optional.empty();
    }

    private static String trim(String url) {
        return url.trim().replaceAll("/+$", "");
    }
}
