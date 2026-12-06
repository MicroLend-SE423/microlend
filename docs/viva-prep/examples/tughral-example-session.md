> **Example only.** Written by an AI assistant on 6 Dec 2026 to show the format of a self-run dry-run Q&A. The answers below are illustrative, written by the assistant, not given by Tughral Hussain. This is not a record of a Q&A; his real session and scorecard go in `docs/viva-prep/README.md` when he holds it.

# Example self-run dry-run Q&A: Tughral Hussain

The session follows the prompt in [`../README.md`](../README.md). The member's own AI assistant is both examiner and judge, and nobody else is involved. The examiner asks one question at a time. The member answers from memory. The judge checks each answer against the code, not against the wording of the prep pack.

**How to read the references.** Every file:line is on `docs/viva-prep` after the merge of `develop` (commit `9423fec`, which includes PRs #42, #47 and #48). Some lines have moved since the prep pack was written, so the numbers here do not always match the pack. `main:` means `src/main/java/pk/edu/giki/microlend/` and `test:` means `src/test/java/pk/edu/giki/microlend/`.

Verdicts: **Solid** (correct and complete enough for a viva), **Partly right** (the core is right but something important is missing or wrong), **Wrong** (the main claim does not match the code).

---

## Q1. Module: web

**Q (examiner).** A teller types a cash payment and presses Post. Walk me through what happens, from the HTTP request to the page the teller sees.

**A (illustrative).** The form is POSTed to `/repayments`. `TellerWebServer` reads at most 8 KiB of the body plus one byte. If the body is larger, it answers 413 without decoding it. Otherwise it decodes the form and passes it to the `RouteTable`, which finds `RepaymentPage`. The page checks the amount against the teller limit and allows at most two decimals. It parses the loan id and the date, then builds a cash `RepaymentCommand`. It calls the teller chain inside `OperatorContext.runAs`, so the audit decorator knows who is posting. The teller sees a receipt, or a refusal page whose status code depends on the exception: 400, 404, 409 or 422.

**Judge.** Solid. The order and the status codes match the code. One small addition: a malformed `%` escape in the body is a 400 before routing, not a dropped connection.
- Body cap and 413: `main:web/TellerWebServer.java:40`, `:124-129`; malformed escape: `:130-137`; dispatch: `:138`.
- Boundary checks and command: `main:web/RepaymentPage.java:57-76`; status mapping: `:92-103`.
- Operator set for one posting and then cleared: `main:web/OperatorContext.java:34-41`.

---

## Q2. Module: ledger

**Q (examiner).** What does `CoreRepaymentPoster.post` do, step by step?

**A (illustrative).** It loads the loan and throws `LoanNotFoundException` if there is none. `ensureAcceptsPayment` refuses a closed or written-off loan (BR-26). The allocator splits the payment across penalty, fees, interest and principal. The settlement policy decides whether this is a payoff or creates advance credit. If the payment is more than the payoff, it is refused, because no rule says how to return the excess. It builds one `PAYMENT_RECEIVED` debit and one credit for each non-zero tier, plus the rebate pair on a payoff with a rebate. It checks that the lines balance, writes them with `appendAll`, and only then saves the loan.

**Judge.** Solid. You could also have mentioned the failure path: if the save throws a `LoanDomainException`, the core appends a reversal for every line and then rethrows.
- `main:ledger/CoreRepaymentPoster.java:72-100`; lines: `:120-137` (rebate pair `:131-135`); `requireBalanced`: `:153-163`; compensation on a failed save: `:93-98`, `:107-118`.

---

## Q3. Decorator pattern

**Q (examiner).** Explain your Decorator. Which class plays which role?

**A (illustrative).** `RepaymentPoster` is the Component interface. `CoreRepaymentPoster` is the concrete component that does the real posting. `RepaymentPosterDecorator` is the abstract decorator: it is a `RepaymentPoster` and it holds one, and its `post` just forwards. Each concrete decorator (audit, timing, idempotency, locking, transaction) overrides `post`, adds one behaviour and calls `super.post`. Only the composition root assembles the chains, so the teller path and the import path can use different combinations.

**Judge.** Solid.
- Abstract decorator, wrapped poster null-checked once, default forwarding: `main:ledger/RepaymentPosterDecorator.java:14-37`.
- Chains built: `main:CompositionRoot.java:102-114`.

---

## Q4. Follow-up: why not X?

**Q (examiner).** Why not a simpler pipeline, a `List<PostingStep>` run in a loop?

**A (illustrative).** Most of these behaviours wrap the call; they are not separate steps before or after it. Locking takes the lock and releases it in a `finally`. The transaction begins and then commits or rolls back. The idempotency guard claims the reference and releases it only if the posting failed. Timing records in a `finally`, even when the posting throws. A flat list of steps cannot express "around, with try/finally" unless each step calls the next, and then it is a Decorator again, only less explicit. The cost of Decorator is that order comes from nesting and is easy to get wrong, so the order is tested through the composition root.

**Judge.** Solid. Each "around" claim matches the code. Be careful to present this as your own reasoning: the M1 document only records inheritance and Proxy as rejected alternatives.
- `main:ledger/LockingPoster.java:37-42`; `main:persistence/SqliteDatabase.java:86-101`; `main:ledger/IdempotencyGuardPoster.java:42-51`; `main:ledger/TimingPoster.java:34-42`.

---

## Q5. Decorator order

**Q (examiner).** Does the order of the decorators matter? Justify the order in each chain.

**A (illustrative).** Yes. On the import chain the idempotency guard is outermost, so a duplicate is refused before it is timed, locked or posted. On the teller chain audit is outermost, so every attempt is journalled, even one with no operator named, which gives a complete FR-31 trail. Timing sits outside locking, so the measurement includes waiting for the lock, which is what the teller experiences. Locking sits outside the transaction.

**Judge.** Partly right. The order and the reasons for idempotency, timing and locking are correct. The audit claim is wrong:
- A posting with no operator is refused **before** the `try`, so no audit line is written for it: `main:ledger/AuditLoggingPoster.java:41-46` (the `try` starts at `:48`).
- Only refusals that are a `LoanDomainException` are journalled: `:52-55`. An unexpected runtime exception passes through with no audit line. This is weak spot 5 in your pack.
- What the code does: the order is set at `main:CompositionRoot.java:102-114`, and `test:CompositionRootTest.java:98-105` checks that a duplicate import is refused before it is timed (`timings().size()` stays 1).

---

## Q6. Follow-up: why not X?

**Q (examiner).** Why is `LockingPoster` outside `TransactionalPoster`? Why not the other way round?

**A (illustrative).** If the transaction were outside, a thread would take SQLite's database-wide write lock with `BEGIN IMMEDIATE` and then wait for the JVM account lock. Meanwhile the thread that holds the account lock would be waiting for SQLite's write lock. Both stall until the 5-second busy timeout, and one fails with `SQLITE_BUSY`. With the account lock outside, only one thread per loan reaches `BEGIN IMMEDIATE`, and the write lock is held only for the actual read, allocate and write, not while queuing behind other tellers. The end-of-day engine uses the same order: account lock first, then its own transaction.

**Judge.** Solid. Say honestly that no test runs the reversed order, so this is reasoning from the code, not a measured result.
- Order: `main:CompositionRoot.java:102-106`. Busy timeout: `main:persistence/SqliteDatabase.java:23`, applied at `:148`.
- End of day: account lock at `main:delinquency/EndOfDayEngine.java:103-104`, then `record` opens `BEGIN IMMEDIATE` at `main:persistence/SqliteDailyResultStore.java:103`.
- No cycle across accounts, because a caller holds at most one account lock: `main:common/LockRegistry.java:13-15`.

---

## Q7. Refactoring (SA-05, DEF-004)

**Q (examiner).** What did you refactor in PR #30, and how do you know it did not change behaviour?

**A (illustrative).** `LoanAccount.restore` and `LedgerEntry.requireValid` were long runs of null-check guards, and PMD flagged their complexity. I used Extract Method. `requirePresent(value, message)` holds each null check. In `restore`, the two status and closure-date checks became one helper, `requireClosureDateMatchesStatus`, which uses the fact that "active" must equal "has no closure date". By JaCoCo, `restore` went from 8 to 1 and `requireValid` from 6 to 2. Behaviour is unchanged: the exception types and messages are the same, the commit changed no test, and the basis-path tests that cover every path of the old code still pass.

**Judge.** Solid. The structure matches the code. The complexity numbers come from the commit message of `0e51f2f`; this session did not re-measure them.
- `main:ledger/LoanAccount.java:57-64` (`restore`), `:66-70` (`requirePresent`), `:73-81` (`requireClosureDateMatchesStatus`).
- `main:ledger/LedgerEntry.java:110-120` (`requireValid`), `:122-126` (`requirePresent`).
- Path tests: `test:ledger/LoanAccountTest.java:161-207`.

---

## Q8. Follow-up: why not X?

**Q (examiner).** Both classes now have their own private `requirePresent`. Why not one shared helper in `common`?

**A (illustrative).** They throw different exception types: `InvalidLoanAccountException` and `InvalidLedgerEntryException`. Callers and the web layer rely on those types. A shared helper would need the exception passed in, for example as a function, which costs more than the four duplicated lines save. One small trade-off: the messages that add the loan id are now built even when the value is not null. I accepted that for readability.

**Judge.** Solid.
- `main:ledger/LoanAccount.java:66-70` throws `InvalidLoanAccountException`; `main:ledger/LedgerEntry.java:122-126` throws `InvalidLedgerEntryException`.
- The eager message is visible at `LoanAccount.java:60-61` (`"... for loan " + id`).

---

## Q9. Tests you wrote

**Q (examiner).** Explain `PostingFaultInjectionTest`. How does it show QR-03?

**A (illustrative).** QR-03 says a failure during posting must leave the ledger balanced with no orphan line, tested at ten or more failure points. The test has 14. It makes the ledger writer throw an exception at each line, and makes the loan save throw. After every failure it checks that the ledger balances and that no line of the failed posting is left behind.

**Judge.** Partly right. The count of 14 is correct: postings of 3, 4 and 4 lines, plus 3 save points (`test:persistence/PostingFaultInjectionTest.java:78-88`). Two things were missed or wrong:
- **How the fault is injected.** The writer does not just throw. It replaces one line with a line for loan `LN-404`, and the real SQLite foreign key refuses it (`:115-132`). So the test exercises the real all-or-nothing `appendAll` on a real file, not a fake.
- **"No line left behind" is true in only one of the two modes.** With the bare core poster, a failed save leaves the posting's lines in place, and the test checks that every one of them has a matching reversal (`:154-163`). Only the second mode, through `TransactionalPoster` as production runs it, must leave no line at all (`:171-179`).
- You also did not mention that the loan's outstanding principal must be unchanged after every failure (`:204-205`).

---

## Q10. Money handling

**Q (examiner).** Why is money never a `double`, and what does your `Money` type guarantee?

**A (illustrative).** In binary floating point 0.1 + 0.2 is not 0.3, and small errors add up across a portfolio into a ledger that does not balance, so C-01 forbids `double`. `Money` wraps a `BigDecimal`, is immutable and refuses negative values. If you give it more than two decimals, such as 10.005, it rounds HALF_EVEN to 10.00. `equals` uses `compareTo`, so 2.5 and 2.50 are equal. In SQLite every amount is an INTEGER number of paisa.

**Judge.** Partly right. The reason for avoiding `double`, immutability, no negatives, `equals` and paisa storage are correct. The rounding claim is wrong:
- `Money.of` **refuses** more than two decimals; it does not round: `main:common/Money.java:70-73`, tested at `test:common/MoneyTest.java:34-39` (`10.005` is rejected).
- HALF_EVEN applies where the system computes a value, in `percentage`: `Money.java:120-130`, tested at `MoneyTest.java:118-125`. The `setScale` at `:78` only pads a value like `5` to `5.00`.
- Missed: `Money.of` also refuses more than 16 digits before the point, checked on the exponent so `1e10000000` is never expanded (`:66-69`, DEF-043).
- Related detail: the comment at `main:web/RepaymentPage.java:61-62` still says `Money.of` would rescale `1e10000000`. Since DEF-043 it checks that first, so your web bound is now a second guard. The comment is out of date.
- `equals`: `Money.java:175-184`. Paisa conversion with `longValueExact`: `main:persistence/Paisa.java:15-21`.

---

## Q11. Concurrency and persistence (weak spot)

**Q (examiner).** On the import chain the idempotency guard claims the bank reference before posting. What happens if the process crashes between the claim and the posting?

**A (illustrative).** Nothing bad. The claim is made in the same `BEGIN IMMEDIATE` transaction as the posting, because every repository joins the connection held in the `ThreadLocal`. If the process crashes, SQLite rolls back both the claim and the ledger lines, so re-importing the statement just works.

**Judge.** Wrong. The claim commits on its own, before the posting starts:
- The guard is outermost, outside `TransactionalPoster`: `main:CompositionRoot.java:109-111` wraps `TimingPoster(core)`, where `core` is `LockingPoster(TransactionalPoster(...))` (`:102-106`). When the claim runs at `main:ledger/IdempotencyGuardPoster.java:39`, no transaction is open on the thread.
- Even inside one, it would not join: `SqlitePaymentReferences.execute` opens its own connection with `database.connect()` (`main:persistence/SqlitePaymentReferences.java:57`), not `database.write`, so the `INSERT OR IGNORE` autocommits.
- What actually happens: after a crash the pair stays claimed although nothing was posted, and a re-import refuses the payment as a duplicate until someone deletes the row. The class says so itself: `SqlitePaymentReferences.java:18-21`. If the posting fails with an exception (no crash), the claim is released in the `finally`: `IdempotencyGuardPoster.java:47-50`.
- The answer to give: this is a known, documented limitation. The fix is to claim inside the posting's transaction once full `payment` rows are written.

---

## Q12. Append-only ledger (weak spot)

**Q (examiner).** You say the ledger is append-only. Could anyone change or delete a posted row?

**A (illustrative).** Not through the application. `LedgerEntry` is a final class with final fields and no setters. The `LedgerWriter` role has only `append` and `appendAll`, and a test checks that by reflection. `SqliteLedgerRepository` only issues INSERT and SELECT. A mistake is corrected by `CompensatingEntryService`, which appends a `REVERSAL` with a reason. The schema adds CHECKs: exactly one column is non-zero, and a reversal has a reason and the `REVERSAL` type. A unique index means an entry can be reversed only once. But there is no database trigger, so raw SQL from outside the application could still change a row.

**Judge.** Solid, including the honest limit.
- `main:ledger/LedgerEntry.java:18-26` (final fields), `:64-76` (`reversalOf` requires a reason); `main:ledger/CompensatingEntryService.java:41-45`.
- `main:ledger/LedgerWriter.java:6-21`; reflection tests: `test:ledger/LedgerImmutabilityTest.java:32-51`.
- `main:persistence/SqliteLedgerRepository.java:38-43` (INSERT and SELECT only).
- Schema: `main:persistence/SchemaMigrator.java:221-224` (CHECKs in the version 5 rebuild), `:230` (reverse-once index). Version 6 (`:239-241`) only adds a `loan_id` index.

---

## Explain-it-yourself round

**Examiner.** Explain your whole module from start to finish, in your own words, without notes.

**Illustrative explanation (about 200 words).**

> My work takes a payment from the teller screen to the ledger. `TellerWebServer` only reads the request, caps the body at 8 KiB and hands it to the `RouteTable`, which picks the page. `RepaymentPage` checks the amount against the teller limit and two decimals, builds a cash `RepaymentCommand` and calls the teller chain as the operator named on the form. The chain is a Decorator: `AuditLoggingPoster` journals the attempt, `TimingPoster` measures it, `LockingPoster` takes the loan's lock, `TransactionalPoster` opens `BEGIN IMMEDIATE`, and `CoreRepaymentPoster` does the work. The core loads the loan, refuses a closed one, allocates penalty, fees, interest and then principal, and asks `SettlementPolicy` about payoff and advance credit. It builds one debit and a credit per tier, checks they balance, writes them all at once and then saves the loan. Bank statements go through the import chain, where `IdempotencyGuardPoster` refuses a duplicate reference first. Persistence is SQLite behind interfaces the ledger owns. Money is stored as integer paisa, and the repositories join the open transaction through a `ThreadLocal` connection. The ledger is append-only, so a mistake is corrected by a reversal. End of day writes off a loan with a balanced pair in its own transaction.

**Judge: gaps.**
1. **Refusals at the counter.** You did not say what the teller sees when a posting is refused: 400, 404, 409 or 422 by exception type (`main:web/RepaymentPage.java:92-103`).
2. **The failure path.** Nothing on what happens when a write fails. In production the transaction rolls everything back (`main:persistence/SqliteDatabase.java:90-101`). Without a transaction, the core reverses every line (`main:ledger/CoreRepaymentPoster.java:93-98`, `:107-118`).
3. **Payoff details.** An excess over the payoff is refused (`CoreRepaymentPoster.java:83-88`), and a payoff with a rebate writes the `INTEREST_REBATE` / `REBATE_REFUND_DUE` pair (`:131-135`). Both are your PR #27 work and were left out.
4. **Audit, again.** "Journals the attempt" repeats the Q5 mistake. A missing operator, or a refusal that is not a `LoanDomainException`, gets no audit line (`main:ledger/AuditLoggingPoster.java:41-55`).
5. **Shared locks.** You did not say that the teller chain, the import chain and the end-of-day engine share one `LockRegistry` (`main:CompositionRoot.java:101-108`), which is what keeps a posting and end of day apart in one process.
6. **Write-off detail.** "Its own transaction" is right: `record` opens `BEGIN IMMEDIATE` and writes the snapshot, the lines and the account together (`main:persistence/SqliteDailyResultStore.java:101-118`). Note that it writes the lines one by one with `append` inside that transaction, not with `appendAll`, although the Javadoc at `main:ledger/WriteOffPosting.java:12-14` says `appendAll`. Also note `record` refuses a loan that is no longer active (`:106`).
7. **Stale comments (weak spot 1).** If asked to show the chain in the code, know which comments lag the code. `main:ledger/LockingPoster.java:14-16` still says it is "innermost, directly around `CoreRepaymentPoster`". The accessor Javadoc at `main:CompositionRoot.java:199` and `:208`, and `main:web/TellerWebServer.java:53`, omit `TransactionalPoster`. The class Javadoc of `CompositionRoot` (`:55-60`) has since been corrected.

---

## Scorecard (example values)

Copy a row in this shape into the results table in `docs/viva-prep/README.md`. The values below are examples only, not a real result.

| Date | Member | Questions | Solid / Partly / Wrong | Walkthrough | Topics to revise | Notes |
|---|---|---|---|---|---|---|
| 6 Dec 2026 (example) | Tughral Hussain | 12 | 8 / 3 / 1 | Covered the main flow; 7 gaps (refusal codes, failure path, payoff details, audit scope, shared locks, write-off details, stale comments) | Idempotency claim outside the posting transaction (Q11); what `AuditLoggingPoster` does not journal (Q5); `Money.of` refuses rather than rounds, HALF_EVEN only in `percentage` (Q10); the two modes of `PostingFaultInjectionTest` (Q9) | Example values, written by an AI assistant; not a real session. A real row also states that the member answered without notes, and marks any assisted answer. |
