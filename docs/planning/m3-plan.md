# M3 plan (Week 13): final system, refactoring, SQAP

Submission: **Monday 7 Dec 2026, 23:59 PKT** (corrected on Sun 6 Dec; this plan first said Sunday 6 Dec), both courses on Teams (two PDFs and the repository link).
The demo and individual Q&A come after submission. M3 is 50% of the project grade in each course.

Each member builds their own modules, so the individual 20% rests on their own commits.
Document lead: Muhammad Ibrahim (decision D-06). The SE431 leads return to the rotation fixed in
the M1 SE423 document, section 2, which M2 set aside under D-05: Tughral Hussain leads the SQAP and
the risk register, Muhammad Ibrahim the test execution report and the RTM, Hassan Khalid the GQM
programme and the final audit. Ibrahim drafts the documents; each lead reviews and defends theirs.

## Dates

| When (PKT) | What |
|---|---|
| Fri 4 Dec, 14:00 | Interface items merged into `develop`: `TellerWebServer` split (Tughral) |
| Fri 4 Dec, 20:00 | Interface items merged: `LoanAccount.writeOff` (Tughral), rate-aware `generateSchedule` (Hassan), schema v3 and loan creation (Ibrahim) |
| **Sat 5 Dec, 18:00** | **Code freeze.** Every M3 PR is open against `develop` with green CI |
| ~~Sat 5 Dec, 23:59~~ Sun 6 Dec, 12:00 | All M3 PRs reviewed and merged (moved; see the change below) |
| Sun 6 Dec | Measurements on the merged build, both documents, PDFs (PR #45) |
| Mon 7 Dec | PR #36 and fixes for logged defects reviewed and merged; measurements and documents redone on the merged build; `develop` into `main`, tag `m3-baseline`, submit (see the second change) |

Anything not merged by the freeze is reported in the documents as an open defect with its owner. If an
interface item is late, the member who needs it adds the smallest version under their own name and
records that in the PR.

**Change (Sat 5 Dec, 19:30 PKT; decision by Muhammad Ibrahim, team lead).** No PR was reviewed on
Sat 5 Dec, so the merge deadline moves from Sat 23:59 to Sun 6 Dec 12:00. The code freeze stands: only
work that was on an open PR by Sat 18:00 may merge. PR #41 reopens to `develop` commits that were on
PR #36 by then. Anything not merged by Sun 12:00 is reported as an open defect with its owner.

**Change (Sun 6 Dec, 21:30 PKT; decision by Muhammad Ibrahim, team lead).** The submission is Monday 7 Dec
23:59 PKT, not Sunday 6 Dec. The documents of Sun 6 Dec (PR #45) stay, and the baseline PR #46 waits. On
Mon 7 Dec only these may merge: PR #36, open since before the freeze, with fixes for its review defects
(DEF-052, DEF-054); and fixes for defects already in `qa/defect-log.md`. Each is a red-green pair, reviewed
by another member. No new features. The measurements, documents and PDFs are then redone on the merged build,
and `develop` goes into `main` as `m3-baseline`. Anything not merged is reported as an open defect with its owner.

## Rules for every PR

- Branch from `develop` as `feature/<module>-<short-name>`; PR into `develop`; one approval from another member;
  merge commit only (never squash or rebase).
- TDD trail: `test(red):` then `feat(green):` then `refactor:`. A `feat(green)` commit does not change files
  under `src/test` (CAPA-008).
- `./gradlew build` passes locally before pushing (Checkstyle 0 warnings, Javadoc on public API).
- The PR body names the defect, requirement and business-rule IDs it closes, and the red and green hashes.
- Commits are authored by the member, with their own name and email.
- Any AI-assisted work gets a row in `qa/m3-ai-usage-log.md` (tool and version, purpose, what was kept,
  what was changed, how it was checked).

## Interface contracts

| ID | Provider | Contract | Used by |
|---|---|---|---|
| C-1 | Tughral | `TellerWebServer` split into one handler class per page plus a route table, so a new page is a new class and one line in the table (also SA-18, DEF-017) | Hassan (statement and portfolio pages), Ibrahim (new-loan page) |
| C-2 | Tughral | `LoanAccount.writeOff(LocalDate writtenOffOn)`: refuses a closed or written-off loan; returns a `WRITTEN_OFF` account with that closure date. The balanced `WRITE_OFF` posting (which two entry types) is written down in the PR (T-03) | Ibrahim: the engine posts write-offs (I-07, BR-32) |
| C-3 | Hassan | `LoanProduct.generateSchedule(Money principal, int tenureMonths, LocalDate disbursement, int graceMonths, int annualRateBp)`: the schedule at the loan's own rate (DEF-025, BR-09) | Ibrahim: loan creation passes base rate plus the grade spread |
| C-4 | Ibrahim | Schema v3: `loan.annual_rate_bp` (the loan's own rate) and a `DISBURSEMENT_PAYOUT` entry type, the credit leg that balances `PRINCIPAL_DISBURSEMENT`. Loan creation writes customer, loan, instalments and the disbursement pair in one `BEGIN IMMEDIATE` transaction | Hassan: rebate and statement read the loan's rate and the disbursement line; everyone: real loans for end-to-end tests and the demo |

## Work by member

### Tughral Hussain: `ledger`, `persistence`, `web`

| Item | Closes | Done when |
|---|---|---|
| C-1 split of `TellerWebServer` | SA-18, DEF-017 (web part), DEF-004 (web part), DEF-005 (route and method literals) | Before/after PMD on `web`; `TellerWebServerTest` unchanged and passing |
| C-2 `LoanAccount.writeOff` and the `WRITE_OFF` pair | T-03 | Red/green tests in `LoanAccountTest` |
| Read, allocate and save in one `BEGIN IMMEDIATE` transaction; a two-process (or two-connection) test | DEF-011, DEF-022, CAPA-004 | The concurrent test fails without the fix and passes with it |
| `INTEREST_REBATE` line when a payoff closes the loan | DEF-013, T-04, CAPA-006 | `CoreRepaymentPosterTest` payoff case with a non-zero rebate |
| Request-body size cap and an upper bound on the amount | DEF-014, CAPA-007 | `TellerWebServerTest` oversized-body and too-large-amount cases |
| Refactor the guard-clause runs in `LoanAccount.restore` and `LedgerEntry.requireValid` | SA-05, DEF-004 | PMD complexity before and after in the PR |
| Change-log row for the BR-19 clarification | DEF-016 | Row in `docs/business-rules.md` |
| SE431 M3 lead: final IEEE 730 SQAP and final risk register (review and defend) | M1 rotation | Reviewed the sections before Sunday |

### Hassan Khalid: `products`, `reporting`

| Item | Closes | Done when |
|---|---|---|
| C-3 rate-aware `generateSchedule` | DEF-025 | Red/green test: grade C on an 18% product schedules at 21% |
| Paid-to-date: instalments already paid (ledger tier totals, oldest first, D-01) are not returned as owed | DEF-024, T-01, CAPA-010 | Test: a paid instalment is not overdue and a second payment becomes advance credit (BR-21) |
| First rebate period starts at disbursement | DEF-026 | Test with a grace period |
| Flat-rate rounding at very low rates | DEF-027 | Test: 1 bp on 1,000.00 over 36 months charges 0.30 |
| Statement balance from customer-facing lines only, tested with postings written through `CoreRepaymentPoster` | DEF-028, CAPA-011 | `StatementRendererTest` with balanced postings |
| Statement page, and a portfolio report page (PAR30, provision coverage, collection efficiency) as at a chosen business date, using C-1; CSV export if time allows | FR-28, FR-29, FR-30 (BR-39), H-10 (FR-32 optional) | A page per report; a test per page |
| Check `ResultSet.next()` in `SqliteScheduleRepository.countFor` | DEF-029 | Test for the empty result |
| Refactor the `LoanProduct` constructor and `validate` guard runs | SA-31, SA-32, DEF-030 | PMD complexity before and after in the PR |
| Golden schedules towards 30 (QR-02) | QR-02 | Count in `GoldenScheduleTest` |
| Close PR #6 (replaced by PR #11) | DEF-007 | PR closed with a comment |
| SE431 M3 lead: GQM programme, final audit and CAPA closure (review and defend) | M1 rotation | Reviewed the sections before Sunday |

### Muhammad Ibrahim: `origination`, `delinquency`, `ledger.importing`, integration, documents

| Item | Closes | Done when |
|---|---|---|
| C-4 schema v3 and loan creation (application to schedule to disbursement), with a new-loan page | I-03, FR-01 to FR-07, CAPA-010 (with Hassan) | Red/green tests; a loan created on the page appears in posting and end of day |
| Penalty owed supplied to posting, so a payment clears penalty first (built as the Decorator `PenaltyOwingInstalmentsDueSource`, PR #20, not as a per-instalment `PenaltyLookup`: penalty is accrued per loan) | BR-18, FR-13 | Test through the production wiring |
| Engine posts the write-off once C-2 exists | I-07, BR-32, FR-25 | Test: a loan past 180 days is written off once, and a re-run changes nothing |
| Two injected failure scenarios in the concurrent end of day (one loan's task fails; the database is busy) | M3 concurrency rubric | Tests show the other loans finish and a re-run completes the failed one |
| End-to-end test: application, schedule, teller posting, end of day, statement | CAPA-010 | Runs in CI |
| Named constants in `CompositionRoot.importStatement`, `HblStatementAdapter.isCredit`, `LoanApplication` | SA-16, DEF-017 | PMD before and after |
| Version-2 migration reports an existing double reversal clearly | DEF-023, CAPA-005 | `SchemaMigratorTest` case |
| `EndOfDayPerformanceTest`: 10,000 loans on 4 threads, median of 5 runs | QR-01 (I-11) | Median within 20 s and no run over 25 s, or the measured shortfall reported |
| The 50-run job for the concurrent teller and end-of-day test | QR-06 | 50 runs with no lost update or double accrual; result in the test execution report |
| Imports record one audit line per file | FR-31 (import half), TC-LED-09 | `StatementImportJob` test |
| `coverageGate` in CI | DEF-008, SCM-03 | CI log shows the gate |
| M3 documents (SE423 final system, SE431 final SQAP with test execution, GQM, risk, audit), AI log, PDFs, `m3-baseline` | all | Submitted Sunday |
| SE431 M3 lead: final test execution and coverage report, final RTM | M1 rotation | |

The Fagan inspection INS-01 has not been held, as no inspector from another team was assigned (risk R3).
It is reported as an open finding in the final audit, not carried out after the fact.

## Every member, before Sunday

- Confidential peer evaluation, including a self-evaluation (guidelines section 7).
- Read the M3 AI usage log declaration that names you.
- Be able to explain, without notes, your module, your pattern, your refactoring and the tests you wrote.
