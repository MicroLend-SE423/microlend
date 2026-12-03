# Milestone 3 - SE423 Software Construction and Development

**Document lead (M3):** Muhammad Ibrahim (decision D-06; `docs/planning/m3-plan.md`). Each member defends their own modules, pattern and refactoring.
**Companion documents:** `docs/M1-SE423-Proposal-OOD-Pattern-Plan.md` (the design), `docs/M2-SE423-Architecture-Implementation.md` (the M2 build, whose structure this document follows), `docs/M3-SE431-Final-SQA.md` (final SQAP, test execution, GQM, risk register, audit).
**Build described:** `develop` at <!-- TODO(M3 final): merge commit hash and date of the last M3 merge into develop -->. In this draft, `develop` is `8454eb3` (3 Dec 2026), with PRs #16, #19 to #22, #25 to #27 and #30 merged. PRs #23, #24, #28, #29, #32, #33, #35, #37 and #38 are open, #31 is a draft held for paid-to-date (DEF-024), and #34 was closed unmerged; work from an open PR is labelled with its PR number and "open" wherever it is described <!-- TODO(M3 final): merged or not, for each open PR; PR numbers for Hassan Khalid's M3 work -->. Every number comes from tool output, a CI run or Git history and is quoted with the commit or run it was taken from; none is estimated. Where the final build has not yet been measured, the figure from `develop` at `4f8c364` (the M2 code) or from the named PR branch is given beside it.
**Repository:** `github.com/MicroLend-SE423/microlend`, baseline tag `m3-baseline` <!-- TODO(M3 final): commit the m3-baseline tag points to -->.

