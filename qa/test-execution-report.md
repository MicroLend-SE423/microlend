# MicroLend - Final Test Execution and Coverage Report

**Milestone:** M3 (Week 13) - SE431 final test execution and coverage report
**SE431 M3 lead:** Muhammad Ibrahim (rotation fixed in M1 SE423 section 2; also document lead, D-06)
**Status:** final, from the final build of `develop` (`30dadcd`, merged 6 Dec 2026)
**Related records:** `qa/test-design/black-box.md` (EP and BVA cases), `qa/test-design/white-box.md`
(basis paths), `qa/rtm.md` (requirement status), `qa/vv-plan.md` (entry and exit criteria),
`qa/defect-log.md` (defects and CAPA), `qa/test-execution-report-data.md` (generated tables)

## 1. Purpose and scope

At M2 the team designed black-box cases (EP and BVA, `TC-xxx-nn.n`) and white-box basis paths
(`BP-n` for six methods, eight at M3) and automated most of them in JUnit. This report records what
happened when those cases were run against the final build: the actual result of each case, the measured
coverage, the failures found, the defects logged for them and the corrective actions taken.

Every number in sections 6 and 7 is copied from `qa/test-execution-report-data.md`, which
`qa/tools/test_execution_report.py` generates from the build's own outputs (JUnit XML, the
JaCoCo XML report, the PIT mutation report and the local `qrEvidence` results). The exceptions are
the CI figures (CI run 47642799919 and earlier runs), the QR-01 timings of the local runs of 6 Dec
and the earlier failures in section 7: they come from the CI logs, the local run output and
`qa/defect-log.md`. No figure is estimated. A designed case whose test cannot be found in the
results is listed as such, never dropped.

Scope: every designed case in the two test-design documents and the quality-requirement checks
in `black-box.md` section 8. QR-04 is verified by analysis (`qa/static-analysis-report.md`) and the
validation demonstration by the M3 demo (`qa/vv-plan.md` section 4); neither is repeated here.

## 2. Build under test

| Item | Value |
|---|---|
| Commit | `b711316` on `docs/m3-records`, as printed in the generated tables. Its code is `develop` at `30dadcd`, the merge of PR #31 (write-off posting, I-07) on 6 Dec 2026 at 16:15 PKT: `git diff 30dadcd b711316` is empty for `src/`, `config/` and `build.gradle` |
| Tag | `m3-baseline` <!-- TODO(M3 final): confirm with `git rev-list -n 1 m3-baseline` that the tag names this commit --> |
| Working tree | Code clean. The generator flags uncommitted changes to tracked files: these are M3 record documents under `qa/` and `docs/`; nothing under `src/`, `config/` or the build scripts |
| Tests executed | 6 Dec 2026, 11:20:23 to 11:50:17 UTC (first and last JUnit XML timestamps). The `build` tests ran at 11:20 by `.\gradlew.bat --init-script config/pmd-init.gradle clean build coverageGate pmdMain pitest`: BUILD SUCCESSFUL. QR-01 and QR-06 ran at 11:46 to 11:50 by `.\gradlew.bat qrEvidence --rerun`, on the demonstration laptop: QR-01 missed its time limit (section 6) |
| CI run on the same commit | 47642799919 on `30dadcd` (push, 6 Dec 11:15 UTC): `build` job passed; `qr-evidence` job passed |

## 3. How the tests were executed

From the repository root, on a clean checkout of the commit in section 2:

1. `./gradlew clean build coverageGate` (Windows: `gradlew.bat`). Compiles, runs every JUnit test,
   runs Checkstyle (0 warnings allowed), writes the JaCoCo report and applies the 60% branch gate.
