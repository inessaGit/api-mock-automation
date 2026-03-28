package io.portfolio.config;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

/**
 * Base class for all API tests.
 *
 * Starts a WireMock server on a random port before the test suite and
 * points REST Assured at it — no external network calls, no flaky tokens.
 */
public abstract class WireMockConfig {

    protected static WireMockServer wireMock;
    protected static RequestSpecification requestSpec;

    @BeforeAll
    static void startServer() {
        wireMock = new WireMockServer(
                WireMockConfiguration.options().dynamicPort()
        );
        wireMock.start();

        requestSpec = new RequestSpecBuilder()
                .setBaseUri("http://localhost")
                .setPort(wireMock.port())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .log(LogDetail.ALL)
                .build();

        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @BeforeEach
    void resetStubs() {
        wireMock.resetAll();
    }

    @AfterAll
    static void stopServer() {
        if (wireMock != null && wireMock.isRunning()) {
            wireMock.stop();
        }
    }
}
