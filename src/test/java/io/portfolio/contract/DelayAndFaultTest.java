package io.portfolio.contract;

import com.github.tomakehurst.wiremock.client.WireMock;
import io.portfolio.config.WireMockConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/**
 * Demonstrates WireMock fault injection and latency simulation.
 *
 * These tests verify that the client (or upstream service) handles
 * non-happy-path HTTP conditions gracefully — useful talking points
 * in a portfolio context to show beyond-the-basics WireMock knowledge.
 */
@Tag("contract")
@DisplayName("Delay and fault simulation")
class DelayAndFaultTest extends WireMockConfig {

    @Test
    @DisplayName("503 Service Unavailable is handled — returns correct status")
    void serviceUnavailable() {
        wireMock.stubFor(get(urlEqualTo("/api/users/1"))
                .willReturn(aResponse()
                        .withStatus(503)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                { "error": "Service temporarily unavailable" }
                                """)));

        given(requestSpec)
        .when()
                .get("/api/users/1")
        .then()
                .statusCode(503)
                .body("error", equalTo("Service temporarily unavailable"));
    }

    @Test
    @DisplayName("401 Unauthorized when no auth token is provided")
    void unauthorizedWithoutToken() {
        wireMock.stubFor(get(urlEqualTo("/api/admin/users"))
                .withHeader("Authorization", absent())
                .willReturn(aResponse()
                        .withStatus(401)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                { "error": "Unauthorized" }
                                """)));

        given(requestSpec)
        .when()
                .get("/api/admin/users")
        .then()
                .statusCode(401)
                .body("error", equalTo("Unauthorized"));
    }

    @Test
    @DisplayName("403 Forbidden when token has insufficient scope")
    void forbiddenInsufficientScope() {
        wireMock.stubFor(get(urlEqualTo("/api/admin/users"))
                .withHeader("Authorization", WireMock.equalTo("Bearer limited-token"))
                .willReturn(aResponse()
                        .withStatus(403)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                { "error": "Forbidden" }
                                """)));

        given(requestSpec)
                .header("Authorization", "Bearer limited-token")
        .when()
                .get("/api/admin/users")
        .then()
                .statusCode(403)
                .body("error", equalTo("Forbidden"));
    }

    @Test
    @DisplayName("429 Too Many Requests includes Retry-After header")
    void rateLimited() {
        wireMock.stubFor(get(urlEqualTo("/api/users"))
                .willReturn(aResponse()
                        .withStatus(429)
                        .withHeader("Content-Type", "application/json")
                        .withHeader("Retry-After", "30")
                        .withBody("""
                                { "error": "Too Many Requests" }
                                """)));

        given(requestSpec)
        .when()
                .get("/api/users")
        .then()
                .statusCode(429)
                .header("Retry-After", equalTo("30"))
                .body("error", equalTo("Too Many Requests"));
    }

    @Test
    @DisplayName("fixed-delay stub responds after simulated latency")
    void fixedLatencyStub() {
        wireMock.stubFor(get(urlEqualTo("/api/users/slow"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withFixedDelay(200)   // 200 ms simulated latency
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                { "data": { "id": 42 } }
                                """)));

        long start = System.currentTimeMillis();

        given(requestSpec)
        .when()
                .get("/api/users/slow")
        .then()
                .statusCode(200)
                .body("data.id", equalTo(42));

        long elapsed = System.currentTimeMillis() - start;
        org.assertj.core.api.Assertions.assertThat(elapsed).isGreaterThanOrEqualTo(200);
    }
}
