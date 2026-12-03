# MicroLend - Final Test Execution and Coverage Report

**Milestone:** M3 (Week 13) - SE431 final test execution and coverage report
**SE431 M3 lead:** Muhammad Ibrahim (rotation fixed in M1 SE423 section 2; also document lead, D-06)
**Status:** template, to be completed from the final build at `m3-baseline`
**Related records:** `qa/test-design/black-box.md` (EP and BVA cases), `qa/test-design/white-box.md`
(basis paths), `qa/rtm.md` (requirement status), `qa/vv-plan.md` (entry and exit criteria),
`qa/defect-log.md` (defects and CAPA), `qa/test-execution-report-data.md` (generated tables)

## 1. Purpose and scope

At M2 the team designed black-box cases (EP and BVA, `TC-xxx-nn.n`) and white-box basis paths
(`BP-n` for six methods) and automated most of them in JUnit. This report records what happened
when those cases were run against the final build: the actual result of each case, the measured
coverage, the failures found, the defects logged for them and the corrective actions taken.

Every number in sections 6 and 7 is copied from `qa/test-execution-report-data.md`, which
`qa/tools/test_execution_report.py` generates from the build's own outputs (JUnit XML, the
JaCoCo XML report and, if present, the PIT mutation report). No figure is estimated. A designed
case whose test cannot be found in the results is listed as such, never dropped.

Scope: every designed case in the two test-design documents and the quality-requirement checks
in `black-box.md` section 8. QR-04 is verified by analysis (`qa/static-analysis-report.md`) and the
validation demonstration by the M3 demo (`qa/vv-plan.md` section 4); neither is repeated here.

## 2. Build under test

| Item | Value |
|---|---|
| Commit | <!-- TODO(M3 final): short hash, as printed in the generated tables (`git rev-parse --short HEAD`) --> |
| Tag | `m3-baseline` <!-- TODO(M3 final): confirm with `git rev-list -n 1 m3-baseline` that the tag names this commit --> |
| Working tree | <!-- TODO(M3 final): clean; the generator flags uncommitted changes to tracked files --> |
| Tests executed | <!-- TODO(M3 final): first and last JUnit XML timestamps from the generated tables --> |
| CI run on the same commit | <!-- TODO(M3 final): `build` workflow run ID and result --> |

## 3. How the tests were executed

From the repository root, on a clean checkout of the commit in section 2:

1. `./gradlew clean build coverageGate` (Windows: `gradlew.bat`). Compiles, runs every JUnit test,
   runs Checkstyle (0 warnings allowed), writes the JaCoCo report and applies the 60% branch gate.
