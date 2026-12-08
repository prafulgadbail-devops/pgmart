package com.pgmart.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RoutesTest {

    private final Routes routes = new Routes("http://user:8080/", "http://catalog:8080", "http://order:8080");

    @Test
    void eachPathGoesToItsService() {
        assertThat(routes.upstream("/api/auth/login")).contains("http://user:8080");
        assertThat(routes.upstream("/api/users/me/addresses")).contains("http://user:8080");
        assertThat(routes.upstream("/api/books/3")).contains("http://catalog:8080");
        assertThat(routes.upstream("/api/topics")).contains("http://catalog:8080");
        assertThat(routes.upstream("/api/wishlist/3")).contains("http://catalog:8080");
        assertThat(routes.upstream("/api/admin/books/cover-upload")).contains("http://catalog:8080");
        assertThat(routes.upstream("/api/orders")).contains("http://order:8080");
        assertThat(routes.upstream("/api/payments/razorpay/webhook")).contains("http://order:8080");
        assertThat(routes.upstream("/api/admin/orders/stats")).contains("http://order:8080");
    }

    @Test
    void anythingElseIsNotForwarded() {
        assertThat(routes.upstream("/internal/stock/reserve")).isEmpty();
        assertThat(routes.upstream("/api/internal/stock")).isEmpty();
        assertThat(routes.upstream("/api/booksX")).isEmpty();
        assertThat(routes.upstream("/api/admin")).isEmpty();
        assertThat(routes.upstream("/actuator/health")).isEmpty();
    }
}
