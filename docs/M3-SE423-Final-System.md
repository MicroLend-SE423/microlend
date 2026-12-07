# Milestone 3 - SE423 Software Construction and Development

**Document lead (M3):** Muhammad Ibrahim (decision D-06; `docs/planning/m3-plan.md`). Each member defends their own modules, pattern and refactoring.
**Companion documents:** `docs/M1-SE423-Proposal-OOD-Pattern-Plan.md` (the design), `docs/M2-SE423-Architecture-Implementation.md` (the M2 build, whose structure this document follows), `docs/M3-SE431-Final-SQA.md` (final SQAP, test execution, GQM, risk register, audit).
**Build described:** `develop` at `4cbd7ef` (6 Dec 2026, 22:08 PKT, the merge of PR #48), the final code, with PRs #16, #19 to #33, #35, #37 to #39, #41, #42, #47 and #48 merged. After it only documents merged (PR #51, `aaf5463`, and the final documents pull request). PR #41 carries Hassan Khalid's own commits for C-3 and DEF-024 to DEF-027 from his PR #36. PR #31 (I-07, the end-of-day write-off) was approved by Tughral Hussain at 08:09 PKT on 6 Dec, before the merge deadline, and merged at 16:15 PKT, after it (`30dadcd`). PR #42 changes only Javadoc. PRs #47 and #48 close two race windows found by review, DEF-049 and DEF-048 (4.1). Not merged: PR #36, which holds the DEF-028 statement fix and the portfolio report (FR-29, FR-30, FR-32) and targets `main`; on 7 Dec the team decided not to merge it for M3 (1.5). PRs #34 and #40 were closed unmerged. Work that is not merged is labelled with its PR number wherever it is described. The code freeze (Sat 5 Dec, 18:00) stood; the merge deadline was moved from Sat 23:59 to Sun 6 Dec, 12:00 (team lead's decision, recorded in `docs/planning/m3-plan.md`). A second change (Sun 6 Dec, 21:30 PKT, same file) moved the submission to Mon 7 Dec, 23:59 PKT and let only PR #36 and reviewed red-green fixes of logged defects merge after it (1.5); PRs #47 and #48 merged under it. Every number comes from tool output, a CI run or Git history and is quoted with the commit or run it was taken from; none is estimated. Final-build figures come from CI run 47803731177 on `aaf5463`, which holds the code of `4cbd7ef`, and from a local build of the same code (2.1); figures from `develop` at `30dadcd` (6 Dec, before PRs #47 and #48), at `c366a67` (4 Dec, before the 5 Dec merges) or at `4f8c364` (the M2 code) are given beside them for comparison.
**Repository:** `github.com/MicroLend-SE423/microlend`, baseline tag `m3-baseline`, the merge commit of PR #46, the final `develop` -> `main` pull request, merged on 7 Dec 2026 (`git rev-list -n 1 m3-baseline`). The submission is due Mon 7 Dec 2026, 23:59 PKT.

<div class="glance">
<div class="glance-title">M3 build at a glance</div>
<div class="tiles">
<div class="tile"><div class="v">92%</div><div class="l">mutation score (PIT)</div><div class="s">806 of 876 mutants killed, test strength 95%, at <code>4cbd7ef</code> (2.2)</div></div>
<div class="tile"><div class="v">95.7%</div><div class="l">line coverage</div><div class="s">87.7% branch at <code>4cbd7ef</code>; the 60% gate runs in CI (2.1)</div></div>
<div class="tile"><div class="v">11.1 s</div><div class="l">QR-01 median</div><div class="s">10,000 loans on 4 threads, final CI run on the code of <code>4cbd7ef</code>; 28.9 s before the ledger index (4.4)</div></div>
<div class="tile"><div class="v">50 / 50</div><div class="l">QR-06 runs passed</div><div class="s">tellers and end of day together, in every <code>qr-evidence</code> CI run on <code>develop</code> (4.2)</div></div>
<div class="tile"><div class="v">2</div><div class="l">injected end-of-day faults</div><div class="s">plus 14 posting fault points from M2, now also run inside the posting transaction (4.3)</div></div>
<div class="tile"><div class="v">261</div><div class="l">CI runs</div><div class="s">249 passed; 152 of the 161 since <code>m2-baseline</code> (5.2)</div></div>
<div class="tile"><div class="v">3</div><div class="l">merged refactorings</div><div class="s">PMD 122 → 117 (PR #22); <code>web</code> 19 → 8 (PR #25); complexity 8 → 1 (PR #30) (3)</div></div>
<div class="tile"><div class="v">3</div><div class="l">GoF patterns in final code</div><div class="s">Factory Method, Adapter, Decorator (6.3)</div></div>
</div>
</div>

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
| `common` | shared | `Money`, `LoanId`, `LockRegistry`, the `LoanDomainException` hierarchy (M2). M3: `Money.percentage` refuses a negative percent and `Money.of` an amount of more than 16 whole digits, which also bounds an MCB amount in exponent form (DEF-042, DEF-043; PR #38) | PR #38 |
| `origination` | Muhammad Ibrahim | Eligibility and risk grade (BR-01 to BR-10, M2) and now loan creation (I-03): `LoanOriginationService` opens an approved loan with its schedule, at the loan's graded rate, and its disbursement (1.4). BR-02 maturity counts the grace months (DEF-040; PR #38). The new-loan pages, on the C-1 route table: `NewLoanFormPage` (`GET /loans/new`) and `OpenLoanPage` (`POST /loans`). An application's history read and its opening run as one unit through `LoanBook.atomically`, so two applications at once from one customer cannot both pass BR-03 (DEF-048; PR #48, 4.1) | PRs #19, #35, #38, #48 |
| `products` (Factory Method) | Hassan Khalid | Schedules for three products (M2). M3, merged through PR #41 (Hassan Khalid's commits from PR #36): five-argument `LoanProduct.generateSchedule(..., loanRateBp)`, and origination passes the graded rate (C-3, DEF-025); flat-rate rounding at very low rates (DEF-027); `Schedule.disbursedOn()`, so the first rebate period starts at disbursement (DEF-026); and paid-to-date in the root-package `ScheduleInstalmentsDueSource` (T-01, DEF-024; 1.5). Not done: the `countFor` result check (DEF-029) and the `products` guard and literal smells (DEF-030), both deferred; no golden schedule added (3 of 30 for QR-02) | PR #41 |
| `ledger` | Tughral Hussain | Posting pipeline and Decorator chain (M2). M3: `LoanAccount.writeOff` and the balanced write-off pair (C-2, T-03; PR #26), the BR-22 rebate line on payoff (DEF-013; PR #27), guard-clause refactoring (SA-05; PR #30), and each posting in one `BEGIN IMMEDIATE` transaction: the decorator `TransactionalPoster` over the role `PostingTransaction`, which `persistence` implements (DEF-011, DEF-022, DEF-037; PR #29) | PRs #26, #27, #29, #30 |
| `ledger.importing` (Adapter) | Muhammad Ibrahim | HBL and MCB adapters (M2); bank dispatch moved into the `StatementAdapters` table (PR #22, 3.2); one `ImportAuditLine` per imported file, the import half of FR-31 (PR #24) | PRs #22, #24 |
| `delinquency` (concurrent) | Muhammad Ibrahim | Four-thread end-of-day engine (M2). M3: two injected failure scenarios (4.3), unpaid penalty owed first (BR-18, PR #20), QR-01 and QR-06 evidence in CI with write-ahead logging (PR #23), and the engine posting the write-off (I-07, BR-32; PR #31): a loan more than 180 days past due is closed on the business date and its principal moved to the write-off account, in the transaction that records its snapshot. A loan closed after the run listed it is left alone (DEF-049; PR #47, 4.1). FR-25 stays partial: days past due still count an instalment paid in advance, so a borrower far enough ahead can pass 180 days and be written off (DEF-053, owner Hassan Khalid) | PRs #20, #23, #31, #47 |
| `reporting` | Hassan Khalid | Customer statement (M2), unchanged on `develop`: no page shows it, and on balanced postings its running balance is always nil (DEF-028). The DEF-028 fix, the statement page, the portfolio report with PAR30, provision coverage and collection efficiency as at a business date (FR-29, FR-30) and CSV export (FR-32) are on PR #36, which targets `main` and was not merged for M3 (1.5). The review of PR #36 found DEF-052 and DEF-054 in that code; their fixes are on PR #36 too | PR #12 (M2); PR #36 not merged |
| `persistence` | Tughral Hussain; loan creation stores, schema versions 3 and 6, journal mode and the end-of-day write-off by Muhammad Ibrahim | Schema version 3 (`loan.annual_rate_bp`, `DISBURSEMENT_PAYOUT`), `SqliteLoanBook`, `SqliteBorrowerHistory`, `DemoData` (PR #19); version 4, the write-off pair (PR #26); version 5, the rebate pair (PR #27); version 6, the index `ledger_entry_loan` (DEF-051; PR #39); write-ahead logging (DEF-033; PR #23); each double reversal named before the version-2 upgrade (DEF-023; PR #32); `SqlitePostingTransaction` (PR #29); the write-off saved with the end-of-day snapshot in `SqliteDailyResultStore` (PR #31); the loan's status read again in that transaction (DEF-049; PR #47); `SqliteLoanBook.atomically`, one write transaction per application (DEF-048; PR #48) | PRs #19, #23, #26, #27, #29, #31, #32, #39, #47, #48 |
| `web` and composition root | Tughral Hussain; origination wiring, new-loan pages, import audit and `seed-demo` by Muhammad Ibrahim | Teller and end-of-day pages (M2). M3: `TellerWebServer` split into a route table and one handler class per page (C-1; SA-06, SA-07, SA-18; PR #25): `RouteTable`, `PageHandler`, `WebRequest`, `WebResponse`, `HttpMethod`, `Html`, and the pages `TellerFormPage`, `RepaymentPage`, `EndOfDayFormPage`, `EndOfDayRunPage`; request-body cap and amount bound (DEF-014, DEF-034, DEF-035; PR #28); the new-loan pages, registered by two `route` lines in `MicroLendApplication` (PR #35) | PRs #25, #28, #35 |

### 1.2 Minimum construction requirements

| Requirement (guidelines section 3.1) | Evidence in the final build | Section |
|---|---|---|
| At least 4 functional modules with real business logic | Five domain modules, each owning a decision: eligibility and loan creation, schedule generation, allocation and posting, delinquency and provisioning, and customer statements (the portfolio figures are on PR #36, not merged) | 1.1 |
| OO design showing SOLID, with written justification | SOLID table against the M3 code; ArchUnit rules in every build | 6.2, 6.4 |
| At least 3 patterns, at least one creational and one structural or behavioural | Factory Method (creational), Adapter and Decorator (structural), all reached from `CompositionRoot.production` | 6.3 |
| A genuinely concurrent operation with a documented thread-safety strategy | Four-thread end of day while four teller threads post; per-account locks, `BEGIN IMMEDIATE`, one snapshot per loan and date | 4 |
| Defensive programming and structured exceptions across module boundaries | Validated value types and one `LoanDomainException` hierarchy (M2 section 3); new at M3: `InvalidLoanApplicationException` for an unknown product; a `PersistenceException` naming each double reversal (DEF-023, PR #32); `Money` refusing a negative percentage and an oversize amount (DEF-042, DEF-043, PR #38); a request-body cap and an amount bound at the web boundary (DEF-014, PR #28) | M2 section 3, 1.4 |
| A persistent data layer with a defined schema | SQLite schema version 6 in `SchemaMigrator`, upgraded in place from each earlier version (`SchemaVersion2Test` to `SchemaVersion6Test`) | 1.4 |
| Automated test suite built test-first, at least 60% of core logic | 612 tests on `develop` at `4cbd7ef`; JaCoCo branch coverage 87.7% at `4cbd7ef` against a 60% gate that CI runs; PIT mutation score 92% at `4cbd7ef` | 2 |
| Hosted Git repository with individually attributable history | Each member's work on their own branches and PRs under their own account; M3 work tracked in issues #17 and #18 and the M3 plan (PR #16). Non-merge commits on `develop` since `m2-baseline`, at `4cbd7ef` (`git log --no-merges m2-baseline..4cbd7ef`): Muhammad Ibrahim 97, Tughral Hussain 36, Hassan Khalid 8; without `docs:` commits, 45, 19 and 8 | 2.3; M2 section 7 |
| CI pipeline that builds and runs the tests on push | `.github/workflows/build.yml`: 261 runs, 249 passed, at the final collection of 7 Dec, with `develop` at `aaf5463` (5.2); the final `develop` run, 47803731177 on `aaf5463` (the code of `4cbd7ef`), passed both jobs | 5 |

### 1.3 The end-to-end path

The system is used through `.\gradlew.bat run` (teller interface on `http://127.0.0.1:8080`, loopback only) and two command modes: `seed-demo` and `import <HBL|MCB> <file>`. MicroLend is never deployed.

| Step | Route through the code | Test through the production wiring |
|---|---|---|
| Reference data | `MicroLendApplication seed-demo` -> `DemoData.seedProducts`: one product of each kind (`FLAT-18`, `RB-24`, `BUL-20`; BR-11), idempotent | `DemoDataTest` |
| Loan creation | `NewLoanFormPage` (`GET /loans/new`) and `OpenLoanPage` (`POST /loans`) -> `LoanOriginationService.originate` -> `SqliteLoanBook.atomically` (one write transaction, DEF-048; PR #48) -> `EligibilityEvaluator.standard` (BR-01 to BR-08) -> `RiskGrade` and capped amount (BR-09, BR-10) -> `LoanProduct.generateSchedule` at the loan's graded rate (C-3) -> `SqliteLoanBook.open`, which joins that transaction | `EndToEndTest`, `LoanOriginationServiceTest`, `NewLoanPagesTest`, `SqliteLoanBookTest` |
| Schedule | Stored with the loan in the same transaction (`SqliteScheduleRepository.insertAll`); read back by `ScheduleInstalmentsDueSource`, which deducts what the ledger shows as repaid, oldest instalment first (DEF-024, PR #41) | `SqliteLoanBookTest`, `ScheduleInstalmentsDueSourceTest` |
| Teller posting | `TellerWebServer` (`/repayments`) -> `AuditLoggingPoster` -> `TimingPoster` -> `LockingPoster` -> `TransactionalPoster` -> `CoreRepaymentPoster`, in one `BEGIN IMMEDIATE` transaction (PR #29), owing from `PenaltyOwingInstalmentsDueSource` over `ScheduleInstalmentsDueSource` | `EndToEndTest`, `CompositionRootTest`, `TwoProcessCompositionRootTest` |
| End of day | `TellerWebServer` (`/end-of-day`) -> `EndOfDayEngine.run` -> four pool threads -> `SqliteDailyResultStore.record` (snapshot, penalty pair and, past 180 days, the write-off; PR #31; nothing for a loan no longer active, DEF-049, PR #47) | `EndToEndTest`, `ConcurrentTellerAndEndOfDayTest`, `OnTimePayerWriteOffTest`, `SqliteDailyResultStoreTest` |
| Statement | `StatementRenderer` over `LedgerReader` (FR-28); no caller on `develop`. The statement page and the DEF-028 fix are on PR #36, not merged | `StatementRendererTest` |
| Bank import | `MicroLendApplication import` -> `StatementAdapters.open` -> `StatementImportJob` -> `IdempotencyGuardPoster` chain; one `ImportAuditLine` per file, printed when the run ends (PR #24) | `StatementImportWiringTest` |

`EndToEndTest` (red `12d5869`, green `158f898`) runs the life cycle on one SQLite file through `CompositionRoot.production`: an application for 100,000.00 over 12 months on `FLAT-18` is approved and opened for the graded, capped amount (BR-09, BR-10), the first instalment is paid at the teller, and end of day runs after the second instalment falls due. It asserts that the posting paid the first instalment's principal, that end of day recorded the loan with no failure, that the outstanding principal fell by exactly that amount, and that the loan's ledger lines balance, starting with the disbursement debit. It is the end-to-end test CAPA-010 asked for.

Not reachable from a page in the running application, so shown through tests at submission: the customer statement, whose page is on PR #36, not merged. Every other step has a page or a command mode on `develop` at `4cbd7ef`. The portfolio report and its CSV export (FR-29, FR-30, FR-32) are not delivered: PR #36 was not merged for M3 (1.5).

**View 1 — Loan creation in `origination`, `persistence` and `web` (PRs #19, #35, #41, #48)**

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
      +atomically(Supplier~T~) T
    }
    class ProductCatalogue {
      <<interface>>
    }
    class OpenLoanPage {
      +handle(WebRequest) WebResponse
    }
    OpenLoanPage --> LoanOriginationService
    LoanOriginationService --> ProductCatalogue
    LoanOriginationService --> BorrowerHistoryLookup
    LoanOriginationService --> LoanBook
    LoanOriginationService ..> EligibilityEvaluator : evaluates
    LoanOriginationService ..> LoanProduct : schedule at the graded rate
    LoanOriginationService ..> OriginationOutcome : returns
    OriginationOutcome --> OpenedLoan
    LoanBook <|.. SqliteLoanBook
    BorrowerHistoryLookup <|.. SqliteBorrowerHistory
```

### 1.4 Loan creation (I-03, contract C-4)

**What it does.** `LoanOriginationService.originate` looks the product up by code (an unknown code raises `InvalidLoanApplicationException`), reads the borrower's history through `BorrowerHistoryLookup`, and evaluates the application with the M2 rules. For the burden ratio (BR-04) it estimates the new loan's instalment from the product's own schedule at the base rate; outside the product band no instalment is estimated and the band rule rejects the application. A rejection returns the typed reason and writes nothing. An approval opens the loan for the capped amount (BR-10), at the product's base rate plus the grade's spread in basis points (BR-09), and its schedule is generated at that rate (C-3, below). Since PR #38 the BR-02 maturity is the schedule's last due date, so the grace months count (DEF-040).

**One transaction.** `SqliteLoanBook.open` writes, in one `BEGIN IMMEDIATE` transaction, the customer (kept as first recorded), the loan with its own rate, its instalments and the balanced disbursement pair: debit `PRINCIPAL_DISBURSEMENT`, credit `DISBURSEMENT_PAYOUT` (BR-23). Any failure rolls back all of it, so a loan never exists without its schedule or disbursement. Since PR #48 the decision runs in that transaction too: `originate` passes the history read, the evaluation and the opening to `LoanBook.atomically`, and `SqliteLoanBook` runs them in one `SqliteDatabase.write`, which `SqliteBorrowerHistory` and `open` join. The write lock is taken before the history is read, so a second application from the same customer waits and then reads the first one's loan (BR-03, DEF-048; 4.1).

**History from the database.** `SqliteBorrowerHistory` reads in one query the customer's loan count, active loans (BR-03), any write-off (BR-05), worst days past due from the end-of-day snapshots and the regular instalment of each active loan (BR-04, BR-09).

**Schema version 3** (`SchemaMigrator`): `loan.annual_rate_bp` and the `DISBURSEMENT_PAYOUT` entry type, by the same copy-and-rename rebuild of `ledger_entry` as version 2, so no `UPDATE` or `DELETE` touches the ledger (QR-05). `SchemaVersion3Test` upgrades a version-2 file in place, keeping its rows, reversal links and reverse-once index, and shows the database refusing a negative rate; `SchemaVersion2Test` still upgrades a version-1 file, now to the current version. Versions 4 (the write-off pair, PR #26) and 5 (the rebate pair, PR #27) were added the same way. Version 6 (PR #39) only adds the index `ledger_entry_loan` on `ledger_entry (loan_id)` (4.4); `SchemaVersion6Test` upgrades a version-5 file in place. `develop` is at version 6.

**The graded rate in the schedule (C-3).** Until 5 Dec the loan stored its graded rate but the schedule was generated at the product's base rate (DEF-025), so the new-loan page would have printed the graded rate above a base-rate schedule. PR #41 adds the five-argument `LoanProduct.generateSchedule(principal, tenureMonths, disbursement, graceMonths, loanRateBp)` and switches `LoanOriginationService` to the loan's rate (Hassan Khalid; red `557ab39`, green `b81d3c0`, merged `ecf5a6a`; `develop` CI run 47544200270). The burden estimate (BR-04) is made before the grade is known, so it stays at the base rate.

### 1.5 Open items at submission

Anything not merged into the final code (`4cbd7ef`) is reported here with its owner, as the M3 plan requires. The merge deadline was moved from Sat 5 Dec, 23:59 to Sun 6 Dec, 12:00 by the team lead's decision, recorded in `docs/planning/m3-plan.md`; the code freeze (Sat 5 Dec, 18:00) stood, so only work on a PR open by then could merge. A second change (Sun 6 Dec, 21:30 PKT, team lead, same file) moved the submission to Mon 7 Dec, 23:59 PKT. After it only PR #36, with fixes for its review defects, and fixes for defects already in the defect log could merge, each a red-green pair reviewed by another member; no new features. PRs #47 and #48 merged under that change; PR #36 did not.

| Item | Owner | Requirement / defect | State |
|---|---|---|---|
| `TellerWebServer` split (C-1) | Tughral Hussain | SA-06, SA-07, SA-18; DEF-004, DEF-005, DEF-017 (web part) | Merged: PR #25 (`da51172`) |
| `LoanAccount.writeOff` and `WRITE_OFF` pair (C-2); engine posts write-offs (I-07) | Tughral Hussain; Muhammad Ibrahim | FR-25, BR-32, T-03 | C-2 merged: PR #26 (`17985e8`). I-07 merged: PR #31 (`30dadcd`; red `bcb4159`, green `72357ad`; `c3222b7` tests that an on-time payer is not written off), approved by Tughral Hussain at 08:09 PKT on 6 Dec, before the merge deadline, and merged at 16:15 PKT, after it. FR-25 stays partial while advance credit is not read back (DEF-053) |
| Rate-aware `generateSchedule` (C-3) | Hassan Khalid | FR-06, DEF-025 | Merged: PR #41 (`ecf5a6a`; red `557ab39`, green `b81d3c0`). The fallback, PR #40, was closed unmerged |
| Paid-to-date in the instalment source | Hassan Khalid | DEF-024, T-01, CAPA-010 | Merged: PR #41 (red `a3e62ae`, green `389410f`). Open: the advance credit written for an overpayment is not read back, so a later instalment paid in advance still falls due as owed (DEF-053, owner Hassan Khalid). Two fix attempts are not merged. On PR #50 (red `d23c716`, green `1b6885b`) Tughral Hussain requested changes on 7 Dec for two blocking money-path problems: the credit is applied only inside `owing()` and nothing lowers `outstandingPrincipal`, so a loan paid ahead never reaches PAID_OFF and a later write-off would write off principal the credit covered; and once the credit clears an instalment's interest and principal, its unpaid penalty is no longer offered to the allocator (BR-18). PR #49 (red `79f614a`, green `3f5d6c4`) targets `main`, and Tughral Hussain asked for it to be closed as a duplicate of #50. DEF-053 stays open at `4cbd7ef` |
| Read, allocate and save in one transaction; two-process test | Tughral Hussain | DEF-011, DEF-022, DEF-037, CAPA-004 | Merged: PR #29 (`8196d01`) |
| Bank-reference claim inside the posting transaction | Tughral Hussain | DEF-038, FR-18 | Open; on no PR |
| Rebate ledger line on payoff | Tughral Hussain | DEF-013, T-04, CAPA-006 | Merged: PR #27 (`8454eb3`) |
| Request-body cap and amount bound | Tughral Hussain | DEF-014, DEF-034, DEF-035, CAPA-007 | Merged: PR #28 (`c366a67`) |
| Statement balance and page; portfolio report and page; CSV export | Hassan Khalid | FR-28, FR-29, FR-30, FR-32, DEF-028 | Not merged for M3: on PR #36, which targets `main` and is set to draft. Its review found DEF-052 (the new running balance moves towards credit with each interest payment) and DEF-054 (collection efficiency can exceed 100%), both on that PR only. On 6 Dec, 22:07 to 22:09 PKT, Hassan Khalid added the report pages (green `af36461`) and fixes for DEF-052 and DEF-054 (red `05e2c38`, green `fc1069e`); the PR's `build` check now passes. Tughral Hussain's decision on PR #36 (7 Dec, 09:59 PKT), agreed by the team lead on 7 Dec, is not to merge it for M3: the DEF-028 fix (`9002dc3`) introduces DEF-052, whose fix shares a commit with the portfolio report and has its red test only on `PortfolioReporterTest`, so the statement path cannot be split out with a test; the report pages and exporter, about 1,500 lines, are past the code freeze and unreviewed; and the records already state FR-29, FR-30 and FR-32 as not delivered. After M3 it is to be retargeted to `develop`, the review addressed and a statement-path test added for DEF-052. DEF-028, DEF-052 and DEF-054 stay open on `develop` |
| Grace-period rebate; low-rate flat interest | Hassan Khalid | FR-15, FR-11; DEF-026, DEF-027 | Merged: PR #41 (DEF-026 red `cc98c9a`, green `6148331`; DEF-027 red `da2b8a4`, green `b27ad55`) |
| `countFor` result check; guard and literal smells in `products` | Hassan Khalid | FR-08; DEF-029, DEF-030 (SA-29 to SA-32) | Deferred; on no PR |
| New-loan page | Muhammad Ibrahim | I-03 (page) | Merged: PR #35 (`21b7901`). Deferred: a repeated `POST /loans` opens a second loan (DEF-050) |
| History read and opening in one write transaction | Muhammad Ibrahim | DEF-048, FR-02, BR-03, CAPA-004 | Merged: PR #48 (`4cbd7ef`; red `03bea35`, green `70b47c1`), reviewed and merged by Tughral Hussain on 6 Dec (4.1) |
| End of day leaves alone a loan closed after the run listed it | Muhammad Ibrahim | DEF-049, FR-21, FR-26, QR-06, CAPA-004 | Merged: PR #47 (`a50a9f8`; red `c8b0e5d`, green `526fbb1`), reviewed and merged by Tughral Hussain on 6 Dec (4.1) |
| QR-01 and QR-06 at volume; write-ahead logging | Muhammad Ibrahim | QR-01, QR-06, DEF-033, CAPA-013 | Merged: PR #23 (`90d9a6a`) |
| Ledger index, schema version 6 | Muhammad Ibrahim | QR-01, DEF-051, CAPA-013 | Merged: PR #39 (`e97970e`); QR-01 met in every CI run since (4.4) |
| One audit line per imported file | Muhammad Ibrahim | FR-31 | Merged: PR #24 (`c300447`) |
| Double reversals named before the version-2 upgrade | Muhammad Ibrahim | DEF-023, CAPA-005 | Merged: PR #32 (`10432af`) |
| Javadoc of `CompositionRoot.production` and the penalty source | Muhammad Ibrahim | - | Merged: PR #33 (`b7ecfba`); brought up to date after PRs #29 and #41 by PR #42 (`1e2abf1`, Javadoc only) |
| BR-04 tests at each band edge, from PIT survivors | Muhammad Ibrahim | FR-03, BR-04 | Merged: PR #37 (`a56c7cf`) |
| Review fixes: BR-02 maturity with grace months, BR-08 change-log row, `Money.percentage` sign, digit bound in `Money.of` | Muhammad Ibrahim | DEF-040 to DEF-043 | Merged: PR #38 (`33c158a`) |

## 2. TDD suite and coverage

### 2.1 Tests and coverage (JaCoCo)

`.\gradlew.bat build jacocoTestReport`; tests run against real logic and, for storage, a real SQLite file.

| Measure | `4f8c364` (M2 code on `develop`) | `c366a67` (`develop`, 4 Dec) | Final build (`4cbd7ef`) |
|---|---|---|---|
| Tests | 492, 0 failures, 0 skipped | 554, 0 failures, 0 skipped (CI run 47340531617, `build` job) | 612, 0 failures, 0 skipped on `develop` at `aaf5463`, the code of `4cbd7ef` (CI run 47803731177, `build` job) |
| Line coverage | 1680 / 1761 = 95.4% | 1,957 / 2,045 = 95.7% | 2,137 / 2,234 = 95.7% |
| Branch coverage | 563 / 642 = 87.7% | 642 / 742 = 86.5% | 689 / 786 = 87.7% |
| Method coverage | 390 / 394 = 99.0% | 449 / 452 = 99.3% | 497 / 506 = 98.2% |
| Coverage gate (branch >= 60%) | defined but never executed (DEF-031) | executed and passed (CI run 47340531617) | executed and passed on the code of `4cbd7ef` (CI run 47803731177) |

The `c366a67` coverage comes from `./gradlew clean build` in a clean checkout (report-level counters of `jacocoTestReport.xml`; by package in `qa/test-design/white-box.md` section 11.2). The final-build coverage, mutation and PMD figures come from `.\gradlew.bat --init-script config/pmd-init.gradle clean build coverageGate pmdMain pitest` with JDK 21 on `docs/m3-monday` at `9351e6d`, which holds the code of `4cbd7ef`; it ran the same 612 tests, all passing. At `30dadcd`, before PRs #47 and #48, the same command gave 609 tests, lines 2,134 / 2,230 = 95.7% and branches 688 / 786 = 87.5%.

Tests on each M3 branch and on `develop`, counted from the `PASSED` lines of the CI log (0 failures in each):

| Branch (PR) | Head counted | Tests | CI run |
|---|---|---|---|
| `feature/origination-loan-creation` (#19) | `e8dd2f7` | 513 | 46994104212 |
| `feature/delinquency-fault-injection` (#20) | `67c55b9` | 499 | 46994773451 |
| `feature/importing-refactor-sa16` (#22) | `bc91e52` | 494 | 46996050064 |
| `feature/delinquency-qr-evidence` (#23) | `02bbd39` | 492 (QR tests run separately, 4.2) | 47001653174 |
| `feature/importing-audit-line` (#24) | `467e160` | 496 | 47002107356 |
| `feature/web-handler-split` (#25) | `1436502` | 530 | 47113564595 |
| `feature/ledger-guard-refactor` (#30) | `52f6b3c` | 522 | 47113050777 |
| `feature/persistence-def023` (#32) | `d2323e9` | 514 | 46996331443 |
| `develop`, 4 Dec (merge of PR #28) | `c366a67` | 554 | 47340531617 |
| `develop`, after the 5 Dec merges | `21b7901` | 604 | 47544296420 |
| `develop`, 6 Dec (merge of PR #31) | `30dadcd` | 609 | 47642799919 |
| `develop`, 6 Dec (merge of PR #42, Javadoc only) | `1e2abf1` | 609 | 47668443150 |
| `develop`, 6 Dec (merge of PR #47, DEF-049) | `a50a9f8` | 611 | 47677272388 |
| `develop`, 6 Dec (merge of PR #48, DEF-048; the final code) | `4cbd7ef` | 612 | 47677278798 |
| `develop`, 7 Dec (merge of PR #51, documents only) | `aaf5463` | 612 | 47803731177 |

`coverageGate` now depends on the JaCoCo plugin's own `jacocoTestCoverageVerification`, which reads the test task's execution data. The task it replaced had no execution data and Gradle reported it `SKIPPED` on every build (DEF-031, found when a threshold of 0.99 still passed). With the fix, a threshold of 0.99 fails with "branches covered ratio is 0.87", and CI run 46995596607 shows `:jacocoTestCoverageVerification` and `:coverageGate` executed (`543de02`, PR #21; CAPA-012).

### 2.2 Test effectiveness beyond the percentage

**Mutation testing.** PIT, through the Gradle plugin `info.solidsoft.pitest` 1.15.0 (JUnit 5 plugin 1.2.1), runs on demand: `.\gradlew.bat pitest`, report in `build/reports/pitest/`. It mutates every production class. Four slow tests are left out, because PIT reruns the covering tests for every mutant: `ConcurrentTellerAndEndOfDayTest`, `EndOfDayFaultInjectionTest`, `ArchitectureTest`, and `EndOfDayPerformanceTest`, added to the list by PR #23. Their effect on the score was not measured.

| Build | Mutants | Killed | No coverage | Mutation score | Test strength |
|---|---|---|---|---|---|
| `develop` at `4f8c364` | 701 | 642 | 27 | 92% | 95% (642 of the 674 covered) |
| `develop` at `c366a67` | 803 | 740 | 26 | 92% | 95% (740 of the 777 covered) |
| `develop` at `30dadcd` | 868 | 797 | 32 | 92% | 95% (797 of the 836 covered) |
| `develop` at `4cbd7ef` (final) | 876 | 806 | 31 | 92% | 95% (806 of the 845 covered) |

At `c366a67` and at `30dadcd` PIT counts the 5 mutants that timed out as killed, and at `4cbd7ef` the 6 (800 killed, 6 timed out). The mutation check of the white-box methods is in `qa/test-design/white-box.md` section 11.1: of their 78 mutants, 72 were killed and 5 survived; 3 survivors are equivalent or follow from the design, and 2 in `LoanAccount.restore` and its helper are test gaps: BP-3's input cannot tell the status check from the closure-date rule, and no test asserts which of the helper's two messages is given (owner Tughral Hussain).

On the final build (`4cbd7ef`) the 39 surviving mutants are in 21 classes, most in `web.TellerWebServer` (5), `persistence.SqliteDatabase` (4), `ledger.CoreRepaymentPoster` (3) and `persistence.SchemaMigrator` (3). Eight only change the result of a `hashCode` or `toString` of a value type (`LedgerEntry`, `Money`, `RepaymentCommand`, `Allocation`, `LoanId`), which no test asserts. The 2 in `LoanAccount` are the `restore` test gaps above, and 2 of the 3 in `CoreRepaymentPoster` are the survivors that white-box section 11.1 explains by the design. The 31 uncovered mutants are in 15 classes; 10 are in `MicroLendApplication`, whose `main` no test calls. PR #31 adds one uncovered mutant: the refusal of an unknown loan in `SqliteDailyResultStore.account`, which no test reaches. PRs #47 and #48 add no surviving mutant: the one survivor in `SqliteDailyResultStore.record`, on the `if (!committed)` rollback check of its `finally` block, is older than the DEF-049 fix. The other survivors have not been checked one by one for a missing assertion.

**Kinds of test that check behaviour rather than lines:**
- equivalence classes and boundary values from the black-box design (`qa/test-design/black-box.md`), each case traced to its BR and FR IDs;
- invariants after every posting and across the whole ledger: Σ debits = Σ credits (BR-23), including after concurrent postings and end of day;
- golden schedules derived by hand outside the code (QR-02) and a shared calculator contract run against all three calculators;
- basis paths: 58 designed for eight methods in `qa/test-design/white-box.md`, 50 of them automated at `c366a67`; none of the eight methods changed up to `4cbd7ef` (PR #29 changed only the Javadoc of `CoreRepaymentPoster`, PR #42 only the Javadoc of `PenaltyOwingInstalmentsDueSource`, PR #31 changed `EndOfDayEngine.process`, not `collect`, and PRs #47 and #48 changed none of them), and their tests pass in the final build;
- fault injection: 14 failure points in posting (QR-03, M2), run again inside the production posting transaction since PR #29, and two failures inside a concurrent end-of-day run (4.3);
- two posters on separate database handles, standing for two processes, posting to one loan (`TwoProcessPostingTest`, `TwoProcessCompositionRootTest`; DEF-022, PR #29); two applications at once from one customer, and a loan closed after end of day listed it (DEF-048, DEF-049; PRs #48, #47; 4.2);
- volume and repetition: 10,000 loans for QR-01 and 50 runs for QR-06, in the `qrEvidence` task and its CI job (PR #23; 4.2, 4.4);
- characterisation tests written before a refactoring (`0c0f6b8`, 3.2);
- architecture rules (`ArchitectureTest`, 6.2).

### 2.3 Red-green-refactor trail

Every M3 pull request is merged with a merge commit, never squashed or rebased, so the commits of a merged PR stay on `develop` as listed. All the rows below are on `develop`; the last two, PRs #47 and #48, merged on 6 Dec at 22:08 PKT (`a50a9f8`, `4cbd7ef`), each reviewed and merged by Tughral Hussain. Red commits contain only test code (and, for QR-01, its Gradle task), and no green commit of a merged M3 PR changes a file under `src/test` (each checked with `git diff-tree`).

| PR / branch | Item | Red | Green | Refactor / other |
|---|---|---|---|---|
| #19 | Loan creation, schema v3, loan book, borrower history (I-03, C-4) | `3fab554` | `1bca7b9` | |
| #19 | Production wiring, `seed-demo`, `EndToEndTest` (CAPA-010) | `12d5869` | `158f898` | |
| #20 | Two injected end-of-day failures | | | `4582227` (`test:`; the M2 engine and store needed no change) |
| #20 | Unpaid penalty owed on the oldest instalment (BR-18) | `080da1f` | `67c55b9` | |
| #21 | Coverage gate runs; PIT; PMD and TDD-trail check in CI | | | `543de02`, `224d913` (`build:`) |
| #22 | Statement-import dispatch | | | `0c0f6b8` (characterisation `test:`), `bc91e52` (`refactor:`) |
| #23 | QR-01, end of day over 10,000 loans (DEF-033) | `c4b88d9` | `cddd42f` | `02bbd39` (`test:` QR-06, 50 runs) |
| #24 | One audit line per imported file (FR-31) | `da6da71` | `467e160` | |
| #24 | An import refused part-way records the rows it posted (review) | `a50b7e1` | `e287f5c` | |
| #25 | Route table and one handler class per page (C-1) | `3cc4627` | `b22e912` | `560f18f` (`refactor:`) |
| #25 | A malformed `%` escape in a form body answers 400 (review) | `04af5d9` | `b73896b` | |
| #26 | `LoanAccount.writeOff` and the write-off pair, schema version 4 (C-2) | `67d5494` | `695cb2e` | |
| #27 | BR-22 rebate pair on payoff, schema version 5 (DEF-013) | `6d1330f` | `c7640e5` | |
| #28 | Request-body cap and teller amount limit (DEF-014) | `f842f6b` | `a2bd899` | |
| #28 | Amount bounded before `Money.of`; teller limit 10,000,000.00 (DEF-034, DEF-035; review) | `f06cf3a` | `ac5dcf7` | |
| #29 | Each posting in one `BEGIN IMMEDIATE` transaction (DEF-011, DEF-022) | `fcd574c` | `c1b472b` | `7b7e04f` (`test:` DEF-022 through `CompositionRoot`, QR-03 faults in the transaction; DEF-037, review) |
| #30 | Guard-clause runs in `LoanAccount.restore` and `LedgerEntry.requireValid` (SA-05) | | | `0e51f2f` (`refactor:`) |
| #32 | Double reversals named before the version-2 upgrade (DEF-023) | `fbdf780` | `d2323e9` | |
| #35 | New-loan form and page on the C-1 route table (I-03 page) | `62dfe97` | `35b6ef7` | |
| #35 | A year out of range answers 400; a storage failure stays 503 (review) | `0411b81` | `f41d087` | |
| #37 | BR-04 at each band edge, from PIT survivors | | | `50f1258` (`test:`) |
| #38 | BR-02 maturity counts the grace months (DEF-040) | `5883129` | `8ba1a07` | `3140b1c` (`docs:` BR-08 change-log row 1.3, DEF-041) |
| #38 | `Money` refuses a negative percentage and an oversize amount (DEF-042, DEF-043) | `b105fc4` | `198be81` | |
| #38 | Extreme exponents refused as invalid money (DEF-043, review) | `60c3a16` | `c542354` | |
| #39 | Schema version 6, index on `ledger_entry (loan_id)` (DEF-051) | `1bd51af` | `8e9a6ee` | |
| #41 (Hassan Khalid) | Rate-aware `generateSchedule` wired into origination (C-3, DEF-025) | `557ab39` | `b81d3c0` | |
| #41 (Hassan Khalid) | Flat-rate rounding at very low rates (DEF-027) | `da2b8a4` | `b27ad55` | |
| #41 (Hassan Khalid) | First rebate period starts at disbursement (DEF-026) | `cc98c9a` | `6148331` | |
| #41 (Hassan Khalid) | Paid-to-date in `ScheduleInstalmentsDueSource` (DEF-024, T-01) | `a3e62ae` | `389410f` | |
| #31 | End of day writes off a loan more than 180 days past due (I-07) | `bcb4159` | `72357ad` | `c3222b7` (`test:` an on-time payer is not written off) |
| #47 | End of day leaves alone a loan closed after the run listed it (DEF-049) | `c8b0e5d` | `526fbb1` | |
| #48 | Two applications at once from one customer keep the active-loan limit (DEF-048, BR-03) | `03bea35` | `70b47c1` | |

PR #36, not merged for M3, holds Hassan Khalid's other M3 pairs: the DEF-028 statement balance (red `d3cafa1`, green `9002dc3`), the portfolio report (red `7664fe5`, green `684e7ab`), the report pages (red `550135a`, green `af36461`) and the fixes for DEF-052 and DEF-054 (red `05e2c38`, green `fc1069e`, its head).

Most red commits fail to compile because the type or method under test does not exist yet (for example `3cc4627`, before `RouteTable`). Some compile and fail on behaviour, for example `c4b88d9` (on time: median 45.4 s against 20 s, with `SQLITE_BUSY` task failures) and `fbdf780` (the upgrade's error does not name the doubly reversed entry). `fix(green)` marks a green commit that fixes a logged defect (for example `cddd42f`, `d2323e9`, `389410f`).

**Trail checking is now mechanical.** CAPA-008 left the "no test change in a green commit" check to the reviewer, and three green commits of PR #11 that changed tests passed review (DEF-032). Since `224d913` (PR #21), CI lists every `feat(green)` or `fix(green)` commit in a pull request that changes `src/test` as a warning. Over `develop`'s history it lists exactly the five known commits (`34a7bb7`, `b6a0c4f`, `b923906`, `37eb555`, `816f0ec`). History is not rewritten to hide them.

At `m2-baseline` the history held 38 `test(red)` commits, 37 green commits following a red, and the 5 green commits above that change `src/test` (`qa/tools/gqm_metrics.py`, metric M12 in `qa/gqm-data.md`). At `4cbd7ef`, counted the same way, it holds 65 `test(red)` commits, 64 green commits following a red, and still those 5: M3 added 27 red, 27 green and 4 `refactor:` commits (`bc91e52`, `560f18f`, `0e51f2f`, `c3c022d`), and none of its green commits changes `src/test`.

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

The complexity moved into named helpers rather than disappearing (`requireClosureDateMatchesStatus` alone is 5); what improved is that each method now does one thing and the BR-26 rule of `restore` has a name. `qa/test-design/white-box.md` (sections 3, 4 and 11.1) keeps the M2 basis paths of both methods, which now run through the helpers with the same tests, and records the JaCoCo values after PR #30.

### 3.5 Supporting evidence: version dispatch by literal in `SchemaMigrator.apply`

**Smell.** The sixth SA-16 finding: `apply` ran version 1 under `if (fromVersion < 1)` and then version 2 unconditionally, so each new schema version meant another literal test, and adding version 3 would have needed one more to skip version 2 for a database already at it.

**Change** (in green commit `1bca7b9`, PR #19, as schema version 3 needed it): a `VERSIONS` list holds each version's statements in order, and `apply` runs `VERSIONS.subList(fromVersion, CURRENT_VERSION)`. The conditional on a literal is gone, and version 3 was added as one list entry, as were versions 4, 5 and 6 later. Upgrades from versions 1 and 2 are tested (`SchemaVersion2Test`, `SchemaVersion3Test`), and PR #19's CI run 46994104212 passed with 513 tests. As this change rode with new behaviour rather than in its own `refactor:` commit, it is reported as supporting evidence, not as one of the three.

### 3.6 Smells still open

| Smell (PMD rule, finding) | Code | Owner | Before (M2 report) | After |
|---|---|---|---|---|
| Many-method value types (`TooManyMethods`, SA-06) | `LedgerEntry`, `RepaymentCommand` | Tughral Hussain | deferred (DEF-004) | deferred |
| Long guard-clause runs (`CyclomaticComplexity`, SA-31) | `LoanProduct` constructor, `LoanProduct.validate` | Hassan Khalid | PMD 12 (McCabe 9); PMD 10 (McCabe 7) | still reported at `4cbd7ef` (PMD 12 and 10); deferred (DEF-030). PR #41 adds the rate-aware overload and has no `refactor:` commit |
| Literal lower bounds (SA-30) | `DueDateCalculator`, `Instalment`, `Rounding` | Hassan Khalid | 4 findings | 4, still reported at `4cbd7ef`; deferred (DEF-030) |

| PMD 7.7.0 | M2 (`4f8c364`) | After PR #22 | After PRs #25 and #30 (`da51172`) | `c366a67` | `4cbd7ef` (final) |
|---|---|---|---|---|---|
| Findings, whole code base | 122 | 117 | 116 (CI run 47113980440) | 120 (CI run 47340531617) | 128 (CI run 47803731177; also 128 at `30dadcd`, CI run 47642799919) |

The rise from 116 to 120 is schema version 5 (PR #27) copying the `ledger_entry` DDL once more; with the 9 copies of version 4 these are SA-35, accepted in `qa/static-analysis-report.md` section 3.3, because each version's statements record what that upgrade did. The 120 at `c366a67` are triaged there. The 8 added by `30dadcd` (127 at `21b7901`, CI run 47544296420, and one more from PR #31; a local run on the final code also gives 128) are triaged in section 3.5 of that report as SA-40 to SA-44: 5 false positives; 2 accepted, the `import` mode's console line (PR #24) and literal appends in `OpenLoanPage` (PR #35); and 1 deferred with SA-07, the `executeUpdate() != 1` check of the write-off update (SA-42, PR #31). PRs #47 and #48 add no finding: the 128 at `4cbd7ef` are the same, by file and rule, as at `1e2abf1`, before them, so no new triage was needed.

## 4. Concurrency correctness and robustness

### 4.1 The protections, as built

M1 section 3.6 planned three protections; the M2 document (section 4.3) explains each. M3 adds injected failures (PR #20), measurements at volume in CI and one change of journal mode (PR #23), one transaction per posting (PR #29), an index on the ledger (PR #39) and the write-off inside the end-of-day transaction (PR #31). It also closes two race windows that a review of the M3 work found (both Major, CAPA-004), each fixed test-first: a loan closed after end of day listed it (DEF-049, PR #47) and two applications at once from one customer (DEF-048, PR #48).

| Protection | Where | Race or failure it addresses |
|---|---|---|
| One `ReentrantLock` per account from a shared `LockRegistry`; the end-of-day task and `LockingPoster` (in both posting chains) take the same lock, one lock at a time | `common.LockRegistry`, `ledger.LockingPoster`, `EndOfDayEngine` | Lost update between two tellers, or a teller and end of day, on one account (DEF-009) |
| Each account's write in one `BEGIN IMMEDIATE` transaction, `busy_timeout` 5 s; since PR #29 each posting's loan read, ledger lines and loan save in one such transaction, inside the account's lock | `SqliteDailyResultStore.record`, `SqliteLoanBook.open`; postings through `TransactionalPoster` and `SqlitePostingTransaction`, which the loan and ledger repositories join | A write that fails on a lock upgrade (DEF-011); half-written results; a second process saving a balance computed from a stale read (DEF-022) |
| `UNIQUE (loan_id, business_date)` on `delinquency_snapshot`, plus the existing-snapshot check inside the write transaction | schema, `SqliteDailyResultStore` | Double penalty accrual when end of day is re-run or runs twice (BR-33) |
| A write-off is saved in the transaction that records the loan's snapshot, and the loan row is updated only if it is still `ACTIVE` with the outstanding principal read under the lock; otherwise that loan's whole day rolls back and is reported as failed (PR #31) | `EndOfDayEngine`, `SqliteDailyResultStore.record` | A loan written off without its snapshot or pair, or written off twice; a posting by another process between the read and the write-off (the lock registry is per process) |
| The loan's status read again inside the `BEGIN IMMEDIATE` transaction that records its snapshot; a loan no longer active gets nothing, and the engine counts it with the loans skipped (`EodReport.alreadyRecorded`) (DEF-049; PR #47) | `SqliteDailyResultStore.record` | A loan paid off and closed after the run listed the active loans, and before its task took the lock, still getting a snapshot and a penalty accrual pair |
| An application's history read, decision and opening as one unit: `LoanOriginationService.originate` runs them through `LoanBook.atomically`, which `SqliteLoanBook` runs in one `SqliteDatabase.write` (`BEGIN IMMEDIATE`) transaction that `SqliteBorrowerHistory` and `SqliteLoanBook.open` join, so the write lock is taken before the history is read (DEF-048; PR #48) | `LoanOriginationService`, `SqliteLoanBook`, `SqliteBorrowerHistory` | Two applications at once, on the new-loan page's four request threads, from a customer who holds one active loan both passing the BR-03 active-loan limit and both being opened |
| Write-ahead logging, `synchronous` left at `FULL` (DEF-033; PR #23) | `SqliteDatabase.useWriteAheadLog` | Writers queuing past the busy timeout at 10,000 loans; readers blocking the writer |
| Index `ledger_entry_loan` on `ledger_entry (loan_id)`, schema version 6 (DEF-051; PR #39) | `SchemaMigrator` | Each task's read of its loan's ledger scanning the whole table, so end of day slowed as the ledger grew (4.4) |
| Fixed pool of 4 threads created per run and shut down in `finally`; each task's failure caught through its `Future` and reported per loan | `EndOfDayEngine` | One loan's failure stopping the run, or a thread outliving it |

**Deadlock.** A task or a posting holds only its own loan's lock and then, at most, SQLite's write lock, which commit or rollback always releases first; nothing moves money between accounts. An application takes no loan lock, only SQLite's write lock. No cycle of waits can form.

### 4.2 Concurrency tests

| Test | What it shows |
|---|---|
| `ConcurrentTellerAndEndOfDayTest.tellersAndEndOfDayTogether` (every build) | Four teller threads post 100 payments across five loans through `CompositionRoot.tellerPoster()` while end of day processes the same loans on one SQLite file: principal equals the sequential result, Σ debits = Σ credits, one snapshot and one penalty pair per loan. Without `LockingPoster` it failed 3 of 3 runs (M2) |
| `ConcurrentTellerAndEndOfDayTest.fiftyRuns` (QR-06, `qrEvidence`; PR #23) | The same scenario 50 times, each on a fresh database: 50 of 50 passed in every `qr-evidence` run on `develop`, from 47279251899 (4 Dec, the merge of PR #23) to 47803731177 (7 Dec, `aaf5463`, the code of `4cbd7ef`) |
| `EndOfDayPerformanceTest` (QR-01, `qrEvidence`; PR #23) | 10,000 overdue loans, end of day on five consecutive dates, every loan recorded every run (4.4) |
| `TwoProcessPostingTest`, `TwoProcessCompositionRootTest` (PR #29) | Two posters on separate database handles, standing for an `import` process and the web server, post to one loan at once: no balance update is lost. The second test builds both through two `CompositionRoot` instances, so it covers the production wiring (DEF-022, DEF-037) |
| `EndOfDayFaultInjectionTest` | Two injected failures (4.3) |
| `EndOfDayEngineTest` | Four tasks inside the engine at once (latch of 4); every read and write under the loan's lock; idempotent per date; a failing task does not block the pool. Since PR #31: a loan 181 days past due is written off with a balanced pair, and one at exactly 180 days is not (`writesOffALoanMoreThan180DaysPastDue`, `notWrittenOffAtExactly180Days`) |
| `LockingPosterTest`, `LockRegistryTest`, `SqliteDailyResultStoreTest.concurrentRecordsForTheSameDate`, `SqlitePaymentReferencesTest` | Queueing on a held lock; one lock per account across eight threads; two connections recording one loan and date leave one snapshot; eight concurrent claims of one bank reference insert one row |
| `SqliteDailyResultStoreTest.engineWritesOffOnce`, `writeOffOfAChangedLoanRollsBack` (PR #31) | The four-thread engine on a real SQLite file writes each loan more than 180 days past due off once; a re-run and the next date add no ledger line. A loan changed after it was read for the write-off is not written off, and nothing for that date is recorded |
| `SqliteDailyResultStoreTest.closedLoanIsNotRecorded`, `loanClosedAfterListingIsLeftAlone` (DEF-049; PR #47) | A loan that is no longer active is not recorded and nothing is written. The engine runs on the real store, which pays a loan off just after listing it: that loan gets no snapshot and no penalty, and the other loan is recorded |
| `SqliteLoanBookTest.concurrentApplicationsKeepTheActiveLoanLimit` (DEF-048; PR #48) | Two threads apply at once for a customer who holds one active loan, through `LoanOriginationService` on a real SQLite file. A latch holds the first application after its history read, for at most 1 s, so that without the fix the second reads the same history. One application is approved and the customer ends with two active loans, not three (BR-03) |

All are deterministic: latches and lock queues, never `Thread.sleep` to order threads.

### 4.3 Injected failure scenarios

`EndOfDayFaultInjectionTest` (`4582227`, PR #20) seeds six overdue loans on a real SQLite file and runs the production store and four-thread engine (`CompositionRoot.endOfDayEngine()`).

| Scenario | Injection | Handled gracefully: what the test asserts |
|---|---|---|
| 1. A write fails half-way through one loan's transaction | A trigger aborts the `PENALTY_INCOME` insert for `LN-3`, after its snapshot and `PENALTY_ACCRUAL` line were written in the same transaction | The report lists `LN-3` alone under failures; the other five are recorded; `LN-3` has no snapshot and no ledger line (rolled back); the ledger balances. With the trigger dropped, a re-run records `LN-3` only, counts the other five as already recorded, and leaves exactly 12 balanced lines |
| 2. The database is locked by another process past the busy timeout | A second connection holds `BEGIN IMMEDIATE` while end of day runs | All six loans are reported as failed and nothing is written; the run itself completes. A re-run records all six; a third run records none and counts six as already recorded (no double accrual) |

The posting side keeps the M2 fault-injection test: `PostingFaultInjectionTest` fails each ledger line and the loan save of three postings, 14 points on SQLite, and the ledger stays balanced at every point (QR-03). Since PR #29 the same 14 points also run inside the production posting transaction, where a failure writes nothing (`failureInsideTheProductionTransactionWritesNothing`; DEF-037). In the `build` job of CI run 47803731177 (`develop` at `aaf5463`, the code of `4cbd7ef`, with write-ahead logging and PRs #20, #29, #31, #47 and #48 together) `EndOfDayFaultInjectionTest` passed 2 of 2 and `PostingFaultInjectionTest` 28 of 28.

### 4.4 QR-01 at volume: DEF-033 and DEF-051

QR-01 asks for end of day over 10,000 loans within 20 s on four threads (median of 5 runs, no run over 25 s). `EndOfDayPerformanceTest` runs end of day on five consecutive business dates over the same 10,000 overdue loans. Its first run (red `c4b88d9`) failed, and was logged as DEF-033, the first defect found by a test rather than a review (CAPA-013). Since PR #23 merged (4 Dec) the `qr-evidence` CI job runs it after every push to `develop`; the results below are from that job, on a GitHub-hosted runner with 4 processors.

| CI run | `develop` at | Five runs (s) | Median (target 20 s) | Slowest (limit 25 s) | QR-01 |
|---|---|---|---|---|---|
| 47279251899 | `90d9a6a` (PR #23) | 12.6, 17.1, 22.2, 28.6, 33.7 | 22.2 | 33.7 | fail |
| 47279270206 | `10432af` (PR #32) | 14.2, 14.9, 17.2, 20.3, 24.3 | 17.2 | 24.3 | pass |
| 47340531617 | `c366a67` (PR #28) | 12.2, 16.5, 21.2, 27.1, 33.6 | 21.2 | 33.6 | fail |
| 47344890783 | `c366a67` (by hand) | 12.0, 16.2, 21.0, 27.2, 32.8 | 21.0 | 32.8 | fail |
| 47531821467 | `c300447` (PR #24) | 17.4, 19.7, 28.9, 30.8, 35.6 | 28.9 | 35.6 | fail |
| 47544103819 | `e97970e` (PR #39, index) | 5.7, 5.5, 5.2, 5.2, 5.2 | 5.2 | 5.7 | pass |
| 47544157549 | `8196d01` (PR #29) | 8.2, 6.7, 6.5, 6.5, 6.5 | 6.5 | 8.2 | pass |
| 47544200270 | `ecf5a6a` (PR #41) | 6.7, 7.4, 6.2, 6.1, 7.0 | 6.7 | 7.4 | pass |
| 47544243704 | `33c158a` (PR #38) | 7.0, 7.1, 7.0, 8.6, 7.6 | 7.1 | 8.6 | pass |
| 47544296420 | `21b7901` (PR #35) | 5.5, 5.6, 5.4, 5.4, 5.5 | 5.5 | 5.6 | pass |
| 47642799919 | `30dadcd` (PR #31) | 11.2, 11.1, 11.0, 11.1, 11.4 | 11.1 | 11.4 | pass |
| 47677278798 | `4cbd7ef` (PR #48, the final code) | 10.7, 10.2, 10.2, 9.9, 9.6 | 10.2 | 10.7 | pass |
| 47803731177 | `aaf5463` (PR #51, documents; the code of `4cbd7ef`) | 11.2, 11.2, 11.1, 10.9, 11.0 | 11.1 | 11.2 | pass |

No task failed in any of these runs. The `qr-evidence` job also passed on the merges of PR #45 (47668405114, `80071b0`, documents only), PR #42 (47668443150, `1e2abf1`) and PR #47 (47677272388, `a50a9f8`). The three runs above from 6 and 7 Dec are slower than the five runs of 5 Dec (medians 10.2 to 11.1 s against 5.2 to 7.1 s), but within the limit: the final run, 47803731177 on the code of `4cbd7ef`, had a median of 11.1 s and a slowest run of 11.2 s against 25 s.

QR-01 names the demonstration machine. On that laptop on 6 Dec, busy with other work, two local runs of the code of `30dadcd` missed the limit: medians 55.7 s and 38.8 s, no task failed. The same day the PR #23 code, which took 19.3 s there on 3 Dec, took 45.5 s, so the laptop's load, not the code, made the difference. On 7 Dec, with the laptop again busy, a third local run of the final code `4cbd7ef` also missed it: median 134.3 s, slowest 149.8 s, no task failed; QR-06 passed 50 of 50 in the same run. The team judges QR-01 on the CI runs above and re-runs it on the laptop, with nothing else running, before the demonstration.

**DEF-033: write-ahead logging (PR #23).** On the rollback journal each commit created, synced and deleted a journal file, and readers blocked the writer, so four tasks queued on the write lock and some waited past the 5 s busy timeout; the engine reported those loans and wrote nothing for them, as designed. Write-ahead logging (green `cddd42f`) appends each commit to one log, so the lock is held for far less time. The history is local, on one Windows laptop with 8 processors: the red commit gave a median of 45.4 s with 9 tasks failed over the five runs, the green commit 19.3 s with none.

**DEF-051: an index on the ledger (PR #39).** In CI the five runs of one test grew slower each time, and only one run before the index passed. Reading one loan's ledger scanned the whole `ledger_entry` table, which grows by two penalty lines per loan per business date, so each date took longer than the last; the local measurement behind DEF-033 had not shown the growth. Schema version 6 adds `CREATE INDEX ledger_entry_loan ON ledger_entry (loan_id)` (red `1bd51af`, green `8e9a6ee`; merged `e97970e`). `SchemaVersion6Test` checks with `EXPLAIN QUERY PLAN` that a new database reads one loan's ledger through the index, and that a version-5 database keeps its rows and gains the index when upgraded in place. Since the merge QR-01 has passed in every `qr-evidence` run on `develop`, with medians of 5.2 to 11.1 s in the runs listed above, and the time no longer grows steadily from date to date.

### 4.5 Stated limits

- The lock registry is per process. Since PR #29 each posting is one `BEGIN IMMEDIATE` transaction, so an `import` run as a separate process while the server runs waits for the write lock instead of losing a balance update (DEF-022, verified); imports no longer need the server stopped. Still open: the bank-reference claim commits before the posting's transaction, so a process stopped between the two leaves the reference claimed with no posting, and a re-import refuses that row (DEF-038, owner Tughral Hussain).
- End of day lists the active loans before it takes each loan's lock. Until PR #47 it did not read the status again, so a loan paid off in that window still got a snapshot and a penalty accrual; the store now reads it again in the transaction that records the snapshot, and records nothing for a loan no longer active (DEF-049, verified).
- On the new-loan page (PR #35), served by four request threads, two concurrent applications from one customer could both pass the BR-03 active-loan check before either loan was written. Since PR #48 the history read and the insert run in one write transaction (DEF-048, verified). Still deferred: a refresh or a double click repeats `POST /loans` and opens a second loan, as the page answers 200 with no redirect (DEF-050; fix: redirect after the POST, with a one-time form token).
- Teller audit lines are held in memory by `CompositionRoot` (`CopyOnWriteArrayList`) and no page shows them, so they are lost on restart. The import audit line (PR #24) is held the same way, and the `import` mode prints it to the console when the run ends; it is not stored. FR-31 is shown by tests (`AuditLoggingPosterTest`, `StatementImportWiringTest`) and, for imports, by that console line.

## 5. CI/build pipeline

### 5.1 What runs

`.github/workflows/build.yml` runs on every push to `main`, `develop` and `feature/**` and on every pull request into `main` or `develop`; PR #23 added a run by hand (`workflow_dispatch`) and the `qr-evidence` job. Runners are GitHub-hosted, free on a public repository; nothing is deployed.

| Job / step | Command | Gate or report |
|---|---|---|
| `build`: compile | `./gradlew compileJava compileTestJava` | Gate on errors; `-Xlint:all` warnings printed |
| `build`: tests | `./gradlew test` (the `qr-evidence` tag excluded, PR #23) | Gate |
| `build`: Checkstyle | `./gradlew checkstyleMain checkstyleTest`, `maxWarnings = 0` | Gate; enforces C-01 (no `double` or `float`) |
| `build`: PMD | `./gradlew --init-script config/pmd-init.gradle pmdMain` | Report (CAPA-002), triaged in `qa/static-analysis-report.md` |
| `build`: TDD trail check (pull requests) | lists green commits that change `src/test` | Warning (CAPA-008) |
| `build`: coverage | `./gradlew jacocoTestReport`, then `./gradlew coverageGate` (branch coverage >= 60%) | Report, then gate (DEF-008, DEF-031) |
| `build`: artifacts | test, JaCoCo, Checkstyle and PMD reports kept 90 days | - |
| `qr-evidence` (PR #23; after a push to `develop` or `main`, or by hand) | `./gradlew qrEvidence`: QR-01 and the 50-run QR-06 | Fails the job if either check fails; runs after a merge, so it reports rather than blocks; results kept 90 days |

The ruleset `main-protection` requires one approval from a non-author and merge commits only on `main` and `develop`. Until 6 Dec it did not list the CI check as a required status check, so a red build would not have blocked a merge by itself (SCM-06, audit finding AUD-02). On 6 Dec 2026 at 22:08 PKT a required status check was added: the `build` job (GitHub Actions) must pass on `main` and `develop`, with the strict policy off. PRs #47 and #48 merged 28 and 23 seconds before it, with `build` passing; PR #51 is the first merge under it. SCM-06 and AUD-02 are closed. The `qr-evidence` job is not a required check.

### 5.2 Evidence of runs

Every run count in the tables of this section comes from one collection, the one in `qa/scm-evidence.md` section 3.2: `gh run list --workflow build.yml`, taken on 5 Dec 2026 at 01:54 PKT, before the 5 Dec merges, with no run in progress. Runs are split at the `m2-baseline` commit (22 Nov 2026, 22:42 PKT). Runs named elsewhere by ID, such as the `qr-evidence` runs of 5 Dec in 4.4, were read one by one with `gh run view`.

| Window | Runs | Passed | Failed |
|---|---|---|---|
| 4 Oct to `m2-baseline` (M1, M2) | 100 | 97 | 3: two pushes to `develop` on 4 Oct 2026 (workflow bootstrap) and PR #6 on 10 Oct 2026 (DEF-007) |
| After `m2-baseline` (M3) | 111 (62 push, 46 pull request, 3 by hand) | 105 | 6: the first push of PR #35's branch (47085779800), where Maven Central answered HTTP 429 and Gradle could not download `sqlite-jdbc` (the next push passed, 47114321776); three `develop` runs whose `build` job passed and whose `qr-evidence` job failed on QR-01's time limit (47279251899, 47340531617, 47344890783; DEF-051); two runs on PR #36, whose head commit is a red test that does not compile (47387000457, 47387015408) |
| **Total** | **211** | **202** | **9** |

M3 runs by branch at that collection ("last run" is the latest run in it); the pull request state is as on 5 Dec 2026 after the merges:

| Branch | PR, state | Runs | Passed | Last run |
|---|---|---|---|---|
| `docs/m3-plan` | #16, merged | 5 | 5 | 47004968886 |
| `feature/origination-loan-creation` | #19, merged | 4 | 4 | 47004738181 |
| `feature/delinquency-fault-injection` | #20, merged | 2 | 2 | 46994816520 |
| `feature/build-coverage-gate-pit` | #21, merged | 6 | 6 | 47004845191 |
| `feature/importing-refactor-sa16` | #22, merged | 2 | 2 | 46996093770 |
| `feature/delinquency-qr-evidence` | #23, merged | 7 | 7 | 47080978885 |
| `feature/importing-audit-line` | #24, merged | 4 | 4 | 47082456840 |
| `feature/web-handler-split` | #25, merged | 4 | 4 | 47113591422 |
| `feature/ledger-write-off` | #26, merged | 2 | 2 | 47070243508 |
| `feature/ledger-rebate-line` | #27, merged | 5 | 5 | 47116795508 |
| `feature/web-input-limits` | #28, merged | 7 | 7 | 47279359345 |
| `feature/ledger-posting-transaction` | #29, merged | 7 | 7 | 47279366128 |
| `feature/ledger-guard-refactor` | #30, merged | 4 | 4 | 47113061762 |
| `feature/persistence-def023` | #32, merged | 5 | 5 | 47130618632 |
| `feature/composition-javadoc` | #33, merged | 2 | 2 | 47084800653 |
| `feature/origination-new-loan-page` | #35, merged | 5 | 4 | 47341509431 |
| `feature/origination-mutation-tests` | #37, merged | 2 | 2 | 47131888060 |
| `feature/origination-review-fixes` | #38, merged | 4 | 4 | 47341096133 |
| `feature/persistence-ledger-index` | #39, merged | 3 | 3 | 47344998025 |
| `develop` (after the merges) | - | 15 | 12 | 47344890783 |
| `feature/delinquency-write-off` | #31, open (merged 6 Dec) | 2 | 2 | 47084009686 |
| `feature/persistence-transaction-template` | #34, closed unmerged | 5 | 5 | 47130817890 |
| `feature/products-reporting-m3-hassan` | #36, open (into `main`) | 6 | 4 | 47387015408 |
| `feature/products-rate-aware-schedule` | #40, closed unmerged | 2 | 2 | 47360379495 |
| `main` | - | 1 | 1 | 45050930070 |

On `develop` all 15 runs passed the `build` job; the 3 failures are the `qr-evidence` job, which runs after a merge and so reports rather than blocks. After the collection, each of the six merges of 5 Dec ran on `develop`: the `qr-evidence` job failed at `c300447` (47531821467), the merge of PR #24, and passed at the five merges from `e97970e` (PR #39) to `21b7901` (4.4). PR #41's branch had no run at the collection. On 6 Dec the merge of PR #31 ran on `develop` (47642799919, `30dadcd`), and both jobs passed. So did the later merges: PR #45 (47668405114, `80071b0`), PR #42 (47668443150, `1e2abf1`), PR #47 (47677272388, `a50a9f8`) and PR #48 (47677278798, `4cbd7ef`) on 6 Dec, and PR #51 (47803731177, `aaf5463`) on 7 Dec, the final `develop` run.

Final collection of 6 Dec (after PR #31 merged; same command and split, `qa/scm-evidence.md` section 3.2): 236 runs, 226 passed, 10 failed. Since `m2-baseline`: 136 runs (77 push, 56 pull request, 3 by hand), 129 passed. The only failure after the table above is 47531821467 at `c300447`; the `develop` run at `30dadcd`, 47642799919, passed both jobs.

Final collection of 7 Dec (about 16:20 PKT, with `develop` at `aaf5463`; same command and split, `qa/scm-evidence.md` section 3.2): 261 runs, 249 passed, 12 failed. Since `m2-baseline`: 161 runs (87 push, 71 pull request, 3 by hand), 152 passed. The two failures since 6 Dec are on PRs that are not merged: 47677713608 on PR #49, where a scratch test did not compile and `5f405d8` removed it, and 47679384108 on PR #50, where Maven Central answered HTTP 429. The final `develop` run, 47803731177, passed both jobs. The `m3-baseline` merge adds one `main` push run after this collection.

The gate was shown to fail before it was trusted (CAPA-012): at a threshold of 0.99 the build fails with "branches covered ratio is 0.87"; at 0.60 it passes.

## 6. Architecture, SOLID and pattern integrity

### 6.1 Final architecture

Domain modules depend inward on `common`; `persistence` implements roles the domain declares; `web` and the root package sit outside. M3 adds `origination -> products` (loan creation generates the schedule) and two roles declared in `origination` that `persistence` implements; both appear in the M1 component view (section 3.3) and were not built until loan creation. PR #48 adds the default method `LoanBook.atomically` to one of them, which `SqliteLoanBook` overrides; it adds no dependency. PR #29 adds a role in `ledger`, `PostingTransaction`, which `persistence` implements as `SqlitePostingTransaction`. PR #35 adds the `web` edges of the new-loan pages: `web -> origination`, `web -> products` (`OpenLoanPage` lists the schedule's instalments) and `web -> persistence` (`OpenLoanPage` answers 503 on a `PersistenceException`).

**View 2 — Module dependencies in the final build**

```mermaid
flowchart TB
    APP[MicroLendApplication: run, seed-demo, import]
    ROOT[CompositionRoot, ScheduleInstalmentsDueSource, PenaltyOwingInstalmentsDueSource]
    WEB[web: TellerWebServer, RouteTable, PageHandler, WebRequest, WebResponse, Html, six page classes, OperatorContext]
    ORG[origination: rules, risk grade, LoanOriginationService]
    PRD[products: LoanProduct, calculators, schedules]
    REP[reporting: StatementRenderer]
    DEL[delinquency: EndOfDayEngine, calculators]
    IMP[ledger.importing: StatementAdapters, adapters, ImportAuditLine]
    LED[ledger: allocation, settlement, posting pipeline, TransactionalPoster]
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
    WEB --> ORG
    WEB --> PRD
    WEB --> PER
    ORG --> PRD
    DEL --> LED
    IMP --> LED
    REP --> LED
    ORG --> COM
    PRD --> COM
    REP --> COM
    DEL --> COM
    LED --> COM
    PER -.implements LedgerWriter, LedgerReader, LoanRepository, PaymentReferences, PostingTransaction.-> LED
    PER -.implements DailyResultStore.-> DEL
    PER -.implements ScheduleRepository, ProductCatalogue.-> PRD
    PER -.implements LoanBook, BorrowerHistoryLookup.-> ORG
    PER --> COM
```


### 6.2 Rules enforced in every build

`ArchitectureTest` (ArchUnit 1.3.0) runs in `build` and in CI with the five M2 rules: no cycles between module packages (C-03); `common`, `ledger`, `origination` and `delinquency` never depend on `persistence` or `web`; `common` depends on no module; `ledger` never depends on `origination` or `delinquency`; `origination` never depends on `ledger` or `delinquency`. Since PR #19 `origination` also depends on `products`, an edge the M1 component view allows; the last rule only ever forbade `ledger` and `delinquency`, so its method was renamed from `originationDependsOnlyOnTheKernel` to `originationDependsOnNeitherLedgerNorDelinquency` (`c3c022d`, no assertion changed). All five rules pass on `develop` at `4cbd7ef`, with the `web` edges of PR #35 (CI run 47803731177 on `aaf5463`, the code of `4cbd7ef`).

### 6.3 The three patterns in the final code

| Pattern (kind) | Owner | Participants in the final code | Change since M2 |
|---|---|---|---|
| Factory Method (creational) | Hassan Khalid | Creator `LoanProduct` (`final generateSchedule`, `protected abstract createInterestCalculator()`); ConcreteCreators `FlatRateProduct`, `ReducingBalanceProduct`, `BulletProduct`; Products `InterestCalculator` and three calculators | Now called by `LoanOriginationService` for every new loan, at the loan's graded rate through the five-argument `final generateSchedule(principal, tenureMonths, disbursement, graceMonths, loanRateBp)` (C-3, PR #41; red `557ab39`, green `b81d3c0`), and for the BR-04 instalment estimate at the base rate. The three- and four-argument overloads pass the product's rate to it. No type switch was added: `products` holds no `instanceof` or `switch` |
| Adapter (structural, object adapter) | Muhammad Ibrahim | Target `RepaymentSource`; Adapters `HblStatementAdapter`, `McbStatementAdapter`, each holding a Commons CSV `CSVParser`; Client `StatementImportJob` | Adapter selection moved from `CompositionRoot` into the `StatementAdapters` table (3.2). PR #24 adds one `ImportAuditLine` per file (FR-31), written by `CompositionRoot.importStatement` whether the file completes or is refused. The adapters themselves are unchanged |
| Decorator (structural) | Tughral Hussain (`LockingPoster`: Muhammad Ibrahim) | Component `RepaymentPoster`; ConcreteComponent `CoreRepaymentPoster`; abstract `RepaymentPosterDecorator`; ConcreteDecorators `TimingPoster`, `AuditLoggingPoster`, `IdempotencyGuardPoster`, `LockingPoster`, `TransactionalPoster`. Teller chain: Audit -> Timing -> Locking -> Transactional -> Core. Import chain: Idempotency -> Timing -> Locking -> Transactional -> Core, guard outermost | PR #29 adds `TransactionalPoster` innermost, inside `LockingPoster`, so each posting runs in one `BEGIN IMMEDIATE` transaction through the `PostingTransaction` role (DEF-011, DEF-022). `CoreRepaymentPoster` was changed only in its Javadoc (`496382e`); the rebate line (PR #27) changed its `linesFor`, not the chain. View 4 shows the classes |

The class view of M2 section 2 still describes the Factory Method code, with one more overload of `generateSchedule`. The Adapter after its refactoring is View 3, and the Decorator after PR #29 is View 4.

**The idea reused.** The penalty owed by a loan reaches posting through a second, smaller Decorator: `PenaltyOwingInstalmentsDueSource` implements `ledger.InstalmentsDueSource`, wraps `ScheduleInstalmentsDueSource` and adds the loan's unpaid penalty (accrued less repaid, each net of reversals, BR-24) to the oldest instalment, so the BR-18 waterfall clears penalty first (red `080da1f`, green `67c55b9`). PR #20 did not edit the schedule source, which Hassan Khalid owns; his PR #41 later added paid-to-date to it (DEF-024). It is not counted as one of the three patterns.

**View 3 — Adapter after the SA-16 refactoring, with the import audit line (`ledger.importing`)**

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
      +importAudit() List~ImportAuditLine~
    }
    class ImportAuditLine {
      <<record>>
      +bank() String
      +sourceName() String
      +at() Instant
      +outcome() String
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
    CompositionRoot --> ImportAuditLine : one per file
```

**View 4 — Decorator after PR #29 (`ledger`, `persistence`)**

```mermaid
classDiagram
    class RepaymentPoster {
      <<interface>>
      +post(RepaymentCommand) PostingResult
    }
    class CoreRepaymentPoster
    class RepaymentPosterDecorator {
      <<abstract>>
      -wrapped : RepaymentPoster
      +post(RepaymentCommand) PostingResult
    }
    class TimingPoster
    class AuditLoggingPoster
    class IdempotencyGuardPoster
    class LockingPoster
    class TransactionalPoster {
      -transaction : PostingTransaction
    }
    class PostingTransaction {
      <<interface>>
      +run(Supplier~T~) T
    }
    class SqlitePostingTransaction
    RepaymentPoster <|.. CoreRepaymentPoster
    RepaymentPoster <|.. RepaymentPosterDecorator
    RepaymentPosterDecorator o--> RepaymentPoster : wraps
    RepaymentPosterDecorator <|-- TimingPoster
    RepaymentPosterDecorator <|-- AuditLoggingPoster
    RepaymentPosterDecorator <|-- IdempotencyGuardPoster
    RepaymentPosterDecorator <|-- LockingPoster
    RepaymentPosterDecorator <|-- TransactionalPoster
    TransactionalPoster --> PostingTransaction
    PostingTransaction <|.. SqlitePostingTransaction
```

### 6.4 SOLID in the M3 code

| Principle | Evidence added at M3 | Why it matters |
|---|---|---|
| **SRP** | `LoanOriginationService` only orchestrates: the rules decide, the product schedules, `LoanBook` records. `StatementAdapters` only maps a bank code to an adapter. `RouteTable` only maps a method and a path to a page, and each page class serves one route (3.3). `PenaltyOwingInstalmentsDueSource` only adds unpaid penalty. `TransactionalPoster` only runs the posting it wraps inside a `PostingTransaction` | A change to the routing, one page, the bank list, the penalty source or the transaction boundary touches one class |
| **OCP** | A new bank is one adapter and one `StatementAdapters` entry; `CompositionRoot` no longer changes (3.2). A new page is one `PageHandler` class and one `route` line; `TellerWebServer` no longer changes (3.3), and the new-loan pages of PR #35 were added that way, with two `route` lines in `MicroLendApplication` (`35b6ef7`). Penalty was added to what is owed by wrapping the schedule source, not editing it. A schema version is one entry in `VERSIONS` (3.5); version 6 was added so (PR #39). The posting transaction was added as a decorator; `CoreRepaymentPoster` kept its code (PR #29) | The bank, page and penalty extensions edited no existing behaviour, and their tests passed unchanged |
| **LSP** | `PenaltyOwingInstalmentsDueSource` honours `InstalmentsDueSource`: the same instalments in the same order, an empty list passed through, only the oldest instalment's penalty raised. Both adapters behave alike behind `StatementAdapters.open` | Posting and end of day use the decorated source with no change; `PenaltyOwingInstalmentsDueSourceTest` covers the empty and zero-penalty cases |
| **ISP** | `origination` declares two small roles, `LoanBook` (one abstract method, `open`, and since PR #48 the default `atomically`) and `BorrowerHistoryLookup.historyOf`, rather than a loan data-access object | `LoanOriginationServiceTest` runs on small in-memory doubles, with no database; the default `atomically` runs the work as it is, so those doubles did not change with PR #48 |
| **DIP** | `origination` owns `LoanBook` and `BorrowerHistoryLookup`; `persistence` implements them (`SqliteLoanBook`, `SqliteBorrowerHistory`); only `CompositionRoot` builds the graph, including the loan-id supplier. `LoanBook.atomically` (DEF-048, PR #48) keeps the rule: `origination` declares it, `persistence` implements it with one write transaction, and the default runs the work as it is. `ledger` owns `PostingTransaction` and `persistence` implements it (`SqlitePostingTransaction`, PR #29), so the ledger holds no SQL | `ArchitectureTest.domainDoesNotDependOnInfrastructure` covers `origination` and `ledger` |

### 6.5 Deviations from the M1 and M2 design

| Deviation | Earlier design | Built | Technical justification |
|---|---|---|---|
| Where loan creation lives | M1 section 3.3 allows `origination -> products`; the M2 document (section 1.1) described `origination` as depending only on the kernel, true while it held only the rules | `LoanOriginationService` in `origination`, depending on `products` (`ProductCatalogue`, `LoanProduct`, `Schedule`) | The burden ratio (BR-04) needs the new loan's instalment, and opening the loan needs its schedule (M1 section 3.4). No `products -> origination` dependency exists, so no cycle forms (C-03 holds) |
| The loan's rate | Schedule at the product rate (M2, DEF-025) | `loan.annual_rate_bp` stores base rate plus spread (schema version 3, PR #19), and the schedule is generated at that rate through the five-argument `generateSchedule` (C-3, PR #41) | The rate is fixed for the loan's life (BR-17), so it belongs with the loan, not only the product |
| Paid-to-date (T-01) | M2: every instalment due returned as fully owed | `ScheduleInstalmentsDueSource` deducts the ledger's interest and principal repayment totals, net of reversals, oldest instalment first, and omits instalments paid in full (Hassan Khalid; PR #41) | Decision D-01 applied to what the ledger records as repaid; advance credit is not yet read back (DEF-053, open) |
| Disbursement credit leg | `PRINCIPAL_DISBURSEMENT` only | New `EntryType.DISBURSEMENT_PAYOUT`, credit | Without a credit leg a disbursement cannot balance (BR-23); the same reasoning as `PENALTY_INCOME` at M2 |
| Penalty owed to posting | M2: a `PenaltyLookup` per instalment given to `ScheduleInstalmentsDueSource`; M3 plan item `PenaltyLookup` | Decorator `PenaltyOwingInstalmentsDueSource` puts the loan's unpaid penalty on the oldest instalment | Penalty is accrued per loan (one `PENALTY_ACCRUAL`/`PENALTY_INCOME` pair per loan and date), so no per-instalment figure exists to look up; wrapping the source avoided editing another member's class. `PenaltyLookup.NONE` remains the default in `ScheduleInstalmentsDueSource` |
| SQLite journal mode | M1 section 3.6: `BEGIN IMMEDIATE` and a busy timeout (default rollback journal) | Write-ahead logging, `synchronous` `FULL` (PR #23) | Measured locally: QR-01 median 45.4 s with 9 failed tasks before, 19.3 s with none after; no task has failed in any CI run since (4.4); a committed write still survives power loss |
| Index on the ledger | M1 section 3.7 names no index; schema versions 1 to 5 had none on `ledger_entry (loan_id)` | Schema version 6 adds `ledger_entry_loan` (PR #39) | Without it each loan's ledger read scanned the whole table, and QR-01 failed in CI (DEF-051); with it the median is 5.2 to 11.1 s (4.4). Version 6 only adds the index, so no ledger row is touched (QR-05) |
| Posting transaction | M1 section 3.6: each account's work in one `BEGIN IMMEDIATE` transaction; M2: the ledger write and the loan save were two transactions | `TransactionalPoster` runs each posting through the `PostingTransaction` role, which `SqlitePostingTransaction` implements; the loan and ledger repositories join its transaction (Tughral Hussain; PR #29) | The role is declared in `ledger`, so the ledger stays free of SQL, and the transaction is a decorator, so `CoreRepaymentPoster` was not changed; a second process now waits for the write lock instead of losing an update (DEF-022) |
| Import audit line | RTM FR-31 design element "import job (per file)" | `CompositionRoot.importStatement` writes one `ImportAuditLine` per file, completed or refused (PR #24); the `import` mode prints it when the run ends | A file refused before the job exists (an unknown bank, a missing column) must still leave a line; only the root sees both outcomes |
| Bank dispatch | M2: a shared adapter base class "when a third bank is added" | `StatementAdapters` lookup table now; the about 20 repeated lines inside the two adapters stay | The table removed the literal conditionals PMD reported; the base class still waits for a third bank, as M2 reasoned |
| Double reversal on upgrade (DEF-023) | Migration fails with a generic error | The version-2 step names each entry reversed more than once and changes nothing (PR #32; red `fbdf780`, green `d2323e9`) | Removing a ledger reversal automatically would break BR-24; a person decides |
| Web request handling | `TellerWebServer` routes, parses and renders | Route table and one `PageHandler` class per page (C-1, PR #25, 3.3) | Tughral Hussain's PR #25 uses a route table rather than a web framework (no new dependency), copy-on-write maps instead of locks, and the table's duplicate check to protect the built-in pages |
| Write-off | Write-off listed, not posted (T-03) | `LoanAccount.writeOff` and the balanced `WRITE_OFF` debit / `PRINCIPAL_WRITTEN_OFF` credit pair, schema version 4 (C-2, PR #26); the engine posts it (I-07, PR #31, merged 6 Dec): `DailyResultStore` gains `account` and a six-argument `record` that also takes the written-off account, the five-argument `record` stays as a default method so its callers did not change, and `SqliteDailyResultStore` saves the loan's new status with its snapshot and ledger lines in one transaction | Tughral Hussain followed the event-debit / counterpart-credit pattern of disbursement and penalty accrual; the written-off account keeps its outstanding principal as the amount written off. PR #31 was held as a draft until paid-to-date existed, because without it a loan paid on time would reach 180 days past due and be written off; paid-to-date merged with PR #41, and PR #31 adds a test that an on-time payer is not written off (`c3222b7`). Advance credit is still not read back, so FR-25 stays partial (DEF-053) |

## 7. Final documentation

### 7.1 Setup and run

Needs JDK 21 (the Gradle toolchain is pinned and no resolver is configured) and nothing else; the wrapper fetches Gradle and the dependencies on first use. Commands for Windows; on Linux or macOS use `./gradlew`.

| Purpose | Command | Output |
|---|---|---|
| Build: compile, tests, Checkstyle, JaCoCo report | `.\gradlew.bat build` | `build/reports/tests/test/`, `build/reports/jacoco/test/html/`, `build/reports/checkstyle/` |
| Coverage gate (branch >= 60%) | `.\gradlew.bat coverageGate` | fails the build below 60% |
| Mutation testing | `.\gradlew.bat pitest` | `build/reports/pitest/index.html`, `mutations.xml` |
| QR-01 and QR-06 evidence (takes minutes; PR #23) | `.\gradlew.bat qrEvidence` | timings in the test output; `build/reports/tests/qrEvidence/` |
| PMD report | `.\gradlew.bat --init-script config/pmd-init.gradle pmdMain` | `build/reports/pmd/` |
| One test class | `.\gradlew.bat test --tests "pk.edu.giki.microlend.EndToEndTest"` | |
| Demonstration products | `.\gradlew.bat run --args="seed-demo"` | "Demonstration products added: 3" on a new database, 0 if present |
| Teller interface | `.\gradlew.bat run` | `http://127.0.0.1:8080` (loopback only); new-loan page `http://127.0.0.1:8080/loans/new` |
| Bank statement import (the server may run, DEF-022 fixed by PR #29) | `.\gradlew.bat run --args="import HBL statement.csv"` | posted count, refused duplicates and the file's audit line |
| Submission PDFs | `cd docs`, `npm install`, `npm run build` | `docs/*.pdf` (needs `pandoc` on the path) |

The database is the file `microlend.db` in the working directory, created and migrated to schema version 6 on first start; deleting it starts from an empty system.

### 7.2 Where the documentation lives

| Topic | Where |
|---|---|
| Overview, build and run, branching, commit convention, team | `README.md` (brought to M3 in `dee32b5`: every command, the CI steps, all `qa/` records, modules and M3 leads per member) |
| Pattern rationale: problem, participants, rejected alternatives | M1 section 5 (plan); M2 section 2 (as built, with class views); section 6.3 here (final changes) |
| Concurrency design and its tests | M1 section 3.6; M2 section 4; section 4 here |
| Business rules BR-01 to BR-43 (frozen) | `docs/business-rules.md` |
| Requirements traceability | `qa/rtm.md` (version 3.2, `develop` at `4cbd7ef`) |
| Defects and CAPA (DEF-001 to DEF-055, CAPA-001 to CAPA-013) | `qa/defect-log.md` |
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
| 3 | Loan creation and schedule | The new-loan page, `http://127.0.0.1:8080/loans/new` (PR #35) | An approval with grade, capped amount and rate (BR-09, BR-10), and its schedule at that rate (Factory Method, C-3); a rejection with its reason (BR-08) | Muhammad Ibrahim, Hassan Khalid |
| 4 | Teller posting | `http://127.0.0.1:8080`, pay the first instalment and no more: an overpayment becomes advance credit, which is not read back when the next instalment falls due (DEF-053) | Allocation penalty -> fees -> interest -> principal (BR-18); a refused posting (zero amount) answered with its reason, not a stack trace; the Decorator chain in `CompositionRoot` | Tughral Hussain |
| 5 | End of day | End-of-day page for a date after the second due date | Days past due, classification, penalty pair, re-run records nothing (BR-33) | Muhammad Ibrahim |
| 6 | Statement and portfolio | No page on `develop`: the statement page, the DEF-028 fix and the portfolio report are on PR #36, which was not merged for M3 (1.5). `.\gradlew.bat test --tests "pk.edu.giki.microlend.reporting.StatementRendererTest"` exercises the renderer | The statement for a date range (FR-28). The portfolio report (PAR30, provision coverage and collection efficiency, BR-36 to BR-38) and its CSV export (FR-29, FR-30, FR-32) are not delivered | Hassan Khalid |
| 7 | Bank import | `run --args="import HBL <file>"` twice; the server may stay up (DEF-022, PR #29) | Adapter; the second import refuses every row as a duplicate (BR-25); each run prints its file's audit line (FR-31, PR #24; 4.5) | Muhammad Ibrahim |
| 8 | Concurrency and faults | `.\gradlew.bat test --tests "pk.edu.giki.microlend.EndOfDayFaultInjectionTest"`; the `qr-evidence` CI artifact of the final build | Two injected failures handled; QR-01 and QR-06 results (4.4) | Muhammad Ibrahim |
| 9 | Repository evidence | A pull request's commits and its CI run | Red, green and refactor commits; CI warnings for the TDD trail | Each member, own PR |

For step 7, Muhammad Ibrahim prepares the statement file at the demonstration with the loan id shown in step 3. Loan ids are generated (`LN-` and eight random characters), so the test-resource statements, which name LN-1, cannot be reused.
