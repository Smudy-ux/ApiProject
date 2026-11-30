# Sparta Academy API - Test Framework

Automated API test suite for the Sparta Academy API, built with Java 21, Cucumber 8, REST Assured 6, and JUnit 6. It covers happy paths, sad paths, and boundary cases against the API running in Docker, both locally and in GitHub Actions.

**Endpoints covered:**
- `POST /Auth/login`
- `GET /api/Courses` and `GET /api/Courses/{id}`
- `GET`, `POST`, `PUT`, and `DELETE` on `/api/Spartans`

The 10 defects found during testing (`DEF-001` to `DEF-010`) are logged as [GitHub Issues](https://github.com/Smudy-ux/ApiProject/issues) and tracked on the project Trello board. A full write-up with steps, expected vs actual results and screenshots is in [`docs/ApiProject_Defects.md`](docs/ApiProject_Defects.md).

> **Note on the API under test:** The Sparta Academy API (ASP.NET Core 8 with an in-memory database) lives in [`api-tests/src/SpartaAcademyApp/`](api-tests/src/SpartaAcademyApp/). It is only included so Docker can build and run it locally and in CI. The test suite treats it as a black box over HTTP and does not modify its code.

## Tech Stack

Java 21, Maven, Cucumber 8, REST Assured 6, JUnit 6 (JUnit Platform), Mockito 5, AssertJ, JaCoCo, Docker, GitHub Actions.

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

- **Feature files** describe the expected behaviour in plain English, grouped by resource and tagged `@Happy` or `@Sad`.
- **Step definitions** turn each Gherkin step into an HTTP request or assertion, with shared steps (auth, status checks, CSV loading) kept in `CommonSteps`.
- **TestContext** holds the latest response, auth header, and active CSV row. PicoContainer creates a fresh instance for every scenario so state cannot leak between tests.
- **ApiSpec** keeps the base URL, endpoint paths, and default JSON request settings in one place.
- **Models** are Jackson POJOs for typed request and response bodies.
- **CsvReader** pulls parameterised test rows from CSV files under `testdata/`.

### Project Structure

```text
ApiProject/
├── .github/workflows/tests.yaml          # CI pipeline
├── docs/ApiProject_Defects.md            # Defect log (DEF-001 to DEF-010)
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

    F->>C: Given I have a valid token
    C->>A: POST /Auth/login {sparta, global}
    A-->>C: 200 {token}
    C->>X: setAuthHeader("Bearer <token>")
    F->>S: When I request spartan "1"
    S->>X: getAuthHeader()
    S->>A: GET /api/Spartans/1 (Authorization header)
    A-->>S: 200 {spartan}
    S->>X: setResponse(response)
    F->>C: Then the response status should be 200
    C->>X: getResponse().statusCode()
    F->>S: And the response should contain spartan 1 "Sparty" "McFly" ...
    S->>X: getResponse().as(SpartansItem)
```

## Prerequisites

- Java 21 and Maven 3.9+
- Docker (no .NET SDK needed; the API builds inside the container)
- Ports `8080` and `8081` free
- Postman (optional, used for manual exploration)

## Setup

```bash
# 1. Clone the repo
git clone [https://github.com/Smudy-ux/ApiProject.git](https://github.com/Smudy-ux/ApiProject.git)
cd ApiProject

# 2. Build and start the API container
docker build -t spartaacademyapi api-tests/src/SpartaAcademyApp/SpartaAcademyAPI
docker run -d --name sparta-api -p 8080:8080 -p 8081:8081 spartaacademyapi

# 3. Check the API is up (should return 200 and 5 courses)
curl -i http://localhost:8080/api/Courses

# 4. Run the full test suite
cd api-tests
mvn test
```

Swagger UI runs at http://localhost:8080/swagger/index.html. For details on the API itself, check its [README](api-tests/src/SpartaAcademyApp/README.md).

### Resetting the API Between Runs

The API uses an in-memory database, and the tests create, update, and delete records. Running the suite twice without a reset will give you dirty data and extra failures, so restart the container before each full run:

```bash
docker restart sparta-api
```

Useful container commands:
- `docker logs sparta-api` (handy for checking 500 stack traces)
- `docker stop sparta-api`
- `docker rm -f sparta-api`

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

Open `cucumber.html` in a browser to inspect each scenario and failure.

### Expected Results

The suite tests what the API *should* do based on Swagger and standard REST behaviour, not its current bugs, so failures are expected. On a freshly restarted container, the Cucumber run reports:

```text
Tests run: 66, Failures: 25, Errors: 0, Skipped: 0
```

Every failure maps to a logged defect (`DEF-001` to `DEF-005`, `DEF-007` to `DEF-009`). Because `testFailureIgnore` is set in Surefire, Maven still exits with `BUILD SUCCESS`, so always check the summary line. If you get more than 25 failures, the container probably wasn't restarted; if everything fails, check that the container is running with `docker ps`.

## Test Data

Scenario Outlines read their inputs from CSV files in `src/test/resources/testdata/`. The first column (`case`) matches the name listed in the feature file's `Examples` table:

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

To add a new case, add a row to the CSV file and list its case name under `Examples`. Avoid commas inside field values, as `CsvReader` splits rows directly on `,`.

## Unit Tests

The framework classes (`ApiSpec`, `TestContext`, `CsvReader`, models, and step definitions) have their own unit tests written with JUnit and Mockito. `Response` and `TestContext` are mocked so the unit suite runs fast and doesn't need Docker. All 45 unit tests pass, with 97% instruction coverage and 98% line coverage across `src/main`.

## Continuous Integration

[`.github/workflows/tests.yaml`](.github/workflows/tests.yaml) runs on every push and pull request targeting `main`:

```mermaid
flowchart LR
    A["Push / PR to main"] --> U["unit-tests<br/>compile, unit tests & JaCoCo"]
    A --> B["api-tests<br/>build & start API in Docker"]
    B --> T["mvn test -Dtest=RunCucumberTest"]
    U --> M["auto-merge<br/>(PRs only)"]
    T --> M
```

1. **unit-tests:** Compiles the project, runs all non-Cucumber unit tests, and uploads the Surefire and JaCoCo reports as artifacts.
2. **api-tests:** Builds and starts the API container, waits for `/api/Courses` to respond, runs the Cucumber suite, and uploads the `test-report` artifact (printing container logs if the job fails).
3. **auto-merge:** Automatically merges non-draft PRs from this repo once both jobs succeed.

## Logging Defects

Before raising a new defect, reproduce it on a freshly restarted container and check `docker logs sparta-api` for server-side errors. Log it as a GitHub Issue titled `DEF-0XX: <short summary>` with:

- Severity and environment
- Steps to reproduce
- Expected vs actual result
- Related failing scenarios

## Contributing

1. Branch off `main` using `feature/<area>`, `fix/<description>`, or `docs/<topic>`.
2. Restart the API container and run the full suite locally before pushing.
3. Open a pull request to `main` (CI will auto-merge it once both jobs go green).

Keep commit messages short and imperative, e.g. `Add DELETE /api/Spartans/{id} tests (happy, 401, invalid ids)`.

### Guidelines for Writing Tests

- Keep one feature file per resource and tag every scenario `@Happy` or `@Sad`.
- Write Gherkin steps in plain business terms (`I create a spartan with valid details`) rather than raw HTTP details.
- Use `Scenario Outline` with CSV files in `testdata/` for boundaries and invalid inputs.
- Always assert the expected behaviour. If the API disagrees, leave the assertion as-is and log a defect.
- Reuse existing steps, put shared ones in `CommonSteps`, and pass state only through `TestContext` (no static fields).
- Build requests through `ApiSpec` instead of hard-coding URLs or ports.
- Keep scenarios independent and only rely on seed data (such as spartan 1, Sparty McFly).
- Add or update unit tests whenever you change framework code.
