# MicroLend — AI Usage Log (Milestone 3)

Required by the joint-project guidelines §9. Same columns as the M1 and M2 logs
(`qa/m1-ai-usage-log.md`, `qa/m2-ai-usage-log.md`). Entries are added on the day of the
work; the commit history corroborates the dates.

| # | Date | Tool | Purpose | Prompt / activity summary | Material adopted | Modifications made | Verification |
|-|----|----|----|-----|-----|-----|-----|
| 1 | 2026-12-03 | Claude Opus 5.5 (Claude Code) | Plan M3 from the guidelines rubric and the open defects | Map each M3 rubric criterion to the repository state at `m2-baseline`; split the open defects by module owner; define the interfaces the three members build against | `docs/planning/m3-plan.md` (PR #16); issue #17 (Tughral Hussain) and issue #18 (Hassan Khalid) | Muhammad Ibrahim chose that each owner builds their own module, set the dates and the INS-01 handling, and kept the SE431 lead rotation from decision D-05 | Every item checked against `qa/defect-log.md`, `docs/planning/team-decisions.md` and the RTM requirement IDs |
| 2 | 2026-12-03 | Claude Opus 5.5 (Claude Code) | Loan creation (I-03, contract C-4): application to schedule to disbursement | Red tests first for the service, schema version 3, the transactional loan book and the borrower history; then the code; then the production wiring and an end-to-end test | Red `3fab554`, green `1bca7b9`; red `12d5869`, green `158f898`: `LoanOriginationService`, `Borrower`, `NewLoanRequest`, `BorrowerHistory`, `OpenedLoan`, `OriginationOutcome`, `LoanBook`, `BorrowerHistoryLookup`; `SqliteLoanBook`, `SqliteBorrowerHistory`, `DemoData`; schema version 3; `EntryType.DISBURSEMENT_PAYOUT`; `EndToEndTest` | Muhammad Ibrahim decided: the burden estimate is the first instalment at base rate, and none for an amount outside the band (documented in the service); the regular instalment of an active loan is its smallest one; the demonstration product terms; the loan rate is stored at base plus spread while the schedule waits for contract C-3 (DEF-025) | `./gradlew build` with 513 tests, 0 failures, Checkstyle 0; the version 2 to 3 upgrade keeps rows, reversal links and the reverse-once index (`SchemaVersion3Test`) |
| 4 | 2026-12-03 | Claude Opus 5.5 (Claude Code) | `LoanAccount.writeOff` and the balanced write-off posting (contract C-2, T-03, BR-32) | Red tests first for the account transition, the ledger pair and a schema upgrade; then the code | Red `67d5494`, green `695cb2e`: `LoanAccount.writeOff`, `WriteOffPosting`, `EntryType.PRINCIPAL_WRITTEN_OFF`, schema version 4 | Tughral Hussain chose the pair (`WRITE_OFF` debit, `PRINCIPAL_WRITTEN_OFF` credit), following the existing event-debit / counterpart-credit pattern of disbursement and penalty accrual, and that the written-off account keeps its outstanding principal as the amount written off | Full build 531 tests, Checkstyle 0; `SchemaVersion4Test` upgrades a real version 3 database and round-trips the pair through `SqliteLedgerRepository` |
| 5 | 2026-12-03 | Claude Opus 5.5 (Claude Code) | Write the BR-22 rebate to the ledger on payoff (DEF-013, CAPA-006, T-04) and the BR-19 change-log row (DEF-016) | Red tests first through `CoreRepaymentPoster` with a non-zero and a zero rebate, and a schema upgrade test; then the code | Red `6d1330f`, green `c7640e5`: `EntryType.REBATE_REFUND_DUE`, rebate pair in `CoreRepaymentPoster.linesFor`, schema version 5; `b1da6a7` change-log row; after Muhammad Ibrahim's review, `cd01e80` (the zero-rebate test asserts the payoff was posted), `8ec7e00` (Javadoc) and `5dc28ab` (D-03 and T-05: the settlement quote collects remaining interest before the rebate refunds it) | Tughral Hussain chose to treat the BR-22 rebate as a refund owed to the borrower (BR-22 says 'refunded'): an `INTEREST_REBATE` debit balanced by a `REBATE_REFUND_DUE` credit, following the write-off pair | Full build 535 tests, Checkstyle 0; the posting balances in the new payoff test |

## Declaration for Milestone 3

> Each member named below has read, understood and verified the material credited to them, can explain and defend the design decisions and code it contains, and reviewed and modified any AI-assisted content where needed.

- **Muhammad Ibrahim — 2023446**
- **Hassan Khalid — 2023242**
- **Tughral Hussain — 2023532**

## Team rules for AI use

Unchanged from M1: generated code enters the repository only through the module owner; no generated test is accepted without reading what it asserts; business rules and thresholds are the team's decisions; entries are added when the work happens; anything a member cannot explain is rewritten or withdrawn before submission.
