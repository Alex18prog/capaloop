# CapaLoop

🇬🇧 English · [🇪🇸 Español](README.es.md)

**A real ISO 9001 workflow — Non-Conformances and CAPA (Corrective/Preventive Actions) with role-based state transitions and an immutable audit trail. Not a CRUD app with a login screen bolted on.**

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-JWT-6DB33F?logo=springsecurity&logoColor=white)
![Angular](https://img.shields.io/badge/Frontend-Angular-DD0031?logo=angular&logoColor=white)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)

![CapaLoop demo](screenshots/capaloop-demo.gif)

This is the backend. The Angular frontend lives in a sibling repo: [capaloop-frontend](https://github.com/Alex18prog/capaloop-frontend).

## What this is

CapaLoop manages the real ISO 9001 quality-management workflow: someone reports a Non-Conformance (something went wrong on the shop floor), a Quality Manager reviews and approves it, a CAPA (Corrective/Preventive Action) gets created and worked through its own lifecycle — in progress, pending verification, verified by an auditor — and only then does the original Non-Conformance close, automatically, once every linked CAPA is actually resolved. Every transition is role-gated and immutably logged.

## Why this project

- **Two separate workflows, not one shared enum.** A Non-Conformance and its CAPA have genuinely different lifecycles in real ISO 9001 practice — the NC gets reviewed and approved *before* the CAPA that resolves it even exists. Modeling them as one shared state machine would have been easier and wrong.
- **Segregation of duties enforced by the type system, not convention.** Every transition takes a single `Role`, never a set — mixing roles implicitly isn't something the code allows you to do by accident. And self-approval is blocked explicitly: the actor who created or submitted a record can't be the one who approves it, even holding the right role.
- **Defense in depth, deliberately.** Every role check exists at two layers: Spring Security (`@PreAuthorize`) rejects the wrong role before the request even reaches business logic, and the workflow classes check again independently. If the API surface ever changes, the business rule is still protected from the inside.
- **An immutable audit trail that automation respects too.** When a Non-Conformance auto-closes because its last linked CAPA got verified, that closure runs through the exact same state-machine code as a manual transition — with a system actor — so it's logged exactly like anything a human did. No transition ever bypasses the audit log, automated or not.

## The self-approval rule caught two real mistakes — twice, unprompted

The segregation-of-duties rule (page 1's design decision) wasn't just tested in isolation — it fired for real, twice, against people who forgot it existed:

An automated Playwright test script had `qm1` create a CAPA and later try to approve it — and got rejected with a 400 and `SelfApprovalNotAllowedException`, even though `qm1` held exactly the right role. The person writing the test script had simply forgotten the rule while composing the scenario. Rather than treat it as a script bug to route around, it became an explicit step in the test: `qm1` gets blocked, a *different* Quality Manager approves for real.

It happened again, independently, while recording the demo GIF for this README — the same mistake, the same block, the same message reaching the UI. Two different people, two different sessions, the same rule catching the same honest mistake both times. That's a better argument for the rule existing than any unit test could make on its own.

## Architecture

| Layer | Responsibility |
|---|---|
| `domain/` | Plain Java records/classes — `NonConformance`, `Capa`, `AuditEntry`, no framework annotations |
| `workflow/` | `NonConformanceWorkflow` and `CapaWorkflow` — the state machines, with explicit role tables and segregation-of-duties checks, testable with zero Spring context |
| JPA entities | The domain classes made persistent, kept separate from the workflow logic that governs them |
| Spring Security | Stateless JWT authentication, `@PreAuthorize` role checks on every transition endpoint |
| REST API | CRUD plus explicit transition endpoints that delegate to the workflow classes, and an audit-log endpoint the frontend renders as a timeline |

## Running it locally

```bash
mvn spring-boot:run
```

Starts on `http://localhost:8080`. Development users (password `password123` for all): `reporter1`, `deptowner1`, `qm1`, `qm2`, `auditor1`.

```bash
# POST /api/auth/login with {"username": "qm1", "password": "password123"}
# returns a JWT — send it as "Authorization: Bearer <token>" on subsequent requests
```

### Running the tests

```bash
mvn test
```

48 tests covering the state machines in isolation, JPA persistence, and full integration tests with real role simulation (`@WithMockUser`) confirming both the Spring Security layer and the workflow layer independently reject what they should.

## Known limitations

- **H2 for development, not wired to a production database yet.** The PostgreSQL driver is on the classpath, but there's no production deployment configured — see the frontend README for the same caveat.
- **No refresh-token rotation.** JWTs are short-lived and re-issued via login; there's no silent-refresh flow, which a real production app would want.
- **No live public deployment yet.** Backend plus a separate Angular frontend is two services to host — the demo GIF and the test suite are the evidence for now; a combined single-service deployment (Spring Boot serving the built Angular app directly) is the most likely path if this changes.

## Roadmap

- [ ] Serve the built Angular app from Spring Boot as a single deployable, and deploy it
- [ ] Refresh-token flow instead of re-login on JWT expiry
- [ ] File attachments for CAPA evidence (photos, documents)

## License

MIT — do whatever you want with this, it's a portfolio project.