<div class="glance">
<div class="glance-title">M3 build at a glance</div>
<div class="tiles">
<div class="tile"><div class="v">92%</div><div class="l">mutation score (PIT)</div><div class="s">642 of 701 mutants killed, test strength 95%, at <code>4f8c364</code> (2.2)</div></div>
<div class="tile"><div class="v">95.4%</div><div class="l">line coverage</div><div class="s">87.7% branch at <code>4f8c364</code>; gate 60% now runs (2.1)</div></div>
<div class="tile"><div class="v">19.3 s</div><div class="l">QR-01 median</div><div class="s">10,000 loans on 4 threads, on open PR #23 (local); 45.4 s before DEF-033 (4.4)</div></div>
<div class="tile"><div class="v">50 / 50</div><div class="l">QR-06 runs passed</div><div class="s">tellers and end of day together, 34.5 s, on open PR #23 (local) (4.2)</div></div>
<div class="tile"><div class="v">2</div><div class="l">injected end-of-day faults</div><div class="s">plus 14 posting fault points from M2 (4.3)</div></div>
<div class="tile"><div class="v">186</div><div class="l">CI runs</div><div class="s">182 passed; 85 of the 86 since <code>m2-baseline</code> (5.2)</div></div>
<div class="tile"><div class="v">3</div><div class="l">merged refactorings</div><div class="s">PMD 122 → 117 (PR #22); <code>web</code> 19 → 8 (PR #25); complexity 8 → 1 (PR #30) (3)</div></div>
<div class="tile"><div class="v">3</div><div class="l">GoF patterns in final code</div><div class="s">Factory Method, Adapter, Decorator (6.3)</div></div>
</div>
</div>
<!-- TODO(M3 final): replace the coverage, mutation and CI tiles with the values measured on the final merged build; QR-01 and QR-06 tiles: PR #23 merged or not -->

**How this document maps to the M3 SE423 rubric.**

| Criterion | Weight | Section |
|---|---|---|
| Final system completeness and correctness | 20% | 1 |
| TDD suite and coverage | 15% | 2 |
| Refactoring and code-smell remediation | 15% | 3 |
| Concurrency correctness and robustness | 10% | 4 |
| CI/build pipeline | 10% | 5 |
| Architecture, SOLID and pattern integrity | 10% | 6 |
| Final documentation | 10% | 7 |
| Live demonstration and individual Q&A | 10% | 8 (plan; the demonstration follows submission) |

## 1. Final system completeness and correctness

### 1.1 Module status in the final build

| Module / package | Owner | M3 work and state | Where |
|---|---|---|---|
| `common` | shared | Unchanged since M2: `Money`, `LoanId`, `LockRegistry`, the `LoanDomainException` hierarchy | `develop` |
| `origination` | Muhammad Ibrahim | Eligibility and risk grade (BR-01 to BR-10, M2) and now loan creation (I-03): `LoanOriginationService` opens an approved loan with its schedule and disbursement (1.4). The new-loan page, on the C-1 route table, is PR #35, open <!-- TODO(M3 final): merged or not; hashes --> | PR #19; PR #35 open |
| `products` (Factory Method) | Hassan Khalid | Schedules for three products (M2). M3: rate-aware `generateSchedule` (C-3, DEF-025), paid-to-date (T-01, DEF-024), grace-period rebate (DEF-026), low-rate flat interest (DEF-027), `countFor` result check (DEF-029), golden schedules towards 30 (QR-02) <!-- TODO(M3 final): PR numbers, red/green hashes and state of each item for Hassan Khalid --> | <!-- TODO(M3 final): PR --> |
| `ledger` | Tughral Hussain | Posting pipeline and Decorator chain (M2). M3, merged: `LoanAccount.writeOff` and the balanced write-off pair (C-2, T-03; PR #26), the BR-22 rebate line on payoff (DEF-013; PR #27), guard-clause refactoring (SA-05; PR #30). Open: read-allocate-save in one transaction (DEF-011, DEF-022; PR #29) <!-- TODO(M3 final): merged or not --> | PRs #26, #27, #30; PR #29 open |
| `ledger.importing` (Adapter) | Muhammad Ibrahim | HBL and MCB adapters (M2); bank dispatch moved into the `StatementAdapters` table (PR #22, 3.2). Open: one audit line per imported file, the import half of FR-31 (PR #24) <!-- TODO(M3 final): merged or not --> | PR #22; PR #24 open |
| `delinquency` (concurrent) | Muhammad Ibrahim | Four-thread end-of-day engine (M2). M3: two injected failure scenarios (4.3), unpaid penalty owed first (BR-18, PR #20). Open: QR-01 and QR-06 evidence with write-ahead logging (PR #23); the engine posting the write-off (I-07, BR-32), PR #31, a draft held until paid-to-date exists (DEF-024) <!-- TODO(M3 final): merged or not; if PR #31 is not merged, record FR-25 as partial with this reason --> | PR #20; PRs #23, #31 open |
| `reporting` | Hassan Khalid | Customer statement (M2). M3: running balance on balanced postings (DEF-028), statement page, portfolio report with PAR30, provision coverage and collection efficiency as at a business date (FR-29, FR-30), CSV export if time allows (FR-32) <!-- TODO(M3 final): PR, hashes and state for each reporting item --> | <!-- TODO(M3 final): PR --> |
| `persistence` | Tughral Hussain; loan creation stores, schema v3 and journal mode by Muhammad Ibrahim | Schema version 3 (`loan.annual_rate_bp`, `DISBURSEMENT_PAYOUT`), `SqliteLoanBook`, `SqliteBorrowerHistory`, `DemoData` (PR #19); version 4, the write-off pair (PR #26); version 5, the rebate pair (PR #27). Open: write-ahead logging (DEF-033, PR #23) and the DEF-023 fix (PR #32) <!-- TODO(M3 final): merged or not --> | PRs #19, #26, #27; PRs #23, #32 open |
| `web` and composition root | Tughral Hussain; origination wiring, import audit and `seed-demo` by Muhammad Ibrahim | Teller and end-of-day pages (M2). M3: `TellerWebServer` split into a route table and one handler class per page (C-1; SA-06, SA-07, SA-18; PR #25): `RouteTable`, `PageHandler`, `WebRequest`, `WebResponse`, `HttpMethod`, `Html`, and the pages `TellerFormPage`, `RepaymentPage`, `EndOfDayFormPage`, `EndOfDayRunPage`. Open: request-size and amount bounds (DEF-014; PR #28) <!-- TODO(M3 final): merged or not; pages added by Hassan Khalid and PR #35 --> | PR #25; PR #28 open |

### 1.2 Minimum construction requirements

| Requirement (guidelines section 3.1) | Evidence in the final build | Section |
|---|---|---|
| At least 4 functional modules with real business logic | Five domain modules, each owning a decision: eligibility and loan creation, schedule generation, allocation and posting, delinquency and provisioning, statements and portfolio figures | 1.1 |
| OO design showing SOLID, with written justification | SOLID table against the M3 code; ArchUnit rules in every build | 6.2, 6.4 |
| At least 3 patterns, at least one creational and one structural or behavioural | Factory Method (creational), Adapter and Decorator (structural), all reached from `CompositionRoot.production` | 6.3 |
| A genuinely concurrent operation with a documented thread-safety strategy | Four-thread end of day while four teller threads post; per-account locks, `BEGIN IMMEDIATE`, one snapshot per loan and date | 4 |
| Defensive programming and structured exceptions across module boundaries | Validated value types and one `LoanDomainException` hierarchy (M2 section 3); new at M3: `InvalidLoanApplicationException` for an unknown product; open, a `PersistenceException` naming each double reversal (DEF-023, PR #32) | M2 section 3, 1.4 |
| A persistent data layer with a defined schema | SQLite schema version 5 in `SchemaMigrator`, upgraded in place from each earlier version (`SchemaVersion2Test` to `SchemaVersion5Test`) | 1.4 |
| Automated test suite built test-first, at least 60% of core logic | JaCoCo branch coverage 87.7% at `4f8c364` against a 60% gate that CI now runs; PIT mutation score 92% | 2 |
| Hosted Git repository with individually attributable history | Each member's work on their own branches and PRs under their own account; M3 work tracked in issues #17 and #18 and the M3 plan (PR #16). Non-merge commits on `develop` since `m2-baseline`, at `8454eb3` (`git log --no-merges m2-baseline..8454eb3`): Tughral Hussain 22, Muhammad Ibrahim 19, Hassan Khalid 0 <!-- TODO(M3 final): the same count at m3-baseline --> | 2.3; M2 section 7 |
| CI pipeline that builds and runs the tests on push | `.github/workflows/build.yml`: 186 runs, 182 passed (5.2) | 5 |

### 1.3 The end-to-end path

The system is used through `.\gradlew.bat run` (teller interface on `http://127.0.0.1:8080`, loopback only) and two command modes: `seed-demo` and `import <HBL|MCB> <file>`. MicroLend is never deployed.

| Step | Route through the code | Test through the production wiring |
|---|---|---|
| Reference data | `MicroLendApplication seed-demo` -> `DemoData.seedProducts`: one product of each kind (`FLAT-18`, `RB-24`, `BUL-20`; BR-11), idempotent | `DemoDataTest` |
| Loan creation | `LoanOriginationService.originate` -> `EligibilityEvaluator.standard` (BR-01 to BR-08) -> `RiskGrade` and capped amount (BR-09, BR-10) -> `LoanProduct.generateSchedule` -> `SqliteLoanBook.open` (one transaction) | `EndToEndTest`, `LoanOriginationServiceTest` |
| Schedule | Stored with the loan in the same transaction (`SqliteScheduleRepository.insertAll`); read back by `ScheduleInstalmentsDueSource` | `SqliteLoanBookTest` |
| Teller posting | `TellerWebServer` (`/repayments`) -> `AuditLoggingPoster` -> `TimingPoster` -> `LockingPoster` -> `CoreRepaymentPoster`, owing from `PenaltyOwingInstalmentsDueSource` over `ScheduleInstalmentsDueSource` | `EndToEndTest`, `CompositionRootTest` |
| End of day | `TellerWebServer` (`/end-of-day`) -> `EndOfDayEngine.run` -> four pool threads -> `SqliteDailyResultStore.record` | `EndToEndTest`, `ConcurrentTellerAndEndOfDayTest` |
| Statement | `StatementRenderer` over `LedgerReader` (FR-28); statement page by Hassan Khalid <!-- TODO(M3 final): statement page route and test, and whether DEF-028 is fixed --> | `StatementRendererTest` <!-- TODO(M3 final): end-to-end test extended to the statement once DEF-028 is fixed --> |
| Bank import | `MicroLendApplication import` -> `StatementAdapters.open` -> `StatementImportJob` -> `IdempotencyGuardPoster` chain; one `ImportAuditLine` per file with PR #24, open | `StatementImportWiringTest` |

`EndToEndTest` (red `12d5869`, green `158f898`) runs the life cycle on one SQLite file through `CompositionRoot.production`: an application for 100,000.00 over 12 months on `FLAT-18` is approved and opened for the graded, capped amount (BR-09, BR-10), the first instalment is paid at the teller, and end of day runs after the second instalment falls due. It asserts that the posting paid the first instalment's principal, that end of day recorded the loan with no failure, that the outstanding principal fell by exactly that amount, and that the loan's ledger lines balance, starting with the disbursement debit. It is the end-to-end test CAPA-010 asked for.

Not yet reachable from a page in the running application, so shown through tests at submission: loan creation, whose page is PR #35, open (the C-1 route table it needs is merged, PR #25) <!-- TODO(M3 final): confirm which steps have a page in the final build and remove this paragraph if all do -->.

**View 1 — Loan creation in `origination` and `persistence` (PR #19)**

```mermaid
classDiagram
    class LoanOriginationService {
      +originate(NewLoanRequest) OriginationOutcome
    }
    class OriginationOutcome {
      +isApproved() boolean
      +loan() Optional~OpenedLoan~
      +reason() Optional~RejectionReason~
    }
    class BorrowerHistoryLookup {
      <<interface>>
      +historyOf(String) BorrowerHistory
    }
    class LoanBook {
      <<interface>>
      +open(OpenedLoan) void
    }
    class ProductCatalogue {
      <<interface>>
    }
    LoanOriginationService --> ProductCatalogue
    LoanOriginationService --> BorrowerHistoryLookup
    LoanOriginationService --> LoanBook
    LoanOriginationService ..> EligibilityEvaluator : evaluates
    LoanOriginationService ..> LoanProduct : generates schedule
    LoanOriginationService ..> OriginationOutcome : returns
    OriginationOutcome --> OpenedLoan
    LoanBook <|.. SqliteLoanBook
    BorrowerHistoryLookup <|.. SqliteBorrowerHistory
```

### 1.4 Loan creation (I-03, contract C-4)

**What it does.** `LoanOriginationService.originate` looks the product up by code (an unknown code raises `InvalidLoanApplicationException`), reads the borrower's history through `BorrowerHistoryLookup`, and evaluates the application with the M2 rules. For the burden ratio (BR-04) it estimates the new loan's instalment from the product's own schedule at the base rate; outside the product band no instalment is estimated and the band rule rejects the application. A rejection returns the typed reason and writes nothing. An approval opens the loan for the capped amount (BR-10), at the product's base rate plus the grade's spread in basis points (BR-09).

**One transaction.** `SqliteLoanBook.open` writes, in one `BEGIN IMMEDIATE` transaction, the customer (kept as first recorded), the loan with its own rate, its instalments and the balanced disbursement pair: debit `PRINCIPAL_DISBURSEMENT`, credit `DISBURSEMENT_PAYOUT` (BR-23). Any failure rolls back all of it, so a loan never exists without its schedule or disbursement.

**History from the database.** `SqliteBorrowerHistory` reads in one query the customer's loan count, active loans (BR-03), any write-off (BR-05), worst days past due from the end-of-day snapshots and the regular instalment of each active loan (BR-04, BR-09).

**Schema version 3** (`SchemaMigrator`): `loan.annual_rate_bp` and the `DISBURSEMENT_PAYOUT` entry type, by the same copy-and-rename rebuild of `ledger_entry` as version 2, so no `UPDATE` or `DELETE` touches the ledger (QR-05). `SchemaVersion3Test` upgrades a version-2 file in place, keeping its rows, reversal links and reverse-once index, and shows the database refusing a negative rate; `SchemaVersion2Test` still upgrades a version-1 file, now to the current version. Versions 4 (the write-off pair, PR #26) and 5 (the rebate pair, PR #27) were added the same way, so `develop` is at version 5.

**Known gap.** The loan stores its graded rate, but the schedule is generated at the product's base rate until `products` offers `generateSchedule` at a given rate (contract C-3, DEF-025, owner Hassan Khalid). Until then the new-loan page of PR #35 prints the graded rate above a base-rate schedule <!-- TODO(M3 final): if C-3 merged, the hash of the commit switching LoanOriginationService to the loan's rate, and DEF-025 status -->.

### 1.5 Open items at submission

Anything not merged by the code freeze (Sat 5 Dec, 18:00) is reported here with its owner, as the M3 plan requires.

| Item | Owner | Requirement / defect | State |
|---|---|---|---|
| `TellerWebServer` split (C-1) | Tughral Hussain | SA-06, SA-07, SA-18; DEF-004, DEF-005, DEF-017 (web part) | Merged: PR #25 (`da51172`) |
| `LoanAccount.writeOff` and `WRITE_OFF` pair (C-2); engine posts write-offs (I-07) | Tughral Hussain; Muhammad Ibrahim | FR-25, BR-32, T-03 | C-2 merged: PR #26 (`17985e8`). I-07: PR #31, a draft held until paid-to-date exists (DEF-024) <!-- TODO(M3 final): merged or not --> |
| Rate-aware `generateSchedule` (C-3) | Hassan Khalid | FR-06, DEF-025 | <!-- TODO(M3 final) --> |
| Paid-to-date in the instalment source | Hassan Khalid | DEF-024, T-01, CAPA-010 | <!-- TODO(M3 final) --> |
| Read, allocate and save in one transaction; two-connection test | Tughral Hussain | DEF-011, DEF-022, DEF-037, CAPA-004 | PR #29, open <!-- TODO(M3 final): merged or not --> |
| Rebate ledger line on payoff | Tughral Hussain | DEF-013, T-04, CAPA-006 | Merged: PR #27 (`8454eb3`) |
| Request-body cap and amount bound | Tughral Hussain | DEF-014, DEF-034, DEF-035, CAPA-007 | PR #28, open <!-- TODO(M3 final): merged or not --> |
| Statement balance and page; portfolio page | Hassan Khalid | FR-28, FR-29, FR-30, DEF-028 | <!-- TODO(M3 final) --> |
| DEF-026, DEF-027, DEF-029 | Hassan Khalid | FR-11, FR-15, FR-08 | <!-- TODO(M3 final) --> |
| New-loan page | Muhammad Ibrahim | I-03 (page) | PR #35, open <!-- TODO(M3 final): merged or not --> |
| QR-01 and QR-06 at volume; write-ahead logging | Muhammad Ibrahim | QR-01, QR-06, DEF-033, CAPA-013 | PR #23, open <!-- TODO(M3 final): merged or not --> |
| One audit line per imported file | Muhammad Ibrahim | FR-31 | PR #24, open <!-- TODO(M3 final): merged or not --> |
| Double reversals named before the version-2 upgrade | Muhammad Ibrahim | DEF-023, CAPA-005 | PR #32, open <!-- TODO(M3 final): merged or not --> |
| Javadoc of `CompositionRoot.production` and the penalty source | Muhammad Ibrahim | - | PR #33, open <!-- TODO(M3 final): merged or not --> |
| BR-04 tests at each band edge, from PIT survivors | Muhammad Ibrahim | FR-03, BR-04 | PR #37, open <!-- TODO(M3 final): merged or not --> |
| Review fixes: BR-02 maturity with grace months, BR-08 change-log row, `Money.percentage` sign, digit bound in `Money.of` | Muhammad Ibrahim | DEF-040 to DEF-043 | PR #38, open <!-- TODO(M3 final): merged or not --> |

## 2. TDD suite and coverage

### 2.1 Tests and coverage (JaCoCo)

`.\gradlew.bat build jacocoTestReport`; tests run against real logic and, for storage, a real SQLite file.

| Measure | `4f8c364` (M2 code on `develop`) | Final build |
|---|---|---|
| Tests | 492, 0 failures, 0 skipped | <!-- TODO(M3 final): count, failures, skipped --> |
| Line coverage | 1680 / 1761 = 95.4% | <!-- TODO(M3 final) --> |
| Branch coverage | 563 / 642 = 87.7% | <!-- TODO(M3 final) --> |
| Method coverage | 390 / 394 = 99.0% | <!-- TODO(M3 final) --> |
| Coverage gate (branch >= 60%) | defined but never executed (DEF-031) | <!-- TODO(M3 final): passes; CI run ID --> |

Tests on each M3 branch, counted from the `PASSED` lines of its CI log (0 failures in each):

| Branch (PR) | Head | Tests | CI run |
|---|---|---|---|
| `feature/origination-loan-creation` (#19) | `e8dd2f7` | 513 | 46994104212 |
| `feature/delinquency-fault-injection` (#20) | `67c55b9` | 499 | 46994773451 |
| `feature/importing-refactor-sa16` (#22) | `bc91e52` | 494 | 46996050064 |
| `feature/delinquency-qr-evidence` (#23, open) | `02bbd39` | 492 (QR tests run separately, 4.2) | 47001653174 |
| `feature/importing-audit-line` (#24, open) | `467e160` | 496 | 47002107356 |
| `feature/persistence-def023` (#32, open) | `d2323e9` | 514 | 46996331443 |

<!-- TODO(M3 final): rows for the merged PRs #25, #26, #27 and #30 from their CI logs, and for the open PRs that merge -->


`coverageGate` now depends on the JaCoCo plugin's own `jacocoTestCoverageVerification`, which reads the test task's execution data. The task it replaced had no execution data and Gradle reported it `SKIPPED` on every build (DEF-031, found when a threshold of 0.99 still passed). With the fix, a threshold of 0.99 fails with "branches covered ratio is 0.87", and CI run 46995596607 shows `:jacocoTestCoverageVerification` and `:coverageGate` executed (`543de02`, PR #21; CAPA-012).

### 2.2 Test effectiveness beyond the percentage

**Mutation testing.** PIT, through the Gradle plugin `info.solidsoft.pitest` 1.15.0 (JUnit 5 plugin 1.2.1), runs on demand: `.\gradlew.bat pitest`, report in `build/reports/pitest/`. It mutates every production class. Three slow tests are left out, because PIT reruns the covering tests for every mutant: `ConcurrentTellerAndEndOfDayTest`, `EndOfDayFaultInjectionTest` and `ArchitectureTest`; open PR #23 adds `EndOfDayPerformanceTest` to the list. Their effect on the score was not measured.

| Build | Mutants | Killed | No coverage | Mutation score | Test strength |
|---|---|---|---|---|---|
| `develop` at `4f8c364` | 701 | 642 | 27 | 92% | 95% (642 of the 674 covered) |
| Final build | <!-- TODO(M3 final) --> | <!-- TODO(M3 final) --> | <!-- TODO(M3 final) --> | <!-- TODO(M3 final) --> | <!-- TODO(M3 final) --> |

<!-- TODO(M3 final): the classes holding the surviving and uncovered mutants on the final build, and whether any survivor marks a missing assertion -->

**Kinds of test that check behaviour rather than lines:**
- equivalence classes and boundary values from the black-box design (`qa/test-design/black-box.md`), each case traced to its BR and FR IDs;
- invariants after every posting and across the whole ledger: Σ debits = Σ credits (BR-23), including after concurrent postings and end of day;
- golden schedules derived by hand outside the code (QR-02) and a shared calculator contract run against all three calculators;
- fault injection: 14 failure points in posting (QR-03, M2) and two failures inside a concurrent end-of-day run (4.3);
- volume and repetition: 10,000 loans for QR-01 and 50 runs for QR-06, in the `qrEvidence` task of open PR #23 (4.2, 4.4);
- characterisation tests written before a refactoring (`0c0f6b8`, 3.2);
- architecture rules (`ArchitectureTest`, 6.2).

### 2.3 Red-green-refactor trail

Every M3 pull request is merged with a merge commit, never squashed or rebased, so the commits of a merged PR stay on `develop` as listed. Rows marked open are on their PR branch until it is merged <!-- TODO(M3 final): merged or not, per open row -->. Red commits contain only test code (and, for QR-01, its Gradle task); no green commit of Muhammad Ibrahim's changes a file under `src/test`.

| PR / branch | Item | Red | Green | Refactor / other |
|---|---|---|---|---|
| #19 | Loan creation, schema v3, loan book, borrower history (I-03, C-4) | `3fab554` | `1bca7b9` | |
| #19 | Production wiring, `seed-demo`, `EndToEndTest` (CAPA-010) | `12d5869` | `158f898` | |
| #20 | Two injected end-of-day failures | | | `4582227` (`test:`; the M2 engine and store needed no change) |
| #20 | Unpaid penalty owed on the oldest instalment (BR-18) | `080da1f` | `67c55b9` | |
| #21 | Coverage gate runs; PIT; PMD and TDD-trail check in CI | | | `543de02`, `224d913` (`build:`) |
| #22 | Statement-import dispatch | | | `0c0f6b8` (characterisation `test:`), `bc91e52` (`refactor:`) |
| #25 | Route table and one handler class per page (C-1) | `3cc4627` | `b22e912` | `560f18f` (`refactor:`) |
| #25 | A malformed `%` escape in a form body answers 400 (review) | `04af5d9` | `b73896b` | |
| #26 | `LoanAccount.writeOff` and the write-off pair, schema version 4 (C-2) | `67d5494` | `695cb2e` | |
| #27 | BR-22 rebate pair on payoff, schema version 5 (DEF-013) | `6d1330f` | `c7640e5` | |
| #30 | Guard-clause runs in `LoanAccount.restore` and `LedgerEntry.requireValid` (SA-05) | | | `0e51f2f` (`refactor:`) |
| #23, open | QR-01, end of day over 10,000 loans (DEF-033) | `c4b88d9` | `cddd42f` | `02bbd39` (`test:` QR-06, 50 runs) |
| #24, open | One audit line per imported file (FR-31) | `da6da71` | `467e160` | |
| #32, open | Double reversals named before the version-2 upgrade (DEF-023) | `fbdf780` | `d2323e9` | |
| <!-- TODO(M3 final): PR --> | Tughral Hussain's open items: request limits (DEF-014, PR #28), one transaction per posting (DEF-011, DEF-022, PR #29) | <!-- TODO(M3 final) --> | <!-- TODO(M3 final) --> | <!-- TODO(M3 final) --> |
| <!-- TODO(M3 final): PR --> | Hassan Khalid's M3 items (C-3, DEF-024 to DEF-030, statement and portfolio pages) | <!-- TODO(M3 final) --> | <!-- TODO(M3 final) --> | <!-- TODO(M3 final) --> |

Most red commits fail to compile because the type under test does not exist yet (for example `3cc4627`, before `RouteTable`). Two are behavioural: `c4b88d9` compiles and fails on time (median 45.4 s against 20 s) and with `SQLITE_BUSY` task failures, and `fbdf780` compiles and fails because the upgrade's error does not name the doubly reversed entry. `fix(green)` marks a green commit that fixes a logged defect (`cddd42f`, `d2323e9`, both on open PRs).

**Trail checking is now mechanical.** CAPA-008 left the "no test change in a green commit" check to the reviewer, and three green commits of PR #11 that changed tests passed review (DEF-032). Since `224d913` (PR #21), CI lists every `feat(green)` or `fix(green)` commit in a pull request that changes `src/test` as a warning. Over `develop`'s history it lists exactly the five known commits (`34a7bb7`, `b6a0c4f`, `b923906`, `37eb555`, `816f0ec`). History is not rewritten to hide them.

At `m2-baseline` the history held 38 `test(red)` commits, 37 green commits following a red, and the 5 green commits above that change `src/test` (`qa/tools/gqm_metrics.py`, metric M12 in `qa/gqm-data.md`). <!-- TODO(M3 final): the same three counts on the final build -->.

## 3. Refactoring and code-smell remediation

### 3.1 Method

Each refactoring starts from a smell recorded by PMD 7.7.0 or by review in `qa/static-analysis-report.md`, measures the code before and after, and changes no test assertion. Where the existing tests did not pin the behaviour being moved, a characterisation test was committed first. The whole suite passes before and after each `refactor:` commit, and the CI run of the branch is named. Each refactoring is done by the owner of the code (CAPA-003). The three below are merged into `develop`:

| # | Smell | Owner | Refactoring | PR, commit | Main measure |
|---|---|---|---|---|---|
| 1 | Literal-driven dispatch (SA-16) | Muhammad Ibrahim | Move Method; Replace Conditional with Lookup | #22, `bc91e52` | PMD 122 -> 117 findings |
| 2 | Large Class / Divergent Change in `TellerWebServer` (SA-06, SA-07, SA-18) | Tughral Hussain | Extract Class; Replace Conditional with Polymorphism | #25, `560f18f` | PMD on `web` 19 -> 8 findings |
| 3 | Long guard-clause runs (SA-05) | Tughral Hussain | Extract Method | #30, `0e51f2f` | JaCoCo complexity 8 -> 1 and 6 -> 2 |

### 3.2 Smell 1: literal-driven dispatch (SA-16, DEF-017)

**Smell.** Conditionals on string and number literals (PMD `AvoidLiteralsInIfCondition`): `CompositionRoot.importStatement` chose the adapter with `if ("HBL".equals(bank)) ... else if ("MCB".equals(bank))`, so every new bank meant editing the composition root; `HblStatementAdapter.isCredit` branched on `"CR"` and `"DR"`; `LoanApplication` tested `tenureMonths < 1`.

**Refactorings** (`bc91e52`, PR #22, merged `716f0c8`, after characterisation tests `0c0f6b8` pinned the unknown-bank and missing-bank refusals): Move Method and Replace Conditional with Lookup. The bank-to-adapter choice moves into `ledger.importing.StatementAdapters`, a table of constructor references; `isCredit` looks the code up in a `Map`; `LoanApplication` names `MINIMUM_TENURE_MONTHS`.

| Measure | Before (`4f8c364`) | After (`bc91e52`) |
|---|---|---|
| PMD findings, whole code base | 122 | 117 |
| SA-16 findings in these files | 5 | 0 (none added elsewhere) |
| `CompositionRoot.importStatement` | 10-line body, V(G) = 3 | one statement, V(G) = 1 |
| Supporting a third bank | edit `CompositionRoot` (V(G) + 1) | one adapter class and one table entry; no method's V(G) changes |
| Tests | 492 pass | 494 pass (the 2 new characterisation tests included), CI run 46996050064; `develop` after the merge, CI run 47067523898 |

### 3.3 Smell 2: Large Class and Divergent Change in `TellerWebServer` (SA-06, SA-07, SA-18; DEF-004, DEF-005, DEF-017)

**Smell.** `web.TellerWebServer` routed requests, parsed form bodies and rendered every page in one class, so each new page meant editing it: PMD reported `TooManyMethods`, `ExcessiveImports`, `AvoidFieldNameMatchingMethodName`, literal conditions on routes and HTTP methods (`AvoidLiteralsInIfCondition`) and the form field name `businessDate` repeated (`AvoidDuplicateLiterals`). Contract C-1 of the M3 plan asked for one-line page registration, because the new-loan, statement and portfolio pages were all due at M3.

**Refactorings** (Tughral Hussain; red `3cc4627`, green `b22e912`, `refactor:` `560f18f`; PR #25, merged `da51172`): Extract Class and Replace Conditional with Polymorphism. `RouteTable` maps a method and a path to a `PageHandler` (unknown path 404, known path with another method 405); each page is its own handler class (`TellerFormPage`, `RepaymentPage`, `EndOfDayFormPage`, `EndOfDayRunPage`), working on a `WebRequest` and returning a `WebResponse`; `Html` holds the shared rendering and escaping. `TellerWebServer` only reads the request, dispatches and writes the answer, and a new page is one class plus one `server.route(...)` line.

| Measure | Before (`3cc4627^`) | After (`560f18f`) |
|---|---|---|
| `TellerWebServer.java` | 273 lines; routing, parsing and all four pages | 132 lines; reading, dispatch and writing only |
| PMD findings in `web` | 19 | 8 (left: `LawOfDemeter` on the JDK `HttpExchange` API, `DoNotUseThreads` on the deliberate request pool, `UseConcurrentHashMap` on maps that are only replaced whole; false positives as in the M2 report) |
| SA-18 findings (`AvoidFieldNameMatchingMethodName`, `AvoidDuplicateLiterals`, `ExcessiveImports`) | 3 | 0 |
| PMD `AvoidLiteralsInIfCondition` findings on routes and methods | 4 | 0 |
| Adding a page | edit `TellerWebServer` | one handler class and one `route` line |
| Tests | `TellerWebServerTest` passing | `TellerWebServerTest` unchanged and passing; full build 530 tests, Checkstyle 0; CI run 47113564595 on the branch head `1436502`; `develop` after the merge, CI run 47113980440 |

Behaviour kept, with two differences in pages, not status codes, listed in the PR: a method other than GET or POST on `/end-of-day` now gets the 405 page instead of the form, and a non-GET request on `/` gets a "Method not allowed" page instead of the teller form with its 405. The review of PR #25 (Muhammad Ibrahim) found that a malformed `%` escape dropped the connection; it was fixed test-first (red `04af5d9`, green `b73896b`).

### 3.4 Smell 3: long guard-clause runs (SA-05, DEF-004)

**Smell.** `LoanAccount.restore` and `LedgerEntry.requireValid` each ran one `if`/`throw` per argument before their real check, so PMD's `CyclomaticComplexity` flagged both (13 and 11) and the one rule that matters in `restore`, that a closed loan has a closure date and an open one has none, was buried among null checks.

**Refactoring** (Tughral Hussain; `refactor:` `0e51f2f`; PR #30, merged `52a35ed`): Extract Method. The null checks go through one `requirePresent(value, message)` helper in each class, and the status and closure-date rule of `restore` becomes `requireClosureDateMatchesStatus`. Every exception type and message is unchanged, so the existing tests prove the behaviour; no test file was changed.

| Measure | Before | After (`0e51f2f`) |
|---|---|---|
| JaCoCo complexity, `LoanAccount.restore` | 8 | 1 |
| JaCoCo complexity, `LedgerEntry.requireValid` | 6 | 2 |
| New helpers (`requirePresent`, `requireClosureDateMatchesStatus`) | - | complexity 2 and 5 |
| PMD `CyclomaticComplexity` findings in the two classes | 2 (13 and 11) | 0 |
| Tests | 522 pass | 522 pass, no test changed; CI run 47113050777 on the branch head `52f6b3c`; `develop` after the merge, CI run 47113714495 |

The complexity moved into named helpers rather than disappearing (`requireClosureDateMatchesStatus` alone is 5); what improved is that each method now does one thing and the BR-26 rule of `restore` has a name. `qa/test-design/white-box.md` still shows the M2 complexity of both methods (8 and 6) <!-- TODO(M3 final): note there that the basis paths now run through the helpers, with the JaCoCo values after PR #30 -->.

### 3.5 Supporting evidence: version dispatch by literal in `SchemaMigrator.apply`

**Smell.** The sixth SA-16 finding: `apply` ran version 1 under `if (fromVersion < 1)` and then version 2 unconditionally, so each new schema version meant another literal test, and adding version 3 would have needed one more to skip version 2 for a database already at it.

**Change** (in green commit `1bca7b9`, PR #19, as schema version 3 needed it): a `VERSIONS` list holds each version's statements in order, and `apply` runs `VERSIONS.subList(fromVersion, CURRENT_VERSION)`. The conditional on a literal is gone, and version 3 was added as one list entry. Upgrades from versions 1 and 2 are tested (`SchemaVersion2Test`, `SchemaVersion3Test`), and PR #19's CI run 46994104212 passed with 513 tests. As this change rode with new behaviour rather than in its own `refactor:` commit, it is reported as supporting evidence, not as one of the three.

### 3.6 Smells still open

| Smell (PMD rule, finding) | Code | Owner | Before (M2 report) | After |
|---|---|---|---|---|
| Many-method value types (`TooManyMethods`, SA-06) | `LedgerEntry`, `RepaymentCommand` | Tughral Hussain | deferred (DEF-004) | deferred |
| Long guard-clause runs (`CyclomaticComplexity`, SA-31) | `LoanProduct` constructor, `LoanProduct.validate` | Hassan Khalid | PMD 12 (McCabe 9); PMD 10 (McCabe 7) | <!-- TODO(M3 final) --> |
| Literal lower bounds (SA-30) | `DueDateCalculator`, `Instalment`, `Rounding` | Hassan Khalid | 4 findings | <!-- TODO(M3 final) --> |

| PMD 7.7.0 | M2 (`4f8c364`) | After PR #22 | After PRs #25 and #30 | Final build |
|---|---|---|---|---|
| Findings, whole code base | 122 | 117 | <!-- TODO(M3 final): count from the develop CI PMD report --> | <!-- TODO(M3 final): count from the CI PMD report, and its triage in qa/static-analysis-report.md --> |

## 4. Concurrency correctness and robustness

### 4.1 The protections, as built

M1 section 3.6 planned three protections; the M2 document (section 4.3) explains each. M3 adds injected failures (merged) and, on open PR #23, measurements at volume and one change of journal mode <!-- TODO(M3 final): merged or not -->.

| Protection | Where | Race or failure it addresses |
|---|---|---|
| One `ReentrantLock` per account from a shared `LockRegistry`; the end-of-day task and `LockingPoster` (innermost in both posting chains) take the same lock, one lock at a time | `common.LockRegistry`, `ledger.LockingPoster`, `EndOfDayEngine` | Lost update between two tellers, or a teller and end of day, on one account (DEF-009) |
| Each account's write in one `BEGIN IMMEDIATE` transaction, `busy_timeout` 5 s | `SqliteDailyResultStore.record`, `SqliteLoanBook.open`, `SqliteLoanRepository.save`, each with its own `BEGIN IMMEDIATE` block | A write that fails on a lock upgrade; half-written results |
| `UNIQUE (loan_id, business_date)` on `delinquency_snapshot`, plus the existing-snapshot check inside the write transaction | schema, `SqliteDailyResultStore` | Double penalty accrual when end of day is re-run or runs twice (BR-33) |
| Write-ahead logging, `synchronous` left at `FULL` (DEF-033; open PR #23) | `SqliteDatabase.useWriteAheadLog` on PR #23 | Writers queuing past the busy timeout at 10,000 loans; readers blocking the writer |
| Fixed pool of 4 threads created per run and shut down in `finally`; each task's failure caught through its `Future` and reported per loan | `EndOfDayEngine` | One loan's failure stopping the run, or a thread outliving it |

**Deadlock.** A task or a posting holds only its own loan's lock and then, at most, SQLite's write lock, which commit or rollback always releases first; nothing moves money between accounts. No cycle of waits can form.

### 4.2 Concurrency tests

| Test | What it shows |
|---|---|
| `ConcurrentTellerAndEndOfDayTest.tellersAndEndOfDayTogether` (every build) | Four teller threads post 100 payments across five loans through `CompositionRoot.tellerPoster()` while end of day processes the same loans on one SQLite file: principal equals the sequential result, Σ debits = Σ credits, one snapshot and one penalty pair per loan. Without `LockingPoster` it failed 3 of 3 runs (M2) |
| `ConcurrentTellerAndEndOfDayTest.fiftyRuns` (QR-06, `qrEvidence`; open PR #23) | The same scenario 50 times, each on a fresh database: 50 of 50 passed in 34.5 s (`02bbd39`, local). In CI: <!-- TODO(M3 final): PR #23 merged or not; if merged, the qr-evidence job run ID and result --> |
| `EndOfDayPerformanceTest` (QR-01, `qrEvidence`; open PR #23) | 10,000 overdue loans, end of day on five consecutive dates, every loan recorded every run (4.4) |
| `EndOfDayFaultInjectionTest` | Two injected failures (4.3) |
| `EndOfDayEngineTest` | Four tasks inside the engine at once (latch of 4); every read and write under the loan's lock; idempotent per date; a failing task does not block the pool |
| `LockingPosterTest`, `LockRegistryTest`, `SqliteDailyResultStoreTest.concurrentRecordsForTheSameDate`, `SqlitePaymentReferencesTest` | Queueing on a held lock; one lock per account across eight threads; two connections recording one loan and date leave one snapshot; eight concurrent claims of one bank reference insert one row |

All are deterministic: latches and lock queues, never `Thread.sleep` to order threads.

### 4.3 Injected failure scenarios

`EndOfDayFaultInjectionTest` (`4582227`, PR #20) seeds six overdue loans on a real SQLite file and runs the production store and four-thread engine (`CompositionRoot.endOfDayEngine()`).

| Scenario | Injection | Handled gracefully: what the test asserts |
|---|---|---|
| 1. A write fails half-way through one loan's transaction | A trigger aborts the `PENALTY_INCOME` insert for `LN-3`, after its snapshot and `PENALTY_ACCRUAL` line were written in the same transaction | The report lists `LN-3` alone under failures; the other five are recorded; `LN-3` has no snapshot and no ledger line (rolled back); the ledger balances. With the trigger dropped, a re-run records `LN-3` only, counts the other five as already recorded, and leaves exactly 12 balanced lines |
| 2. The database is locked by another process past the busy timeout | A second connection holds `BEGIN IMMEDIATE` while end of day runs | All six loans are reported as failed and nothing is written; the run itself completes. A re-run records all six; a third run records none and counts six as already recorded (no double accrual) |

The posting side keeps the M2 fault-injection test: `PostingFaultInjectionTest` fails each ledger line and the loan save of three postings, 14 points on SQLite, and the ledger stays balanced at every point (QR-03). <!-- TODO(M3 final): confirm EndOfDayFaultInjectionTest 2/2 and PostingFaultInjectionTest 14/14 on the final build, which combines write-ahead logging (PR #23) with PR #20 -->

### 4.4 QR-01 at volume, and DEF-033

QR-01 asks for end of day over 10,000 loans within 20 s on four threads (median of 5 runs, no run over 25 s). Its first test (`c4b88d9`) failed, and was logged as DEF-033, the first defect found by a test rather than a review (CAPA-013). The test, the fix and the measurements below are on PR #23, which is open; the figures are local runs on its branch <!-- TODO(M3 final): merged or not -->.

| Measure (same Windows laptop, 8 processors) | Rollback journal, red `c4b88d9` | Write-ahead log, green `cddd42f` |
|---|---|---|
| Five runs | 46.3, 44.8, 45.4, 45.0, 45.4 s | 23.2, 19.2, 19.1, 19.3, 19.7 s |
| Median (target 20 s) | 45.4 s | 19.3 s |
| Slowest (limit 25 s) | 46.3 s | 23.2 s |
| Tasks failed with `SQLITE_BUSY` | 9 over the 5 runs | 0 |
| CI runner (`qr-evidence` job) | - | <!-- TODO(M3 final): five times, median and failures from the qr-evidence job log --> |

**Cause.** Each commit created, synced and deleted a rollback journal, and readers blocked the writer, so four tasks queued on the write lock and some waited past the 5 s busy timeout. The engine reported those loans and wrote nothing for them, as designed. Write-ahead logging appends each commit to one log, so the lock is held for far less time. The margin against 20 s is small, so the CI measurement is the second data point.

### 4.5 Stated limits

- The lock registry is per process. An `import` run as a separate process while the server runs is outside it and can lose a balance update (DEF-022, owner Tughral Hussain); imports run with the server stopped <!-- TODO(M3 final): DEF-022 status after the one-transaction change -->.
- End of day lists the active loans before it takes each loan's lock and does not read the status again inside it, so a loan paid off in that window still gets a snapshot and a penalty accrual; PR #31 guards only the write-off (DEF-049, deferred).
- On the new-loan page of open PR #35, served by four request threads, two concurrent applications from one customer can both pass the BR-03 active-loan check before either loan is written (DEF-048, deferred; fix: the check and the insert in one write transaction, after PR #29).
- Teller audit lines are held in memory by `CompositionRoot` (`CopyOnWriteArrayList`) and no page shows them, so they are lost on restart. The import audit line of open PR #24 is held the same way, and as the import process ends after one file, its line is not kept after that run. FR-31 is shown by tests (`AuditLoggingPosterTest`, `StatementImportWiringTest`), not in the running application <!-- TODO(M3 final): state whether the audit lines are persisted, printed or shown on a page in the final build -->.

## 5. CI/build pipeline

### 5.1 What runs

`.github/workflows/build.yml` runs on every push to `main`, `develop` and `feature/**` and on every pull request into `main` or `develop`; open PR #23 adds a run by hand (`workflow_dispatch`) and the `qr-evidence` job <!-- TODO(M3 final): merged or not -->. Runners are GitHub-hosted, free on a public repository; nothing is deployed.

| Job / step | Command | Gate or report |
|---|---|---|
| `build`: compile | `./gradlew compileJava compileTestJava` | Gate on errors; `-Xlint:all` warnings printed |
| `build`: tests | `./gradlew test` (with PR #23, the `qr-evidence` tag excluded) | Gate |
| `build`: Checkstyle | `./gradlew checkstyleMain checkstyleTest`, `maxWarnings = 0` | Gate; enforces C-01 (no `double` or `float`) |
| `build`: PMD | `./gradlew --init-script config/pmd-init.gradle pmdMain` | Report (CAPA-002), triaged in `qa/static-analysis-report.md` |
| `build`: TDD trail check (pull requests) | lists green commits that change `src/test` | Warning (CAPA-008) |
| `build`: coverage | `./gradlew jacocoTestReport`, then `./gradlew coverageGate` (branch coverage >= 60%) | Report, then gate (DEF-008, DEF-031) |
| `build`: artifacts | test, JaCoCo, Checkstyle and PMD reports kept 90 days | - |
| `qr-evidence`, on open PR #23 (after a push to `develop` or `main`, or by hand) | `./gradlew qrEvidence`: QR-01 and the 50-run QR-06 | Fails the job if either check fails; runs after a merge, so it reports rather than blocks; results kept 90 days |

The ruleset `main-protection` requires one approval from a non-author and merge commits only on `main` and `develop`, but it does not list the CI check as a required status check, so a red build would not block a merge by itself <!-- TODO(M3 final): record whether the required status check was added, or the team's decision to leave it out -->.

### 5.2 Evidence of runs

Every CI figure in this document comes from one collection: `gh run list --workflow build.yml`, taken on 3 Dec 2026 at 22:49 PKT, with the two runs still in progress left out. Runs are split at the `m2-baseline` commit (22 Nov 2026, 22:42 PKT).

| Window | Runs | Passed | Failed |
|---|---|---|---|
| 4 Oct to `m2-baseline` (M1, M2) | 100 | 97 | 3: two pushes to `develop` on 4 Oct 2026 (workflow bootstrap) and PR #6 on 10 Oct 2026 (DEF-007) |
| After `m2-baseline` (M3) | 86 (48 push, 37 pull request, 1 by hand) | 85 | 1: the first push of PR #35's branch (47085779800), where Gradle could not download `sqlite-jdbc`; the next push passed (47114321776) |
| **Total** | **186** | **182** | **4** |

M3 runs by branch (pull request state on 3 Dec 2026; "last run" is the latest run in the collection):

| Branch | PR, state | Runs | Passed | Last run |
|---|---|---|---|---|
| `docs/m3-plan` | #16, merged | 5 | 5 | 47004968886 |
| `feature/origination-loan-creation` | #19, merged | 4 | 4 | 47004738181 |
| `feature/delinquency-fault-injection` | #20, merged | 2 | 2 | 46994816520 |
| `feature/build-coverage-gate-pit` | #21, merged | 6 | 6 | 47004845191 |
| `feature/importing-refactor-sa16` | #22, merged | 2 | 2 | 46996093770 |
| `feature/web-handler-split` | #25, merged | 4 | 4 | 47113591422 |
| `feature/ledger-write-off` | #26, merged | 2 | 2 | 47070243508 |
| `feature/ledger-rebate-line` | #27, merged | 5 | 5 | 47116795508 |
| `feature/ledger-guard-refactor` | #30, merged | 4 | 4 | 47113061762 |
| `develop` (after the merges) | - | 9 | 9 | 47117230923 |
| `feature/delinquency-qr-evidence` | #23, open | 7 | 7 | 47080978885 |
| `feature/importing-audit-line` | #24, open | 4 | 4 | 47082456840 |
| `feature/web-input-limits` | #28, open | 5 | 5 | 47116800376 |
| `feature/ledger-posting-transaction` | #29, open | 5 | 5 | 47116809705 |
| `feature/delinquency-write-off` | #31, draft | 2 | 2 | 47084009686 |
| `feature/persistence-def023` | #32, open | 5 | 5 | 47130618632 |
| `feature/composition-javadoc` | #33, open | 2 | 2 | 47084800653 |
| `feature/persistence-transaction-template` | #34, closed unmerged | 5 | 5 | 47130817890 |
| `feature/origination-new-loan-page` | #35, open | 3 | 2 | 47114335289 |
| `feature/products-reporting-m3-hassan` | #36, open (into `main`) | 2 | 2 | 47119702618 |
| `feature/origination-mutation-tests` | #37, open | 2 | 2 | 47131888060 |
| `main` | - | 1 | 1 | 45050930070 |

The two runs left out were the first push and pull-request runs of `feature/origination-review-fixes` (PR #38), still in progress at the collection.

<!-- TODO(M3 final): re-collect on submission day (same command, same split); the first qr-evidence job run ID if PR #23 is merged; the main run for m3-baseline -->

The gate was shown to fail before it was trusted (CAPA-012): at a threshold of 0.99 the build fails with "branches covered ratio is 0.87"; at 0.60 it passes.

## 6. Architecture, SOLID and pattern integrity

### 6.1 Final architecture

Domain modules depend inward on `common`; `persistence` implements roles the domain declares; `web` and the root package sit outside. M3 adds `origination -> products` (loan creation generates the schedule) and two roles declared in `origination` that `persistence` implements; both appear in the M1 component view (section 3.3) and were not built until loan creation.

**View 2 — Module dependencies in the final build**

```mermaid
flowchart TB
    APP[MicroLendApplication: run, seed-demo, import]
    ROOT[CompositionRoot, ScheduleInstalmentsDueSource, PenaltyOwingInstalmentsDueSource]
    WEB[web: TellerWebServer, RouteTable, PageHandler, WebRequest, WebResponse, Html, four page classes, OperatorContext]
    ORG[origination: rules, risk grade, LoanOriginationService]
    PRD[products: LoanProduct, calculators, schedules]
    REP[reporting: StatementRenderer]
    DEL[delinquency: EndOfDayEngine, calculators]
    IMP[ledger.importing: StatementAdapters, adapters]
    LED[ledger: allocation, settlement, posting pipeline]
    PER[persistence: SqliteDatabase, SchemaMigrator, Sqlite* stores]
    COM[common: Money, LoanId, LockRegistry, LoanDomainException]
    APP --> ROOT
    APP --> WEB
    ROOT --> ORG
    ROOT --> DEL
    ROOT --> IMP
    ROOT --> LED
    ROOT --> PRD
    ROOT --> PER
    WEB --> LED
    WEB --> DEL
    ORG --> PRD
    DEL --> LED
    IMP --> LED
    REP --> LED
    ORG --> COM
    PRD --> COM
    REP --> COM
    DEL --> COM
    LED --> COM
    PER -.implements LedgerWriter, LedgerReader, LoanRepository, PaymentReferences.-> LED
    PER -.implements DailyResultStore.-> DEL
    PER -.implements ScheduleRepository, ProductCatalogue.-> PRD
    PER -.implements LoanBook, BorrowerHistoryLookup.-> ORG
    PER --> COM
```
<!-- TODO(M3 final): add the web edges of the new-loan page (PR #35, web -> origination) and of the statement and portfolio pages, if merged -->


### 6.2 Rules enforced in every build

`ArchitectureTest` (ArchUnit 1.3.0) runs in `build` and in CI with the five M2 rules: no cycles between module packages (C-03); `common`, `ledger`, `origination` and `delinquency` never depend on `persistence` or `web`; `common` depends on no module; `ledger` never depends on `origination` or `delinquency`; `origination` never depends on `ledger` or `delinquency`. Since PR #19 `origination` also depends on `products`, an edge the M1 component view allows; the last rule only ever forbade `ledger` and `delinquency`, so its method was renamed from `originationDependsOnlyOnTheKernel` to `originationDependsOnNeitherLedgerNorDelinquency` (`c3c022d`, no assertion changed).

### 6.3 The three patterns in the final code

| Pattern (kind) | Owner | Participants in the final code | Change since M2 |
|---|---|---|---|
| Factory Method (creational) | Hassan Khalid | Creator `LoanProduct` (`final generateSchedule`, `protected abstract createInterestCalculator()`); ConcreteCreators `FlatRateProduct`, `ReducingBalanceProduct`, `BulletProduct`; Products `InterestCalculator` and three calculators | Now called by `LoanOriginationService` for every new loan and for the BR-04 instalment estimate. C-3 adds the loan's own rate to `generateSchedule` <!-- TODO(M3 final): final generateSchedule signature and C-3 hashes; confirm no type switch was added --> |
| Adapter (structural, object adapter) | Muhammad Ibrahim | Target `RepaymentSource`; Adapters `HblStatementAdapter`, `McbStatementAdapter`, each holding a Commons CSV `CSVParser`; Client `StatementImportJob` | Adapter selection moved from `CompositionRoot` into the `StatementAdapters` table (3.2). Open PR #24 adds one `ImportAuditLine` per file (FR-31). The adapters themselves are unchanged |
| Decorator (structural) | Tughral Hussain (`LockingPoster`: Muhammad Ibrahim) | Component `RepaymentPoster`; ConcreteComponent `CoreRepaymentPoster`; abstract `RepaymentPosterDecorator`; ConcreteDecorators `TimingPoster`, `AuditLoggingPoster`, `IdempotencyGuardPoster`, `LockingPoster`. Teller chain: Audit -> Timing -> Locking -> Core. Import chain: Idempotency -> Timing -> Locking -> Core, guard outermost | Unchanged by the merged M3 PRs; the rebate line (PR #27) changed `CoreRepaymentPoster.linesFor`, not the chain. Open PR #29 adds a `TransactionalPoster` decorator so each posting runs in one transaction (DEF-011, DEF-022) <!-- TODO(M3 final): merged or not; the final chains --> |

The class views of M2 section 2 still describe the Factory Method and Decorator code; the Adapter after its refactoring is View 3.

**The idea reused.** The penalty owed by a loan reaches posting through a second, smaller Decorator: `PenaltyOwingInstalmentsDueSource` implements `ledger.InstalmentsDueSource`, wraps `ScheduleInstalmentsDueSource` and adds the loan's unpaid penalty (accrued less repaid, each net of reversals, BR-24) to the oldest instalment, so the BR-18 waterfall clears penalty first (red `080da1f`, green `67c55b9`). The schedule source, owned by Hassan Khalid, was not edited. It is not counted as one of the three patterns.

**View 3 — Adapter after the SA-16 refactoring (`ledger.importing`)**

```mermaid
classDiagram
    class RepaymentSource {
      <<interface>>
      +nextBatch() List~RepaymentCommand~
    }
    class StatementAdapters {
      -BY_BANK : Map
      +open(String, Reader, String) RepaymentSource
    }
    class HblStatementAdapter {
      -parser : CSVParser
    }
    class McbStatementAdapter {
      -parser : CSVParser
    }
    class CSVParser {
      <<third-party, final>>
    }
    class StatementImportJob {
      +run() ImportReport
    }
    class CompositionRoot {
      +importStatement(String, Reader, String) ImportReport
    }
    RepaymentSource <|.. HblStatementAdapter
    RepaymentSource <|.. McbStatementAdapter
    HblStatementAdapter o-- CSVParser : adaptee
    McbStatementAdapter o-- CSVParser : adaptee
    StatementAdapters ..> RepaymentSource : opens
    StatementImportJob --> RepaymentSource
    StatementImportJob --> RepaymentPoster
    CompositionRoot ..> StatementAdapters
    CompositionRoot ..> StatementImportJob
```
<!-- TODO(M3 final): if PR #24 is merged, add CompositionRoot.importAudit() and the ImportAuditLine it keeps, one per file -->

### 6.4 SOLID in the M3 code

| Principle | Evidence added at M3 | Why it matters |
|---|---|---|
| **SRP** | `LoanOriginationService` only orchestrates: the rules decide, the product schedules, `LoanBook` records. `StatementAdapters` only maps a bank code to an adapter. `RouteTable` only maps a method and a path to a page, and each page class serves one route (3.3). `PenaltyOwingInstalmentsDueSource` only adds unpaid penalty | A change to the routing, one page, the bank list or the penalty source touches one class |
| **OCP** | A new bank is one adapter and one `StatementAdapters` entry; `CompositionRoot` no longer changes (3.2). A new page is one `PageHandler` class and one `route` line; `TellerWebServer` no longer changes (3.3). Penalty was added to what is owed by wrapping the schedule source, not editing it. A schema version is one entry in `VERSIONS` (3.4) | The three M3 extensions edited no existing behaviour, and their tests passed unchanged |
| **LSP** | `PenaltyOwingInstalmentsDueSource` honours `InstalmentsDueSource`: the same instalments in the same order, an empty list passed through, only the oldest instalment's penalty raised. Both adapters behave alike behind `StatementAdapters.open` | Posting and end of day use the decorated source with no change; `PenaltyOwingInstalmentsDueSourceTest` covers the empty and zero-penalty cases |
| **ISP** | `origination` declares two one-method roles, `LoanBook.open` and `BorrowerHistoryLookup.historyOf`, rather than a loan data-access object | `LoanOriginationServiceTest` runs on small in-memory doubles, with no database |
| **DIP** | `origination` owns `LoanBook` and `BorrowerHistoryLookup`; `persistence` implements them (`SqliteLoanBook`, `SqliteBorrowerHistory`); only `CompositionRoot` builds the graph, including the loan-id supplier | `ArchitectureTest.domainDoesNotDependOnInfrastructure` covers `origination` |

### 6.5 Deviations from the M1 and M2 design

| Deviation | Earlier design | Built | Technical justification |
|---|---|---|---|
| Where loan creation lives | M1 section 3.3 allows `origination -> products`; the M2 document (section 1.1) described `origination` as depending only on the kernel, true while it held only the rules | `LoanOriginationService` in `origination`, depending on `products` (`ProductCatalogue`, `LoanProduct`, `Schedule`) | The burden ratio (BR-04) needs the new loan's instalment, and opening the loan needs its schedule (M1 section 3.4). No `products -> origination` dependency exists, so no cycle forms (C-03 holds) |
| The loan's rate | Schedule at the product rate (M2, DEF-025) | `loan.annual_rate_bp` stores base rate plus spread (schema version 3, PR #19); the schedule follows once C-3 lands | The rate is fixed for the loan's life (BR-17), so it belongs with the loan, not only the product |
| Disbursement credit leg | `PRINCIPAL_DISBURSEMENT` only | New `EntryType.DISBURSEMENT_PAYOUT`, credit | Without a credit leg a disbursement cannot balance (BR-23); the same reasoning as `PENALTY_INCOME` at M2 |
| Penalty owed to posting | M2: a `PenaltyLookup` per instalment given to `ScheduleInstalmentsDueSource`; M3 plan item `PenaltyLookup` | Decorator `PenaltyOwingInstalmentsDueSource` puts the loan's unpaid penalty on the oldest instalment | Penalty is accrued per loan (one `PENALTY_ACCRUAL`/`PENALTY_INCOME` pair per loan and date), so no per-instalment figure exists to look up; wrapping the source avoided editing another member's class. `PenaltyLookup.NONE` remains the default in `ScheduleInstalmentsDueSource` |
| SQLite journal mode | M1 section 3.6: `BEGIN IMMEDIATE` and a busy timeout (default rollback journal) | Write-ahead logging, `synchronous` `FULL`, on open PR #23 <!-- TODO(M3 final): merged or not --> | Measured: QR-01 median 45.4 s with 9 failed tasks before, 19.3 s with none after (4.4); a committed write still survives power loss |
| Import audit line | RTM FR-31 design element "import job (per file)" | On open PR #24, `CompositionRoot.importStatement` writes one `ImportAuditLine` per file, completed or refused <!-- TODO(M3 final): merged or not --> | A file refused before the job exists (an unknown bank, a missing column) must still leave a line; only the root sees both outcomes |
| Bank dispatch | M2: a shared adapter base class "when a third bank is added" | `StatementAdapters` lookup table now; the about 20 repeated lines inside the two adapters stay | The table removed the literal conditionals PMD reported; the base class still waits for a third bank, as M2 reasoned |
| Double reversal on upgrade (DEF-023) | Migration fails with a generic error | On open PR #32, the version-2 step names each entry reversed more than once and changes nothing (red `fbdf780`, green `d2323e9`) <!-- TODO(M3 final): merged or not --> | Removing a ledger reversal automatically would break BR-24; a person decides |
| Web request handling | `TellerWebServer` routes, parses and renders | Route table and one `PageHandler` class per page (C-1, PR #25, 3.3) | Tughral Hussain chose a route table over a web framework (no new dependency), copy-on-write maps instead of locks, and the table's duplicate check to protect the built-in pages <!-- TODO(M3 final): Tughral Hussain to confirm the wording --> |
| Write-off | Write-off listed, not posted (T-03) | `LoanAccount.writeOff` and the balanced `WRITE_OFF` debit / `PRINCIPAL_WRITTEN_OFF` credit pair, schema version 4 (C-2, PR #26); the engine's posting (I-07) is PR #31, a draft held until paid-to-date exists (DEF-024) | Tughral Hussain followed the event-debit / counterpart-credit pattern of disbursement and penalty accrual; the written-off account keeps its outstanding principal as the amount written off. PR #31 waits because, without paid-to-date, a loan paid on time would reach 180 days past due and be written off <!-- TODO(M3 final): merged or not --> |

## 7. Final documentation

### 7.1 Setup and run

Needs JDK 21 (the Gradle toolchain is pinned and no resolver is configured) and nothing else; the wrapper fetches Gradle and the dependencies on first use. Commands for Windows; on Linux or macOS use `./gradlew`.

| Purpose | Command | Output |
|---|---|---|
| Build: compile, tests, Checkstyle, JaCoCo report | `.\gradlew.bat build` | `build/reports/tests/test/`, `build/reports/jacoco/test/html/`, `build/reports/checkstyle/` |
| Coverage gate (branch >= 60%) | `.\gradlew.bat coverageGate` | fails the build below 60% |
| Mutation testing | `.\gradlew.bat pitest` | `build/reports/pitest/index.html`, `mutations.xml` |
| QR-01 and QR-06 evidence (takes minutes; the task comes with open PR #23) | `.\gradlew.bat qrEvidence` | timings in the test output; `build/reports/tests/qrEvidence/` <!-- TODO(M3 final): drop this row if PR #23 is not merged --> |
| PMD report | `.\gradlew.bat --init-script config/pmd-init.gradle pmdMain` | `build/reports/pmd/` |
| One test class | `.\gradlew.bat test --tests "pk.edu.giki.microlend.EndToEndTest"` | |
| Demonstration products | `.\gradlew.bat run --args="seed-demo"` | "Demonstration products added: 3" on a new database, 0 if present |
| Teller interface | `.\gradlew.bat run` | `http://127.0.0.1:8080` (loopback only) |
| Bank statement import (server stopped, DEF-022) | `.\gradlew.bat run --args="import HBL statement.csv"` | posted count and refused duplicates |
| Submission PDFs | `cd docs`, `npm install`, `npm run build` | `docs/*.pdf` (needs `pandoc` on the path) |

The database is the file `microlend.db` in the working directory, created and migrated to schema version 5 on first start; deleting it starts from an empty system.

### 7.2 Where the documentation lives

| Topic | Where |
|---|---|
| Overview, build and run, branching, commit convention, team | `README.md` (brought to M3 in `dee32b5`: every command, the CI steps, all `qa/` records, modules and M3 leads per member) |
| Pattern rationale: problem, participants, rejected alternatives | M1 section 5 (plan); M2 section 2 (as built, with class views); section 6.3 here (final changes) |
| Concurrency design and its tests | M1 section 3.6; M2 section 4; section 4 here |
| Business rules BR-01 to BR-43 (frozen) | `docs/business-rules.md` |
| Requirements traceability | `qa/rtm.md` <!-- TODO(M3 final): RTM version number for M3 --> |
| Defects and CAPA (DEF-001 to DEF-049, CAPA-001 to CAPA-013) | `qa/defect-log.md` |
| Static analysis triage | `qa/static-analysis-report.md` |
| Team decisions D-01 to D-06 and open items T-01 to T-05 | `docs/planning/team-decisions.md` |
| M3 plan, owners and interface contracts C-1 to C-4 | `docs/planning/m3-plan.md` |
| Quality evidence for this build | `docs/M3-SE431-Final-SQA.md` |

Production classes name, in their Javadoc, the business rule, requirement or design section they implement where one applies; the RTM's backward check counts them and traces the rest as supporting types.

## 8. Demonstration plan

The demonstration runs from the submitted build: `git checkout m3-baseline`, a fresh `microlend.db`, and `.\gradlew.bat build` passing first. Each member presents and defends their own modules, pattern and refactoring.

| # | Step | How | What it shows | Presenter |
|---|---|---|---|---|
| 1 | Build and gates | `.\gradlew.bat build coverageGate`; open the JaCoCo report | Tests, Checkstyle at 0 warnings, coverage above the 60% gate | Muhammad Ibrahim |
| 2 | Reference data | `.\gradlew.bat run --args="seed-demo"` | Three products, one per kind (BR-11) | Hassan Khalid |
| 3 | Loan creation and schedule | The new-loan page of PR #35 (open); without it, `EndToEndTest` and `LoanOriginationServiceTest` <!-- TODO(M3 final): PR #35 merged or not; its route --> | An approval with grade, capped amount and rate (BR-09, BR-10); a rejection with its reason (BR-08); the schedule (Factory Method) | Muhammad Ibrahim, Hassan Khalid |
| 4 | Teller posting | `http://127.0.0.1:8080`, pay the first instalment | Allocation penalty -> fees -> interest -> principal (BR-18); a refused posting (zero amount) answered with its reason, not a stack trace; the Decorator chain in `CompositionRoot` | Tughral Hussain |
| 5 | End of day | End-of-day page for a date after the second due date | Days past due, classification, penalty pair, re-run records nothing (BR-33) | Muhammad Ibrahim |
| 6 | Statement and portfolio | <!-- TODO(M3 final): statement and portfolio page routes --> | Running balance (BR-35); PAR30, provision coverage, collection efficiency (BR-36 to BR-38) | Hassan Khalid |
| 7 | Bank import | Stop the server; `run --args="import HBL <file>"` twice | Adapter; the second import refuses every row as a duplicate (BR-25); with PR #24 (open), the audit line per file in `StatementImportWiringTest` (4.5) | Muhammad Ibrahim |
| 8 | Concurrency and faults | `.\gradlew.bat test --tests "pk.edu.giki.microlend.EndOfDayFaultInjectionTest"`; with PR #23 (open), the `qr-evidence` CI artifact | Two injected failures handled; QR-01 and QR-06 results | Muhammad Ibrahim |
| 9 | Repository evidence | A pull request's commits and its CI run | Red, green and refactor commits; CI warnings for the TDD trail | Each member, own PR |

<!-- TODO(M3 final): a demo statement file whose Loan Ref matches the loan created in step 3; the test-resource statements name LN-1 etc. -->
<!-- TODO(M3 final): a second teller payment against the same instalment should wait until DEF-024 (paid-to-date) is fixed; adjust step 4 if it is still open -->
