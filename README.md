# BlazeDemo Flight Booking Test Suite

Modern automation framework showcasing senior Quality Engineering practices on the BlazeDemo flight booking site. The suite demonstrates end-to-end coverage across UI and API layers, integrates service virtualization, and is production-ready for CI/CD pipelines.

---

## Key Highlights
- **Tech Stack**: Java 17, Selenium 4 (Page Object Model), Cucumber BDD, TestNG parallel execution, REST Assured.
- **Service Virtualization**: WireMock stubs emulate BlazeDemo back-end endpoints (availability, booking lifecycle, payment fallback).
- **DevSecOps Toolkit**: Jenkins Pipeline-as-Code (Jenkinsfile), Docker compose stack (Selenium Grid + WireMock + test container), Allure reporting.
- **Coverage Scope**:
  - UI: baseline booking flow + cheapest-flight verification scenario, driven by CSV data.
  - API: six scenarios validating availability lookup, booking create/get/cancel/not-found, and payment fallback behavior.
- **Scalability**: Environment-driven configuration (Owner), ThreadLocal WebDriver for parallel UI runs, tag-based suite selection (`-Dcucumber.filter.tags`).

---

## For Interviewers / Demo

This project is live and ready for demonstration. No local setup required!

### Quick Access:

- **Jenkins CI/CD Pipeline**: [http://3.236.109.177:8080](http://3.236.109.177:8080)
- **Source Code**: [https://github.com/phucnguyentai01/flight-booking-test-suite-demo](https://github.com/phucnguyentai01/flight-booking-test-suite-demo)

### How to Run Jenkins Jobs:

1. **Access Jenkins**:
   - Open [http://3.236.109.177:8080](http://3.236.109.177:8080)
   - **Login credentials**:
     - Username: `reviewer`
     - Password: `Demo@2025`

2. **Navigate to Pipeline**:
   - Find the job: `flight-booking-test-suite-demo`
   - Click on the job name

3. **Run with Parameters**:
   - Click "Build with Parameters"
   - Configure parameters:
     - `ENVIRONMENT`: qe (default) / dev
     - `TEST_SUITE`: ui/api/all
     - `CUCUMBER_TAGS`: @ui (default) or @critical for quick demo
     - `PARALLEL_EXECUTION`: true/false
   - Click "Build"

4. **View Results**:
   - Monitor build progress in real-time
   - View console output for detailed execution logs
   - Access Allure reports after build completion
   - Review test results and coverage metrics

### What to Explore:

- **Pipeline-as-Code**: View `Jenkinsfile` in the GitHub repository to see the complete CI/CD pipeline definition
- **Test Framework**: Browse test code structure in `src/test` directory
- **Service Virtualization**: Check WireMock stubs in `src/test/resources/wiremock`
- **Configuration**: Review `testng.xml` for parallel execution setup

---

## CI/CD Pipeline (Pipeline-as-Code)

This project uses **Pipeline-as-Code** - the entire CI/CD pipeline is defined in `Jenkinsfile` and version-controlled with the source code.

### Pipeline Features:

**Pipeline Stages (from Jenkinsfile):**
- Checkout (Git)
- Build Maven Image (with dependency caching)
- Build (compile and package)
- Start Services (Selenium Grid for UI, WireMock for API)
- Tests (UI/API in parallel with tag filtering)
- Stop Services (cleanup)
- Allure Report Publication
- Cleanup Docker Resources

**Key Highlights:**
- ✅ **Pipeline-as-Code**: Version-controlled, reviewable pipeline
- ✅ **Parameterized Execution**: Flexible test runs (environments, suites, tags)
- ✅ **Parallel Execution**: UI and API tests run simultaneously
- ✅ **Docker Integration**: Isolated, consistent test environments with automatic service orchestration (Selenium Grid, WireMock)
- ✅ **Automated Reporting**: Allure reports auto-generated
- ✅ **Production-Ready**: Error handling, timeouts, artifact archiving

### Key Technical Details:

- **Pipeline Definition**: View `Jenkinsfile` in the repository to see the complete pipeline implementation
- **Execution Flow**: Checkout → Build Maven Image → Build → Start Services → Tests (UI/API parallel) → Stop Services → Allure Report → Cleanup
- **Configuration**: All pipeline parameters are configurable via Jenkins UI (environment, test suite, tags, parallel execution)

---

## Infrastructure

This project is deployed on AWS EC2 for 24/7 availability and remote access. The Jenkins instance runs in a Docker container with Selenium Grid and WireMock services.

---

## Local Development (Optional)

This project can also be run locally for development purposes:

```bash
# Run tests locally with Maven
mvn clean test -Denv=qe -Dcucumber.filter.tags="@ui"

# Or use Docker Compose to run the full stack
docker compose -f docker/docker-compose.yml up --build tests
```

For detailed local setup instructions, see the source code and configuration files in the repository.

---

## Reports & Metrics

After running a Jenkins build, you can access:
- **Allure Reports** – Available in Jenkins build artifacts and Allure plugin dashboard
- **Test Results** – Console output shows real-time execution logs and test status
- **Coverage Reports** – JaCoCo coverage reports available in build artifacts

---

## Useful References
- **Repository**: [https://github.com/phucnguyentai01/flight-booking-test-suite-demo](https://github.com/phucnguyentai01/flight-booking-test-suite-demo)
- `src/test/resources/wiremock` – reusable mock endpoints for BlazeDemo services
- `testng.xml` – parallel execution configuration and suite definitions
- `Jenkinsfile` – complete CI/CD pipeline definition (Pipeline-as-Code)

This README provides an external-facing overview of the framework's capabilities and operational flow. For in-depth onboarding, consult the detailed documentation in the repository.


