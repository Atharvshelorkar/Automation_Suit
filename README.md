# Automation Suit

Java E2E automation project for Parabank using Playwright, Cucumber BDD, JUnit Platform, and Page Object Model.

## Tech Stack

| Area | Tool / Library | Version / Notes |
| --- | --- | --- |
| Language | Java | Source/target level 17 |
| Build tool | Maven | Configured by `pom.xml` |
| Browser automation | Microsoft Playwright for Java | `1.44.0` |
| BDD framework | Cucumber Java | `7.34.3` |
| Test engine | Cucumber JUnit Platform Engine | Runs through Maven Surefire |
| Alternate runner | Cucumber TestNG | `TestRunner.java` extends `AbstractTestNGCucumberTests` |
| Reports | Cucumber HTML/JSON/JUnit, Masterthought Cucumber Reporting | HTML, JSON, JUnit XML, screenshots |
| IDE | IntelliJ IDEA | Project contains `.idea` settings |

## Project Structure

```text
Automation Suit/
├── pom.xml
├── README.md
├── testcases.xlsx
├── src/
│   ├── main/java/org/example/Main.java
│   └── test/
│       ├── java/org/example/
│       │   ├── pages/
│       │   │   ├── AccountsPage.java
│       │   │   ├── LoginPage.java
│       │   │   └── RegisterPage.java
│       │   ├── runner/TestRunner.java
│       │   └── steps/AccountSteps.java
│       └── resources/
│           ├── cucumber.properties
│           ├── junit-platform.properties
│           └── features/create_account.feature
├── Reports/
│   ├── HTMLReport.html
│   ├── Jsonreport.json
│   └── JUnitreport.junit
└── target/
    ├── cucumber.html
    ├── cucumber.json
    ├── screenshots/
    └── surefire-reports/
```

## Code Flow

1. `src/test/resources/features/create_account.feature` defines the BDD scenarios in Gherkin.
2. Cucumber maps each feature step to methods in `src/test/java/org/example/steps/AccountSteps.java`.
3. `AccountSteps` creates the Playwright runtime, launches Chromium/Chrome, opens a page, and calls page object classes.
4. Page objects keep browser selectors and page-specific actions separate from step logic:
   - `RegisterPage` opens Parabank registration, fills the registration form, submits the form, and reads validation messages.
   - `AccountsPage` reads the first account balance and total account amount.
   - `LoginPage` contains a reusable login action, although the current scenarios mostly register users and rely on automatic login.
5. After every Cucumber step, `AccountSteps.afterStep()` captures a full-page screenshot, attaches it to the Cucumber scenario, and also saves it under `target/screenshots/`.
6. After each scenario, `AccountSteps.teardown()` closes the browser and Playwright instance.

`src/main/java/org/example/Main.java` is only a sample Java entry point and is not part of the E2E test flow.

## E2E Testing Flow

The feature file currently covers one Parabank feature: account creation and sign-in.

### Scenario 1: User creates account, signs in and reads balance

Tags: `@create`, `@smoke`

Flow:

1. Open Parabank registration page.
2. Generate a random username/password using a UUID fragment.
3. Fill and submit the registration form.
4. Verify the user is logged in by checking for `Log Out` or `Accounts Overview`.
5. If automatic login did not happen, attempt login with the generated credentials.
6. Read and print the first account balance.

### Scenario 2: View Accounts Overview total and logout

Tags: `@accounts`, `@smoke`

Flow:

1. Open Parabank registration page.
2. Register a new random user.
3. Verify login.
4. Click `Accounts Overview`.
5. Read and print the total account amount.
6. Log out if the logout link is present.

### Scenario 3: Submit empty registration and verify validation messages

Tags: `@validation`, `@register`

Flow:

1. Open Parabank registration page.
2. Submit the registration form without entering values.
3. Collect validation messages using common error selectors and a text fallback for `required`.
4. Assert that validation messages exist and at least 11 required-field messages are present.

## Browser Launch Behavior

The test code prefers using an existing system Chrome browser to avoid Playwright downloading browser binaries.

Default behavior in `AccountSteps.configurePlaywrightForExistingBrowser()`:

```text
USE_EXISTING_BROWSER=true
PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=true
BROWSER_CHANNEL=chrome
HEADLESS=false unless overridden
```

On macOS, the code first checks:

```text
/Applications/Google Chrome.app/Contents/MacOS/Google Chrome
```

