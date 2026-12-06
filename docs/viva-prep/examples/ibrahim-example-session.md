> **Example only.** Written by an AI assistant on 6 Dec 2026 to show the format of a self-run dry-run Q&A. The answers below are illustrative, written by the assistant, not given by Muhammad Ibrahim. This is not a record of a Q&A; his real session and scorecard go in `docs/viva-prep/README.md` when he holds it.

# Example self-run dry-run Q&A: Muhammad Ibrahim

**Set-up of a self-run session.** The member opens his own AI assistant in the repository on `develop`, pastes the prompt from `docs/viva-prep/README.md`, and answers from memory. The assistant is both examiner and judge; nobody else takes part. The assistant judges each answer against the code, not against the wording of the pack.

**Code basis for this example.** `develop` after PR #47 (DEF-049) and PR #48 (DEF-048), both merged on 6 Dec 2026. Paths are relative to `src/main/java/pk/edu/giki/microlend/` or `src/test/java/pk/edu/giki/microlend/`.

---

## Questions

### 1. Origination, from request to database

**Q.** Walk me through what happens when a new loan request reaches `origination`, up to the moment the loan is in the database.

**A (illustrative).** `LoanOriginationService.originate` finds the product, and if the code is unknown it throws. Then it reads the borrower's history, builds a `LoanApplication` and runs the standard evaluator, which checks the five rules in BR order and stops at the first failure. If all pass, the applicant gets a risk grade, the amount is capped by the grade, and the rate is the product's base rate plus the grade's spread in basis points. The product generates the schedule at that rate, and `SqliteLoanBook.open` writes the customer, the loan, the instalments and the balanced disbursement pair in one transaction. A rejection writes nothing.

**Judge: Solid.** Correct order and correct detail. One thing to add since PR #48: the decision and the opening now run inside `book.atomically(...)` (`origination/LoanOriginationService.java:58`), so everything from the history read to the insert is one write transaction. Code: product lookup `LoanOriginationService.java:55-57`; evaluator `:63-65` and `origination/EligibilityEvaluator.java:52-59, 68-75`; grade, cap and BR-10 minimum `EligibilityEvaluator.java:76-87`; rate `LoanOriginationService.java:71-72`; opening `persistence/SqliteLoanBook.java:53-70`.

### 2. The burden ratio (BR-04)

**Q.** How is the burden ratio computed, and which rate is used for the new loan's instalment?

**A (illustrative).** Existing monthly instalments plus the new instalment, divided by monthly income, times 100, rounded up to two decimals so 40.001% cannot pass as 40.00%. The new instalment is the first instalment of the schedule at the applicant's graded rate, because that is what they will actually pay.

**Judge: Partly right.** The formula and the `RoundingMode.UP` choice are right (`origination/LoanApplication.java:77-81`; the 40% limit is `origination/BurdenRatioRule.java:19, 36`). The rate is wrong: the grade is not known yet when BR-04 runs, because the grade itself depends on the burden. The instalment is the first instalment of a no-grace schedule at the product's **base** rate (`LoanOriginationService.java:103-114`; the call at `:112` passes no rate). Also missed: outside the product band no instalment is estimated (`:108-111`), so the band rule gives the rejection reason (business rules change log 1.3, DEF-041).

### 3. DEF-048: two applications at once

**Q.** Your pack listed DEF-048 as a weak spot. What was the bug, and how did PR #48 fix it?

**A (illustrative).** Two applications from one customer could run at the same time, both read a history with one active loan, both pass BR-03, and the customer ended up with three active loans. Now `originate` wraps the decision and the opening in `LoanBook.atomically`. `SqliteLoanBook` implements it with `database.write`, which starts `BEGIN IMMEDIATE` before the history is read. The history read and `open` join that transaction because the database keeps the open connection in a thread-local. The second application waits on the write lock, then reads the first one's loan and is rejected. The test runs two applications from a customer who already holds one loan and checks only one is approved.

**Judge: Solid.** Matches the code: `LoanOriginationService.java:58`; `persistence/SqliteLoanBook.java:72-80`; joining through `persistence/SqliteDatabase.java:59-63` (read) and `:82-85` (write), `BEGIN IMMEDIATE` at `:88`. BR-03 allows at most two active loans including the new one (`origination/ActiveLoanLimitRule.java:12-17`). Test: `persistence/SqliteLoanBookTest.java:163-193`, which asserts one approval and two active loans.

