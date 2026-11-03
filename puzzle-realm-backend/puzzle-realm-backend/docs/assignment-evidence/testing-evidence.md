# Testing evidence

## Test inventory

The repository contains unit tests for game session state, timeout security, CODEBREAK evaluation/scoring, Word Scramble generation/submission, Fish API response handling, and Fish Rescue entities/services/controllers. PostgreSQL integration test classes exist for Flyway and user repository coverage.

## Required execution

```powershell
mvn clean verify
```

Integration and concurrency evidence requires Docker/Testcontainers and PostgreSQL. The CI workflow provisions PostgreSQL and runs the same command.

## Actual result for this workspace

No current test result is recorded. The Maven wrapper failed to start Maven, and system Maven could not download the Spring Boot parent because network access was restricted. Docker/PostgreSQL was unavailable. Therefore the following are **BLOCKED**, not passed: unit suite, Flyway/PostgreSQL integration suite, concurrent submission/recovery checks, OpenAPI endpoint test, container build, and full gameplay acceptance.

Historical `target` artifacts are not treated as evidence for the current source tree.
