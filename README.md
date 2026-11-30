# Sparta Academy API – Test Framework

Automated API test suite for the Sparta Academy API, built with Java 21, Cucumber 8, REST Assured 6, and JUnit 6. It tests happy paths, sad paths, and edge cases against the API running in Docker, both locally and in GitHub Actions.

**Endpoints covered:**
- `POST /Auth/login`
- `GET /api/Courses` and `GET /api/Courses/{id}`
- `GET`, `POST`, `PUT`, and `DELETE` on `/api/Spartans`

Ten defects found during testing are logged as [GitHub Issues](https://github.com/Smudy-ux/ApiProject/issues) (`DEF-001` to `DEF-010`).

> **Note on the API under test:** The Sparta Academy API (ASP.NET Core 8 with an in-memory database) lives in [`api-tests/src/SpartaAcademyApp/`](api-tests/src/SpartaAcademyApp/). It is included purely so Docker can build and run it. The framework treats it as a black box over HTTP and never modifies its code.

## Tech Stack

Java 21, Maven, Cucumber 8, REST Assured 6, JUnit 6 (JUnit Platform), Mockito, AssertJ, JaCoCo, Docker, GitHub Actions.

## Architecture

```mermaid
flowchart LR
    F["Feature files<br/>(Gherkin)"] --> S["Step definitions"]
    D["CSV test data"] --> R["CsvReader"] --> S
    S <--> C["TestContext<br/>(per scenario)"]
    S --> A["ApiSpec + models<br/>(REST Assured)"]
    A --> API[("Sparta Academy API<br/>in Docker")]
    S --> REP["Cucumber reports"]
```

- **Feature files** define expected behaviour in plain English, split by resource and tagged `@Happy` or `@Sad`.
- **Step definitions** map each Gherkin step to an API call or assertion, with shared steps (authentication, status checks) kept in `CommonSteps`.
- **TestContext** stores the latest response, auth header, and active CSV row. PicoContainer creates a fresh instance for every scenario so state never leaks.
- **ApiSpec** centralises the base URL, endpoint paths, and request specifications.
- **Models** are Jackson POJOs for typed request and response bodies.
- **CsvReader** loads parameterised test cases from CSV files under `testdata/`.

### Project Structure

```text
ApiProject/
├── .github/workflows/tests.yaml          # CI pipeline
└── api-tests/
    ├── pom.xml                           # Dependencies, Java 21, baseUrl, Surefire config
    └── src/
        ├── SpartaAcademyApp/             # Provided .NET 8 API and Dockerfile
        ├── main/java/com/sparta/academy/
        │   ├── client/ApiSpec.java       # Base URL, paths, JSON request specs
        │   ├── context/TestContext.java  # Per-scenario shared state
        │   ├── data/CsvReader.java       # External CSV loader
        │   └── models/                   # Request/response POJOs
        └── test/
            ├── java/com/sparta/academy/
            │   ├── RunCucumberTest.java  # Cucumber suite runner
            │   ├── steps/                # Step definitions (Common, Auth, Courses, Spartans)
            │   └── unit/                 # JUnit + Mockito unit tests
            └── resources/
                ├── features/             # auth, courses, spartans .feature files
                ├── testdata/             # CSV files for Scenario Outlines
                └── junit-platform.properties
```

### How a Scenario Runs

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

## Prerequisites

- Java 21 and Maven 3.9+
- Docker (no .NET SDK required, as the API builds inside the container)
- Ports `8080` and `8081` available
- Postman (optional, for manual exploration)

## Setup

```bash
# 1. Clone the repo
git clone [https://github.com/Smudy-ux/ApiProject.git](https://github.com/Smudy-ux/ApiProject.git)
cd ApiProject

# 2. Build and start the API container
docker build -t spartaacademyapi api-tests/src/SpartaAcademyApp/SpartaAcademyAPI
docker run -d --name sparta-api -p 8080:8080 -p 8081:8081 spartaacademyapi

# 3. Verify the API is responding (expect 200 and 5 courses)
curl -i http://localhost:8080/api/Courses

# 4. Run the test suite
cd api-tests
mvn test
```

Swagger UI is available at <http://localhost:8080/swagger/index.html>. For more on the API itself, see its [README](api-tests/src/SpartaAcademyApp/README.md).

### Resetting the API Between Runs

Because the API uses an in-memory database and the suite creates, updates, and deletes records, running the tests twice against the same container produces inconsistent results. Restart it before each full run:

```bash
docker restart sparta-api
```

Handy container commands: `docker logs sparta-api` (useful for 500 stack traces), `docker stop sparta-api`, and `docker rm -f sparta-api`.

## Running the Tests

Run all Maven commands from inside `api-tests/`:

```bash
mvn test                                                                     # Full suite (unit + API)
mvn test -Dtest=RunCucumberTest                                              # API tests only
mvn test -Dtest='!RunCucumberTest' -Dsurefire.failIfNoSpecifiedTests=false   # Unit tests only
mvn test -Dcucumber.filter.tags="@Happy"                                     # Filter by tag
mvn test -Dcucumber.features=src/test/resources/features/auth.feature        # Single feature file
mvn test -Dcucumber.features=src/test/resources/features/spartans.feature:63 # Single scenario by line
mvn test -Dcucumber.filter.name="Delete a spartan"                           # Filter by scenario name
mvn test -DbaseUrl=http://localhost:9090                                     # Point at another host
```

### Reports

| Report | Location |
|---|---|
| Cucumber (HTML, JSON, JUnit XML) | `api-tests/target/cucumber-reports/` |
| Unit test results (Surefire) | `api-tests/target/surefire-reports/` |
| Code coverage (JaCoCo) | `api-tests/target/site/jacoco/index.html` |

Open `cucumber.html` in a browser for a breakdown of every scenario and failure.

### Expected Results

The tests assert what the API *should* do according to Swagger and REST conventions, not its current buggy behaviour, so some failures are expected. On a freshly restarted container, the Cucumber suite returns:

```text
Tests run: 66, Failures: 25, Errors: 0, Skipped: 0
```

Each failure maps to a logged defect. Because `testFailureIgnore` is enabled, Maven still finishes with `BUILD SUCCESS`, so always check the summary line. If you see significantly more failures, the container probably wasn't restarted; if everything fails, check that the container is actually up (`docker ps`).

## Test Data

Scenario Outlines pull their inputs from CSV files in `src/test/resources/testdata/`. The first column holds the case name referenced by the `Examples` table:

```gherkin
Scenario Outline: Request course with invalid id - <case>
  Given I use test case "<case>" from "invalid_course_ids.csv"
  And I have a valid token
  When I request the test case course
  Then the response status should be the test case status

  Examples:
    | case    |
    | zero    |
    | letters |
```

```csv
case,id,status
zero,0,404
letters,abc,400
```

To add a new case, append a row to the CSV and add its name to the `Examples` table. Avoid commas inside field values.

## Unit Tests

The framework code itself (`ApiSpec`, `TestContext`, `CsvReader`, models, and step definitions) is tested with JUnit and Mockito. `Response` and `TestContext` are mocked so the suite runs without Docker. Currently, all 45 unit tests pass with roughly 97% instruction coverage.

## Continuous Integration

[`.github/workflows/tests.yaml`](.github/workflows/tests.yaml) runs on every push and pull request to `main`:

```mermaid
flowchart LR
    A["Push / PR to main"] --> U["unit-tests<br/>compile, unit tests & JaCoCo"]
    A --> B["api-tests<br/>build & start API in Docker"]
    B --> T["mvn test -Dtest=RunCucumberTest"]
    U --> M["auto-merge<br/>(PRs only)"]
    T --> M
```

1. **unit-tests**: Compiles the project, runs non-Cucumber tests, and uploads Surefire and JaCoCo reports.
2. **api-tests**: Builds and starts the Docker container, waits for `/api/courses`, runs the Cucumber suite, and uploads the `test-report` artifact. Container logs are printed if anything fails.
3. **auto-merge**: Automatically merges non-draft PRs from this repository once both jobs pass.

## Logging Defects

Before opening an issue, reproduce the bug on a freshly restarted container and inspect `docker logs sparta-api`. Log it as a GitHub Issue titled `DEF-0XX: <short summary>`, including:

- Severity and environment
- Steps to reproduce
- Expected vs actual result
- Related failing scenarios

## Contributing

1. Branch off `main` using `feature/<area>`, `fix/<description>`, or `docs/<topic>`.
2. Restart the API container and run the full test suite locally before pushing.
3. Open a pull request to `main` (it merges automatically once CI goes green).

Keep commit messages short and imperative, e.g. `Add DELETE /api/Spartans/{id} tests (happy, 401, invalid ids)`.

### Guidelines for Writing Tests

- Keep one feature file per resource and tag every scenario `@Happy` or `@Sad`.
- Write Gherkin steps in business language ("I create a spartan with valid details") rather than HTTP terms.
- Use `Scenario Outline` with CSV files in `testdata/` for boundaries and invalid inputs.
- Assert the expected behaviour. If the API behaves differently, keep the assertion and log a defect.
- Reuse existing steps, put shared ones in `CommonSteps`, and share state only through `TestContext` (never static fields).
- Build all requests through `ApiSpec` instead of hard-coding hosts or ports.
- Keep scenarios independent; rely only on seed data (such as spartan 1, Sparty McFly).
- Add or update unit tests whenever you change framework code.
