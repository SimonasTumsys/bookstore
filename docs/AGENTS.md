# How the agents were used

Four roles built this project. The user gave the goal and the source material and stepped in only for the two decisions that mattered (Java 21, and starting with the OpenAPI spec and data model).

| Role | Who | What it did |
|---|---|---|
| Orchestrator | Bob (main agent) | Read the slides, wireframes and requirements. Wrote the OpenAPI spec, `docs/data-model.md` (the shared contract), `.gitignore` and the cover images. Wrote the briefs, checked every agent's output, fixed what failed, and ran the final validation. |
| Backend builder | Bob (main agent, in small chunks) | A first backend subagent kept failing on the large brief (the brief was a long single prompt and is no longer kept). The orchestrator took over and built the backend in 8 small chunks, running `mvn clean test` after each. |
| Frontend builder | Subagent, then the orchestrator | The subagent built the foundation: config, API layer, contexts, components, the catalogue page. It stopped with 8 pages missing and two type errors. The orchestrator finished the pages and added the tests. |
| Code reviewer | Subagent, read-only | Followed [`review-brief.md`](review-brief.md) and wrote [`review-report.md`](review-report.md): 1 Critical, 3 High, 8 Medium, 10 Low. It did not edit code. |

## Flow

```mermaid
flowchart LR
    A[Slides, wireframes, requirements] --> B[Orchestrator]
    B --> C[OpenAPI spec and data model]
    C --> D[Backend in 8 chunks]
    C --> E[Frontend subagent]
    E --> F[Orchestrator finishes pages and tests]
    D --> G[Integration check]
    F --> G
    G --> H[Reviewer subagent]
    H --> I[Orchestrator fixes C1, H1, H2, H3 and more]
    I --> J[Full validation and PR]
```

## What worked

- **A shared contract first.** The OpenAPI spec and `docs/data-model.md` came before any code, so the backend and frontend agreed on routes, field names and rules. The backend implements 43 of 43 routes with none extra.
- **Briefs in files.** Long inline prompts hit a content filter. A brief in a file under `docs/` worked.
- **Small chunks with a check after each.** `mvn clean test` after every backend chunk, and `typecheck`, `lint`, `test`, `build` after every frontend chunk, caught the Spring Data 4 `Specification.allOf` null rule and the `Order` name clash early.
- **An independent reviewer.** It found real bugs the builders had not: a concurrent double cancel that could mint gift points, `copiesSold` not reversed on cancel, a double charge race, and a declined card that led to a "purchase successful" page. Each fix has a regression test.

## What did not work

- The first backend subagent failed on a large single brief.
- The frontend subagent stopped before finishing, and its output needed a type fix and a lint fix.
- The slides ask for tests from an ICA Agent. No ICA Agent was available here, so the tests were written by Bob. They are not ICA output.

## Validation at the end

- Backend: `mvn clean install`, 63 tests, 0 failures.
- Frontend: typecheck, lint and build clean, 30 tests pass, `npm audit` reports 0 vulnerabilities.
- OpenAPI: valid under Redocly lint.
- Integration: the purchase flow (cart, coupon, order, card payment, cancel) was run end to end through the Vite proxy. The card number did not appear in the backend log.
