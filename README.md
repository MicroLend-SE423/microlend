# MicroLend

Community microfinance **loan servicing and delinquency engine**.
Joint semester project for **SE423 — Software Construction & Development** and **SE431 — Software Quality Assurance**, Fall 2026.

MicroLend originates small loans against a product catalogue, generates repayment
schedules, posts repayments through a strict allocation waterfall into an
append-only ledger, and runs a concurrent end-of-day engine that accrues
penalties, ages accounts into delinquency buckets and provisions the portfolio.

## Modules

| Module | Responsibility | Owner |
|---|---|---|
| `origination` | Eligibility assessment and loan approval: age bounds, active-loan limit, instalment-to-income burden, prior write-off check, risk grading | Muhammad Ibrahim |
| `products` | Product catalogue and schedule generation: flat, reducing-balance and bullet products; due-date calendar rule; rounding residue absorbed into the final instalment | Hassan Khalid |
| `ledger` | Repayment posting and the append-only ledger: allocation waterfall (penalty → fees → interest → principal), partial payment, overpayment, compensating entries | Tughral Hussain |
| `delinquency` | End-of-day engine: penalty accrual, days-past-due bucketing, classification and provisioning, auto write-off. **The concurrent module.** | Muhammad Ibrahim |
| `reporting` | Statements, portfolio reports (PAR30, collection efficiency, provision coverage), CSV export. At M3 only the statement is on `develop`; the portfolio report and CSV export are on PR #36, not merged for M3 | Hassan Khalid |

## Technology

Java 21 · Gradle · SQLite · JUnit 5 · JaCoCo · Checkstyle · GitHub Actions.

The application runs **locally only**. It is never deployed: no hosting, no cloud
service and no paid resource of any kind. A small web interface is served from a
local process against a file-based database, so the whole system runs on one
laptop. The only network access is Gradle fetching dependencies the first time
you build.

## Build and run

You need JDK 21 installed (the build pins a Java 21 toolchain, and Gradle will not download one). Gradle itself is bundled, so there is
nothing else to install — the wrapper downloads what it needs on first use.

```bash
# build everything and run the test suite
./gradlew build            # Windows: gradlew.bat build

# tests only
./gradlew test

# static analysis — enforces constraint C-01 (no double/float for money)
./gradlew checkstyleMain checkstyleTest

# coverage report, and the 60% branch-coverage gate
./gradlew jacocoTestReport
./gradlew coverageGate

# mutation testing (on demand, about 2 minutes)
./gradlew pitest

# QR-01 (end of day over 10,000 loans) and QR-06 (concurrent test, 50 runs); minutes.
./gradlew qrEvidence

# PMD report (findings are triaged by hand in qa/static-analysis-report.md)
./gradlew --init-script config/pmd-init.gradle pmdMain

# run the application: the teller web interface on http://127.0.0.1:8080
./gradlew run
./gradlew run --args="seed-demo"                     # add the three demonstration products
./gradlew run --args="import HBL statement.csv"      # import one bank statement (HBL or MCB)
```

Reports are written under `build/reports/`: JUnit results in `tests/test/` (and
`tests/qrEvidence/` after `./gradlew qrEvidence`), coverage in `jacoco/test/html/index.html`, Checkstyle findings
in `checkstyle/`, PMD in `pmd/` and mutation results in `pitest/`.

