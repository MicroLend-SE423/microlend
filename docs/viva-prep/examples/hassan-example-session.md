> **Example only.** Written by an AI assistant on 6 Dec 2026 to show the format of a self-run dry-run Q&A. The answers below are illustrative, written by the assistant, not given by Hassan Khalid. This is not a record of a Q&A; his real session and scorecard go in `docs/viva-prep/README.md` when he holds it.

# Example session: Hassan Khalid (products, reporting, Factory Method)

How this example was set up: the member's own AI assistant plays examiner and judge, using the prompt in [`../README.md`](../README.md). Nobody else takes part. Each answer is judged against the code on `develop`, not against the wording of the pack. File references are under `src/main/java/pk/edu/giki/microlend/` (shortened to `main/`) or `src/test/java/pk/edu/giki/microlend/` (shortened to `test/`). Line numbers were checked against the `docs/viva-prep` branch, which is up to date with `develop`. `[records]` means the file is only on `origin/docs/m3-records`. `[PR #36]` means the work is only on Hassan's unmerged branch `origin/feature/products-reporting-m3-hassan`, not on `develop`.

Mix in this example: 12 questions, 8 Solid, 3 Partly right, 1 Wrong. Q2 and Q4 are "why not X?" follow-ups.

---

### Q1. Name the roles of Factory Method in your code.

**A (illustrative).** The Creator is the abstract `LoanProduct`. Its factory method is `createInterestCalculator()`, which is protected and abstract. The concrete creators are `FlatRateProduct`, `ReducingBalanceProduct` and `BulletProduct`, and each one returns its own calculator in one line. The Product is the `InterestCalculator` interface, and the concrete products are the three calculators. The method that uses the factory method is `generateSchedule`, which is `final`. It validates, works out grace interest, asks for the calculator, builds the due dates and assembles the schedule, and it never names a concrete calculator.

**Judge: Solid.** All six roles are correct, and he named the client of the factory method, which candidates often leave out. The code matches: Creator `main/products/LoanProduct.java:22`, factory method `:146`, the call inside the final workflow `:132`, the workflow itself `:123-139`. The three overrides are at `main/products/FlatRateProduct.java:30-33`, `main/products/ReducingBalanceProduct.java:30-33` and `main/products/BulletProduct.java:30-33`. The Product interface is at `main/products/InterestCalculator.java:30`. One small addition: the test that proves the workflow really asks the subclass is `factoryMethodIsUsed` (`test/products/LoanProductTest.java:126-155`).

### Q2 (follow-up, "why not X?"). Why not Strategy: one `LoanProduct` class with the calculator passed into its constructor?

**A (illustrative).** It would work, and the calculator is really a strategy. The difference is who chooses it. With Factory Method the product type fixes the calculator, so nobody can build a "flat-rate" product holding a reducing-balance calculator by mistake. The early-settlement rebate also depends on the product type, so one subclass keeps both decisions together. The cost is a small subclass per product. If products had to mix and match calculators at runtime, Strategy would be the better choice.

**Judge: Solid.** A balanced answer, and he admitted the case where Strategy would win. The code backs him: each subclass decides both its calculator and its rebate rule (`main/products/FlatRateProduct.java:30-38`), and `earlySettlementRebate` is a second abstract method on the Creator (`main/products/LoanProduct.java:157`). He could have added that the one place a type name becomes a class is the storage layer, through a lookup map and not a conditional chain (`main/persistence/SqliteProductCatalogue.java:42-45`).

### Q3. Explain contract C-3 and DEF-025.

**A (illustrative).** BR-09 says a riskier grade pays a spread on top of the base rate, +3.00% for grade C. Before M3 the schedule always used the product's base rate, so a grade C borrower on an 18% product was scheduled at 18%. I added a five-argument `generateSchedule` that takes the loan's rate in basis points, rejects a negative rate, and converts it with `BigDecimal.valueOf(loanRateBp, 2)`. The two older overloads now call the new one with the product's own base rate, so their results do not change. Origination passes base plus spread. My test schedules 10,000.00 flat at 21% over 12 months and expects exactly 2,100.00 interest.

**Judge: Solid.** Correct and complete. Code: the new overload and its guard are at `main/products/LoanProduct.java:123-130`; the older overloads delegate at `:77-80` and `:99-102`; origination adds the spread at `main/origination/LoanOriginationService.java:71-74`; grade C's spread is `3.00` at `main/origination/RiskGrade.java:30`. His test is `rateOverrideSchedulesAtLoansOwnRate` (`test/products/LoanProductTest.java:228-237`), which also checks that -1 bp is refused. Worth naming in a real viva: Ibrahim's end-to-end check that a grade C loan is stored at 2100 bp (`test/origination/LoanOriginationServiceTest.java:97-109`). Also say "my commits, merged through PR #41", not "my PR".