2. `./gradlew pitest`. Mutation testing; writes `build/reports/pitest/mutations.xml`.
   PIT through the `info.solidsoft.pitest` Gradle plugin 1.15.0 (PR #21), on demand, not in CI.
   It mutates every production class and runs every test except the three slow concurrency,
   fault-injection and architecture tests (`pitest { excludedTestClasses }` in `build.gradle`).
3. `python qa/tools/test_execution_report.py`. Writes `qa/test-execution-report-data.md`.
   `python qa/tools/test_execution_report.py --self-test` checks the script's parsers. The script
   also reads the QR-01 and QR-06 results that `./gradlew qrEvidence` writes to
   `build/test-results/qrEvidence/`; that task comes with PR #23, which is still open
   <!-- TODO(M3 final): merged or not; if merged, run ./gradlew qrEvidence before step 3 -->.

The CI workflow (`.github/workflows/build.yml`) runs the compile, test, Checkstyle and JaCoCo steps
on every push and pull request and keeps the reports for 90 days; its run on the same commit is
the independent repeat of step 1.

**How a designed case is matched to its result.** Each case in `black-box.md` names its
automating test as `Class#method` (`#method` repeats the last class named); each basis path in
`white-box.md` names a method of the test class in its table heading. JUnit XML reports a test by
its `@DisplayName` or parameterised-test name, not its method, so the script reads those names
from `src/test/java` to connect the two. A parameterised test whose rows carry the case ID (for
example `TC-ORG-01.1: age 17 ...`) is narrowed to that row. A case's result is the worst result
of its runs (error, then fail, then skipped, then pass). A case the design marks *partly
automated* is reported as passing only for the part that is automated, and is listed in the
exceptions table.

## 4. Test environment

| Item | Local | CI |
|---|---|---|
| Operating system | Windows 11 | `ubuntu-latest` (GitHub Actions) |
| JDK | Eclipse Temurin 21 <!-- TODO(M3 final): exact build from `java -version` --> | Temurin 21 (`actions/setup-java`) |
| Build tool | Gradle 8.10.2 (wrapper) | Gradle 8.10.2 (wrapper) |
| Test libraries | JUnit 5.11.3, ArchUnit 1.3.0, SQLite JDBC 3.46.1.3 (real database files) | same |
| Coverage and analysis | JaCoCo 0.8.12, Checkstyle 10.18.2 | same |
| Mutation testing | <!-- TODO(M3 final): PIT version, or "not run" --> | - |
| Report generator | Python 3, standard library only <!-- TODO(M3 final): version from `python --version` --> | - |

## 5. Entry and exit criteria

**Entry criteria** (from the activities in `qa/vv-plan.md` section 4):

| Criterion | Source | Met? |
|---|---|---|
| The build compiles and Checkstyle reports 0 warnings (C-01 gate) | V&V plan section 4, Implementation | <!-- TODO(M3 final) --> |
| All module pull requests merged and CI green on the commit under test | V&V plan section 7 (M2 exit, carried forward) | <!-- TODO(M3 final) --> |
| Test designs baselined with a test reference for every automated case | V&V plan section 4, Test rows | <!-- TODO(M3 final) --> |
| RTM current for the build | V&V plan section 4, Requirements | <!-- TODO(M3 final) --> |

**Exit criteria** (the M3 acceptance gate, SQAP 5.1.3, and the M3 exit criteria in `qa/vv-plan.md`
sections 4 and 7):

| Criterion | Source | Result | Evidence |
|---|---|---|---|
| Designed tests executed, results recorded against RTM IDs | V&V plan section 7 | <!-- TODO(M3 final) --> | Generated tables: designed cases, per-requirement roll-up |
| All FRs traced to passing tests | V&V plan section 4, M3 acceptance | <!-- TODO(M3 final) --> | Per-requirement roll-up; designed-only cases in the exceptions table |
| At least 60% coverage of core business logic | V&V plan section 4; `coverageGate` | <!-- TODO(M3 final) --> | Generated coverage table |
| 100% decision coverage on the money path (integrity level 4) | V&V plan sections 3 and 4 | <!-- TODO(M3 final) --> | Generated white-box methods table; package rows for `ledger` and `delinquency` |
| Zero open critical defects | V&V plan section 4, M3 acceptance | <!-- TODO(M3 final) --> | `qa/defect-log.md` |
| QR-01, QR-03 and QR-06 evidenced | V&V plan section 7 | <!-- TODO(M3 final) --> | Quality-requirement checks in the generated tables |
| All M2 CAPA items closed or justified | V&V plan section 7 | <!-- TODO(M3 final) --> | `qa/defect-log.md`, CAPA section |
| `m3-baseline` tag on `main` | V&V plan section 7 | <!-- TODO(M3 final) --> | `git rev-list -n 1 m3-baseline` |

## 6. Results

| Measure | Result |
|---|---|
| JUnit tests: executed / passed / failed / errors / skipped | <!-- TODO(M3 final) --> |
| Black-box cases: designed / automated / executed / passed / failed | <!-- TODO(M3 final) --> |
| White-box basis paths: designed / automated / executed / passed / failed | <!-- TODO(M3 final) --> |
| Quality-requirement checks: designed / automated / passed | <!-- TODO(M3 final) --> |
| Coverage: lines / branches / methods | <!-- TODO(M3 final) --> |
| Mutation score / test strength | <!-- TODO(M3 final): from the generated tables, or "not run" --> |

The generated tables (`qa/test-execution-report-data.md`) are printed in the PDF directly after
this report: whole-suite results, designed cases against the build, a cross-check of the design
documents' own counts, the exceptions table (every case not passing or not fully automated), the
per-requirement roll-up, coverage by package and for the six white-box methods, and mutation
results. The full per-case tables stay in that file and are left out of the PDF.

**Designed cases not automated.** Each case the exceptions table lists as *not automated* or
*partly automated* is explained here, with the requirement it leaves unverified:

| Case | Why it is not (fully) automated | Effect on the requirement | Plan |
|---|---|---|---|
| <!-- TODO(M3 final): one row per case from the exceptions table --> | | | |

## 7. Failures, defects and corrective actions

A test that fails or errors on the final build is never deleted, disabled or weakened to make it
pass. Each one is handled as follows:

1. **Log it.** Add the next `DEF-nnn` to `qa/defect-log.md` (IDs are sequential and never reused).
   Source `Test (M3 final execution)` with the test `Class#method`; the artifact and line at fault;
   expected result (from the design document) against actual result (from the JUnit failure
   message); type; severity by the table in `qa/vv-plan.md` section 6; RTM / BR reference = the
   case's requirement IDs from the generated tables.
2. **Correct it.** The failing test is the red evidence. The fix is a `fix:` commit that makes it
   pass; the status moves Open -> Fixed -> Verified, with the fix commit and the CI run that shows
   it passing. If the design's expected result was wrong rather than the code, the design is
   corrected through a recorded team decision (business rules are frozen and need a change-log
   row and a deviation), and the defect is closed as Rejected with that reason.
3. **Prevent it.** When the cause is a gap in the process (a missing checklist item, Checkstyle
   rule or test pattern), add a `CAPA-nnn` row and link it from the defect.
4. **Re-run.** After the fixes, repeat section 3 in full and regenerate the tables. The numbers in
   section 6 come from that final run; the first-run failures stay recorded below.

A case reported as *test not found* or *not run* is also an anomaly: either the design names a
test that no longer exists or the test did not run. It is logged as a Documentation or Logic
defect in the same way.

| Case | Test | First result | Defect | Root cause | Corrective action (commit) | CAPA | Re-test result |
|---|---|---|---|---|---|---|---|
| <!-- TODO(M3 final): one row per failing or missing case; "none" if the first run passed in full --> | | | | | | | |

**Open defects that limit results.** Defects still open at execution time whose effect a passing
test does not show (for example a rule the tests check only with stub data):
<!-- TODO(M3 final): list the DEF IDs from qa/defect-log.md with the cases they affect -->

## 8. Traceability

Every designed case keeps its ID from the design documents: `TC-xxx-nn.n` for black-box cases,
the QR ID for quality-requirement checks and `BP-n` within its method for basis paths. Each case
traces to its FR, QR, BR and C IDs through its design section (the same IDs as `qa/rtm.md`) and
the "Covers" column. The generated tables carry this forward to the executed result (case, test,
runs, result) and roll it up per requirement, so each requirement shows how many of its cases were
designed, executed, passed, failed or left unautomated. In the other direction, the generated
tables state how many executed JUnit tests are cited by a designed case. The RTM status column is
updated from these results in `qa/rtm.md` <!-- TODO(M3 final): RTM version -->.