2. `./gradlew pitest`. Mutation testing; writes `build/reports/pitest/mutations.xml`.
   PIT through the `info.solidsoft.pitest` Gradle plugin 1.15.0 (PR #21), on demand, not in CI.
   It mutates every production class and runs every test except the four slow concurrency,
   fault-injection, performance and architecture tests (`pitest { excludedTestClasses }` in
   `build.gradle`).
3. `python qa/tools/test_execution_report.py`. Writes `qa/test-execution-report-data.md`.
   `python qa/tools/test_execution_report.py --self-test` checks the script's parsers. The script
   also reads the QR-01 and QR-06 results that `./gradlew qrEvidence` writes to
   `build/test-results/qrEvidence/`; that task came with PR #23 (merged as `90d9a6a`). For the
   final build it was run locally as `./gradlew qrEvidence --rerun` before step 3. The
   `qr-evidence` job of CI run 47642799919 runs the same task on `30dadcd`.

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
| JDK | Eclipse Temurin 21.0.13.1+2 | Temurin 21 (`actions/setup-java`) |
| Build tool | Gradle 8.10.2 (wrapper) | Gradle 8.10.2 (wrapper) |
| Test libraries | JUnit 5.11.3, ArchUnit 1.3.0, SQLite JDBC 3.46.1.3 (real database files) | same |
| Coverage and analysis | JaCoCo 0.8.12, Checkstyle 10.18.2 | same |
| Mutation testing | PIT 1.15.0 (Gradle plugin `info.solidsoft.pitest` 1.15.0, JUnit 5 plugin 1.2.1) | - |
| Report generator | Python 3.14.10, standard library only | - |

## 5. Entry and exit criteria

**Entry criteria** (from the activities in `qa/vv-plan.md` section 4):

| Criterion | Source | Met? |
|---|---|---|
| The build compiles and Checkstyle reports 0 warnings (C-01 gate) | V&V plan section 4, Implementation | Met. The local `clean build` succeeded with 0 Checkstyle warnings, and the `build` job of CI run 47642799919 passed |
| All module pull requests merged and CI green on the commit under test | V&V plan section 7 (M2 exit, carried forward) | Partly met. CI is green on `30dadcd` (run 47642799919, both jobs). PR #36 (portfolio report FR-29, FR-30, FR-32; DEF-028 fix) was not merged |
| Test designs baselined with a test reference for every automated case | V&V plan section 4, Test rows | Met. Every automated case names a test that exists and ran (generated cross-check: no disagreement). Two references to a test PR #31 replaced were fixed on 6 Dec in `2597cb7` (section 7) |
| RTM current for the build | V&V plan section 4, Requirements | Met. `qa/rtm.md` gives each requirement's status at `30dadcd`: 24 of 38 verified, 10 partial, 0 not met; FR-29, FR-30 and FR-32 not built on `develop` |

**Exit criteria** (the M3 acceptance gate, SQAP 5.1.3, and the M3 exit criteria in `qa/vv-plan.md`
sections 4 and 7):

| Criterion | Source | Result | Evidence |
|---|---|---|---|
| Designed tests executed, results recorded against RTM IDs | V&V plan section 7 | Partly met. Every designed case has a recorded result. 230 of 249 executed: 229 passed and 1 failed (QR-01 on the demonstration laptop; met in CI, section 6). 19 are not automated, among them the 6 FR-29, FR-30 and FR-32 cases, which did not execute because PR #36 was not merged | Generated tables: designed cases, per-requirement roll-up |
| All FRs traced to passing tests | V&V plan section 4, M3 acceptance | Not met. 29 of 32 FRs (FR-01 to FR-28, FR-31) have passing tests and none failing; the RTM counts 22 of them verified and 7 partial. FR-29, FR-30 and FR-32 are not built on `develop` | Per-requirement roll-up; designed-only cases in the exceptions table |
| At least 60% coverage of core business logic | V&V plan section 4; `coverageGate` | Met. Branch coverage 87.5% (688 / 786), line coverage 95.7%; `coverageGate` passed | Generated coverage table |
| 100% decision coverage on the money path (integrity level 4) | V&V plan sections 3 and 4 | Partly met. 100% in the two methods SQAP 5.1.3 names, `RepaymentAllocator.allocate` (18 / 18) and `DelinquencyClassifier.classify` (10 / 10), and in `CoreRepaymentPoster` (12 / 12), `SettlementPolicy` (12 / 12) and `PenaltyAccruer` (8 / 8). Below 100%: `EndOfDayEngine` 21 / 22, `SqliteLedgerRepository` 24 / 26, `PenaltyOwingInstalmentsDueSource.unpaidPenalty` 13 / 14 | Generated white-box methods table; package rows for `ledger` and `delinquency`; class rows of `jacocoTestReport.xml` |
| Zero open critical defects | V&V plan section 4, M3 acceptance | Pending the final audit's reading (lead Hassan Khalid, `qa/final-audit.md`), which decides whether an open Major meets the Critical meaning of V&V plan section 6. The candidate is DEF-053 (Major, open, owner Hassan Khalid), which has money impact: an overpayment's advance credit is never applied, so a prepaid instalment falls overdue, accrues penalty and can lead to a write-off. DEF-048 and DEF-049 (Major) are deferred with an owner and a fix; DEF-052 (Major) is only on unmerged PR #36 | `qa/defect-log.md` |
| QR-01, QR-03 and QR-06 evidenced | V&V plan section 7 | Met on CI. CI run 47642799919, `qr-evidence` job: QR-01 median 11.1 s, slowest 11.4 s, no failed task (limits 20 s and 25 s); QR-06 passed 50 of 50 runs. On the demonstration laptop QR-01 missed the limit on 6 Dec while other work ran on it; the team lead judged QR-01 on the CI runs (section 6). QR-03: the 14 fault points and `appendAllIsAtomic` pass; its demonstration is part of the M3 demo, so the RTM keeps QR-03 partial | Quality-requirement checks in the generated tables; CI run 47642799919 |
| All M2 CAPA items closed or justified | V&V plan section 7 | Not met. CAPA-010 (DEF-053 open) and CAPA-011 (DEF-028 and DEF-052, fixes only on unmerged PR #36) are open with their corrective action not done. CAPA-001, CAPA-006 and CAPA-009 are verified and CAPA-007 effective; CAPA-002 to CAPA-005 and CAPA-008 stay open for the M3 final audit: what remains in them is deferred work with an owner (DEF-004, DEF-005, DEF-015, DEF-029, DEF-030, DEF-032, DEF-048, DEF-049), and CAPA-005's defects are all fixed | `qa/defect-log.md`, CAPA section |
| `m3-baseline` tag on `main` | V&V plan section 7 | Final submission step <!-- TODO(M3 final): Met once the tag exists; confirm with git rev-list -n 1 m3-baseline --> | `git rev-list -n 1 m3-baseline` |

## 6. Results

| Measure | Result |
|---|---|
| JUnit tests: executed / passed / failed / errors / skipped | 660 / 659 / 1 / 0 / 0, in 79 test classes: 609 from `./gradlew build`, all passed, and 51 from `./gradlew qrEvidence` (QR-06's 50 runs passed; the QR-01 test failed, see below) |
| Black-box cases: designed / automated / executed / passed / failed | 186 / 175 / 175 / 175 / 0. 11 not automated, 6 of them the FR-29, FR-30 and FR-32 cases (PR #36 not merged) |
| White-box basis paths: designed / automated / executed / passed / failed | 58 / 50 / 50 / 50 / 0, in eight methods. 8 not automated (2 infeasible, 6 with no test) |
| Quality-requirement checks: designed / automated / passed | 5 / 5 / 4, and 1 failed: QR-01 on the demonstration laptop (below). QR-02 and QR-05 are partly automated. In CI run 47642799919 QR-01 was met (median 11.1 s, slowest 11.4 s) and QR-06 passed 50 of 50 runs |
| Coverage: lines / branches / methods | 95.7% (2134 / 2230) / 87.5% (688 / 786) / 98.2% (488 / 497) |
| Mutation score / test strength | 91.8% / 95.3%: 868 mutants, 792 killed and 5 timed out, 39 survived, 32 not covered |

The generated tables (`qa/test-execution-report-data.md`) are printed in the PDF directly after
this report: whole-suite results, designed cases against the build, a cross-check of the design
documents' own counts, the exceptions table (every case not passing or not fully automated), the
per-requirement roll-up, coverage by package and for the eight white-box methods, and mutation
results. The full per-case tables stay in that file and are left out of the PDF.

**QR-01 on the demonstration laptop.** QR-01 is defined on the demo machine with 4 threads. On
6 Dec two local runs of the final code on the demonstration laptop (8 processors), with other work
running on it, missed the limit: medians 55.7 s and 38.8 s, slowest runs 74.4 s and 47.6 s, no
failed task. QR-06 passed 50 of 50 in both. The generated tables hold the second run. The same day,
on the same laptop, the code of `21b7901` (before PR #31) took a median of 39.2 s, and the PR #23
code (`90d9a6a`), which measured 19.3 s locally on 3 Dec, took 45.5 s. The laptop's load that day,
not the code, explains the difference. The team lead, Muhammad Ibrahim, decided that QR-01 stays
*met*, judged on the CI runs (final run 47642799919: median 11.1 s, slowest 11.4 s). The local
result is recorded here, not hidden. QR-01 is to be re-run on the laptop, with nothing else
running, before the demonstration.

**Designed cases not automated.** Each case the exceptions table lists as *not automated* or
*partly automated* is explained here, with the requirement it leaves unverified:

| Case | Why it is not (fully) automated | Effect on the requirement | Plan |
|---|---|---|---|
| TC-CMN-02.4 | No test subtracts 10.01 from 10.00 | Small: TC-CMN-02.3 already refuses a negative result (C-01, BR-43) | Add the case to `MoneyTest` |
| TC-LED-03.2 | No test pays payoff - 0.01 | FR-15 stays partial, with DEF-053 | Add the case after the DEF-053 fix |
| TC-LED-03.4, TC-LED-03.5 | Only the rebate amount is tested (`EarlySettlementRebateTest`); no reducing-balance or bullet payoff is posted | FR-15 stays partial | Post one payoff per product through `CoreRepaymentPoster` |
| TC-LED-04.2 (partly) | The import tests assert the posting and the new principal, not the ledger balance | None: FR-16 verified; TC-LED-04.1 asserts the balance after every teller posting | Add a balance assertion to `StatementImportWiringTest` |
| TC-PRD-02.2 (partly) | The second date, 29 March, is not asserted | None: FR-09 verified | Assert the second date |
| TC-PRD-02.5 | No test for 31 Jan 2028 to 29 Feb 2028 | None: FR-09 verified; the clamp is the `Math.min` the 31 Jan 2025 and 29 Jan 2028 cases run | Add the leap-year row |
| TC-REP-02.1 to TC-REP-02.4, TC-REP-03.1, TC-REP-04.1 | FR-29, FR-30 and FR-32 are built only on PR #36, which was not merged; TC-REP-02.4 (zero denominator) is not designed | FR-29, FR-30 and FR-32 not built on `develop`: no executed verification | PR #36 (Hassan Khalid), with DEF-052 and DEF-054 open |
| QR-02 (partly) | 3 of the 30 golden schedules are automated | QR-02 stays partial | Add the other 27 |
| QR-05 (partly) | The INS-01 checklist item is owed; INS-01 was never held (R3) | QR-05 stays partial | Hold INS-01 when an inspector is assigned |
| `EndOfDayEngine.collect` BP-2, BP-4 | No test for a run with no active loans or for an interrupted wait | FR-26 and QR-06 keep their status; the re-interrupt line is not executed | Add both to `EndOfDayEngineTest` |
| `PenaltyOwingInstalmentsDueSource.unpaidPenalty` BP-2, BP-6, BP-7, BP-8 | No test; BP-6 and BP-7 follow a failed loan save | FR-13 stays partial, with DEF-053; 13 / 14 branches covered | A test that pays again after a failed loan save, through the production wiring, runs BP-6 and BP-7 |
| `RepaymentAllocator.allocate` BP-10, `ScheduleAssembler.assemble` BP-7 | Infeasible: the tier list is constant, and no product passes empty lists | None | None; checked by inspection |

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
| QR-01 | `EndOfDayPerformanceTest` (local, 3 Dec) | fail: median 45.4 s; 9 tasks refused with `SQLITE_BUSY` over 5 runs | DEF-033 | Rollback-journal commits; a task could wait past the 5 s busy timeout | Write-ahead logging (`cddd42f`, PR #23 merged `90d9a6a`) | CAPA-013 | No refused task in any CI run; the time limit failed until DEF-051 was fixed |
| QR-01 | `EndOfDayPerformanceTest` (`qr-evidence` job on `develop`) | fail: runs 47279251899 (median 22.2 s, slowest 33.7 s), 47340531617, 47344890783 and 47531821467 (median 28.9 s) | DEF-051 | No index on `ledger_entry.loan_id`: each read of one loan's ledger scanned the whole table | Index in schema version 6 (PR #39, red `1bd51af`, green `8e9a6ee`, merged `e97970e`) | CAPA-013 | Pass in every `develop` run since; final run 47642799919: median 11.1 s, slowest 11.4 s |
| QR-03 | `PostingFaultInjectionTest`, `SqliteLoanBookTest` (local, Windows) | error in about 1 run in 3: JUnit `@TempDir` cleanup fails with `DirectoryNotEmptyException`; every assertion passed | DEF-039 | In the test harness, not the product; CI on Linux is unaffected | Open (owner Tughral Hussain; after the freeze) | - | The final local build passed: 609 tests, 0 errors |
| QR-01 | `EndOfDayPerformanceTest#tenThousandLoans` (local, demonstration laptop, 6 Dec) | fail: medians 55.7 s and 38.8 s, slowest 74.4 s and 47.6 s; no failed task | Not logged: the team lead found the laptop's load, not the code, to be the cause | Older code was as slow on the laptop that day (`21b7901` 39.2 s; `90d9a6a` 45.5 s against 19.3 s on 3 Dec) | None in the code. QR-01 is judged on CI (team lead's decision, section 6) | - | Met in CI run 47642799919 (median 11.1 s, slowest 11.4 s); to be re-run on the idle laptop before the demonstration |
| TC-DEL-05.3; `EndOfDayEngine.collect` BP-7 | `EndOfDayEngineTest#writeOffDueIsReported` | *test not found* in the first generation of the tables on 6 Dec | Not logged (Documentation) | PR #31 replaced the test with `writesOffALoanMoreThan180DaysPastDue` and `notWrittenOffAtExactly180Days`; the design documents still named the old one | Fixed on 6 Dec in `2597cb7`: `black-box.md` and `white-box.md` name the new tests | - | Found and passing in the regenerated tables |

**Open defects that limit results.** Defects still open at execution time whose effect a passing
test does not show (for example a rule the tests check only with stub data):

- **DEF-053** (Major, open; Hassan Khalid): an overpayment's advance credit is never read back
  into paid-to-date. No test reads paid-to-date after an overpayment, so TC-LED-01, TC-LED-03,
  TC-DEL-01, TC-DEL-02 and TC-DEL-05 pass. FR-13, FR-15, FR-21, FR-22 and FR-25 stay partial.
- **DEF-028** (Major, open; fix only on unmerged PR #36): the statement's running balance is nil
  on real, balanced postings. TC-REP-01 passes on one-sided entries the ledger never writes.
  FR-28 stays partial; no page shows the statement on `develop`.
- **DEF-038** (Minor, open): a process that stops between the bank-reference claim and the
  posting leaves the claim. TC-LED-06.6 covers a failed posting, not a stopped process (FR-18).
- **DEF-048, DEF-049** (Major, deferred; Muhammad Ibrahim): two concurrent applications from one
  customer can both open a loan, and a loan closed during an end-of-day run can still get a
  snapshot and a penalty. TC-ORG-02 and TC-DEL-06 do not run these interleavings (FR-02, FR-21,
  FR-26).
- **DEF-050** (Minor, deferred): a repeated `POST /loans` opens a second loan; no test repeats it.
- **DEF-052, DEF-054** (open): on unmerged PR #36 only; not in the build under test.

## 8. Traceability

Every designed case keeps its ID from the design documents: `TC-xxx-nn.n` for black-box cases,
the QR ID for quality-requirement checks and `BP-n` within its method for basis paths. Each case
traces to its FR, QR, BR and C IDs through its design section (the same IDs as `qa/rtm.md`) and
the "Covers" column. The generated tables carry this forward to the executed result (case, test,
runs, result) and roll it up per requirement, so each requirement shows how many of its cases were
designed, executed, passed, failed or left unautomated. In the other direction, the generated
tables state how many executed JUnit tests are cited by a designed case. The RTM status column is
updated from these results in `qa/rtm.md` version 3: at `30dadcd`, 24 of 38 requirements are
verified, 10 partial and 0 not met; 34 of 38 have executed, passing tests; FR-29, FR-30 and FR-32
are not built on `develop`.