### Q4 (follow-up, "why not X?"). Then why does the affordability check still use the base rate? Why not the graded rate everywhere?

**A (illustrative).** That is deliberate. BR-04 says the new loan's instalment in the 40% burden test is worked out at the product's base rate. The grade depends partly on the burden ratio, so if the burden used the graded rate the calculation would go in a circle: you need the grade to get the rate, and the rate to get the grade. So origination calls the base-rate `generateSchedule` for the burden test and the rate-aware one for the loan it actually opens.

**Judge: Solid.** Right reason, and he pointed to the rule rather than calling it a shortcut. Code: the burden estimate calls the three-argument overload, which uses the base rate, at `main/origination/LoanOriginationService.java:112-113`, with the reasoning in the Javadoc at `:93-102`. The rule text is `docs/business-rules.md:28`.

### Q5. What is in `reporting` on the submitted build, and how does the statement work out its running balance?

**A (illustrative).** `reporting` has the customer statement, `StatementRenderer`. The running balance used to be all debits minus all credits, which came out as nil because every posting is balanced. That was DEF-028, and I fixed it so the balance is now built only from the customer-facing lines. The portfolio report is on my PR #36.

**Judge: Wrong.** The DEF-028 fix is not on `develop`. On the submitted build the renderer still adds every debit and every credit and shows the difference (`main/reporting/StatementRenderer.java:61-81`), and its own Javadoc says the balance "returns to nil after a whole posting" (`:19-22`). The fix (red `d3cafa1`, green `9002dc3`) is only on PR #36, which is not merged, and the review of that fix found a new Major defect, DEF-052. The final audit keeps CAPA-011 open for both (`qa/final-audit.md:112` [records]). He was right that the portfolio report is only on PR #36, but he should also have said that the statement and portfolio web pages were never built: only the failing tests exist (red `550135a`), even on PR #36. The correct answer: "On develop, `reporting` is the statement only, its balance is still debits minus credits, and DEF-028 is open. My fix and the portfolio reporter are on unmerged PR #36." This is the one trap the pack warns about most, so revise it first.

### Q6. Explain DEF-027 and your fix.

**A (illustrative).** Flat rate works out the total interest once and splits it evenly, with the last month taking what is left. At 1 basis point on 1,000.00 over 36 months the total is 0.30. The even share is about 0.0083, which HALF_EVEN rounds up to 0.01. Thirty-five of those make 0.35, which is more than the whole total, and the old code then charged 0.01 in the last month as well, 0.36 in all. Now, if the rounded share times (n - 1) would be more than the total, I truncate the share instead, with `RoundingMode.DOWN`. Here that gives 35 months of 0.00 and 0.30 in the last month, exactly 0.30.

**Judge: Solid.** The numbers are right and the fix is described exactly. Code: `main/products/FlatRateCalculator.java:36-54`, with the overshoot check at `:40-41` and the step-down at `:44`; the last month takes `total.minus(used)` at `:52`. The test is `veryLowRateDoesNotOvershootTotal` (`test/products/FlatRateCalculatorTest.java:62-73`). A strong answer would add why it cannot overshoot now: a truncated share is never above the exact share, so (n - 1) shares stay below the total, and `Money.minus` would throw if they did not (`main/common/Money.java:100-109`).

### Q7. What is HALF_EVEN, and where does rounding happen when a schedule is built?

**A (illustrative).** HALF_EVEN, or banker's rounding, sends an exact half to the even neighbour, so 0.005 becomes 0.00 and 0.015 becomes 0.02. Over many amounts the ups and downs cancel, whereas HALF_UP slightly overcharges. All schedule rounding goes through one class, `Rounding`, with intermediate results at DECIMAL128. Then `ScheduleAssembler` takes all the rounding residue, principal and interest, and puts it in the final instalment, so the schedule adds up exactly.

**Judge: Partly right.** HALF_EVEN and the single `Rounding` class are correct (`main/products/Rounding.java:15`, `:28-30`; the mode itself is `main/common/Money.java:29`; the .005/.015/.025 boundary test is `test/products/FlatRateCalculatorTest.java:43-53`). The mistake is about `ScheduleAssembler`. It only absorbs the **principal** residue: the last instalment's principal is `principal.minus(principalBeforeLast)` (`main/products/ScheduleAssembler.java:61-68`). It does not touch the interest residue. Interest is each calculator's job: flat rate puts its residue in the last month inside `evenly` (`main/products/FlatRateCalculator.java:52`), and reducing balance rounds each month's interest on its own balance (`main/products/ReducingBalanceCalculator.java:45`), so there is no interest residue to move. The assembler does one other interest job he left out: it adds the grace-period interest to instalment 1 (`ScheduleAssembler.java:56`, BR-13).

