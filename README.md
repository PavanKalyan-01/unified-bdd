# Unified BDD automation

This Maven project runs UI, API and hybrid scenarios through Cucumber 7 and TestNG.
The QA profile starts a disposable application on a random loopback port for each
scenario. It creates a seed login and bearer token at runtime. No external account
or shared database is required for the samples.

## Run the examples

Use JDK 17 or 21 and Maven 3.9+. Selenium Manager locates a driver for Chrome
or Firefox. Allow downloads on first use or prewarm its cache. A matching driver
on PATH is also supported. API tests need no browser. Run from the project root.

~~~bash
# Compile and verify the API independently
mvn clean test-compile
mvn clean test -Pqa -Dcucumber.filter.tags="@api"

# UI only with a visible browser
mvn clean test -Denv=qa -Dcucumber.filter.tags="@ui" -Dheadless=false

# Hybrid provisioning, verification and deletion
mvn clean test -Pqa -Dcucumber.filter.tags="@e2e" -Dheadless=true

# UI only in headless Firefox
mvn clean test -Pqa -Dcucumber.filter.tags="@ui" -Dbrowser=firefox -Dheadless=true

# Full parallel suite in headless Chrome
mvn clean verify -Denv=qa -Dbrowser=chrome -Dheadless=true -Dthreads=3

# Serial execution and expressions
mvn clean test -Pqa -Dthreads=1
mvn clean test -Pqa -Dcucumber.filter.tags="(@ui or @e2e) and not @ignore"
~~~

Apply one lifecycle tag per scenario. `@ui` starts a browser, `@api` initializes
a client and `@e2e` activates both. The default tag expression excludes `@ignore`.
Use `and not @ignore` when specifying custom expressions. TestNG schedules one
scenario per data provider invocation. Surefire's `threads` value limits the size
of that pool. Use a positive integer. One Maven fork owns the report files.

## Target a deployed application

Select `-Pqa`, `-Pstaging` or `-Pprod`. `-Denv=staging` overrides profile selection.
Ordinary keys resolve first from JVM properties, then uppercase variables with
a `BDD_` prefix and underscores in place of dots, then the selected file under
`src/test/resources/config`. External QA requires `-Dfixture=false`. The other
profiles disable the local application by default.

| Environment variable | Use |
| --- | --- |
| BDD_UI_URL | HTTPS base URL for UI or hybrid runs |
| BDD_API_URL | HTTPS base URL for API or hybrid runs |
| BDD_API_TOKEN | Optional bearer token |
| BDD_UI_EMAIL and BDD_UI_PASSWORD | Existing user for the standalone UI scenario |
| BDD_CHROME_BINARY | Optional executable path for a custom Chrome or Chromium installation |
| BDD_TIMEOUT_SECONDS | Limit for explicit waits, navigation and HTTP operations |

Use CI secrets or environment variables for credentials. Keep secrets out of
Maven arguments and properties files. The samples assume synthetic test identities.

~~~bash
# With the relevant variables set
mvn clean test -Pstaging -Dcucumber.filter.tags="@e2e"
mvn clean test -Pprod -Dcucumber.filter.tags="@ui" -Dheadless=true
~~~

Production API mutations are disabled by default. Both API and hybrid samples
write data. Only enable `allow.prod.writes` for an approved test tenant.

## Adapt the samples

`UsersClient` sends name, email and password to `POST /v1/users` and expects 201
with a string ID. GET and PUT by ID expect 200. DELETE expects 204 and a subsequent
GET returns 404. Change the client, Java records and draft-04 schema as a unit.
`LoginPage` uses `/login` and the email, password and login IDs. `DashboardPage`
uses dashboard, profile-name, profile-email and profile-id. Change these page objects
for the deployed markup.

`TestData.read` supports JSON and YAML under `src/test/resources/data`. Datafaker
supplies names. UUIDs isolate generated accounts. Adapt `data/user.json` and
`TestData.uniqueUser` for the target's email and password rules.

## Lifecycle and evidence

PicoContainer injects a single TestContext into glue for each scenario. Keep all
scenario state and browser operations on the TestNG worker. API requests copy a
request template. Ordered after hooks clean up pending users, capture failures,
close sessions and remove thread-local state. Cleanup accepts HTTP 204 or 404.
If creation times out before a usable ID is returned, use application-side expiry
or a reconciliation task for abandoned identities.

| Output | Location |
| --- | --- |
| Extent Spark | target/extent/Spark.html |
| Cucumber HTML | target/cucumber/report.html |
| Cucumber JSON | target/cucumber/results.json |
| TestNG XML | target/surefire-reports/ |
| Rolling log | target/logs/tests.log |

UI failures attach PNGs. API failures attach text to Cucumber and send each
exchange to Spark. The filter retains up to 16 entries. It omits HTTP headers,
query parameters and JSON fields outside id, name and email. Treat these fields,
screenshots, exception messages and paths as sensitive when sharing reports.

To test reporting, temporarily change the expected dashboard heading in UiSteps,
run the local hybrid scenario and inspect the screenshot and HTTP history in
the failed report. Restore the expected heading. The GitHub Actions workflow
runs the three examples on Ubuntu and retains diagnostics for seven days.