Every push runs the same steps in GitHub Actions: compile, tests, Checkstyle, the PMD
report, the coverage report and the coverage gate. Pull requests also get a warning for any
green commit that changes a test file. A second job runs `qrEvidence` (QR-01 and the
50 QR-06 runs) after every push to `develop` or `main` (PR #23). A green build locally and a green build
in CI mean the same thing.

## Repository layout

```
src/main/java/      production code, one package per module
src/test/java/      JUnit tests, mirroring the production package structure
config/             checkstyle.xml — the project coding standard (SQAP 4.4); pmd-init.gradle
qa/                 SQA records (table below); qa/tools/ holds the scripts that generate the
                    test execution and GQM data from the build and the repository
docs/               milestone reports and their PDF build; docs/planning/ holds the team
                    decisions and the milestone plans
.github/workflows/  CI pipeline
```

## Branching strategy

A **three-tier** model. `main` is the milestone baseline and is never written to directly.

| Branch | Purpose | Rules |
|---|---|---|
| `main` | Released, baselined code. Tagged `m1-baseline`, `m2-baseline`, `m3-baseline` | Protected. No direct pushes. Changes arrive only by reviewed pull request |
| `develop` | Integration branch; the current working state of the system | Changes arrive by pull request from feature branches |
| `feature/<module>-<short-name>` | One unit of work, owned by one member | Branched from `develop`, merged back by PR |

**Rules of the road**

1. **`main` is never touched directly.** Every change to it is a pull request.
2. **Every pull request is reviewed by another team member before merge.** The author does not merge their own work; the reviewer merges it.
3. **Changes accumulate in the pull request.** Push follow-up commits to the same branch rather than opening a new PR for each fix, so the PR records the whole conversation.
4. **Merges use `--no-ff` and squash-merging is disabled**, so the red-green-refactor commit sequence survives in history. This is deliberate: TDD evidence is assessed from repository history and cannot be reconstructed later.
5. **Module ownership is directory ownership.** A member's primary module is their own; cross-module edits still need the owner's review.

### Commit convention

TDD cycles are visible in the log:

```
test(red): instalment rounding residue lands on the final instalment
feat(green): absorb rounding residue in ScheduleAssembler
refactor: extract RoundingPolicy from ScheduleAssembler
```

Other prefixes: `docs:`, `chore:`, `build:`, `fix:` (and `fix(green):` when a fix ends a red test), `test:` (for tests that are not part of a red-green cycle, such as characterisation tests before a refactoring).

### Baselines

Each milestone submission is tagged on `main`:

| Tag | Milestone | Week |
|---|---|---|
| `m1-baseline` | M1 — proposal, OOD, pattern plan, SQA planning | 6 |
| `m2-baseline` | M2 — working architecture, patterns, concurrency and verification baseline; inspection, static analysis, V&V plan, test design, SCM baseline | 10 |
| `m3-baseline` | M3 — final integrated system, TDD, refactoring, CI and demo; final SQAP, test execution, GQM, risk register and audit | 13 |

## Coding standards

`config/checkstyle.xml` is the project coding standard, recorded in SQAP section 4.4.

**Constraint C-01 — money is never a binary floating-point type.** `double` and
`float` are rejected by the build. All monetary values use `BigDecimal` inside the
`Money` value object with an explicit `RoundingMode`. `0.1 + 0.2 != 0.3` in IEEE
754, and a fraction of a rupee per instalment accumulates across a portfolio into
a ledger that does not balance.

Compare `BigDecimal` with `compareTo() == 0`, never `equals()`, which also
compares scale (`2.50` is not `equals` to `2.5`).

## SQA records

| File | Contents |
|---|---|
| `qa/sqap.md` | Final IEEE 730 Software Quality Assurance Plan (M3) |
| `qa/risk-register.md` | Living risk register, initiated at M1, re-scored at M2 and M3 |
| `qa/rtm.md` | Requirements Traceability Matrix: requirement → design → code → test → result |
| `qa/defect-log.md` | Defects from every source, with corrective and preventive actions (CAPA), from M2 |
| `qa/vv-plan.md` | IEEE 1012 verification and validation plan (M2) |
| `qa/test-design/` | Black-box (EP, BVA) and white-box (CFG, basis paths) test designs (M2) |
| `qa/test-execution-report.md` | Final test execution and coverage report (M3); data in `test-execution-report-data.md` |
| `qa/gqm.md` | GQM measurement programme (M3); data in `gqm-data.md` |
| `qa/final-audit.md` | Final audit and CAPA closure (M3) |
| `qa/static-analysis-report.md` | Checkstyle and PMD findings, triaged (M2) |
| `qa/scm-evidence.md` | Repository controls, CI runs and pull-request evidence |
| `qa/inspections/` | Fagan inspection package for INS-01 (planned; not held, no inspector was assigned) |
| `qa/m1-ai-usage-log.md` | AI Usage Log for M1; M2 and M3 have their own |

## Team

| Member | Reg. # | Primary modules (SE423) | Pattern owned | SE431 lead M1 | SE431 lead M3 |
|---|---|---|---|---|---|
| Muhammad Ibrahim | 2023446 | `origination`, `delinquency`, `ledger.importing` | Adapter | SQAP scope & outline, risk register | Test execution report, RTM |
| Hassan Khalid | 2023242 | `products`, `reporting` | Factory Method | Quality requirements (25010), RTM v1 | GQM programme, final audit and CAPA |
| Tughral Hussain | 2023532 | `ledger`, `persistence`, `web` | Decorator | Standards awareness, Cost of Quality | Final SQAP, risk register |

**Team Lead / Integrator:** Muhammad Ibrahim at M1, M2 and M3 — integration, the repository
and the milestone documents. The role was meant to rotate; the team kept it with one member
(decisions D-05 and D-06 in `docs/planning/team-decisions.md`).

SE431 leads were meant to rotate so that every member leads each kind of quality artifact once.
At M2 one member led every record (D-05), so M2 is outside the rotation; M3 returns to the
leads fixed at M1 (D-06).