### Q8. How would you add a fourth product, a balloon loan? What has to change?

**A (illustrative).** I write a `BalloonCalculator` that honours the `InterestCalculator` contract, and a `BalloonProduct` that returns it from `createInterestCalculator` and states its rebate rule. Its test class extends `InterestCalculatorContract`, so it gets the shared checks for free. Nothing else changes: not `generateSchedule`, not the assembler, not the ledger. That is the point of the pattern.

**Judge: Partly right.** The `products` side is right, and so is the contract test (`test/products/InterestCalculatorContract.java:22`). But "nothing else changes" is not true of this codebase. A product is loaded from the `loan_product` table, and the stored `product_type` is turned into a class by a map in `main/persistence/SqliteProductCatalogue.java:42-45`. Without a `"BALLOON"` entry, loading the product throws `PersistenceException` for an unknown type (`:79-83`). The schema also has a `CHECK (product_type IN ('FLAT_RATE', 'REDUCING_BALANCE', 'BULLET'))` constraint (`main/persistence/SchemaMigrator.java:38-39`), so a balloon row cannot even be inserted without a new migration step. The correct claim is narrower: the domain workflow is closed for modification, but the storage mapping and the schema each need one change.

### Q9. What refactoring did you do at M3?

**A (illustrative).** I have to be straight: the refactoring I was given, the `LoanProduct` constructor and `validate` guard runs (SA-31, SA-32, DEF-030), I did not deliver, and those PMD findings are still open. The structural change I did make was C-3. I added the rate parameter and turned the two older `generateSchedule` signatures into one-line delegations, so every existing caller kept its behaviour. The existing `sumInvariant` and golden tests were not edited and still pass. The DEF-027 change removed a faulty helper, but that is a bug fix, not a refactoring, because behaviour changed on purpose. If I did SA-31 now I would extract one band check used for both amount and tenure, name the minimum tenure of 1, use `bandIsEnforced` as the safety net, and record PMD complexity before and after.

**Judge: Solid.** Honest, and he did not claim work that was not done, which is what the examiner will check. The records agree: the task is in the plan at `docs/planning/m3-plan.md:78`; SA-31 and SA-32 are listed at `qa/static-analysis-report.md:215-216` [records], and the DEF-030 action owned by him at `:291` [records]. The guard runs he would refactor are at `main/products/LoanProduct.java:49-58` and `:213-225`; the safety-net test starts at `test/products/LoanProductTest.java:159`; the delegations are at `LoanProduct.java:77-80` and `:99-102`. His proposal is a proposal: say so if asked, since none of it is in the code.

### Q10. Explain DEF-026.

**A (illustrative).** With a grace period, the interest earned during the grace months is added to instalment 1. The rebate code assumed instalment 1's period started one month before its due date, so on early settlement it treated the grace interest as not yet earned and refunded it. I added an optional disbursement date to `Schedule`. `generateSchedule` sets it, and the SQLite repository reads it back from the loan. `SettlementInterest` now starts the first period at disbursement, and only falls back to "one month before the first due date" when no date is known. In the test, a reducing-balance loan with two grace months settled on 15 March refunds 18.43.

**Judge: Solid.** Correct mechanism and the right test. Code: the optional date on `Schedule` at `main/products/Schedule.java:39-50` and `:66-68`; it is set at `main/products/LoanProduct.java:138`; the repository reads `disbursed_on` at `main/persistence/SqliteScheduleRepository.java:80-85` and builds the schedule with it at `:92-93`; the period start and fallback are at `main/products/SettlementInterest.java:67-73`. The test is `gracePeriodStartsAtDisbursement` (`test/products/EarlySettlementRebateTest.java:98-115`): period 1 runs 90 days with 36.00 interest, 31 days remain on 15 March, 36.00 x 31 / 90 = 12.40, plus 6.03 for period 2.

### Q11. How does the instalment source know what has already been paid (DEF-024), and is that fix complete?

**A (illustrative).** It reads the loan's ledger entries and totals interest repayments and principal repayments separately. A reversal counts against the type of the entry it reverses, so a bounced payment is netted out. Those two totals are applied to the instalments oldest first, and an instalment with nothing left owing is left out. So a paid instalment is no longer overdue and does not accrue penalty. Yes, it is complete: an overpayment is also covered, because the end-to-end test shows a second payment becoming advance credit.

