# MicroLend - Final Quality Audit and CAPA Closure

**Milestone:** M3 (Week 13) · **SE431 M3 lead:** Hassan Khalid (rotation fixed in M1 SE423 section 2) · **Drafted by:** Muhammad Ibrahim (document lead, D-06)
**Status:** findings and CAPA status checked on 6 Dec 2026 on `develop` at `30dadcd` (PR #31 merged; CI run 47642799919), built locally on `docs/m3-records` at `9ccfcaa` (same code). The final code is `4cbd7ef`: PRs #42 (Javadoc only), #47 (DEF-049) and #48 (DEF-048) merged after the check, on 6 Dec; final `develop` CI run 47803731177. On 7 Dec the document lead brought the final-build figures, CAPA-004's corrective action and AUD-02 up to `4cbd7ef` (local build on `docs/m3-monday` at `9351e6d`, same code). Drafted by the document lead, Muhammad Ibrahim (D-06); reviewed and signed off by the audit's lead, Hassan Khalid (2026-12-06).
**Related records:** `qa/sqap.md` (section 8.4, audits), `qa/defect-log.md` (defects and CAPA),
`qa/static-analysis-report.md`, `qa/inspections/`, `qa/scm-evidence.md`, `qa/test-execution-report.md`,
`qa/gqm.md`, `qa/risk-register.md`, `qa/rtm.md`

## 1. Purpose and scope

This is the final audit the SQAP schedules for M3. It does three things:

1. reviews every earlier quality finding (the inspection, static analysis, testing, the SCM
   audit and the code reviews) and states what became of it;
2. closes each CAPA, or retains it as open with a justification;
3. checks the quality status the SQAP claims against the submitted system, repository and
   records, and logs each gap as an audit finding (`AUD-nn`).

## 2. Method

The audit is internal: all three members wrote code that it covers. The lead (Hassan Khalid) did
not write the `ledger`, `delinquency`, `ledger.importing`, `persistence` or `web` code. His own
`products` and `reporting` findings are checked against tool output and GitHub records, not his
own account. Every verdict cites a record a reader can re-run: git history, GitHub pull request,
review and workflow records, build reports, or the two generators in `qa/tools/`.

Each finding is one of the following.

- **Conforms:** the evidence matches the SQAP.
- **Nonconformity:** a SQAP commitment is not met. It is either corrected, or retained with a
  justification and an owner.
- **Observation:** not a breach, but a weakness worth recording.

## 3. Review of earlier findings

### 3.1 Fagan inspection

INS-01 (the repayment path, about 228 NCLOC) was planned at M2 with a 39-item checklist and
forms. No inspector from another team was assigned, so it was held at neither M2 nor M3
(risk R3). It is not carried out after the fact, and no inspection result is reported anywhere
in the records. **AUD-01** (nonconformity, retained). Code review stood in as the main
defect-finding activity: PR and independent reviews found 19 of the 30 M2 defects, including 11
of the 12 Major ones (`qa/gqm.md`, metric M5).

### 3.2 Static analysis

| Item | At `m2-baseline` | At the final build | Verdict |
|---|---|---|---|
| Checkstyle (C-01 gate, 0 warnings allowed) | 0 findings | 0 findings (152 main and 86 test files; local build at `9351e6d`, the code of `4cbd7ef`; final CI run 47803731177) | Conforms |
| PMD 7.7.0, open findings | 122 (10 accepted, 28 deferred, 84 false positive) | 128 at `30dadcd` (24 accepted, 13 deferred, 91 false positive); the 8 new since `c366a67` triaged as SA-40 to SA-44 (`qa/static-analysis-report.md`). The same 128, by file and rule, at the final code `4cbd7ef`: the fixes of PRs #47 and #48 add none | Conforms |
| PMD in CI (CAPA-002 preventive action) | not run | report-only step from `224d913` (PR #21, merged 3 Dec); 128 findings in CI run 47642799919 and in the final run 47803731177 | Conforms |
| C-02: `BigDecimal` compared with `compareTo` | inspection checklist only | see AUD-07 | Observation |

Deferred static-analysis defects: DEF-004, DEF-005, DEF-017 and DEF-030 (CAPA-003) and DEF-029
(CAPA-002). Their status at the final build is in section 4.

### 3.3 Testing

The test designs (186 black-box cases; 58 basis paths, 43 from M2 and 15 for the two methods
added at M3) were executed against the final build (`qa/test-execution-report.md`; generated
tables at `9c6b7b1`, the code of `4cbd7ef`). At M2 no defect came from a test, because a failing test is the
expected red state in TDD. At M3 the QR-01 performance test found DEF-033: end-of-day tasks
refused with `SQLITE_BUSY` at 10,000 loans. It was fixed with write-ahead logging (PR #23). The
`qr-evidence` CI job then found DEF-051 (QR-01 over its limit on `develop`), fixed by a ledger
index (PR #39). The mutation run (PIT; 92% killed, test strength 95% at `4f8c364`) is the first
direct measure of test effectiveness; on the final build (`4cbd7ef`), 806 of 876 mutants are detected (92%),
test strength 95%. On the final build 663 JUnit tests were executed and 662 passed: all 612 of
`build` (609 at `30dadcd`, and three from PRs #47 and #48) and 50 of the 51 of `qrEvidence`. Of
the 249 designed cases, 230 are automated and were executed (175 black-box, 50 basis paths, 5 QR
checks) and 229 passed; 19 are not automated (11 black-box cases and 8 basis paths). The one
failure is QR-01 in a local run on the busy demonstration laptop (7 Dec, median 134.3 s); QR-01
passes in CI (final run 47803731177, median 11.1 s) and is judged there (`qa/rtm.md`). Two
design references that PR #31's red commit `bcb4159` made stale (BP-7 of `EndOfDayEngine.collect`
and TC-DEL-05.3 named `EndOfDayEngineTest#writeOffDueIsReported`) were corrected on 6 Dec (`2597cb7`).

### 3.4 SCM audit

| Finding (M2) | Disposition at M3 |
|---|---|
| SCM-01 / DEF-006: PRs merged without review | Fixed by the ruleset (CAPA-001). Every merge from 4 Nov has a non-author approval (`qa/gqm.md`, M11): 8 of 8 in M2 and 27 of 27 in M3 (21 of 21 at the 6 Dec check) |
| SCM-02 / DEF-007: PR #6 targets `main`, CI failing | Open. PR #6 is still open on 6 Dec, not closed; DEF-007 stays open (owner: Hassan Khalid). His PR #36 of 3 Dec also targets `main` and is not merged |
| SCM-03 / DEF-008: `coverageGate` not in CI | Fixed in `543de02` (PR #21). The gate had also never run (DEF-031, AUD-03) |
| SCM-04: message-only history rewrite of 21 Nov | Controlled change; commit dates kept, so no metric is affected |
| SCM-05: PRs #11 to #13 re-authored, then approved and merged by the member who pushed | Explained below |

PRs #11 to #13 were force-pushed by `mIBRAHIM707` at 13:43Z on 22 Nov, approved by the same
account at 13:46Z and merged at 13:56Z, with the "approval of the most recent push" rule on.
The re-authoring push changed author and message only (every tree identical), so the latest
push that changed the reviewed diff was Hassan Khalid's own. The approval was therefore accepted.
The M2 risk register (R6) wrongly named Tughral Hussain as the approver; this is corrected by a
change-log row.

### 3.5 Code reviews

Defects from the reviews of PRs #8, #11 and #12 and from the independent review: DEF-009 to
DEF-028. Their status at the final build follows in section 4, by CAPA.

## 4. CAPA closure

Rule (V&V plan section 7): every M2 CAPA is closed or explicitly retained with a justification at
M3.

| CAPA | Defects | Corrective action | Preventive action | Disposition |
|---|---|---|---|---|
| CAPA-001 | DEF-006 | Verified: ruleset with no bypass from 4 Nov | Met at M2: every member reviewed a PR (Ibrahim #8, #11 to #13; Tughral #9, #10, #14, #15; Hassan commented on #8 and approved #15). Met at M3: Tughral Hussain 22 PRs, Muhammad Ibrahim 9, Hassan Khalid 5 (#28, #29, #42, #43, #46) (`qa/gqm-data.md`, M14; 16, 8 and 2 at the 6 Dec check) | Close: corrective action verified; preventive action met at M2 and M3; 21 of 21 M3 merges had a non-author approval at the 6 Dec check, and 27 of 27 at the final collection of 7 Dec |
| CAPA-002 | DEF-001, DEF-002; DEF-029 | Verified for DEF-001 and DEF-002; DEF-029 not fixed: deferred (owner: Hassan Khalid), SA-29 still reported at `30dadcd` | PMD in CI from `224d913` (PR #21, merged 3 Dec) | Retained open: DEF-029 deferred (owner: Hassan Khalid); closed for DEF-001 and DEF-002 |
| CAPA-003 | DEF-003, -004, -005, -017, -030 | DEF-003 fixed (`9db0657`; one start-up line accepted, SA-03). DEF-017 verified (PRs #22, #19, #25). DEF-004 and DEF-005 fixed in part (PRs #25, #30); still deferred: SA-06 on `LedgerEntry` and `RepaymentCommand` (Tughral Hussain), SA-07 on `InstalmentDue` and `SqliteLoanRepository.save`. DEF-030 deferred (Hassan Khalid; no refactoring merged) | Complexity reported per method | Retained open: DEF-004 and DEF-005 fixed in part, DEF-030 deferred; all three are Standards defects |
| CAPA-004 | DEF-009, -011, -022, -037; DEF-048, -049 | DEF-009 verified; DEF-011 and DEF-022 verified with DEF-037 (PR #29, `8196d01`; `develop` CI run 47544157549). DEF-048 and DEF-049 were deferred at the 6 Dec check (owner: Muhammad Ibrahim); both are verified since. DEF-049: PR #47 (red `c8b0e5d`, green `526fbb1`), merged `a50a9f8`, CI run 47677272388. DEF-048: PR #48 (red `03bea35`, green `70b47c1`), merged `4cbd7ef`, CI run 47677278798 | `ConcurrentTellerAndEndOfDayTest` in every build; 50 runs in the `qr-evidence` job (50 of 50 in the final run 47803731177). The fixes' tests (`SqliteLoanBookTest.concurrentApplicationsKeepTheActiveLoanLimit` and two `SqliteDailyResultStoreTest` cases) also run in every build | Retained open: DEF-048 and DEF-049 deferred (owner: Muhammad Ibrahim). Since the check (document lead, 7 Dec): both are verified, so the corrective action is verified, as `qa/defect-log.md` records ("Corrective action verified"); the audit's disposition is unchanged |
| CAPA-005 | DEF-010, -012, -023 | DEF-010 and DEF-012 verified; DEF-023 verified (red `fbdf780`, green `d2323e9`; PR #32 merged `10432af`; CI run 47279270206) | Schema constraint and test per invariant | Close: DEF-023 merged, so all three corrective actions are verified |
| CAPA-006 | DEF-013 | Verified: the BR-22 rebate pair is written on payoff (red `6d1330f`, green `c7640e5`; PR #27 merged `8454eb3`; CI run 47117230923) | Payoff test with a non-zero rebate (`CoreRepaymentPosterTest.payoffWritesRebateLines`) | Close: corrective action verified and the test runs in every build |
| CAPA-007 | DEF-014, DEF-034, DEF-043 | Request threads done; body cap (413) and amount bound (400), checked before `Money.of` (DEF-014, DEF-034: PR #28, `c366a67`); the same bound in `McbStatementAdapter` (DEF-043: PR #38, `33c158a`) | `TellerWebServerTest` cases | Close: DEF-014, DEF-034 and DEF-043 verified, and the boundary tests run in every build |
| CAPA-008 | DEF-015, DEF-032 | None possible without rewriting history | The manual check failed (DEF-032); a CI step now lists every offending commit on a PR (`224d913`). No green commit in the 26 M3 merges into `develop` changes `src/test` (`qa/gqm.md`, M12; 21 merges at the 6 Dec check) | Retained open: the history keeps five offending commits, and the replacement check is new |
| CAPA-009 | DEF-018 | Verified at M2 | Date-driven calculations tested across a skipped and a backdated date | Close: corrective verified and the test pattern in use |
| CAPA-010 | DEF-024, -025, -026, -040; DEF-053 | DEF-024, DEF-025 (with the rate-aware schedule, C-3) and DEF-026: Hassan Khalid's commits from PR #36, merged by PR #41 (`ecf5a6a`; `develop` CI run 47544200270). DEF-040 verified (PR #38, `33c158a`). DEF-053, found in the paid-to-date fix, is open (owner: Hassan Khalid). Its fix attempts were not merged: on PR #50 Tughral Hussain requested changes on 7 Dec (the credit is applied only inside `owing()` and nothing records its use, so a loan paid ahead never reaches PAID_OFF; and an instalment's unpaid penalty is no longer offered to the allocator, against BR-18), and PR #49 targets `main` and is to be closed as a duplicate of #50 | `EndToEndTest` from application to end of day (PR #19) | Retained open: DEF-053 open on `develop` at the final code `4cbd7ef` (owner: Hassan Khalid); it keeps FR-13, FR-15, FR-21, FR-22 and FR-25 partial |
| CAPA-011 | DEF-028, DEF-052 | Not on `develop`: the DEF-028 fix (red `d3cafa1`, green `9002dc3`) is only on PR #36, which is not merged, and its review found DEF-052 (open). On 6 Dec, 22:07 to 22:09 PKT, PR #36 gained fixes for DEF-052 and DEF-054 (red `05e2c38`, green `fc1069e`), and its `build` check now passes. On 7 Dec the team decided not to merge it for M3 (Tughral Hussain's comment on #36, agreed by the team lead): the DEF-052 fix shares a commit with the portfolio report, so the statement path cannot be split out with a test | Tests use postings written by the poster or the engine | Retained open: DEF-028 and DEF-052 open on `develop` (owner: Hassan Khalid); their fixes are only on PR #36, not merged for M3; FR-28 stays partial |
| CAPA-012 | DEF-031, DEF-008 | Verified: gate executed in CI run 46995596607 | Each gate shown failing once before use | Close: PR #21 merged (`69c7671`, 3 Dec), and `develop` CI runs `:jacocoTestCoverageVerification` and `:coverageGate` (47340531617; final run 47803731177) |
| CAPA-013 | DEF-033, DEF-051 | Verified locally: QR-01 median 19.3 s, no failed task. In CI only after DEF-051's index (PR #39, `e97970e`): final run 47803731177, median 11.1 s, slowest 11.2 s (on `30dadcd`, run 47642799919: 11.1 s and 11.4 s) | QR-01 and QR-06 run at volume after every merge | Close: the `qr-evidence` job has passed on every `develop` run from PR #39's merge on (six runs to `30dadcd`, the last 47642799919, and every run since, the last 47803731177) |

## 5. Audit of the final quality status

| SQAP commitment | Evidence | Verdict |
|---|---|---|
| Red, then green, then refactor; a green commit does not change `src/test` (5.2.1) | Every green follows a red (`qa/gqm.md`, M12); five green commits change `src/test` (DEF-015, DEF-032), none of them from M3 | Nonconformity, retained (AUD-04) |
| One non-author approval before merge; merge commits only (10) | 8 of 8 merges since 4 Nov in M2 and 21 of 21 in M3 at the check (27 of 27 at the final collection of 7 Dec, `qa/gqm.md` M11); merge commits only. Six M3 PRs (#24, #31, #35, #38, #39, #41) were merged by their author after the approval, which the ruleset allows and README rule 2 does not. PR #31 was approved at 08:09 PKT on 6 Dec, before the 12:00 merge deadline, and merged at 16:15 PKT, after it. After the check, PRs #42, #45, #47, #48 and #51 (into `develop`) and #43 (into `docs/m3-records`) also had a non-author approval and were merged by the reviewer | Conforms |
| CI builds, tests, runs Checkstyle and coverage on every push (10) | `build.yml`; 249 of 261 runs passed (M3: 152 of 161; collection of 7 Dec, `qa/scm-evidence.md` 3.2). In M3 the `build` job passed on all 32 `develop` runs; the 4 failures there were the `qr-evidence` job (DEF-051), all before PR #39 | Conforms |
| Passing CI is a condition of merging (SCM plan, "Quality gate") | At the 6 Dec check the ruleset had no required status check (AUD-02). On 6 Dec at 22:08 PKT Tughral Hussain added one to ruleset 24454518: the `build` check (GitHub Actions) on `main` and `develop`, strict policy off. PRs #47 and #48 merged just before it, with `build` passing; PR #51 (7 Dec) is the first merge under it | Conforms since 6 Dec, 22:08 PKT (AUD-02 closed) |
| At least 60% branch coverage, enforced by `coverageGate` (5.1.3) | 87.7% branch coverage on the final build (689 of 786; 87.5% at `30dadcd`); the gate ran and passed locally and in the final CI run 47803731177. It never ran at M1 or M2 (DEF-031) | Corrected (AUD-03) |
| 100% decision coverage on the money path (4.4) | `RepaymentAllocator` 18 of 18 branches, `DelinquencyClassifier` 10 of 10, on the final build | Conforms |
| Zero open critical defects at M3 (5.1.3) | Each open Major defect is read against the Critical meaning in V&V plan section 6. Open or deferred Majors on `develop` at `30dadcd`: DEF-053 (advance credit never applied: penalty on a prepaid instalment, the next payment allocated to it again, and a possible write-off; open), DEF-049 (a loan closed during end of day still gets a penalty accrual; deferred), DEF-048 (two concurrent applications can open two loans for one customer; deferred) and DEF-028 (statement balance nil on real postings, no page on `develop`; fix only on unmerged PR #36). DEF-052 concerns only PR #36's code. DEF-022 is verified. Since the check, DEF-048 and DEF-049 are verified (PRs #48 and #47); DEF-053 and DEF-028 are unchanged at the final code `4cbd7ef` (the document lead's note of 7 Dec, after section 7) | Nonconformity at `30dadcd` (DEF-053 has money impact; fixed in `fix/def-053-advance-credit`) |
| QR-01 end of day at 10,000 loans within 20 s | CI, final `develop` run 47803731177 (7 Dec, the code of `4cbd7ef`): median 11.1 s, slowest 11.2 s, no failed task; on `30dadcd` (run 47642799919), median 11.1 s, slowest 11.4 s. The five `develop` runs of 5 Dec, from PR #39's merge on, had medians of 5.2 to 7.1 s; before PR #39, QR-01 failed four `develop` runs (DEF-051). Locally (PR #23): median 19.3 s, slowest 23.2 s. On the demonstration laptop on 6 Dec, busy with other work, the code then final missed the limit twice (medians 55.7 s and 38.8 s), and the PR #23 code took 45.5 s; on 7 Dec, again busy, a run at the code of `4cbd7ef` missed it (median 134.3 s, slowest 149.8 s, no failed task). The team judges QR-01 on CI and re-runs it on the idle laptop before the demonstration | Conforms on CI |
| QR-06 no lost update or double accrual over 50 runs | 50 of 50 passed (final CI run 47803731177) | Conforms |
| QR-04 complexity: mean at most 5, none above 15 | Mean 1.78, maximum 12, over 506 methods on the final build (`qa/gqm.md`, M8) | Conforms |
| Severity scale used consistently (V&V plan section 6, defect log) | Three levels in the V&V plan, two in the defect log | Observation (AUD-06) |
| AI usage recorded per milestone (5.2.3) | `qa/m1-`, `m2-` and `m3-ai-usage-log.md` | Conforms |
| Baseline tag on `main` at each milestone (10.3) | `m1-baseline`, `m2-baseline`, and `m3-baseline` as the final submission step (the merge commit of PR #46, the final `develop` -> `main` PR, on 7 Dec) | Conforms |

## 6. Findings

| ID | Type | Finding | Action | Owner | Status |
|---|---|---|---|---|---|
| AUD-01 | Nonconformity | Fagan inspection INS-01 was never held (no external inspector assigned), so the SQAP's inspection activity and the inspection-rate metric have no data | Reported as not held in every record; code review used instead; no result invented | Muhammad Ibrahim | Retained open: depends on an assignment outside the team |
| AUD-02 | Nonconformity (corrected) | The ruleset requires a review but not a passing CI run, although the SCM plan lists CI as a merge gate | Recommended: add the `build` check as a required status check on `main` and `develop`; this needs a repository administrator. At the 6 Dec check the ruleset was unchanged since 21 Nov. Done on 6 Dec at 22:08 PKT by Tughral Hussain, who holds the admin role: ruleset 24454518 now has a `required_status_checks` rule, context `build` (GitHub Actions), on `main` and `develop`, strict policy off (`gh api repos/MicroLend-SE423/microlend/rulesets/24454518/history`). PRs #47 and #48 merged just before it; PR #51 (7 Dec) merged under it with `build` passing | Tughral Hussain | Corrected: `build` is a required check from 6 Dec, 22:08 PKT (recorded by the document lead on 7 Dec; the audit's sign-off left this row open) |
| AUD-03 | Nonconformity (corrected) | `coverageGate` was skipped by Gradle at M1 and M2, so the 60% gate never checked coverage (DEF-031) | Fixed in `543de02`; CAPA-012 | Muhammad Ibrahim | Closed: PR #21 merged (`69c7671`, 3 Dec); the gate runs in `develop` CI (final run 47803731177) |
| AUD-04 | Nonconformity (retained) | Five green commits change `src/test` (DEF-015, DEF-032); three came after CAPA-008's manual check began | History not rewritten (SCM rules); CI check from `224d913` | Each PR reviewer | Retained open |
| AUD-05 | Observation | Records disagreed with each other in 14 places. Examples: a requirement with no BR given one in a heading; a golden-schedule count unlike QR-02's; 8 red/green pairs where the history has 19; an approver misnamed; a CAPA dated before its defect | Corrected on 3 Dec (`4585612`, `79b2292`), each by a correction note or change-log row, not by silent edits. The generators in `qa/tools/` now recount the figures that drifted | Muhammad Ibrahim | Corrected |
| AUD-06 | Observation | The V&V plan grades Critical, Major and Minor, but the defect log and inspection process use Major and Minor only, so the "zero open critical defects" gate was read against a label no defect carries | The M3 gate now reads each open Major defect against the Critical meaning (V&V plan section 6, note of 3 Dec) | Tughral Hussain | Corrected |
| AUD-07 | Observation | C-02 has no working automated check. The Checkstyle pattern only matches an `.equals(...)` followed by a `// BigDecimal` comment, so it never fires; its comment also says "flagged, not blocked", but any warning fails the build. A manual search of `src/main` on 3 Dec found no `BigDecimal` compared with `equals`: every money comparison goes through `Money.equals`, which agrees with `compareTo` because `Money` fixes the scale at 2 | Kept as a review and checklist item. The search was repeated on 6 Dec at `9ccfcaa` (code of `30dadcd`): no `BigDecimal` is compared with `equals` in `src/main` | Tughral Hussain | Open |
| AUD-08 | Observation | Contribution was uneven at M3: on 3 Dec, three days before the freeze, all 26 M3 commits on GitHub were by one member (risk R6). At the 6 Dec check, M3 commits merged into `develop` (`m2-baseline..30dadcd`): Muhammad Ibrahim 46, Tughral Hussain 34, Hassan Khalid 8, all 8 through PR #41, opened by the team lead from Hassan Khalid's PR #36. At the final code, all non-merge commits in `m2-baseline..develop` (`aaf5463`, the code of `4cbd7ef`; `qa/scm-evidence.md` 3.4): 97, 37 and 8. The rise from 46 / 34 / 8 is mostly the document lead's `docs:` commits that PR #45 brought into `develop`; without `docs:` commits the counts are 45, 19 and 8. M3 PRs merged, by author: 19, 8 and 0 (`qa/gqm.md`, M14); PR #36 is not merged | Per-member issues #17 and #18 with dates; each member's own PRs are their individual evidence | Muhammad Ibrahim | Open (risk R6) |

## 7. Conclusion

Against the SQAP 5.1.3 gate, on the final code `4cbd7ef` (checked at `30dadcd` on 6 Dec, brought
up to `4cbd7ef` on 7 Dec): (1) every FR traced to a passing test: not met in full. 24 of 38
requirements are verified, 10 partial and none not met; FR-29, FR-30 and FR-32 are not built on
`develop`, because PR #36 was not merged for M3 (`qa/rtm.md`). (2) Coverage: met, 87.7% branches
with `coverageGate` run in CI, and full decision coverage of `RepaymentAllocator` and
`DelinquencyClassifier`. (3) No open Major defect with money impact: see section 5 and the note of
7 Dec below (DEF-053 open; DEF-048 and DEF-049 verified since the check). (4) QR-01 and QR-06 are
verified in the final CI run 47803731177; QR-03's tests pass and its demonstration is due at the
presentation; each M2 CAPA is closed or retained with a reason in section 4. (5) The two injected
failures are shown at the demonstration. CAPA-001, CAPA-005, CAPA-006, CAPA-007, CAPA-009,
CAPA-012 and CAPA-013 are closed. CAPA-002 (DEF-029), CAPA-003 (DEF-004, DEF-005, DEF-030),
CAPA-004 (DEF-048, DEF-049), CAPA-008 (history not rewritten), CAPA-010 (DEF-053) and CAPA-011
(DEF-028, DEF-052) are retained with their open or deferred defects and owners; CAPA-004's
corrective action has been verified since (the note of 7 Dec below). Open findings: AUD-01 (Muhammad Ibrahim),
AUD-07 (Tughral Hussain), AUD-04 (each PR reviewer) and AUD-08 (Muhammad Ibrahim); AUD-02
(Tughral Hussain) is closed.
**Gate and sign-off.** Criteria 1 and 2 of the M3 acceptance gate are reported with their evidence above. For criterion 3, zero open critical defects: at the `30dadcd` freeze, DEF-053 is an open Major defect with money impact (nonconformity) and DEF-048/DEF-049 are deferred; DEF-053 is fixed in `fix/def-053-advance-credit`. Reviewed and signed off by Hassan Khalid (SE431 M3 audit lead, 2026-12-06).

**Note of 7 Dec 2026** (Muhammad Ibrahim, document lead, D-06). The **Gate and sign-off** paragraph above is Hassan Khalid's and is unchanged. The conclusion paragraph before it is the document lead's draft, which he signed off at `30dadcd` on 6 Dec; on 7 Dec the document lead brought it, like the figures in sections 4 to 6, up to the final code `4cbd7ef`, and closed AUD-02. Since the verdict, DEF-048 and DEF-049 are verified: PR #48 (merged `4cbd7ef`) and PR #47 (merged `a50a9f8`), both on 6 Dec at 22:08 PKT. So CAPA-004's corrective action is verified, as `qa/defect-log.md` records; the audit retained CAPA-004 for these two defects, and that disposition is not changed here. DEF-053's fix (`fix/def-053-advance-credit`, PR #49, and PR #50) was not merged: Tughral Hussain requested changes on PR #50 on 7 Dec, and PR #49 targets `main`. So at the final code `4cbd7ef`, DEF-053 is still an open Major defect with money impact. DEF-028's fix is still only on PR #36, which is not merged for M3. Hassan Khalid's review of PR #52 (7 Dec) asked that the final verdict show the open defects, DEF-053 in particular: at `4cbd7ef` the criterion 3 nonconformity recorded at `30dadcd` still applies, because DEF-053 is open.