**Follow-up: why not a Java lock per customer, like the `LockRegistry` you use for accounts?**

**A (illustrative).** A lock in memory only covers one process. The web server and the command-line modes can open the same SQLite file, so the guard has to be in the database. `BEGIN IMMEDIATE` covers every process. The cost is that every application, even one that is rejected, takes the write lock for a moment.

**Judge: Solid.** Correct, and the cost is stated honestly. `LockRegistry` is per process (`common/LockRegistry.java:17-30`).

### 4. End of day for one loan

**Q.** What does the end-of-day engine do for one loan on one business date?

**A (illustrative).** One task per active loan goes on a fixed pool of four threads. The task takes the loan's lock from the shared `LockRegistry`, skips the loan if its last snapshot is this date or later, reads what is owed, works out days past due, the classification, the penalty since the last run, and whether to write off. Then it records the snapshot, the balanced penalty pair and any write-off in one `record` call, which is one SQLite transaction. If the classification moved it returns a change event. The lock is released in `finally`.

**Judge: Solid.** Code: pool and one task per loan `delinquency/EndOfDayEngine.java:88-100`; lock and skip `:103-109`; calculations `:110-117`; record `:120`; change event `:123-126`; unlock `:128-130`; one transaction `persistence/SqliteDailyResultStore.java:101-123`.

### 5. Penalty catch-up

**Q.** End of day did not run for four days. What happens on the next run?

**A (illustrative).** The penalty is cumulative-minus-cumulative: penalty owed up to today minus penalty owed up to the last run, per instalment. So the next run accrues exactly four days. A loan never processed uses `LocalDate.MIN` as its last run. The 10% cap applies to the cumulative figure, so the gap cannot push it over the cap.

**Judge: Solid.** Code: `delinquency/PenaltyAccruer.java:73-89`; `NO_PREVIOUS_RUN` at `:24`; cap `:39-48`; the engine passes the last snapshot's date at `EndOfDayEngine.java:113-114`. Test: `delinquency/EndOfDayEngineTest.java:118` (`catchesUpSkippedDates`).

### 6. DEF-049: a loan closed during the run

**Q.** DEF-049 was also on your weak-spot list. What was it, and where is the fix?

**A (illustrative).** `run` lists the active loans first, and a teller could pay a loan off before its task started, so it still got a snapshot and penalty. Now the engine reads the loan's status again under the account lock before it computes anything, and skips it if it is closed.

**Judge: Partly right.** The bug is right. The fix is not in the engine: the engine still lists first (`EndOfDayEngine.java:93-94`) and still computes the penalty before recording. The status is read again inside `SqliteDailyResultStore.record`, after `BEGIN IMMEDIATE`, together with the existing-snapshot check (`persistence/SqliteDailyResultStore.java:38, 103-108, 141-149`). `record` then returns false and writes nothing, and the engine counts the loan as already recorded (`EndOfDayEngine.java:120-122`; `delinquency/DailyResultStore.java:45-47`). Tests: `persistence/SqliteDailyResultStoreTest.java:231` (`closedLoanIsNotRecorded`) and `:243` (`loanClosedAfterListingIsLeftAlone`).

**Follow-up: why not check the status in the engine under the account lock, as you described?**

**A (illustrative).** The account lock is in memory and only covers this process. A payment from another process, such as the command-line import, does not take it. Inside the `BEGIN IMMEDIATE` transaction, no other writer in any process can change the loan between the check and the insert.

**Judge: Solid** for the follow-up. That is the reason the check sits next to the existing-snapshot check in the same transaction.

### 7. Adapter roles

**Q.** Name the GoF roles of your Adapter in the code.

**A (illustrative).** The Target is `RepaymentSource` with `nextBatch()`; an empty batch means the statement is finished. The Adaptee is Commons CSV's `CSVParser`. The Adapters are `HblStatementAdapter` and `McbStatementAdapter`, which implement the target and hold a parser. The Client is `StatementImportJob`, which only sees a `RepaymentSource` and a `RepaymentPoster`.

**Judge: Solid.** Code: `ledger/importing/RepaymentSource.java:15-23`; `ledger/importing/HblStatementAdapter.java:43, 59, 71-82`; `ledger/importing/StatementImportJob.java:26-42`.

