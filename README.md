# Real Estate Jordan — End-to-End Test Automation

Selenium WebDriver, Java 21, TestNG, Maven and Page Object Model (POM), with Java HTTP API contract tests for the MERN Real Estate Jordan application.

- Application: [realestate-jo](https://github.com/mohammad2001ah/realestate-jo)
- Scope: expand QA-010 from authentication/authorization to the available application modules.
- QA-009 reference: manual execution, 21 December 2026.
- The original 7 login and 10 registration scenarios remain in the suite; no second set of those UI cases was created. The known empty-password test input was corrected in place. Existing registration tests were left unchanged.

## Framework structure

The existing source layout is preserved for Eclipse:

```text
src/
├── base/
│   ├── BaseTest.java
│   ├── TestData.java
│   ├── TestImages.java
│   ├── ApiClient.java
│   └── ApiFixtures.java
├── pages/
│   ├── LoginPage.java
│   ├── RegisterPage.java
│   ├── NavbarPage.java
│   ├── ProtectedPage.java
│   ├── HomePage.java
│   ├── PropertiesPage.java
│   ├── PropertyDetailsPage.java
│   ├── FavoritesPage.java
│   ├── AddPropertyPage.java
│   ├── MyPropertiesPage.java
│   └── AdminPage.java
└── tests/
    ├── LoginTest.java
    ├── RegisterTest.java
    ├── SmokeTest.java
    ├── AuthenticationTest.java
    ├── AuthorizationTest.java
    ├── PropertySmokeTest.java
    ├── HomeTest.java
    ├── PropertySearchTest.java
    ├── AgentPropertyTest.java
    ├── AdminDashboardTest.java
    ├── ApiAuthorizationTest.java
    ├── ApiPropertyTest.java
    ├── ApiFavoritesTest.java
    └── ApiAdminTest.java
pom.xml
testng.xml
```

Every UI invocation gets a fresh ChromeDriver session. Page Objects centralize locators and actions; TestNG data providers parameterize independent cases. Explicit waits replace fragile fixed delays. The Maven configuration compiles the existing `src` as test sources and executes the suite XML. API helpers use Java HttpClient and JSON; API tests do not need a browser.

## Run in a disposable local test environment

1. Use a **disposable test database**, not production or real users. Start the MERN backend (normally port 5000) and frontend (normally port 3000) with valid MongoDB configuration.
2. Ensure the backend's `server/uploads/properties/` directory exists for image upload tests. The application declares a filesystem upload destination and does not create it in the upload middleware.
3. Install Java **JDK** 21, Maven, Chrome and a compatible ChromeDriver (Selenium Manager can resolve a driver when networking permits).
4. In this repository directory:

```bash
mvn clean test
```

Alternatively, in Eclipse: Maven > Update Project, then run `testng.xml` as a TestNG suite. Use `mvn test-compile` for compilation only. Maven writes execution results to `target/surefire-reports/`.

### Configuration and test data

New scenarios automatically create disposable user/agent accounts when no credentials are provided. Tests that create or modify a property/user only target uniquely generated fixtures; admin scenarios require explicitly configured, authorized sandbox credentials. New code does not embed reusable passwords or log tokens.

| Environment variable | Default / purpose |
|---|---|
| QA_BASE_URL | http://localhost:3000 (frontend origin; no application subpath) |
| QA_API_URL | http://localhost:5000/api (backend API base) |
| QA_USER_EMAIL, QA_USER_PASSWORD | Generated disposable regular account when unset |
| QA_AGENT_EMAIL, QA_AGENT_PASSWORD | Generated disposable agent account when unset |
| QA_ADMIN_EMAIL, QA_ADMIN_PASSWORD | Authorized sandbox admin. Admin-dependent scenarios skip if absent. Never use a real admin account. |
| QA_PROPERTY_TITLE | QA Authorization Test; seed exactly one approved public listing, or select an existing sandbox fixture |
| QA_PROPERTY_LOCATION | Amman for the QA-009 location smoke case |
| QA_HEADLESS | false; set true for headless execution |
| QA_CHROME_BINARY | Optional Chrome executable path |

Set both variables for any configured role. A partial pair is a configuration error. For Eclipse, configure environment variables using the Run Configuration Environment tab. For gallery coverage the selected approved listing needs at least two distinct images; for 5+ bedrooms coverage, seed an approved property with six or more bedrooms. These fixture-dependent checks skip explicitly if their prerequisite is absent.

**Test-data effects:** New unique test accounts are retained except explicitly deleted admin fixtures. New properties are deleted in cleanup; favorites use fresh disposable accounts and are removed. Uploaded PNG files may remain in the backend upload directory because the application has no file-delete endpoint, so periodically reset the sandbox database/uploads. The legacy login and registration tests still contain their original local URLs and pre-existing test data assumptions (including an existing login account and a duplicate registration email); review/rotate the old committed test credentials independently. The corrected empty-password case uses the disposable/configured account. No application source files are modified by this automation repository.

## Coverage

| Test class | Module | TestNG invocations |
|---|---|---:|
| LoginTest | Original login (existing) | 7 |
| RegisterTest | Original registration (existing) | 10 |
| SmokeTest | Original app availability | 1 |
| AuthenticationTest | Logout, route denial, localStorage, refresh, history, multi-tab, agent session | 16 |
| AuthorizationTest | Regular/agent route matrix, optional admin baseline | 7 |
| PropertySmokeTest | QA-009 public listing/search/favorites | 8 |
| HomeTest | Hero/footer, About/Contact, CTA, validation, language, responsive viewports | 18 |
| PropertySearchTest | Search/filter boundaries, details, gallery, not-found | 11 |
| AgentPropertyTest | Form validation, image upload boundaries, create/cancel, ownership, edit/delete | 19 |
| AdminDashboardTest | Tabs/statistics, approve/reject, property and user management | 13 |
| ApiAuthorizationTest | Missing/invalid token, role controls, privileged-registration guard | 43 |
| ApiPropertyTest | Collection/detail, CRUD, ownership, filters, validation, upload guard | 20 |
| ApiFavoritesTest | Empty, toggle, isolation, invalid property | 3 |
| ApiAdminTest | Users contract, moderation, user update/delete | 4 |
| **Total** | **Full functional UI and API suite (data-provider variants counted separately)** | **180** |

**162 new invocations** in addition to the 18 original invocations (17 login/registration and the pre-existing application smoke). QA-009's 40 manual cases are covered by the reused login/registration cases, new authentication/authorization and smoke tests, with its two direct-route scenarios expanded across four routes. New UI and API cases exercise different layers; counts are not unique product requirements or a 100% coverage metric.

### Known defects and source-review gaps

QA-009 manual confirmed:
- BUG-009-01: cross-tab logout is not synchronized; AUTH-009 expects the second tab to invalidate without refresh.
- BUG-009-02: authenticated regular users/agents can render unauthorized frontend routes; RBAC-01–04 expect denial.

Additional **candidate defects inferred from application source** (actual behavior requires live execution):
- Contact form lacks a submission handler/confirmation.
- The Edit buttons navigate to /edit-property/:id but no matching UI route is defined; agent/admin edit navigation tests expect a prefilled form. The backend update endpoint is tested separately.
- The admin pending statistic may be reset to zero despite rows being present.
- The 5+ bedrooms dropdown is currently sent as an exact 5-bedroom backend filter.
- Direct pending-property details may be visible to a guest despite the approval requirement.
- Negative numeric fields, malformed IDs, nonexistent favorite property and public admin-role requests may not be rejected correctly.

Known/candidate defect checks are normal assertions. They are not disabled, marked expected exceptions or made to pass regardless of behavior. Admin-related checks verify the role against explicitly configured sandbox credentials and only operate on disposable fixtures. The privileged-registry check never uses the token returned by public registration and requires an authorized test admin to inspect and remove the generated account.

### Current boundaries

This covers implemented functional UI routes and API contracts with representative positive, negative, role, boundary and persistence cases. It does not claim exhaustive requirements coverage, penetration testing, performance/load testing, every browser, full accessibility certification or real calls/messages to third-party WhatsApp/phone/email services. An actual edit-property UI save cannot be automated until the page exists. Expired-token timing and any future server-side logout/revocation contract are not established by the current suite. A missing admin/approved listing fixture causes explicit skips rather than fabricated passes. Confirm all inferred business expectations with the application requirements.

## Verification of this revision

- Java compilation with Eclipse ECJ targeting Java 21 and the repository's resolved Selenium/TestNG dependencies.
- TestNG dry run discovered all 180 invocations (no browser/API test methods executed in dry-run mode).
- Independent loopback-only check verified API JSON parsing and synthetic PNG generation/cleanup; this was not an application test.
- Maven dependency resolution was checked, but the workspace has Java Runtime without a complete JDK, and the user's local frontend/backend are not exposed in this workspace. Run the actual suite on the configured local application to obtain real pass/fail/skip results.
