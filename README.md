# api-mock-automation

REST Assured + WireMock API test suite. No external services, no expiring tokens — every test runs deterministically in CI by mocking the HTTP layer with WireMock.

---

## Why mocked tests instead of hitting a live API?

Live sandbox APIs (like reqres.in) introduce three failure modes that have nothing to do with your test logic:

1. **Expiring tokens** — auth keys rotate and your CI breaks at 2 am
2. **Network flakiness** — timeout on a slow response, test marked as failed
3. **API changes** — third party updates their contract, your suite turns red

WireMock eliminates all three. You own the server behavior. Tests are fast, offline-capable, and stable forever.

---

## Tech stack

| Tool | Version | Role |
|---|---|---|
| Java | 17 | Language |
| Maven | 3.x | Build + dependency management |
| JUnit 5 | 5.10.2 | Test runner |
| REST Assured | 5.4.0 | HTTP client DSL for assertions |
| WireMock | 3.4.2 | In-process HTTP mock server |
| AssertJ | 3.25.3 | Fluent Java assertions |
| Jackson | 2.17.0 | JSON serialization of request bodies |
| Lombok | 1.18.32 | Boilerplate reduction (`@Builder`, `@Data`) |
| Logback | 1.5.3 | Test logging |

---

## Project structure

```
api-mock-automation/
├── pom.xml
├── .github/
│   └── workflows/
│       └── ci.yml                        # GitHub Actions pipeline
└── src/
    └── test/
        ├── java/
        │   └── io/portfolio/
        │       ├── config/
        │       │   └── WireMockConfig.java       # base class — starts WireMock, builds RequestSpec
        │       ├── model/
        │       │   └── UserRequest.java           # Lombok request body builder
        │       ├── auth/
        │       │   └── AuthApiTest.java           # login + register scenarios
        │       ├── users/
        │       │   ├── UserCrudTest.java          # GET / POST / PUT / PATCH / DELETE
        │       │   └── UserSchemaTest.java        # JSON schema contract validation
        │       └── contract/
        │           └── DelayAndFaultTest.java     # 4xx / 5xx + latency simulation
        └── resources/
            ├── logback-test.xml
            └── schemas/
                ├── single-user.json              # JSON Schema draft-07
                └── user-list.json
```

---

## How to run

### Prerequisites

- Java 17+ installed (`java -version`)
- Maven 3.8+ installed (`mvn -version`)

### Run all tests

```bash
cd api-mock-automation
mvn test
```

### Run a single test class

```bash
mvn test -Dtest=AuthApiTest
```

### Run by tag (e.g. only auth tests)

```bash
mvn test -Dgroups=auth
```

Available tags: `auth`, `users`, `schema`, `contract`

### Run and open the Surefire report

```bash
mvn test
open target/surefire-reports/*.txt
```

---

## Step-by-step: how the framework works

### Step 1 — WireMock starts on a random port

`WireMockConfig` is the `abstract` base class every test class extends. It runs JUnit 5 lifecycle hooks:

```java
@BeforeAll
static void startServer() {
    wireMock = new WireMockServer(
            WireMockConfiguration.options().dynamicPort()
    );
    wireMock.start();
    ...
}
```

**Why a random port?** Avoids port collisions when tests run in parallel or alongside other services. The port is determined at runtime, not hard-coded.

### Step 2 — REST Assured is pointed at WireMock

Still in `WireMockConfig`, a shared `RequestSpecification` is built once and reused by every test:

```java
requestSpec = new RequestSpecBuilder()
        .setBaseUri("http://localhost")
        .setPort(wireMock.port())
        .setContentType(ContentType.JSON)
        .setAccept(ContentType.JSON)
        .log(LogDetail.ALL)
        .build();
```

This means test methods never repeat the base URL, port, or headers — they just call `given(requestSpec)`.

### Step 3 — Stubs are registered per-test, then wiped

`@BeforeEach` calls `wireMock.resetAll()` before each test. This means:

- Stubs defined in test A are gone before test B runs
- No bleed-through between tests
- Each test is self-documenting: the stub definition *is* the contract spec

### Step 4 — A test registers its stub, then asserts the response

Pattern used throughout:

```java
// 1. Tell WireMock what to return
wireMock.stubFor(post(urlEqualTo("/api/login"))
        .withRequestBody(matchingJsonPath("$.email"))
        .willReturn(aResponse()
                .withStatus(200)
                .withBody("{ \"token\": \"abc123\" }")));

// 2. Make the request and assert
given(requestSpec)
        .body(creds)
.when()
        .post("/api/login")
.then()
        .statusCode(200)
        .body("token", not(emptyOrNullString()));
```

The stub and the assertion are co-located in the same test method. Reading one test tells you the full input/output contract.

### Step 5 — Request body matching with `matchingJsonPath`

WireMock can match stubs by inspecting the incoming request body using JSONPath:

```java
// Match only if $.name == "morpheus"
.withRequestBody(matchingJsonPath("$.name", WireMock.equalTo("morpheus")))

// Match only if $.password field is absent
.withRequestBody(notMatching(".*password.*"))
```

This lets you test different server responses for valid vs. invalid payloads without running two separate servers.

### Step 6 — JSON Schema validation

`UserSchemaTest` goes beyond value assertions and validates the entire response shape against a draft-07 JSON Schema file:

```java
.body(matchesJsonSchemaInClasspath("schemas/single-user.json"))
```

Schema files live in `src/test/resources/schemas/`. They enforce required fields, types, and (where strict) `additionalProperties: false`. A schema test catches contract regressions that field-level assertions might miss.

### Step 7 — Fault injection and latency simulation

`DelayAndFaultTest` shows WireMock features beyond happy-path stubs:

```java
// Simulate a 503
.willReturn(aResponse().withStatus(503))

// Simulate 429 with Retry-After header
.willReturn(aResponse().withStatus(429).withHeader("Retry-After", "30"))

// Simulate 200ms network latency
.willReturn(aResponse().withStatus(200).withFixedDelay(200))

// Match only requests that have NO Authorization header
.withHeader("Authorization", absent())
```

These tests verify that the system under test handles degraded conditions correctly — not just green-path flows.

### Step 8 — CI runs with zero secrets

`.github/workflows/ci.yml` runs `mvn test` on every push. Because WireMock is an in-process server:

- No API keys needed
- No network access needed
- Tests pass identically on any developer machine, any CI runner, any OS

---

## Import gotcha: WireMock vs. Hamcrest `equalTo`

Both WireMock and Hamcrest export a method called `equalTo`. When they're both on the classpath, the wildcard import `import static com.github.tomakehurst.wiremock.client.WireMock.*` pulls in WireMock's version, which breaks REST Assured's `.body()` and `.header()` matchers (they expect a Hamcrest `Matcher`, not a WireMock `StringValuePattern`).

**The fix used in this project:**

- REST Assured assertions import Hamcrest's `equalTo` statically
- WireMock stub definitions use the qualified form `WireMock.equalTo(...)` where needed

```java
// Hamcrest — for REST Assured .then() chains
import static org.hamcrest.Matchers.equalTo;

// WireMock — qualified in stub definitions to avoid shadowing
.withQueryParam("page", WireMock.equalTo("1"))
```

---

## Test count

| Class | Tests |
|---|---|
| `AuthApiTest` | 6 |
| `UserCrudTest` | 13 |
| `UserSchemaTest` | 2 |
| `DelayAndFaultTest` | 5 |
| **Total** | **26** |

> Note: JUnit 5 nested classes report a 0-test parent entry in Surefire alongside the nested class entries — total unique tests is 23.