**Follow-up: why not a Class Adapter?**

**A (illustrative).** `CSVParser` is final, so it cannot be extended, and Java has single inheritance. Holding the parser also keeps its whole API out of our type; callers only see `nextBatch()`.

**Judge: Solid.** Matches M2 §2.3 (`docs/M2-SE423-Architecture-Implementation.md:350`). The parser is a private field at `HblStatementAdapter.java:59`.

### 8. A statement refused part-way

**Q.** An HBL file has three rows. Rows 1 and 2 are good; row 3 names a loan that does not exist. What is in the database afterwards?

**A (illustrative).** Nothing. The import is all or nothing: the adapter reads the whole file first, so if any row fails, none of the rows is posted.

**Judge: Wrong.** That is the rule for a **malformed** file, where the adapter refuses during translation and returns no batch (`ledger/importing/HblStatementAdapter.java:93-118`). Row 3 here is well formed; it is refused by the **poster**, after rows 1 and 2 were already posted, each in its own transaction. `StatementImportJob` lets that exception stop the import, and the rows before it stay posted (`StatementImportJob.java:18-24, 54-68`). `CompositionRoot.importStatement` writes an audit line saying how many rows were posted before the refusal (`CompositionRoot.java:147-151, 171-175`). Re-importing the corrected file refuses rows 1 and 2 as duplicates (BR-25). Test: `StatementImportWiringTest.java:172-183` (`refusalPartWayRecordsWhatWasPosted`), which expects "refused after posting 2".

### 9. Your two Decorators

**Q.** Explain `LockingPoster` and `PenaltyOwingInstalmentsDueSource`, and where each sits in its chain.

**A (illustrative).** `LockingPoster` takes the loan's lock from the shared registry, calls the wrapped poster, and unlocks in `finally`. It is wired innermost, directly around `CoreRepaymentPoster`, so the lock covers only read-allocate-write and not auditing or timing. `PenaltyOwingInstalmentsDueSource` wraps the schedule source and adds the unpaid penalty from the ledger to the oldest instalment, so the BR-18 waterfall pays penalty first.

**Judge: Partly right.** Both behaviours are right (`ledger/LockingPoster.java:33-43`; `PenaltyOwingInstalmentsDueSource.java:50-62`, wired at `CompositionRoot.java:141-142`). The wiring is out of date: `LockingPoster` now wraps `TransactionalPoster`, which wraps `CoreRepaymentPoster` (`CompositionRoot.java:102-106`). So the lock is taken **before** the posting transaction starts, the same order the engine uses (lock at `EndOfDayEngine.java:103-104`, then `BEGIN IMMEDIATE` in `record`). The class comment at `LockingPoster.java:14-16` still says "directly around `CoreRepaymentPoster`". Auditing, timing and the idempotency claim are still outside the lock (`CompositionRoot.java:109-114`). Also missed: unpaid penalty is accruals minus penalty repayments, each net of reversals (`PenaltyOwingInstalmentsDueSource.java:64-79`).

### 10. Your refactoring (PR #22, SA-16)

**Q.** What smell did you remove in PR #22, which refactorings did you use, and how did you show behaviour did not change?

**A (illustrative).** PMD's `AvoidLiteralsInIfCondition`, SA-16 and DEF-017. `CompositionRoot.importStatement` chose the adapter with an if/else on "HBL" and "MCB". I used Move Method to put the bank choice into `ledger.importing.StatementAdapters`, and Replace Conditional with Lookup: a map from bank code to the adapter's constructor reference. The same for HBL's CR/DR, and the tenure literal became a named constant. Before that, a separate test commit added characterisation tests for an unknown bank and a missing bank. The refactor commit changed no test, all tests passed, and PMD went from 122 to 117 findings.

**Judge: Solid.** Code: `ledger/importing/StatementAdapters.java:22-24, 40-48`; `HblStatementAdapter.java:52-53, 120-126`; `origination/LoanApplication.java:23, 41`; the single call at `CompositionRoot.java:165`. Commits `0c0f6b8` (tests) then `bc91e52` (refactor, figures in its message), merged as `716f0c8`. Tests: `StatementImportWiringTest.java:123, 130, 141`.

**Follow-up: why not a `switch` expression?**

