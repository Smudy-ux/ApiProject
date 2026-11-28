# Sparta Academy API – Test Framework

Automated API tests for the **Sparta Academy API**, written in Java with **Cucumber (BDD)**, **REST Assured** and **JUnit 6**.
The tests run against the API in a Docker container, locally and in GitHub Actions.

| | |
|---|---|
| **System under test** | Sparta Academy API (ASP.NET Core 8, in-memory database), in [`api-tests/src/SpartaAcademyApp/`](api-tests/src/SpartaAcademyApp/) |
| **Test stack** | Java 21, Maven, Cucumber 8, REST Assured 6, JUnit Platform Suite, Hamcrest / AssertJ |
| **Coverage** | `POST /Auth/login`, `GET /api/Courses`, `GET /api/Courses/{id}`, and `GET`, `POST`, `PUT`, `DELETE` on `/api/Spartans` |
| **Defects found** | 10, logged as [GitHub Issues](https://github.com/Smudy-ux/ApiProject/issues) |

> `SpartaAcademyApp/` is the provided API, included only so it can be built and run in Docker. It is not part of the test framework and is not modified. The tests treat it as a black box over HTTP.

---

## Project structure

```
ApiProject/
├── .github/workflows/tests.yaml        # CI pipeline
└── api-tests/                          # Maven project
    ├── pom.xml                         # Dependencies, Java 21, baseUrl, surefire config
    └── src/
        ├── SpartaAcademyApp/           # The API under test (.NET 8) and its Dockerfile
        └── test/
            ├── java/com/sparta/academy/
            │   ├── RunCucumberTest.java    # Cucumber suite runner
            │   ├── client/ApiSpec.java     # Base URL, paths, JSON request specs
            │   ├── context/TestContext.java# State shared between steps in a scenario
            │   ├── models/                 # Jackson POJOs for request/response bodies
            │   └── steps/                  # Step definitions (Common, Auth, Courses, Spartans)
            └── resources/
                ├── features/               # auth, courses, spartans .feature files
                └── junit-platform.properties
```

| Layer | Responsibility |
|---|---|
| **Feature files** | Scenarios in plain English, tagged `@Happy` or `@Sad` |
| **Step definitions** | One class per resource; `CommonSteps` holds shared steps (get a token, check status code) |
| **TestContext** | Holds the last response and auth header; a fresh instance per scenario (PicoContainer) |
| **ApiSpec** | One place for base URL and paths; every request is built from it |
| **Models** | Typed request and response bodies |

### How a scenario runs

```mermaid
sequenceDiagram
    autonumber
    participant F as spartans.feature
    participant C as CommonSteps
    participant S as SpartansSteps
    participant X as TestContext
    participant A as Sparta API

    F->>C: When I have a valid token
    C->>A: POST /auth/login {sparta, global}
    A-->>C: 200 {token}
    C->>X: setAuthHeader("Bearer <token>")
    F->>S: And I request spartan "1"
    S->>X: getAuthHeader()
    S->>A: GET /api/spartans/1 (Authorization header)
    A-->>S: 200 {spartan}
    S->>X: setResponse(response)
    F->>C: Then the response status should be 200
    C->>X: getResponse().statusCode()
    F->>S: And the response should contain spartan 1 "Sparty" "McFly" ...
    S->>X: getResponse().as(SpartansItem)
```

---

## Prerequisites

- **Java 21** and **Maven 3.9+**
- **Docker** (no .NET SDK needed, the API builds inside Docker)
- Ports **8080** and **8081** free

---

## Getting started

```bash
# 1. Clone
git clone https://github.com/Smudy-ux/ApiProject.git
cd ApiProject

# 2. Build and start the API
docker build -t spartaacademyapi api-tests/src/SpartaAcademyApp/SpartaAcademyAPI
docker run -d --name sparta-api -p 8080:8080 -p 8081:8081 spartaacademyapi

# 3. Check it's up (expect 200 and 5 courses)
curl -i http://localhost:8080/api/Courses

# 4. Run the tests
cd api-tests
mvn test
```

Swagger UI: <http://localhost:8080/swagger/index.html>. More about the API itself is in its own [README](api-tests/src/SpartaAcademyApp/README.md).

### Restart the API before every run

The database is in memory, and the tests create, edit and delete data. A second run against the same container gives different results, so reset it first:

```bash
docker restart sparta-api
```

Other useful commands: `docker logs sparta-api` (stack traces for 500 errors), `docker stop sparta-api`, `docker rm -f sparta-api`.

---

## Running the tests

All commands run from `api-tests/`.

| What | Command |
|---|---|
| Everything | `mvn test` |
| By tag | `mvn test -Dcucumber.filter.tags="@Happy"` |
| One feature | `mvn test -Dcucumber.features=src/test/resources/features/auth.feature` |
| One scenario (by line) | `mvn test -Dcucumber.features=src/test/resources/features/spartans.feature:63` |
| By scenario name | `mvn test -Dcucumber.filter.name="Delete a spartan"` |
| Another host | `mvn test -DbaseUrl=http://localhost:9090` |

### Reports

Each run writes to `api-tests/target/cucumber-reports/`:

- `cucumber.html` – open in a browser to see every scenario and failure
- `cucumber.json` / `cucumber.xml` – for other tools and CI

### Expected results

The tests check what the API **should** do (per Swagger and REST conventions), not what it currently does, so some failures are expected. Each one maps to a logged defect.

A run against a freshly restarted container gives:

```
Tests run: 59, Failures: 18, Errors: 0, Skipped: 0
```

`testFailureIgnore` is on, so Maven still prints `BUILD SUCCESS`. Check the summary line instead. Many more failures usually means the container wasn't restarted; every test failing means the API isn't running (`docker ps`).

---

## Continuous integration

[`.github/workflows/tests.yaml`](.github/workflows/tests.yaml) runs on every push and pull request to `main`:

```mermaid
flowchart LR
    A["Push / PR to main"] --> U["unit-tests<br/>compile + non-Cucumber tests"]
    A --> B["api-tests<br/>build & start API in Docker"]
    B --> T["mvn test -Dtest=RunCucumberTest"]
    U --> M["auto-merge<br/>(PRs only)"]
    T --> M
```

1. **unit-tests** – compiles the framework and runs any tests other than the Cucumber suite.
2. **api-tests** – builds the image from `api-tests/src/SpartaAcademyApp/SpartaAcademyAPI`, starts it, waits for `/api/courses`, runs the Cucumber suite and uploads the **`test-report`** artifact. Container logs are printed on failure.
3. **auto-merge** – if both jobs pass on a non-draft PR from this repo, the PR is merged automatically.

---

## Contributing

1. Branch from `main`: `feature/<area>`, `fix/<description>` or `docs/<topic>`.
2. Restart the API and run the full suite before pushing.
3. Open a PR to `main`. It merges automatically once CI passes.

Commit messages: imperative and specific, e.g. `Add DELETE /api/Spartans/{id} tests (happy, 401, invalid ids)`.

### Writing tests

- One feature file per resource; tag every scenario `@Happy` or `@Sad`.
- Write steps in business language ("I create a spartan with valid details"), not HTTP language.
- Use `Scenario Outline` + `Examples` for boundaries and invalid data.
- Assert the **expected** behaviour. If the API differs, keep the expectation and log a defect.
- Reuse existing steps; put shared ones in `CommonSteps`.
- Share state only through `TestContext`, never static fields.
- Build every request from `ApiSpec`; never hard-code a host or port.
- Don't depend on data from other scenarios. Only seed data (e.g. spartan 1 "Sparty McFly") is fixed.

### Logging defects

Reproduce on a freshly restarted container, check `docker logs sparta-api`, then open a GitHub Issue titled `DEF-0XX: <what is wrong>` with: severity, environment, steps to reproduce, expected vs actual result, and the failing scenarios.
