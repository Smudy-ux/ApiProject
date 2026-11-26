# Sparta Academy API – Test Framework

Automated API tests for the **Sparta Academy API**, written in Java with **Cucumber (BDD)**, **REST Assured** and **JUnit 6**.
The tests run against the API in a local Docker container, and the same steps run in GitHub Actions on every push and pull request to `main`.

| | |
|---|---|
| **System under test** | Sparta Academy API (ASP.NET Core 8, in-memory database), in [`SpartaAcademyApp/`](SpartaAcademyApp/) |
| **Test framework** | Java 21, Maven, Cucumber 8, REST Assured 6, JUnit Platform Suite, Hamcrest / AssertJ |
| **Coverage** | `POST /Auth/login`, `GET /api/Courses`, `GET /api/Courses/{id}`, and `GET`, `POST`, `PUT` and `DELETE` on `/api/Spartans` |
| **Defects found** | 10, logged as [GitHub Issues](https://github.com/Smudy-ux/ApiProject/issues)|

> **Note:** `SpartaAcademyApp/` is the provided system under test, included only so it can be built and run in Docker (locally and in CI). It is not part of the test framework and is not modified. The framework treats the API as a black box: it calls it over HTTP and checks the responses against the Swagger documentation. That is why the framework has its own Java models in `api-tests/…/models/` instead of reusing the API's C# models.

---

## Contents

1. [Repository structure](#1-repository-structure)
2. [Framework architecture](#2-framework-architecture)
3. [Prerequisites](#3-prerequisites)
4. [Setup](#4-setup)
5. [User guide: running the tests](#5-user-guide-running-the-tests)
6. [Understanding the results](#6-understanding-the-results)
7. [Continuous integration](#7-continuous-integration)
8. [Contribution guidelines](#8-contribution-guidelines)

---

## 1. Repository structure

```
SpartaAcademyApiProject/
├── README.md                           # This file: architecture, setup, user guide, contribution guidelines
├── .gitignore
├── .github/
│   └── workflows/
│       └── tests.yaml                  # CI: build the API image, start it, run the tests, upload reports
│
├── api-tests/                          # The test framework (a standalone Maven project)
│   ├── pom.xml                         # The only POM: Java 21, dependency and plugin versions,
│   │                                   #   surefire config, baseUrl property
│   ├── src/test/
│   │   ├── java/com/sparta/academy/
│   │   │   ├── RunCucumberTest.java        # JUnit Platform Suite: runs Cucumber on the "features" package
│   │   │   ├── client/
│   │   │   │   └── ApiSpec.java            # REST Assured request specs: base URL, paths, JSON
│   │   │   ├── context/
│   │   │   │   └── TestContext.java        # Shared scenario state: last response, auth header
│   │   │   ├── models/                     # Jackson POJOs for request and response bodies
│   │   │   │   ├── CourseItem.java, Courses.java
│   │   │   │   ├── SpartansItem.java, Spartans.java
│   │   │   │   ├── LoginRequest.java, TokenResponse.java
│   │   │   │   └── LinksItem.java
│   │   │   └── steps/                      # Step definitions, one class per resource
│   │   │       ├── CommonSteps.java        # Shared: get a token, check the status code
│   │   │       ├── AuthSteps.java
│   │   │       ├── CoursesSteps.java
│   │   │       └── SpartansSteps.java
│   │   └── resources/
│   │       ├── features/                   # Gherkin feature files
│   │       │   ├── auth.feature
│   │       │   ├── courses.feature
│   │       │   └── spartans.feature
│   │       └── junit-platform.properties   # Cucumber glue package and report plugins
│   └── target/cucumber-reports/            # Generated on each run (git-ignored): HTML, JSON, JUnit XML
│
├── SpartaAcademyApp/                   # The API under test (.NET 8), provided as-is
│   ├── README.md                       # The API's own guide: endpoints, auth, running it in Docker
│   ├── SpartaAcademyApp.sln
│   ├── SpartaAcademyAPI/               # API source and the Dockerfile used by the tests and CI
│   └── SpartaAcademyAPI.Test/          # The API's own .NET unit tests (not part of this framework)
│
└── defects/                            # Local copies of the defect reports
    ├── DEF-001-….md … DEF-010-….md
    └── screenshots/                    # Evidence screenshots, one per defect
```

---

## 2. Framework architecture

### 2.1 Layers

The framework is split into layers, and each layer only talks to the one below it. Feature files describe *what* is tested in plain English. Step definitions translate that into HTTP calls through shared request specs. Models turn JSON into Java objects.

```mermaid
flowchart TB
    subgraph Runner["Test runner"]
        MVN["mvn test<br/>(maven-surefire-plugin)"] --> SUITE["RunCucumberTest<br/>@Suite @IncludeEngines(cucumber)"]
        SUITE --> PROPS["junit-platform.properties<br/>glue, plugins, reports"]
    end

    subgraph Spec["Specification layer (Gherkin)"]
        F1["auth.feature"]
        F2["courses.feature"]
        F3["spartans.feature"]
    end

    subgraph Steps["Step definition layer"]
        CS["CommonSteps<br/>token, status code"]
        AS["AuthSteps"]
        COS["CoursesSteps"]
        SS["SpartansSteps"]
    end

    subgraph Support["Support layer"]
        CTX["TestContext<br/>response + auth header<br/>(injected by PicoContainer)"]
        API["ApiSpec<br/>baseUrl, paths, JSON"]
        MOD["models/<br/>CourseItem, SpartansItem,<br/>LoginRequest, TokenResponse, LinksItem"]
    end

    SUT[("Sparta Academy API<br/>Docker container<br/>localhost:8080")]
    REP["target/cucumber-reports/<br/>cucumber.html, .json, .xml"]

    SUITE --> Spec
    Spec -->|"steps matched by text"| Steps
    Steps --> CTX
    Steps --> API
    Steps --> MOD
    API -->|"REST Assured HTTP"| SUT
    SUITE --> REP
```

| Layer | Files | Responsibility |
|---|---|---|
| Runner | `RunCucumberTest.java`, `junit-platform.properties`, `api-tests/pom.xml` | Finds the feature files, connects them to the step classes, writes the reports, and passes `baseUrl` in from Maven |
| Specification | `features/*.feature` | Business-readable scenarios tagged `@Happy` or `@Sad`, with `Scenario Outline` tables for boundary and negative data |
| Step definitions | `steps/*.java` | One class per resource. `CommonSteps` holds steps shared by every feature (getting a token, checking the status code) |
| Context | `context/TestContext.java` | Holds state shared between step classes within one scenario. PicoContainer creates a fresh instance for every scenario, so scenarios never share state |
| Client | `client/ApiSpec.java` | A single place for the base URI, resource paths and content type. Every request is built from these specs |
| Models | `models/*.java` | Jackson POJOs for request and response bodies, so assertions are type-safe |

### 2.2 How a scenario runs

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

### 2.3 Test and CI pipeline

```mermaid
flowchart LR
    DEV["Push or PR to main"] --> GH["GitHub Actions"]
    GH --> B["docker build<br/>SpartaAcademyApp/SpartaAcademyAPI"]
    B --> R["docker run -p 8080:8080"]
    R --> W["Wait for /api/courses"]
    W --> T["mvn -B test<br/>(api-tests)"]
    T --> U["Upload cucumber-reports<br/>as build artifact"]
    T -->|failure| L["Print container logs"]
```

---

## 3. Prerequisites

| Tool | Version | Used for | Check with |
|---|---|---|---|
| [Git](https://git-scm.com/downloads) | any recent | Cloning the repo | `git --version` |
| [Java JDK](https://adoptium.net/) | **21** | Compiling and running the tests (`maven.compiler.release=21`) | `java -version` |
| [Maven](https://maven.apache.org/download.cgi) | **3.9+** | Build tool and test runner | `mvn -v` |
| [Docker](https://www.docker.com/products/docker-desktop/) | any recent (Docker Desktop on Windows/macOS) | Running the API under test | `docker --version` |
| IDE (optional) | IntelliJ IDEA with the *Cucumber for Java* and *Gherkin* plugins | Running single scenarios, jumping from steps to code | – |

You do **not** need the .NET SDK. The API is built inside Docker.

Ports **8080** and **8081** must be free on your machine.

---

## 4. Setup

### 4.1 Clone the repository

```bash
git clone https://github.com/Smudy-ux/ApiProject.git
cd ApiProject
```

### 4.2 Build and start the API under test

The API has its own guide in [`SpartaAcademyApp/README.md`](SpartaAcademyApp/README.md). It covers the endpoints, how to get a bearer token, containerising the API, and stopping the container. The short version for testing is below.

```bash
# 1. Build the image (run from the folder that contains the Dockerfile)
cd SpartaAcademyApp/SpartaAcademyAPI
docker build -t spartaacademyapi .

# 2. Start a container in the background and give it a name so it is easy to manage
docker run -d --name sparta-api -p 8080:8080 -p 8081:8081 spartaacademyapi

# 3. Back to the repo root
cd ../..
```

Check that the API is up:

```bash
curl -i http://localhost:8080/api/Courses          # expect HTTP/1.1 200 and a JSON list of 5 courses
```

You can also open Swagger UI in a browser at <http://localhost:8080/swagger/index.html>.

#### Why Docker matters for testing

- **The database is in memory.** Every container starts from the same seed data: 5 courses, and spartans with ids 1 to 33. Several assertions depend on that data, for example "TECH 300 is course 1" and "there are 5 courses".
- **Tests change the data.** POST, PUT and DELETE scenarios create, edit and remove spartans. Because of [DEF-003](defects/), every POST also adds a duplicate course. A second run against the same container therefore gives different results from the first.
- **Restart the container before every full run** to get back to clean seed data:

  ```bash
  docker restart sparta-api
  ```

- If the container is not running, every test fails with `Connection refused`.

Other useful commands:

| Task | Command |
|---|---|
| See running containers | `docker ps` |
| View API logs (stack traces for 500 errors) | `docker logs sparta-api` |
| Follow logs live while tests run | `docker logs -f sparta-api` |
| Stop the API | `docker stop sparta-api` |
| Start it again | `docker start sparta-api` |
| Remove the container (e.g. before rebuilding) | `docker rm -f sparta-api` |

### 4.3 Install the test dependencies

From the `api-tests/` folder:

```bash
cd api-tests
mvn -q -DskipTests test-compile
```

This downloads Cucumber, REST Assured, JUnit and the other dependencies, and compiles the test code. It only needs network access the first time.

### 4.4 Optional: IDE setup (IntelliJ IDEA)

1. **File → Open** and pick `api-tests/pom.xml`, then open it **as a project**.
2. Set the Project SDK to **Java 21** (*File → Project Structure → Project*).
3. Install the **Cucumber for Java** and **Gherkin** plugins.
4. Open a `.feature` file. Click the green ▶ next to a `Feature` or `Scenario` to run it. If the run configuration asks for glue, enter `com.sparta.academy.steps`.

---

## 5. User guide: running the tests

> Make sure the API container is running and freshly restarted (`docker restart sparta-api`) before you run anything.

All commands are run from the `api-tests/` folder:

```bash
cd api-tests
```

### 5.1 Run everything

```bash
mvn test
```

### 5.2 Run by tag

Each scenario is tagged `@Happy` (valid input, expected success) or `@Sad` (invalid input, errors and authorisation checks).

```bash
mvn test -Dcucumber.filter.tags="@Happy"
mvn test -Dcucumber.filter.tags="@Sad"
mvn test -Dcucumber.filter.tags="not @Sad"
```

### 5.3 Run one feature file

```bash
mvn test -Dcucumber.features=src/test/resources/features/auth.feature
mvn test -Dcucumber.features=src/test/resources/features/courses.feature
mvn test -Dcucumber.features=src/test/resources/features/spartans.feature
```

### 5.4 Run one scenario

Add the line number of the scenario (or of a row in an `Examples` table):

```bash
mvn test -Dcucumber.features=src/test/resources/features/spartans.feature:63      # "Get one spartan by id"
```

Or filter by scenario name:

```bash
mvn test -Dcucumber.filter.name="Delete a spartan"   # regex, matches every scenario whose name contains it
```

### 5.5 Run against a different host

The base URL defaults to `http://localhost:8080`. You can override it, and the resource paths, with system properties:

```bash
mvn test -DbaseUrl=http://localhost:9090
mvn test -DbaseUrl=https://my-test-env.example.com -DspartansPath=/api/Spartans -DcoursesPath=/api/Courses
```

| Property | Default | Defined in |
|---|---|---|
| `baseUrl` | `http://localhost:8080` | `api-tests/pom.xml`, read by `ApiSpec` |
| `spartansPath` | `/api/spartans` | `ApiSpec` |
| `coursesPath` | `/api/Courses` | `ApiSpec` |

### 5.6 Reports

Every run writes reports to `api-tests/target/cucumber-reports/`:

| File | Use |
|---|---|
| `cucumber.html` | Human-readable report. Open it in a browser to see every scenario, step and failure message |
| `cucumber.json` | Machine-readable. Can be fed into other report tools (e.g. the Jenkins Cucumber plugin) |
| `cucumber.xml` | JUnit XML for CI systems |

```bash
xdg-open target/cucumber-reports/cucumber.html     # Linux
open target/cucumber-reports/cucumber.html         # macOS
start target\cucumber-reports\cucumber.html        # Windows
```

The console also prints each step in `pretty` format, with failures shown in red.

---

## 6. Understanding the results

The tests assert what the API **should** do, based on Swagger and normal REST conventions. They do not assert what the API currently does. Failing scenarios are therefore expected, and each one maps to a logged defect.

A clean run against a freshly restarted container currently gives:

```
Tests run: 59, Failures: 18, Errors: 0, Skipped: 0
```

`testFailureIgnore` is set to `true` in `api-tests/pom.xml`. The build still finishes and the reports are always written, so check the summary line and the HTML report rather than the `BUILD SUCCESS` message.

The full list of 10 defects, with steps to reproduce and screenshot evidence, is in [GitHub Issues](https://github.com/Smudy-ux/ApiProject/issues).

**If you see a lot more failures than this,** the container probably still has data from an earlier run. Run `docker restart sparta-api` and try again. If every scenario fails, the API is not reachable; check `docker ps`.

---

## 7. Continuous integration

`.github/workflows/tests.yaml` contains the **"Sparta Api build and test"** workflow. It runs on every push and pull request to `main`:

1. Checks out the code and sets up Temurin Java 21 with a Maven cache.
2. Builds the API Docker image from `SpartaAcademyApp/SpartaAcademyAPI`.
3. Starts the container on port 8080 and waits (up to 60 s) for `/api/courses` to respond.
4. Runs `mvn -B test` in `api-tests/`.
5. Uploads `api-tests/target/cucumber-reports` as the **`test-report`** artifact. You can download it from the run's *Summary* page.
6. If a step fails, prints the container logs.

---

## 8. Contribution guidelines

These guidelines are for testers extending or maintaining the suite.

### 8.1 Workflow

1. **Create an issue or pick one** before you start, so work isn't duplicated.
2. **Branch from `main`** using the existing naming scheme: `feature/<area>` for new tests (e.g. `feature/courses`, `feature/auth`), `fix/<short-description>` for fixing tests, `docs/<topic>` for documentation.
3. **Restart the API container and run the full suite** before you push. Your change must not cause any new, unexplained failures.
4. **Open a pull request to `main`.** CI must finish, and at least one other tester should review the PR.

### 8.2 Commit messages

Follow the style already in the history: an imperative verb and a short summary that names the endpoint and the cases covered.

```
Add DELETE /api/Spartans/{id} tests (happy, repeat, 401, invalid ids)
Fix POST /api/Spartans tests: valid names, boundaries, error field checks
```

### 8.3 Writing scenarios

- **One feature file per API resource** (`auth`, `courses`, `spartans`). Add a new file for a new resource.
- **Tag every scenario** `@Happy` or `@Sad`.
- **Write steps in business language** ("I create a spartan with valid details"), not HTTP language ("I POST to /api/spartans").
- **Use `Scenario Outline` with `Examples`** for boundaries and invalid data instead of copying scenarios. Cover min-1, min, max and max+1 for length rules.
- **Assert the documented or expected behaviour,** not what the API happens to return. If they differ, keep the correct expectation and log a defect (see 8.6).
- **Reuse existing steps first.** Search the `steps/` package, or use *Ctrl+Click* in IntelliJ, before writing a new one.

Example:

```gherkin
@Sad
Scenario Outline: Get a spartan with an invalid id
  When I have a valid token
  And I request spartan "<id>"
  Then the response status should be <status>

  Examples:
    | id  | status |
    | 999 | 404    |
    | abc | 400    |
```

### 8.4 Writing step definitions

- Put steps in the class for their resource (`SpartansSteps`, `CoursesSteps`, …). Steps used by more than one feature go in **`CommonSteps`**.
- **Share state only through `TestContext`**, which is injected through the constructor. Never use static fields. Add a field to `TestContext` if you need to pass something new between step classes.
- **Build every request from `ApiSpec`** (`ApiSpec.base()`, `.spartans()`, `.courses()`). Never hard-code a host or port. Add a new spec method for a new resource.
- **Store the response** with `context.setResponse(response)` so the shared `the response status should be {int}` step can check it.
- **Use the POJOs in `models/`** for request and response bodies. Mark response models `@JsonIgnoreProperties(ignoreUnknown = true)` so new API fields don't break deserialisation.
- **Give assertions useful messages** that include the actual response or errors, so a failure explains itself in the report.

### 8.5 Test data

- The API resets only when the container restarts. **Don't rely on data created by another scenario.** Each scenario creates what it needs. For example, `a spartan exists that I can delete` creates a spartan with a unique, timestamped last name.
- Only treat **seed data** as fixed, for example spartan 1 "Sparty McFly" on course 1 "TECH 300".
- Clean up data you create where the API allows it.

### 8.6 Logging defects

When a test fails because the API is wrong, not the test:

1. Reproduce it manually (Swagger, Postman or `curl`) on a freshly restarted container.
2. Check the server logs with `docker logs sparta-api` for stack traces.
3. Create a **GitHub Issue** with a title of the form `DEF-0XX: <what is wrong>`, and use the same sections as the existing defects:
   - **Severity / Priority / Status / Reproducible**
   - **Environment** (image, URL, date) and **Auth** used
   - **Summary**
   - **Steps to reproduce** (with request bodies)
   - **Expected result** and **Actual result**
   - **Notes** (root cause if known, e.g. controller code)
   - **Failing tests** (feature and scenario names)

### 8.7 Pull request checklist

- [ ] Scenarios are tagged `@Happy` or `@Sad`
- [ ] No hard-coded URLs, credentials outside `CommonSteps`, or static state
- [ ] Ran `mvn test` against a freshly restarted container
- [ ] Every new failure is linked to a logged defect
- [ ] README updated if you added a feature file, property, prerequisite or defect