**A (illustrative).** A switch still has one literal per bank in a conditional that you edit for each new bank, which is the smell. With the map, a new bank is one adapter class and one entry, and the unknown-bank message lists the banks from the map itself, so it cannot go out of date.

**Judge: Solid.** The message is built from `BY_BANK.keySet()` at `StatementAdapters.java:44-45`. Worth adding the trade-off: the bank is still a string at the boundary, so a typo is refused at run time, which the characterisation tests pin.

### 11. Proving the four threads run in parallel

**Q.** How does your test prove the four threads really run at the same time, without `Thread.sleep`?

**A (illustrative).** The instalment source counts down a latch of four and then waits on it. A task can only get past the wait when all four tasks are inside at the same time. If not, it times out after five seconds and throws, so the run reports failures. A second test checks that the store is only touched while the loan's lock is held, and counts unlocked calls, which must be zero.

**Judge: Solid.** Code: `delinquency/EndOfDayEngineTest.java:171-190` (latch of `POOL_SIZE`, `await(5, SECONDS)`, asserts no failures and four recorded) and `:194-202` (`unlockedCalls()` is 0).

### 12. A weak spot: BR-31 provisioning

**Q.** Where is BR-31 provisioning applied in production?

**A (illustrative).** Nowhere. `ProvisioningPolicy` has the percentages and a unit test, but no production class calls it. End of day does not compute provisions, and the portfolio report that would use them (FR-30) is on Hassan's PR #36, which is not merged.

**Judge: Solid.** A search of `src/main` finds only the class declaration (`delinquency/ProvisioningPolicy.java:12`). Saying this plainly is the right answer.

---

## Explain-it-yourself round

**Task.** Explain the delinquency module (end of day) from start to finish in your own words.

**Explanation (illustrative, 213 words).** End of day runs once per business date. The engine asks the store for the active loans and puts one task per loan on a fixed pool of four threads; the pool is created for the run and shut down at the end. Each task takes that loan's lock from the same `LockRegistry` the teller chain uses, so a payment and end of day never interleave on one loan. It reads the last snapshot. If that is today or later, it skips the loan, which makes a repeated run harmless. Otherwise it reads what the loan owes through the instalment source, including unpaid penalty. From that it works out days past due from the oldest unpaid instalment, the classification band, and the penalty since the last run: 0.05% a day on overdue principal, capped at 10%. If the loan is more than 180 days past due it is written off. Everything for that loan is saved in one SQLite transaction: the snapshot, the penalty accrual and income lines, and the write-off. If any part fails, nothing for that loan is kept, the failure is listed in the report, and the other loans carry on. At the end the engine collects all the results into one report with totals, classification changes, write-offs and failures.

**Judge: gaps.**
1. Missed the DEF-049 check: inside the same transaction the store reads the loan's status again and records nothing for a loan that is no longer active (`persistence/SqliteDailyResultStore.java:106, 141-149`).
2. Missed that the store also checks for an existing snapshot after `BEGIN IMMEDIATE`, with `UNIQUE (loan_id, business_date)` as the second line of defence (`SqliteDailyResultStore.java:103-108`). The skip in the engine alone does not stop two processes.
3. Missed how the write-off is guarded: the `UPDATE` only succeeds if the loan is still `ACTIVE` with the balance it was read with, otherwise the whole day for that loan rolls back (`SqliteDailyResultStore.java:41-42, 151-164`).
4. Did not mention classification-change events (BR-34) (`EndOfDayEngine.java:123-126`).
5. Did not say that an interrupted run throws `IllegalStateException` instead of returning a partial report (`EndOfDayEngine.java:157-160`).

---

## Scorecard (example values)

| Date | Member | Questions | Solid / Partly / Wrong | Walkthrough | Topics to revise | Notes |
|---|---|---|---|---|---|---|
| 6 Dec 2026 (example) | Muhammad Ibrahim | 12 | 8 / 3 / 1 | Covered the main flow; missed the DEF-049 status check, the in-transaction snapshot check, the guarded write-off update and BR-34 events | Partial import refusal vs malformed file (Q8); base rate in BR-04 (Q2); where the DEF-049 check lives (Q6); current posting-chain order (Q9) | Example only, not a real session. A real row also says whether the answers were given without notes and marks any assisted answer. |