**Judge: Partly right.** The mechanism is right: `netPaid` and the reversal handling are at `main/ScheduleInstalmentsDueSource.java:156-173`, and the oldest-first loop at `:136-152`. The tests are `paidInstalmentsOmittedAndPartialReduced` (`test/ScheduleInstalmentsDueSourceTest.java:142-169`) and the production-wiring case (`test/CompositionRootTest.java:135-151`). "Complete" is wrong. Only `INTEREST_REPAYMENT` and `PRINCIPAL_REPAYMENT` are read (`ScheduleInstalmentsDueSource.java:133-134`); the `ADVANCE_CREDIT` written for an overpayment (`main/ledger/EntryType.java:49`) is never applied. That test only shows the second payment is recorded as advance credit, not that the next instalment is later treated as paid. If a borrower pays two instalments at once, the second still shows as owed when it falls due and can go overdue. That is DEF-053, Major, open, owned by him (`qa/defect-log.md:72` [records]), and the reason CAPA-010 stays open (`qa/final-audit.md:111` [records]).

### Q12. Your `sumInvariant` test runs all three products over many amounts. Why did it not catch DEF-027, and what test would?

**A (illustrative).** `sumInvariant` checks that the instalments add up to the principal plus the schedule's own total interest. If the schedule charges 0.36, it still adds up to its own 0.36, so the test passes. It checks that the schedule agrees with itself, not that it is correct. You catch DEF-027 by comparing with a number worked out by hand, which is what the new test does with 0.30. The golden schedules work the same way: three CSV files, one per product, 100,000 over 12 months disbursed on the 31st, compared instalment by instalment. QR-02 wants 30 and we only have 3.

**Judge: Solid.** Exactly the point, and he admitted the shortfall on golden schedules. Code: `sumInvariant` compares against the summed interest of the same schedule (`test/products/LoanProductTest.java:73-94`, the assertion at `:88`); the hand-worked value is at `test/products/FlatRateCalculatorTest.java:72`. The golden files are listed at `test/products/GoldenScheduleTest.java:32-36` and compared field by field at `:56-77`; disbursing on the 31st exercises the clamp at `main/products/DueDateCalculator.java:58`. The "golden schedules towards 30" item is `docs/planning/m3-plan.md:79` and was not completed.

---

## Explain-it-yourself round

**Prompt from the examiner:** "Explain the `products` module from start to finish in your own words, as if to a new team member."

**Explanation (illustrative, about 200 words).**
`products` turns a loan into a repayment schedule. A product, such as reducing balance at 12%, is a subclass of `LoanProduct` that holds its code, rate and its amount and tenure bands. When origination approves a loan it calls `generateSchedule` with the amount, tenure, disbursement date, grace months and the loan's own rate, which is base plus the risk-grade spread. `generateSchedule` is final, so every product follows the same steps. First it validates the amount and tenure against the bands. Then it works out the interest earned during any grace months. Next it calls the factory method to get the product's calculator: flat rate, reducing balance or bullet. The calculator returns one principal and one interest amount per month, rounded HALF_EVEN. `DueDateCalculator` gives the due dates, pushed back by the grace months and clamped to the end of short months. `ScheduleAssembler` then builds the instalments, adds grace interest to the first one and puts the principal residue in the last one. The schedule is saved in whole paisa. Later the ledger asks the root-package adapters what is owed and what rebate applies on early payoff, and each product states its own rebate rule. Products never depend on the ledger.

**Judge's gaps.**
- Good structure, and he correctly kept the residue point to principal this time (compare Q7).
- He left out the `Schedule` object itself: immutable, with an optional disbursement date that the rebate needs since DEF-026 (`main/products/Schedule.java:15`, `:39-50`).
- "Products never depend on the ledger" is right, but he did not say why the adapters live in the root package: implementing a ledger interface inside `products` would create the dependency `products -> ledger` (`main/ProductEarlySettlementRebate.java:18-22`).
- No mention of `reporting` at all. The examiner asked for one module here, but in the real viva he should cover both, and state plainly what `reporting` holds on `develop` (statement only, DEF-028 open).
- He did not mention that the "rate fixed at construction" (BR-17, `main/products/LoanProduct.java:20`) and the rate passed to the five-argument overload are different things since C-3.

**Verdict: Adequate, with gaps.**

---

## Scorecard (example values)

| Date | Member | Questions | Solid / Partly / Wrong | Walkthrough | Topics to revise | Notes |
|---|---|---|---|---|---|---|
| 6 Dec 2026 (example values) | Hassan Khalid | 12 | 8 / 3 / 1 | Adequate, with gaps | What is on `develop` vs PR #36 (DEF-028 open, no report pages); DEF-053 advance credit; where interest vs principal residue lands; storage map and schema `CHECK` when adding a product | Example values written by the assistant, not a real result. A real row records that the member answered without notes, and marks any assisted answers. |
