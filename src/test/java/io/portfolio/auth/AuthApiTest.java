package io.portfolio.auth;

import com.github.tomakehurst.wiremock.client.WireMock;
import io.portfolio.config.WireMockConfig;
import io.portfolio.model.UserRequest;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.not;

@Tag("auth")
@DisplayName("Auth API")
class AuthApiTest extends WireMockConfig {

    // -------------------------------------------------------------------------
    // POST /api/login
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("POST /api/login")
    class Login {

        @Test
        @DisplayName("returns 200 and a token for valid credentials")
        void loginSuccess() {
            wireMock.stubFor(post(urlEqualTo("/api/login"))
                    .withRequestBody(matchingJsonPath("$.email"))
                    .withRequestBody(matchingJsonPath("$.password"))
                    .willReturn(aResponse()
                            .withStatus(200)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    { "token": "QpwL5tpe83ilfN2" }
                                    """)));

            UserRequest creds = UserRequest.builder()
                    .email("eve.holt@reqres.in")
                    .password("cityslicka")
                    .build();

            given(requestSpec)
                    .body(creds)
            .when()
                    .post("/api/login")
            .then()
                    .statusCode(200)
                    .body("token", not(emptyOrNullString()));
        }

        @Test
        @DisplayName("returns 400 when password is missing")
        void loginMissingPassword() {
            wireMock.stubFor(post(urlEqualTo("/api/login"))
                    .withRequestBody(matchingJsonPath("$.email"))
                    .withRequestBody(notMatching(".*password.*"))
                    .willReturn(aResponse()
                            .withStatus(400)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    { "error": "Missing password" }
                                    """)));

            UserRequest creds = UserRequest.builder()
                    .email("eve.holt@reqres.in")
                    .build();

            given(requestSpec)
                    .body(creds)
            .when()
                    .post("/api/login")
            .then()
                    .statusCode(400)
                    .body("error", equalTo("Missing password"));
        }

        @Test
        @DisplayName("returns 400 when email is missing")
        void loginMissingEmail() {
            wireMock.stubFor(post(urlEqualTo("/api/login"))
                    .withRequestBody(notMatching(".*email.*"))
                    .willReturn(aResponse()
                            .withStatus(400)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    { "error": "Missing email or username" }
                                    """)));

            UserRequest creds = UserRequest.builder()
                    .password("cityslicka")
                    .build();

            given(requestSpec)
                    .body(creds)
            .when()
                    .post("/api/login")
            .then()
                    .statusCode(400)
                    .body("error", equalTo("Missing email or username"));
        }

        @Test
        @DisplayName("token in response is a non-empty string")
        void loginTokenIsString() {
            wireMock.stubFor(post(urlEqualTo("/api/login"))
                    .willReturn(aResponse()
                            .withStatus(200)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    { "token": "QpwL5tpe83ilfN2" }
                                    """)));

            UserRequest creds = UserRequest.builder()
                    .email("eve.holt@reqres.in")
                    .password("cityslicka")
                    .build();

            Response response = given(requestSpec)
                    .body(creds)
            .when()
                    .post("/api/login")
            .then()
                    .statusCode(200)
                    .extract().response();

            String token = response.jsonPath().getString("token");
            assertThat(token).isNotBlank();
        }
    }

    // -------------------------------------------------------------------------
    // POST /api/register
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("POST /api/register")
    class Register {

        @Test
        @DisplayName("returns 201 with id and token for valid registration")
        void registerSuccess() {
            wireMock.stubFor(post(urlEqualTo("/api/register"))
                    .withRequestBody(matchingJsonPath("$.email"))
                    .withRequestBody(matchingJsonPath("$.password"))
                    .willReturn(aResponse()
                            .withStatus(201)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    { "id": 4, "token": "QpwL5tpe83ilfN2" }
                                    """)));

            UserRequest creds = UserRequest.builder()
                    .email("eve.holt@reqres.in")
                    .password("pistol")
                    .build();

            given(requestSpec)
                    .body(creds)
            .when()
                    .post("/api/register")
            .then()
                    .statusCode(201)
                    .body("id", equalTo(4))
                    .body("token", not(emptyOrNullString()));
        }

        @Test
        @DisplayName("returns 400 when registering without a password")
        void registerMissingPassword() {
            wireMock.stubFor(post(urlEqualTo("/api/register"))
                    .withRequestBody(notMatching(".*password.*"))
                    .willReturn(aResponse()
                            .withStatus(400)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    { "error": "Missing password" }
                                    """)));

            UserRequest creds = UserRequest.builder()
                    .email("sydney@fife")
                    .build();

            given(requestSpec)
                    .body(creds)
            .when()
                    .post("/api/register")
            .then()
                    .statusCode(400)
                    .body("error", equalTo("Missing password"));
        }
    }
}
