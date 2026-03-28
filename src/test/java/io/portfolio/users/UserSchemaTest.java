package io.portfolio.users;

import io.portfolio.config.WireMockConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

/**
 * JSON-Schema validation tests.
 *
 * Keeps schema contracts separate from value assertions so schema regressions
 * are immediately obvious rather than buried in field-level failures.
 */
@Tag("schema")
@DisplayName("User response JSON schema")
class UserSchemaTest extends WireMockConfig {

    @Test
    @DisplayName("single user response matches schema")
    void singleUserSchema() {
        wireMock.stubFor(get(urlEqualTo("/api/users/1"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "data": {
                                    "id": 1,
                                    "email": "george.bluth@reqres.in",
                                    "first_name": "George",
                                    "last_name": "Bluth",
                                    "avatar": "https://reqres.in/img/faces/1-image.jpg"
                                  }
                                }
                                """)));

        given(requestSpec)
        .when()
                .get("/api/users/1")
        .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/single-user.json"));
    }

    @Test
    @DisplayName("user list response matches schema")
    void userListSchema() {
        wireMock.stubFor(get(urlPathEqualTo("/api/users"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "page": 1,
                                  "per_page": 6,
                                  "total": 12,
                                  "total_pages": 2,
                                  "data": [
                                    {
                                      "id": 1,
                                      "email": "george.bluth@reqres.in",
                                      "first_name": "George",
                                      "last_name": "Bluth",
                                      "avatar": "https://reqres.in/img/faces/1-image.jpg"
                                    }
                                  ]
                                }
                                """)));

        given(requestSpec)
        .when()
                .get("/api/users")
        .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/user-list.json"));
    }
}
