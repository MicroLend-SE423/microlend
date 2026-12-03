# MicroLend - Final Quality Audit and CAPA Closure

**Milestone:** M3 (Week 13) · **SE431 M3 lead:** Hassan Khalid (rotation fixed in M1 SE423 section 2) · **Drafted by:** Muhammad Ibrahim (document lead, D-06)
**Status:** draft of 3 Dec 2026; findings and CAPA status are re-checked on the final build <!-- TODO(M3 final): build commit, date, auditor sign-off -->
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
| Checkstyle (C-01 gate, 0 warnings allowed) | 0 findings | <!-- TODO(M3 final) --> | Conforms |
| PMD 7.7.0, open findings | 122 (10 accepted, 28 deferred, 84 false positive) | 117 after the SA-16 refactor (PR #22) <!-- TODO(M3 final): rerun after every M3 merge --> | Conforms |
| PMD in CI (CAPA-002 preventive action) | not run | report-only step from `224d913` (PR #21) | Conforms once merged |
| C-02: `BigDecimal` compared with `compareTo` | inspection checklist only | see AUD-07 | Observation |

Deferred static-analysis defects: DEF-004, DEF-005, DEF-017 and DEF-030 (CAPA-003) and DEF-029
(CAPA-002). Their status at the final build is in section 4.

### 3.3 Testing

The M2 test designs (186 black-box cases, 43 basis paths) were executed against the final build
(`qa/test-execution-report.md`). At M2 no defect came from a test, because a failing test is the
expected red state in TDD. At M3 the QR-01 performance test found DEF-033: end-of-day tasks
refused with `SQLITE_BUSY` at 10,000 loans. It was fixed with write-ahead logging (PR #23). The
mutation run (PIT; 92% killed, test strength 95% at `4f8c364`) is the first direct measure of
test effectiveness. <!-- TODO(M3 final): first-run failures from the execution report -->

### 3.4 SCM audit

| Finding (M2) | Disposition at M3 |
|---|---|
| SCM-01 / DEF-006: PRs merged without review | Fixed by the ruleset (CAPA-001). Every merge from 4 Nov has a non-author approval (`qa/gqm.md`, M11) <!-- TODO(M3 final): M3 PRs --> |
| SCM-02 / DEF-007: PR #6 targets `main`, CI failing | <!-- TODO(M3 final): closed by Hassan Khalid with a comment? --> |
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
| CAPA-001 | DEF-006 | Verified: ruleset with no bypass from 4 Nov | Met at M2: every member reviewed a PR (Ibrahim #8, #11 to #13; Tughral #9, #10, #14, #15; Hassan commented on #8 and approved #15) <!-- TODO(M3 final): M3 reviews per member --> | <!-- TODO(M3 final): Close if met at M3 --> |
| CAPA-002 | DEF-001, DEF-002; DEF-029 | Verified for DEF-001 and DEF-002; DEF-029 <!-- TODO(M3 final) --> | PMD in CI from `224d913` | <!-- TODO(M3 final) --> |
| CAPA-003 | DEF-003, -004, -005, -017, -030 | DEF-017's SA-16 part refactored (PR #22); the rest are owners' M3 refactorings <!-- TODO(M3 final) --> | Complexity reported per method | <!-- TODO(M3 final) --> |
| CAPA-004 | DEF-009, -011, -022 | DEF-009 verified; DEF-011 and DEF-022 <!-- TODO(M3 final): Tughral Hussain --> | `ConcurrentTellerAndEndOfDayTest` in every build; 50 runs in the `qr-evidence` job | <!-- TODO(M3 final) --> |
| CAPA-005 | DEF-010, -012, -023 | DEF-010 and DEF-012 verified; DEF-023 fixed (`d2323e9`) <!-- TODO(M3 final): PR and CI run --> | Schema constraint and test per invariant | <!-- TODO(M3 final): Close once DEF-023 merges --> |
| CAPA-006 | DEF-013 | <!-- TODO(M3 final): Tughral Hussain --> | Payoff test with a non-zero rebate | <!-- TODO(M3 final) --> |
| CAPA-007 | DEF-014 | Request threads done; body cap and amount bound <!-- TODO(M3 final): Tughral Hussain --> | `TellerWebServerTest` cases | <!-- TODO(M3 final) --> |
| CAPA-008 | DEF-015, DEF-032 | None possible without rewriting history | The manual check failed (DEF-032); a CI step now lists every offending commit on a PR (`224d913`) | Retained open: the history keeps five offending commits, and the replacement check is new <!-- TODO(M3 final): result on the M3 PRs --> |
| CAPA-009 | DEF-018 | Verified at M2 | Date-driven calculations tested across a skipped and a backdated date | Close: corrective verified and the test pattern in use |
| CAPA-010 | DEF-024, -025, -026 | <!-- TODO(M3 final): Hassan Khalid; DEF-025 also needs the rate-aware schedule --> | `EndToEndTest` from application to end of day (PR #19) | <!-- TODO(M3 final) --> |
| CAPA-011 | DEF-028 | <!-- TODO(M3 final): Hassan Khalid --> | Tests use postings written by the poster or the engine | <!-- TODO(M3 final) --> |
| CAPA-012 | DEF-031, DEF-008 | Verified: gate executed in CI run 46995596607 | Each gate shown failing once before use | <!-- TODO(M3 final): Close once PR #21 merges and `develop` CI runs the gate --> |
| CAPA-013 | DEF-033 | Verified locally: QR-01 median 19.3 s, no failed task | QR-01 and QR-06 run at volume after every merge | <!-- TODO(M3 final): Close once the `qr-evidence` job passes on `develop` --> |

## 5. Audit of the final quality status

| SQAP commitment | Evidence | Verdict |
|---|---|---|
| Red, then green, then refactor; a green commit does not change `src/test` (5.2.1) | Every green follows a red (`qa/gqm.md`, M12); five green commits change `src/test` (DEF-015, DEF-032) | Nonconformity, retained (AUD-04) |
| One non-author approval before merge; merge commits only (10) | 8 of 8 merges since 4 Nov; merge commits only <!-- TODO(M3 final): M3 PRs --> | Conforms |
| CI builds, tests, runs Checkstyle and coverage on every push (10) | `build.yml`; 109 of 112 runs passed to 3 Dec | Conforms |
| Passing CI is a condition of merging (SCM plan, "Quality gate") | The ruleset has no required status check | Nonconformity (AUD-02) |
| At least 60% branch coverage, enforced by `coverageGate` (5.1.3) | 87.7% branch coverage, but the gate never ran at M1 or M2 (DEF-031); it runs in CI from PR #21 <!-- TODO(M3 final): final figure --> | Corrected (AUD-03) |
| 100% decision coverage on the money path (4.4) | `RepaymentAllocator` 18 of 18 branches, `DelinquencyClassifier` 10 of 10 <!-- TODO(M3 final) --> | Conforms |
| Zero open critical defects at M3 (5.1.3) | Each open Major defect is read against the Critical meaning in V&V plan section 6 <!-- TODO(M3 final): list any open Major defect that meets it, e.g. DEF-022 if still open --> | <!-- TODO(M3 final) --> |
| QR-01 end of day at 10,000 loans within 20 s | Median 19.3 s, slowest 23.2 s (PR #23) <!-- TODO(M3 final): CI runner figure --> | Conforms, small margin |
| QR-06 no lost update or double accrual over 50 runs | 50 of 50 passed | Conforms |
| QR-04 complexity: mean at most 5, none above 15 | Mean 1.81, maximum 12 (`qa/gqm.md`, M8) <!-- TODO(M3 final) --> | Conforms |
| Severity scale used consistently (V&V plan section 6, defect log) | Three levels in the V&V plan, two in the defect log | Observation (AUD-06) |
| AI usage recorded per milestone (5.2.3) | `qa/m1-`, `m2-` and `m3-ai-usage-log.md` | Conforms |
| Baseline tag on `main` at each milestone (10.3) | `m1-baseline`, `m2-baseline` <!-- TODO(M3 final): `m3-baseline` --> | Conforms |

## 6. Findings

| ID | Type | Finding | Action | Owner | Status |
|---|---|---|---|---|---|
| AUD-01 | Nonconformity | Fagan inspection INS-01 was never held (no external inspector assigned), so the SQAP's inspection activity and the inspection-rate metric have no data | Reported as not held in every record; code review used instead; no result invented | Muhammad Ibrahim | Retained open: depends on an assignment outside the team |
| AUD-02 | Nonconformity | The ruleset requires a review but not a passing CI run, although the SCM plan lists CI as a merge gate | Recommended: add the `build` check as a required status check on `main` and `develop`; this needs a repository administrator <!-- TODO(M3 final): decision --> | Tughral Hussain | Open |
| AUD-03 | Nonconformity (corrected) | `coverageGate` was skipped by Gradle at M1 and M2, so the 60% gate never checked coverage (DEF-031) | Fixed in `543de02`; CAPA-012 | Muhammad Ibrahim | Corrected <!-- TODO(M3 final): closed when merged --> |
| AUD-04 | Nonconformity (retained) | Five green commits change `src/test` (DEF-015, DEF-032); three came after CAPA-008's manual check began | History not rewritten (SCM rules); CI check from `224d913` | Each PR reviewer | Retained open |
| AUD-05 | Observation | Records disagreed with each other in 14 places. Examples: a requirement with no BR given one in a heading; a golden-schedule count unlike QR-02's; 8 red/green pairs where the history has 19; an approver misnamed; a CAPA dated before its defect | Corrected on 3 Dec (`4585612`, `79b2292`), each by a correction note or change-log row, not by silent edits. The generators in `qa/tools/` now recount the figures that drifted | Muhammad Ibrahim | Corrected |
| AUD-06 | Observation | The V&V plan grades Critical, Major and Minor, but the defect log and inspection process use Major and Minor only, so the "zero open critical defects" gate was read against a label no defect carries | The M3 gate now reads each open Major defect against the Critical meaning (V&V plan section 6, note of 3 Dec) | Tughral Hussain | Corrected |
| AUD-07 | Observation | C-02 has no working automated check. The Checkstyle pattern only matches an `.equals(...)` followed by a `// BigDecimal` comment, so it never fires; its comment also says "flagged, not blocked", but any warning fails the build. A manual search of `src/main` on 3 Dec found no `BigDecimal` compared with `equals`: every money comparison goes through `Money.equals`, which agrees with `compareTo` because `Money` fixes the scale at 2 | Kept as a review and checklist item; the search is repeated on the final build <!-- TODO(M3 final) --> | Tughral Hussain | Open |
| AUD-08 | Observation | Contribution was uneven at M3: on 3 Dec, three days before the freeze, all 26 M3 commits on GitHub were by one member (risk R6) <!-- TODO(M3 final): counts at the freeze --> | Per-member issues #17 and #18 with dates; each member's own PRs are their individual evidence | Muhammad Ibrahim | <!-- TODO(M3 final) --> |

## 7. Conclusion

<!-- TODO(M3 final): one paragraph. Whether the M3 acceptance gate (SQAP 5.1.3) is met on the final
build; which CAPAs are closed and which are retained, and why; which findings remain open and who
owns them. -->
