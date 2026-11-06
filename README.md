# Puzzle Realm

CIS045-3 Distributed Service Architectures: a puzzle game platform built on the **Fish Game API** (https://marcconrad.com/uob/fish/doc.php).

| Part | Stack | Folder |
| --- | --- | --- |
| Backend | Java 21, Spring Boot 3.5, PostgreSQL, Flyway | `puzzle-realm-backend/puzzle-realm-backend` |
| Frontend | React 19, TypeScript, Vite, TanStack Query | `frontend/puzzle-realm-frontend` |

Games: CODEBREAK, Word Scramble, Ocean Quest, and **Fish Rescue**, which uses the Fish Game API to give a failed round a second chance.

## Where each assessed theme lives

| Theme | Main code | Evidence |
| --- | --- | --- |
| Software design (low coupling, high cohesion) | Feature packages; ports `RecoveryEligibilityPolicy`, `RecoveryStatusSource`, `CurrentPlayer`; `ModuleBoundaryTest` | [backend-architecture.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/backend-architecture.md) |
| Event-driven programming | `event/` (outbox, dispatcher, typed listeners), four idempotent projectors | [event-driven-architecture.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/event-driven-architecture.md) |
| Interoperability | `fishgame/FishGameApiClient`, REST/JSON + OpenAPI | [external-api-interoperability.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/external-api-interoperability.md) |
| Virtual identity | `auth/`, `security/`, `LoginAttemptService`, `/api/v1/admin/**` | [virtual-identity.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/virtual-identity.md) |

Test results and honest status: [testing-evidence.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/testing-evidence.md), [backend-acceptance-report.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/backend-acceptance-report.md).

## Run

```bash
# backend (needs PostgreSQL, see backend README)
cd puzzle-realm-backend/puzzle-realm-backend && mvn spring-boot:run
# frontend
cd frontend/puzzle-realm-frontend && npm install && npm run dev
```

## Sources, third-party code and AI assistance

Required by the assignment brief. **The author must review and complete this section before submission.**

* **Fish Game API**: puzzle provider by Marc Conrad, University of Bedfordshire. Called only from `FishGameApiClient`.
* **Frameworks and libraries**: Spring Boot, Spring Security, Spring Data JPA, Flyway, Micrometer, springdoc-openapi, PostgreSQL, Testcontainers; React, React Router, TanStack Query, Axios, Tailwind CSS, Vitest. Used under their open-source licences.
* **Generative AI**: large language model assistants were used during development for code generation, refactoring, tests and documentation. All AI-assisted code was reviewed, run and tested by the author. AI-assisted areas: *(author to list the packages and files, for example the outbox, the Fish API client, the lockout feature, and the documentation)*. Per the brief, AI use is permitted for code and not for the video.
* **Own work**: *(author to state which parts they designed and wrote themselves)*.
