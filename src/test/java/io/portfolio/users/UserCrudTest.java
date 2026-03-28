package io.portfolio.users;

import com.github.tomakehurst.wiremock.client.WireMock;
import io.portfolio.config.WireMockConfig;
import io.portfolio.model.UserRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

@Tag("users")
@DisplayName("Users CRUD API")
class UserCrudTest extends WireMockConfig {

    // -------------------------------------------------------------------------
    // GET /api/users
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("GET /api/users")
    class GetUsers {

        @Test
        @DisplayName("returns 200 with a paginated list of users")
        void listUsersPage1() {
            wireMock.stubFor(get(urlPathEqualTo("/api/users"))
                    .withQueryParam("page", WireMock.equalTo("1"))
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
                                        { "id": 1, "email": "george.bluth@reqres.in",  "first_name": "George", "last_name": "Bluth"  },
                                        { "id": 2, "email": "janet.weaver@reqres.in",  "first_name": "Janet",  "last_name": "Weaver" },
                                        { "id": 3, "email": "emma.wong@reqres.in",     "first_name": "Emma",   "last_name": "Wong"   }
                                      ]
                                    }
                                    """)));

            given(requestSpec)
                    .queryParam("page", 1)
            .when()
                    .get("/api/users")
            .then()
                    .statusCode(200)
                    .body("page", equalTo(1))
                    .body("total_pages", equalTo(2))
                    .body("data", hasSize(3))
                    .body("data[0].id", equalTo(1))
                    .body("data[0].email", not(emptyOrNullString()));
        }

        @Test
        @DisplayName("returns empty data array on a page beyond total_pages")
        void listUsersEmptyPage() {
            wireMock.stubFor(get(urlPathEqualTo("/api/users"))
                    .withQueryParam("page", WireMock.equalTo("99"))
                    .willReturn(aResponse()
                            .withStatus(200)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    { "page": 99, "per_page": 6, "total": 12, "total_pages": 2, "data": [] }
                                    """)));

            given(requestSpec)
                    .queryParam("page", 99)
            .when()
                    .get("/api/users")
            .then()
                    .statusCode(200)
                    .body("data", empty());
        }
    }

    // -------------------------------------------------------------------------
    // GET /api/users/{id}
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("GET /api/users/{id}")
    class GetUser {

        @Test
        @DisplayName("returns 200 with user details for a known id")
        void getUserFound() {
            wireMock.stubFor(get(urlEqualTo("/api/users/2"))
                    .willReturn(aResponse()
                            .withStatus(200)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    {
                                      "data": {
                                        "id": 2,
                                        "email": "janet.weaver@reqres.in",
                                        "first_name": "Janet",
                                        "last_name": "Weaver",
                                        "avatar": "https://reqres.in/img/faces/2-image.jpg"
                                      }
                                    }
                                    """)));

            given(requestSpec)
            .when()
                    .get("/api/users/2")
            .then()
                    .statusCode(200)
                    .body("data.id", equalTo(2))
                    .body("data.email", equalTo("janet.weaver@reqres.in"))
                    .body("data.first_name", equalTo("Janet"))
                    .body("data.last_name", equalTo("Weaver"));
        }

        @Test
        @DisplayName("returns 404 for an unknown user id")
        void getUserNotFound() {
            wireMock.stubFor(get(urlEqualTo("/api/users/999"))
                    .willReturn(aResponse()
                            .withStatus(404)
                            .withHeader("Content-Type", "application/json")
                            .withBody("{}")));

            given(requestSpec)
            .when()
                    .get("/api/users/999")
            .then()
                    .statusCode(404);
        }
    }

    // -------------------------------------------------------------------------
    // POST /api/users
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("POST /api/users")
    class CreateUser {

        @Test
        @DisplayName("returns 201 with id and createdAt for a new user")
        void createUserSuccess() {
            wireMock.stubFor(post(urlEqualTo("/api/users"))
                    .withRequestBody(matchingJsonPath("$.name", WireMock.equalTo("morpheus")))
                    .withRequestBody(matchingJsonPath("$.job", WireMock.equalTo("leader")))
                    .willReturn(aResponse()
                            .withStatus(201)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    {
                                      "name": "morpheus",
                                      "job": "leader",
                                      "id": "583",
                                      "createdAt": "2024-01-15T12:00:00.000Z"
                                    }
                                    """)));

            UserRequest newUser = UserRequest.builder()
                    .name("morpheus")
                    .job("leader")
                    .build();

            given(requestSpec)
                    .body(newUser)
            .when()
                    .post("/api/users")
            .then()
                    .statusCode(201)
                    .body("name", equalTo("morpheus"))
                    .body("job", equalTo("leader"))
                    .body("id", not(emptyOrNullString()))
                    .body("createdAt", not(emptyOrNullString()));
        }

        @Test
        @DisplayName("returns 400 when name is missing")
        void createUserMissingName() {
            wireMock.stubFor(post(urlEqualTo("/api/users"))
                    .withRequestBody(notMatching(".*\"name\".*"))
                    .willReturn(aResponse()
                            .withStatus(400)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    { "error": "name is required" }
                                    """)));

            UserRequest newUser = UserRequest.builder()
                    .job("leader")
                    .build();

            given(requestSpec)
                    .body(newUser)
            .when()
                    .post("/api/users")
            .then()
                    .statusCode(400)
                    .body("error", equalTo("name is required"));
        }
    }

    // -------------------------------------------------------------------------
    // PUT /api/users/{id}
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("PUT /api/users/{id}")
    class UpdateUser {

        @Test
        @DisplayName("returns 200 with updatedAt for a full update")
        void putUserSuccess() {
            wireMock.stubFor(put(urlEqualTo("/api/users/2"))
                    .withRequestBody(matchingJsonPath("$.name"))
                    .withRequestBody(matchingJsonPath("$.job"))
                    .willReturn(aResponse()
                            .withStatus(200)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    {
                                      "name": "morpheus",
                                      "job": "zion resident",
                                      "updatedAt": "2024-01-15T12:05:00.000Z"
                                    }
                                    """)));

            UserRequest update = UserRequest.builder()
                    .name("morpheus")
                    .job("zion resident")
                    .build();

            given(requestSpec)
                    .body(update)
            .when()
                    .put("/api/users/2")
            .then()
                    .statusCode(200)
                    .body("name", equalTo("morpheus"))
                    .body("job", equalTo("zion resident"))
                    .body("updatedAt", not(emptyOrNullString()));
        }
    }

    // -------------------------------------------------------------------------
    // PATCH /api/users/{id}
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("PATCH /api/users/{id}")
    class PatchUser {

        @Test
        @DisplayName("returns 200 with updatedAt for a partial update")
        void patchUserSuccess() {
            wireMock.stubFor(patch(urlEqualTo("/api/users/2"))
                    .withRequestBody(matchingJsonPath("$.job"))
                    .willReturn(aResponse()
                            .withStatus(200)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    {
                                      "job": "zion resident",
                                      "updatedAt": "2024-01-15T12:10:00.000Z"
                                    }
                                    """)));

            UserRequest patch = UserRequest.builder()
                    .job("zion resident")
                    .build();

            given(requestSpec)
                    .body(patch)
            .when()
                    .patch("/api/users/2")
            .then()
                    .statusCode(200)
                    .body("job", equalTo("zion resident"))
                    .body("updatedAt", not(emptyOrNullString()));
        }
    }

    // -------------------------------------------------------------------------
    // DELETE /api/users/{id}
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("DELETE /api/users/{id}")
    class DeleteUser {

        @Test
        @DisplayName("returns 204 No Content for a successful delete")
        void deleteUserSuccess() {
            wireMock.stubFor(delete(urlEqualTo("/api/users/2"))
                    .willReturn(aResponse()
                            .withStatus(204)));

            given(requestSpec)
            .when()
                    .delete("/api/users/2")
            .then()
                    .statusCode(204);
        }

        @Test
        @DisplayName("returns 404 when deleting a non-existent user")
        void deleteUserNotFound() {
            wireMock.stubFor(delete(urlEqualTo("/api/users/999"))
                    .willReturn(aResponse()
                            .withStatus(404)
                            .withHeader("Content-Type", "application/json")
                            .withBody("{}")));

            given(requestSpec)
            .when()
                    .delete("/api/users/999")
            .then()
                    .statusCode(404);
        }
    }
}