If that path exists, Playwright launches it directly. Otherwise, it falls back to the configured Chrome channel.

To run in headless mode:

```bash
HEADLESS=true mvn test
```

Or from an IDE, set:

```text
-DHEADLESS=true
```

## How Tests Are Discovered

There are two configuration paths in this project.

### Maven / JUnit Platform path

`pom.xml` configures Maven Surefire to run on the JUnit Platform. Cucumber is enabled through `cucumber-junit-platform-engine`.

Main report outputs from this path:

```text
target/cucumber.html
target/cucumber.json
target/surefire-reports/
target/screenshots/
```

### Cucumber/TestNG runner path

`src/test/java/org/example/runner/TestRunner.java` uses:

```java
@CucumberOptions(
    features = "classpath:features",
    glue = "org.example.steps",
    plugin = {"pretty", "html:Reports/HTMLReport.html", "json:Reports/Jsonreport.json", "junit:Reports/JUnitreport.junit"}
)
```

This path writes reports under:

```text
Reports/HTMLReport.html
Reports/Jsonreport.json
Reports/JUnitreport.junit
```

## Running Tests

Prerequisites:

1. Java 17 or newer.
2. Maven installed and available as `mvn`.
3. Google Chrome installed, or Playwright-managed browsers already installed.
4. Internet access to `https://parabank.parasoft.com/parabank/index.htm?ConnType=JDBC`.

Run all scenarios:

```bash
mvn test
```

Run a tagged subset:

```bash
mvn test -Dcucumber.filter.tags="@smoke"
mvn test -Dcucumber.filter.tags="@validation"
```

Generate the enhanced Masterthought Cucumber report during the Maven `verify` phase:

```bash
mvn verify
```

## Reports

Important report files:

| File | Purpose |
| --- | --- |
| `target/cucumber.html` | Main Cucumber HTML report generated by Maven/Surefire configuration |
| `target/cucumber.json` | Cucumber JSON report used by reporting tools |
| `target/screenshots/` | Full-page screenshots captured after every Cucumber step |
| `target/surefire-reports/` | Maven Surefire test result files |
| `Reports/HTMLReport.html` | HTML report from `cucumber.properties` / TestNG runner configuration |
| `Reports/Jsonreport.json` | JSON report from `cucumber.properties` / TestNG runner configuration |
| `Reports/JUnitreport.junit` | JUnit-style report from `cucumber.properties` / TestNG runner configuration |

The referenced report `target/cucumber.html` is the generated Cucumber HTML report. The current generated JSON report shows:

```text
Scenarios: 3 passed, 0 failed
Feature: Create account and sign in
```

## Current Scenarios and Step Mapping

| Gherkin step | Java method |
| --- | --- |
| `Given I open the Parabank registration page` | `AccountSteps.openRegistration()` |
| `When I register a new user with random data` | `AccountSteps.registerNewUser()` |
| `Then I should be logged in` | `AccountSteps.shouldBeLoggedIn()` |
| `And I print the account balance` | `AccountSteps.printAccountBalance()` |
| `When I click Accounts Overview` | `AccountSteps.clickAccountsOverview()` |
| `Then I print the total amount` | `AccountSteps.printTotalAmount()` |
| `When I log out` | `AccountSteps.logOut()` |
| `When I submit empty registration form` | `AccountSteps.submitEmptyRegistration()` |
| `Then I should see validation errors for every field` | `AccountSteps.shouldSeeValidationErrors()` |

## Adding a New E2E Test

1. Add a scenario to `src/test/resources/features/create_account.feature`, or create a new `.feature` file under `src/test/resources/features/`.
2. Add missing step definitions in `src/test/java/org/example/steps/`.
3. Put page-specific selectors/actions in a page object under `src/test/java/org/example/pages/`.
4. Run `mvn test`.
5. Review `target/cucumber.html`, `target/cucumber.json`, and screenshots under `target/screenshots/`.

## Notes and Known Project Details

- `testcases.xlsx` exists in the project root and appears to be a manual or external test case reference. The current automation code does not read it.
- `target/` and `Reports/` contain generated outputs and can be regenerated by test runs.
- A compiled `TestRunner.class` and `io/cucumber/.../CucumberConfiguration.class` are present in source-adjacent folders. These are generated/binary artifacts and are not needed for understanding the source flow.
- The local shell used to create this README did not have `mvn` installed, so tests were not rerun during this documentation update. The result summary above comes from the existing generated Cucumber JSON reports.
