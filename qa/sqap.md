# MicroLend - Software Quality Assurance Plan (IEEE 730-2014)

**Milestone:** M3 (Week 13). Final version of the plan outlined at M1 (`docs/M1-SE431-Quality-Requirements-RTM-SQAP.md` section 3).
**SE431 M3 lead for this plan:** Tughral Hussain, who reviews and defends it (4.1). **Document lead and integrator:** Muhammad Ibrahim, who drafts and signs off the M3 set (decision D-06, `docs/planning/team-decisions.md`).
**Version:** 1.0, drafted 2026-12-03 against `develop` before the M3 code freeze; final values filled in on 6 Dec 2026 from the records of the build then final, `develop` at `30dadcd` (the merge of PR #31; CI run 47642799919), and refreshed on 7 Dec 2026 for the final code, `4cbd7ef` (the merge of PR #48, the last M3 code merge; final `develop` CI run 47803731177), after the M3 plan change of Sun 6 Dec, 21:30 PKT moved the submission to Mon 7 Dec (`docs/planning/m3-plan.md`). `m3-baseline` is the merge commit of PR #46, the final `develop` -> `main` pull request, on 7 Dec 2026; a tag cannot name its own commit in its own files, so `git rev-list -n 1 m3-baseline` gives it.

## 1. Purpose and scope

### 1.1 Purpose

This plan states how the team assures the quality of MicroLend and of the process that builds it: which tasks are done, by whom, when, against which standard, and which record shows each was done. It governs every record under `qa/`, `docs/business-rules.md`, and the gates in `build.gradle`, `config/` and `.github/`. Those records are not copied here: each section states the rule, summarises the result, and names the file and IDs that hold the detail (1.4).

### 1.2 Scope

MicroLend is a loan-servicing system in Java 21 with a SQLite file database and a web interface served on 127.0.0.1 only: five modules (`origination`, `products`, `ledger` with `ledger.importing`, `delinquency`, `reporting`) plus `common`, `persistence`, `web` and the root-package composition code. The plan covers M1 (Week 6) to the `m3-baseline` tag (Week 13) and the demonstration. Deployment is out of scope for all three milestones (`docs/business-rules.md` section 1).

### 1.3 Tailoring and structure

Three students are a Very Small Entity under ISO/IEC 29110; the plan follows the Basic profile's project-management and software-implementation processes. An activity not performed is declared not applicable with a reason, as IEEE 730-2014 requires (5.2.3); activities planned but not carried out are listed with their reason in section 12.

Sections 1 to 7 keep the Annex C numbering of the M1 outline, so earlier references ("SQAP 4.4", "SQAP 5.1.3", "SQAP §6.3" in `README.md`, `build.gradle`, `config/checkstyle.xml`, `qa/vv-plan.md` and `docs/business-rules.md`) still resolve. "SQAP 3.1" in `qa/vv-plan.md` means the inspection note of the M1 SE431 document, now 8.2. Sections 8 to 12 hold the detail the Annex C items point to.

### 1.4 Records governed by this plan

| Record | File | Section |
|---|---|---|
| Business rules BR-01 to BR-43, team thresholds | `docs/business-rules.md` | 4.4, 10.4 |
| Traceability: FR-01 to FR-32, QR-01 to QR-06, C-01 to C-04 | `qa/rtm.md` (v3 at M3) | 5.1, 9 |
| V&V plan (IEEE 1012) | `qa/vv-plan.md` | 9.1 |
| Test designs | `qa/test-design/black-box.md`, `qa/test-design/white-box.md` | 9.2 |
| Test execution report | `qa/test-execution-report.md` | 5.1.3, 9.5 |
| Fagan inspection INS-01 | `qa/inspections/` | 8.2 |
| Static-analysis report | `qa/static-analysis-report.md` | 8.3 |
| Defects and CAPA | `qa/defect-log.md` | 6.7 |
| SCM evidence | `qa/scm-evidence.md` | 10 |
| Risk register | `qa/risk-register.md` | 6.5 |
| GQM programme | `qa/gqm.md` | 6.2 |
| Final audit | `qa/final-audit.md` | 8.4 |
| Team decisions D-01 to D-06; M3 plan and interface contracts C-1 to C-4 | `docs/planning/team-decisions.md`, `docs/planning/m3-plan.md` | 4.5, 10.4 |
| AI usage logs, one per milestone | `qa/m1-ai-usage-log.md`, `qa/m2-ai-usage-log.md`, `qa/m3-ai-usage-log.md` | 5.2.3 |

## 2. Definitions and acronyms

| Term | Meaning in this plan |
|---|---|
| BR, FR, QR, C-0n | Business rule (`docs/business-rules.md`); functional requirement, quality requirement, constraint (`qa/rtm.md`) |
| Interface contract C-1 to C-4 | An M3 interface one member builds for another (`docs/planning/m3-plan.md`); not the constraints C-01 to C-04 |
| TC-xxx-nn | Test case; the prefix names the module, and each case traces to an FR, QR or constraint |
| DEF, CAPA, SA, SCM, R, D | Defect; corrective and preventive action; static-analysis finding; SCM nonconformance; risk; team decision |
| Money path | Code that computes or writes money: allocation, posting, ledger, penalty, classification |
| Integrity level | IEEE 1012 rank (1 to 4) of a component's failure consequence; sets the minimum V&V rigour (`qa/vv-plan.md` section 3) |
| Paisa; compensating entry | 1/100 rupee (C-04); a reversal line that corrects a posted ledger line without changing it (BR-24) |
| DPD, EOD, PAR30 | Days past due (BR-29); end-of-day run (BR-33); portfolio at risk over 30 days (BR-36) |
| Error, defect, failure | A human mistake; the fault it leaves in a work product; the wrong behaviour when that fault executes |
| EP, BVA, CFG, V(G) | Equivalence partitioning; boundary value analysis; control-flow graph; cyclomatic complexity (E - N + 2 = P + 1), the number of basis paths |
| Mutation score, test strength | Killed mutants over all mutants; killed over mutants reached by a test (PIT) |
| GQM, CoQ, VSE | Goal-Question-Metric; cost of quality; Very Small Entity |

## 3. Reference documents

### 3.1 Standards and course documents

| Reference | Used for |
|---|---|
| IEEE Std 730-2014, Software Quality Assurance Processes | Structure (Annex C); product and process assurance |
| IEEE Std 1012-2016, Verification and Validation | `qa/vv-plan.md`; integrity levels |
| IEEE Std 1028-2008, Software Reviews and Audits | Review and audit types; inspection process (section 8) |
| ISO/IEC 25010:2011, product quality model | QR-01 to QR-06 |
| ISO/IEC/IEEE 12207:2017, life cycle processes | QA, configuration management, verification and validation processes |
| ISO/IEC/IEEE 29148:2018, requirements engineering | Functional requirements, quality requirements and constraints kept apart |
| ISO/IEC 29110, VSE profiles (Basic profile) | Tailoring (1.3) |
| Laporte and April, *Software Quality Assurance*, Wiley-IEEE Press, 2018 | Risk exposure E = P x C; cost-of-quality model |
| *[Updated] SE423 x SE431 Joint Semester Project Guidelines*, Fall 2026 (three milestones, issued 7 Oct 2026) | The agreement (6.1); condensed in `docs/course/joint-project-requirements.md` |

### 3.2 Project documents

`docs/M1-SE423-Proposal-OOD-Pattern-Plan.md` and `docs/M1-SE431-Quality-Requirements-RTM-SQAP.md` (design, quality requirements, RTM v1, SQAP outline, CoQ estimate); `docs/M2-SE423-Architecture-Implementation.md` and `docs/M2-SE431-Verification-Baseline.md` (M2 build and verification baseline); the M3 SE423 and SE431 documents (`docs/M3-SE423-Final-System.md`, `docs/M3-SE431-Final-SQA.md`); `README.md`, `.github/` and `config/` (branch rules, ownership, gates).

## 4. SQA plan overview

### 4.1 Organisation and independence

| Member | Modules and pattern | Standing SQA duties |
|---|---|---|
| Muhammad Ibrahim (2023446) | `origination`, `delinquency`, `ledger.importing`; Adapter; loan creation (contract C-4) | Team lead and integrator M1 to M3; document lead M2 and M3 (D-05); INS-01 moderator and recorder |
| Hassan Khalid (2023242) | `products`, `reporting`; Factory Method | INS-01 reader |
| Tughral Hussain (2023532) | `ledger`, `persistence`, `web`; Decorator | INS-01 author; CI workflow owner; M2 SCM review and first PMD runs (DEF-001 to DEF-008) |

Each member writes and defends the tests and record entries for their own modules; `CODEOWNERS` routes each PR to the owner of the paths it touches.

**SE431 lead rotation**, committed at M1 so that each member leads each kind of quality artifact once (`docs/M1-SE423-Proposal-OOD-Pattern-Plan.md` section 2):

| Milestone | SQAP, V&V and risk register | Requirements, RTM and test design | Inspection, analysis and measurement |
|---|---|---|---|
| M1 | Muhammad Ibrahim: SQAP outline, initial risk register | Hassan Khalid: quality requirements, RTM v1 | Tughral Hussain: standards awareness, cost of quality |
| M2 (planned, not followed) | Hassan Khalid: V&V plan, risk update | Tughral Hussain: test designs, RTM update | Muhammad Ibrahim: inspection and CAPA, static analysis, SCM evidence |
| M3 | Tughral Hussain: this SQAP, final risk register | Muhammad Ibrahim: test execution and coverage report, RTM v3 | Hassan Khalid: GQM programme, final audit and CAPA closure |

M2 deviated: with no lead assigned by 16 Nov, D-05 made Muhammad Ibrahim lead for every M2 record, owners writing and defending their module parts, and excluded M2 from the rotation. M3 returns to it (D-06), so Hassan Khalid never leads an SQAP, V&V or risk artifact, nor Tughral Hussain a requirements or test-design one (section 12). At M3 the document lead drafts the set; each rotation lead reviews and defends their artifacts.

**Independence.** Three people cannot have an organisationally independent QA function. Substitutes, with their limits:

1. **Non-author approval** under ruleset `main-protection` (10.2). PRs #8 to #13 complied; six earlier merges did not (DEF-006, CAPA-001). On PRs #11 to #13 the reviewer also made the last, metadata-only push (SCM-05). Hassan Khalid reviewed none of the six, so CAPA-001's preventive action (every member reviews a PR each milestone) was not met at M2. At M3 every PR merged into `develop`, #16 to #51, has an approving review by a non-author: Tughral Hussain approved Muhammad Ibrahim's and Ibrahim approved Tughral's. Hassan Khalid reviewed PRs #28 (approval) and #29 (changes requested), and both reviews were later dismissed (the second by the team lead, after no reply to the authors' answer); on 6 Dec he left comment reviews on PRs #42, #43 and #46. So the preventive action was met by all three members, but the approvals that let the M3 PRs merge came from two.
2. **Inspection roles:** the author never moderates, reads or records their own inspection.
3. **External inspector** from another team: none assigned, so INS-01 has not been held (R3, 8.2).
4. **Independent code review** of the M2 code (DEF-018 to DEF-023).

### 4.2 Software product risk

The risk is financial, not safety-related: a wrong figure does not crash, it flows into balances, provisions and reports. SQA depth follows the integrity levels of `qa/vv-plan.md` section 3. Level 4 (posting path, ledger tables, penalty, classification, the concurrent end-of-day engine) gets inspection, basis-path, invariant, fault-injection and repeated concurrency tests, and the 100% decision-coverage policy (4.4); level 3 (`products`, `Money`) golden schedules and BVA; level 2 (`origination`, `reporting`) EP, BVA and review; level 1 (web, composition root) PR review and the demonstration. Risks R1, R5 and R12 track it. No regulatory conformance is claimed: the thresholds in `docs/business-rules.md` section 8 are team decisions, confirmed on 9 Oct 2026.

### 4.3 Tools

| Tool | Version and source | Question it answers | When |
|---|---|---|---|
| JDK (Temurin in CI) | 21; `build.gradle` toolchain, `actions/setup-java@v4` | Same language level locally and in CI | Every build |
| Gradle wrapper | 8.10.2 | Reproducible build | Every build |
| JUnit Jupiter | 5.11.3 BOM | Does each rule hold at its boundaries? | Every build |
| ArchUnit | 1.3.0 | No module cycles; layering (C-03) | Every build |
| JaCoCo | 0.8.12 | Coverage; complexity per method (QR-04) | Every build; gate in CI from M3 |
| Checkstyle | 10.18.2, `config/checkstyle.xml` | Coding standard, C-01 | Every build, 0 warnings allowed |
| PMD | 7.7.0, `config/pmd-init.gradle` | Error-prone and design problems | In CI on every push since PR #21 (report only); on demand locally |
| PIT | plugin `info.solidsoft.pitest` 1.15.0, JUnit 5 plugin 1.2.1 | Do the tests detect injected faults? | On demand from M3 |
| GitHub Actions, ruleset, `CODEOWNERS`, PR template, `gh` | `ubuntu-latest`; actions v4 | Build and gates on every change; SCM evidence | Every push and PR |
| pandoc, `pagedjs-cli` ^0.4.3, `@mermaid-js/mermaid-cli` ^12.0.0 | `docs/package.json` | PDFs built from the markdown records | Each submission |

### 4.4 Standards, practices and conventions

**Coding standard.** `config/checkstyle.xml`, with `maxWarnings = 0`, so any finding fails the build. Besides the constraints below it caps cyclomatic complexity at 15, methods at 60 lines, files at 400 lines and parameters at 6; rejects `catch (Exception)`, empty catch blocks (unless the variable is `expected` or `ignored`) and non-private instance fields; and requires Javadoc on public API.

| ID | Constraint | Enforcement | Evidence |
|---|---|---|---|
| C-01 | Money is never `double` or `float` | Checkstyle `IllegalType` and `IllegalToken`; money built by `Money.of(BigDecimal)`, scale 2, HALF_EVEN, no negatives (BR-15, BR-40, BR-43) | 0 Checkstyle findings in every CI run; INS-01 item A-01 |
| C-02 | `BigDecimal` compared with `compareTo() == 0` | PR template; INS-01 item A-02. The Checkstyle pattern `NoBigDecimalEquals` matches only `.equals(...)` followed by a `// BigDecimal` comment, so it is not a real control | Review only |
| C-03 | No cycles between module packages | `ArchitectureTest` in every build | PR #8 CI run 43596655380; PR #9 CI run 44930290499 |
| C-04 | Money columns are `INTEGER` paisa | Schema DDL; `SchemaMigratorTest`, `SqliteLedgerRepositoryTest` | CI run 42982638575 |

**Metric thresholds.** QR-04 (mean cyclomatic complexity at most 5, none above 15, no file above 400 lines); branch coverage at least 60%; 100% decision coverage of `RepaymentAllocator` and `DelinquencyClassifier` (the M1 money-path policy, 9.4).

**Ledger.** Append-only: no `UPDATE` or `DELETE` on `ledger_entry`; corrections are compensating entries (BR-24, QR-05); every posting balanced and written in one transaction (BR-23).

**Commits.** `test(red):`, `feat(green):`, `refactor:` for TDD cycles; `fix:`, `docs:`, `chore:`, `build:`, `test:` otherwise. A `feat(green)` commit changes no file under `src/test` (CAPA-008).

**Static-analysis triage.** Each PMD finding gets a stable ID `SA-nn` and a disposition: fixed, accepted, deferred (as a DEF with a CAPA) or false positive, each with a reason (8.3).

**Documentation.** Records are markdown in `qa/` and `docs/`, versioned with the code, each naming the commit it describes. IDs are never reused. Registers are append-only, with superseded values in their change logs. PDFs are generated from these files (7.1).

### 4.5 Effort, resources and schedule

M1 estimated about 63 student-days: 39 of construction and 24 of SQA. The repository holds no time log by activity, and `qa/gqm.md` does not measure effort either (section 7: no effort log was kept), so actual effort is not claimed.

Milestones: M1 (Week 6, `m1-baseline` 10 Oct 2026); M2 (Week 10, submitted 22 Nov 2026 after an extension, `m2-baseline`); M3 (Week 13): code freeze Sat 5 Dec 2026 18:00 PKT; `m3-baseline` tagged and submitted by Mon 7 Dec 23:59 PKT (10.3). The M3 plan change of Sun 6 Dec, 21:30 PKT moved it from Sun 6 Dec, and after it let only PR #36 and fixes for logged defects merge, each a red-green pair reviewed by another member. M3 is planned in `docs/planning/m3-plan.md` (PR #16): each owner builds their own modules against interface contracts C-1 to C-4, issues #17 (Tughral Hussain) and #18 (Hassan Khalid) hold each member's checklist, and work not merged by the freeze is reported as an open defect with its owner.

| Activity | SQA task | M1 | M2 | M3 |
|---|---|---|---|---|
| Requirements | Rules frozen; QRs with targets; two-way RTM audit | 43 BRs, 32 FRs, 6 QRs, 4 constraints | RTM v2.3: 33 of 38 tested; no rogue code | RTM v3 final status |
| Design | Pattern and layering checks in review; C-03 | Class views matched to RTM (7 Oct) | `ArchitectureTest` in every build | Deviations justified (SE423 M3) |
| Construction | TDD trail; Checkstyle; PR review; static analysis | CI and Checkstyle from 4 Oct | 37 red/green pairs; 122 PMD findings triaged | PMD re-run; refactoring metrics (CAPA-003) |
| Verification | Test design; inspection; coverage; fault injection; concurrency | Technique per requirement | 186 black-box cases; 6 white-box methods; INS-01 package | Cases executed; coverage gate; mutation testing |
| Validation | Team decisions on ambiguous rules; demonstration | Thresholds confirmed 9 Oct | D-01 to D-06 | Demonstration with two injected failures |
| Release | Baseline; SCM evidence; audit | `m1-baseline` | `m2-baseline`; SCM-01 to SCM-05 | `m3-baseline`; final audit |

## 5. Activities, outcomes and tasks

### 5.1 Product assurance

**5.1.1 Evaluate plans for conformance.** At each milestone the document lead checks that the SE423 design, the V&V plan and this SQAP describe what was built. At M2 the V&V plan was re-checked against three builds (`701c161`, `4067d2f`, `e7ecce6`), with each requirement's status taken from CI. Departures from the M1 plan are listed in section 12.

**5.1.2 Evaluate product for conformance.** By inspection (8.2), static analysis (8.3), tests traced to RTM IDs (section 9), `ArchitectureTest`, and schema constraints tested on a real SQLite file. M1 rated functional suitability and reliability Critical, security (integrity) and maintainability High, performance Moderate, the other three Low (M1 SE431 section 1.1).

| QR | ISO 25010 characteristic | Target | Check | At `m2-baseline` |
|---|---|---|---|---|
| QR-01 | Performance: time behaviour | 10,000 loans, 4 threads: median of 5 runs at most 20 s, none above 25 s | `EndOfDayPerformanceTest` | Planned |
| QR-02 | Functional suitability: correctness | 0 discrepancies against 30 golden schedules | `GoldenScheduleTest` | 3 of 30 pass |
| QR-03 | Reliability: fault tolerance | At 10 or more failure points: debits equal credits, no orphan lines | `PostingFaultInjectionTest`; demonstration | 14 points pass |
| QR-04 | Maintainability | Thresholds in 4.4 | JaCoCo, Checkstyle | Mean 1.81, highest 12 |
| QR-05 | Security: integrity | No mutator on `LedgerEntry`; no `UPDATE` or `DELETE` on `ledger_entry` | Inspection; `LedgerImmutabilityTest`; source scan | Tests pass; inspection item owed |
| QR-06 | Reliability: maturity | 50 runs: no lost update or double accrual; balances equal a single-threaded run | `ConcurrentTellerAndEndOfDayTest` | Passes once per build; 50 runs not set up |

Final status: `qa/rtm.md` v3.2 section 2 and `qa/test-execution-report.md`. At the final code `4cbd7ef`, from the `qr-evidence` CI job (final run 47803731177), the final build and the test sources: **QR-01 met**, median 11.1 s and slowest 11.2 s, no failed task (on `30dadcd`, run 47642799919, 11.1 s and 11.4 s; before PR #39 indexed `ledger_entry` by loan, it failed four `develop` runs, the last at a 28.9 s median, DEF-051). On the demonstration laptop, with other work running on it, local runs missed the limit: medians 55.7 s and 38.8 s on 6 Dec, and 134.3 s on 7 Dec at the code of `4cbd7ef` (slowest 149.8 s, no failed task); QR-01 is judged on the CI runs and re-run on the laptop, with nothing else running, before the demonstration. **QR-02 partial**, 3 of 30 golden schedules. **QR-03 partial**: `PostingFaultInjectionTest` passes at 14 points and with a failure inside the production transaction (PR #29); the demonstration is due at the presentation. **QR-04 met by analysis**: mean complexity 1.78 over 506 methods, highest 12 (`Applicant` constructor), none above 15. **QR-05 partial**: the automated checks pass, but the INS-01 checklist item was not done, as INS-01 was never held (R3). **QR-06 met**, 50 of 50 runs.

**5.1.3 Evaluate product for acceptability.** The acceptance gate for the build at `m3-baseline`:

1. Every FR traces to a test that passes on the final build, and every production class to a requirement (RTM v3).
2. Branch coverage at least 60% (`coverageGate` in CI); 100% decision coverage of `RepaymentAllocator` and `DelinquencyClassifier`.
3. No open Major defect with money impact (wrong money, an unbalanced or altered ledger, data loss, a race that changes balances: the "Critical" class of `qa/vv-plan.md` section 6).
4. QR-01, QR-03 and QR-06 evidenced; every M2 CAPA closed or justified (`qa/vv-plan.md` section 7).
5. Two injected failure scenarios handled in the demonstration.

Results go into `qa/test-execution-report.md` and `qa/final-audit.md`; a criterion not met is reported as not met, with its defect and owner. The facts on the final build (`4cbd7ef`, `qa/final-audit.md` section 7):

1. Traceability: not met in full. 29 of 32 FRs (FR-01 to FR-28, FR-31) have passing tests; RTM v3.2 counts 24 of 38 requirements verified, 10 partial and none not met. FR-29, FR-30 and FR-32 are not built on `develop`, because PR #36 was not merged for M3 (team decision of 7 Dec, R9). All 152 production files trace to a requirement.
2. Coverage: met. 87.7% branches (689 of 786), above 60%, with `coverageGate` run in CI (final run 47803731177); `RepaymentAllocator` 18 of 18 branches, `DelinquencyClassifier` 10 of 10.
3. Open Major defects on `develop`: DEF-053 (advance credit never applied; open, Hassan Khalid; its fix on PRs #49 and #50 was not merged) and DEF-028 (fix only on PR #36, not merged for M3). DEF-048 and DEF-049 (Muhammad Ibrahim), deferred at the freeze, are verified (PRs #48 and #47, 6 Dec). `qa/test-execution-report.md` and the final audit both read DEF-053 as having money impact.
4. QR-01 and QR-06 met in the final CI run 47803731177; QR-03's tests pass and its demonstration is due at the presentation. The final audit closes seven CAPAs and retains six with their open or deferred defects and owners (6.7). Since then CAPA-004's corrective action is verified: DEF-048 and DEF-049, for which it was retained, are verified (PRs #48 and #47).
5. The two injected failures are shown at the demonstration, after submission.

Criterion 3 (zero open critical defects): the final audit's lead, Hassan Khalid, gave the verdict "Nonconformity at `30dadcd` (DEF-053 has money impact; fixed in `fix/def-053-advance-credit`)" and signed off the audit on 6 Dec. That fix was not merged, so at the final code `4cbd7ef` DEF-053 is still open (the document lead's note of 7 Dec in `qa/final-audit.md` section 7).

**5.1.4 Evaluate product life-cycle support.** At each baseline: `README.md` build steps work from a clean clone with JDK 21; schema upgrades are tested (`SchemaVersion2Test`; `SchemaVersion3Test` at M3); SE423 class views match the code and the RTM design-element column; PDFs are rebuilt. A mismatch is a Documentation defect. At M3: schema upgrades are tested from version 1 to version 6 (`SchemaVersion2Test` to `SchemaVersion6Test`); `README.md` was brought to M3 in `dee32b5`. On 6 Dec two documentation mismatches were found: the test designs named a test that PR #31 replaced, corrected in `2597cb7` with no defect logged (`qa/test-execution-report.md` section 7); and three facts in this plan and the risk register disagreed with their sources (DEF-055). At M3 the build ran from a fresh checkout in CI on every push (final run 47803731177) and as a clean local build of the final code; the PDFs were rebuilt from the final sources on 6 Dec, and again on 7 Dec for the final code; the SE423 class names were checked against the RTM design-element column on 5 Dec (`8e9572e`).

**5.1.5 Measure products.** From the final build, interpreted in `qa/gqm.md`: tests, coverage, money-path decision coverage, complexity per method, PMD findings, defects by module, severity and source, mutation score. At `m2-baseline`: 492 tests, 0 failures; 95.4% line, 87.7% branch coverage; mean complexity 1.81, highest 12; 122 PMD findings triaged; 30 defects, 12 Major. On the final build (the code of `4cbd7ef`, `qa/gqm.md` section 5): 612 tests, 0 failures; 95.7% line, 87.7% branch coverage; money-path decision coverage 18 of 18 and 10 of 10; mean complexity 1.78, highest 12, over 506 methods; 128 PMD findings triaged (the fixes of PRs #47 and #48 add none); 55 defects, 21 Major; 876 mutants, 92.0% detected, test strength 95.4%. After `30dadcd` three code PRs merged into `develop`: #42 (two Javadoc comments), #47 (DEF-049) and #48 (DEF-048). After `4cbd7ef` only documents merged, so `m3-baseline` holds the code of `4cbd7ef`.

### 5.2 Process assurance

**5.2.1 Evaluate life-cycle processes for conformance.** Evidence is re-collected each milestone into `qa/scm-evidence.md`:

| Rule | Check | Result at M2 |
|---|---|---|
| TDD: `test(red):` before `feat(green):`; green commits leave `src/test` alone | Red and green hashes in each PR; `git show --stat` by the reviewer; trail recounted from `git log` | 37 pairs in PRs #8, #9, #11, #12; one trail defect (DEF-015, deferred: history is not rewritten); PR #6 had a green with no red and was superseded |
| Non-author review; reviewer merges | Ruleset; PR history | 6 of 6 since 4 Nov; DEF-006 before |
| Merge commits only; no force push | Ruleset; merge buttons | Held, except one approved force push (SCM-04, 10.5) |
| CI green before merge | `.github/workflows/build.yml` | 94 of 97 runs passed (4 Oct to 22 Nov), 3 failures explained |

Until 6 Dec, 22:08 PKT the ruleset had no required-status-check rule, so a failing run did not block the merge button; the reviewer's practice was the control. Since then ruleset 24454518 requires the `build` check on `main` and `develop`, strict policy off (added by Tughral Hussain; AUD-02 and SCM-06 closed). It came just after the last code merge, PR #48; PR #51 (7 Dec) is the first merge under it. **M3:** `develop` gained 27 `test(red)`, 27 green and 4 `refactor:` commits since `m2-baseline` (`m2-baseline..4cbd7ef`), and no green commit changes `src/test`. Every one of the 26 M3 merges into `develop` has a non-author approval of the merged head and a merge commit; six were merged by their author after the approval (SCM-08), and PR #31 after the merge deadline (SCM-09). `develop` CI failed in four of its 32 M3 runs (at `90d9a6a`, the PR #23 merge; twice on `c366a67`; once on `c300447`), each time because QR-01 missed its target in the `qr-evidence` job while the `build` job passed, and merging continued: the missing required status check was a real gap (R13). The `build` job passed in all 32. PR #39's merge and every merge after it passed: six runs to `30dadcd`, the last 47642799919, and every run since, the last 47803731177 on `aaf5463` (the code of `4cbd7ef`). From 4 Oct to the collection of 7 Dec, 249 of 261 CI runs passed; in M3, 152 of 161. The nine M3 failures are the four `develop` runs above, a Maven Central rate limit on PR #35, two runs of PR #36 whose head was then a red commit, and one run each on the unmerged PRs #49 (a scratch test that did not compile) and #50 (a Maven Central rate limit; the pull-request run on the same commit passed) (`qa/scm-evidence.md` section 3.2).

**5.2.2 Evaluate environments.** The build pins a Java 21 toolchain with no resolver, so a machine without JDK 21 fails rather than compiling differently; the wrapper pins Gradle 8.10.2. Members build on Windows, CI on Linux; CI is the single source of truth for a green build. The one environment failure was the lost executable bit on `gradlew` (two runs on 4 Oct 2026).

**5.2.3 Evaluate subcontractor and supplier processes.** Subcontractor evaluation is **not applicable**: there are no subcontractors. Suppliers are open-source components and tools:

- **Libraries.** `sqlite-jdbc` 3.46.1.3, `commons-csv` 1.12.0, JUnit 5.11.3 and ArchUnit 1.3.0, pinned in `build.gradle`, tested by every CI run, changed only by a reviewed PR. Commons CSV is reached only through the two bank Adapters. No vulnerability scan is run; accepted because the application is never deployed and binds to 127.0.0.1 only.
- **AI tools.** The guidelines allow them if every member can explain and defend what they submit. Each significant AI-assisted contribution is recorded, when the work is done, in that milestone's AI usage log (guidelines §9): tool and version, purpose, prompt summary, material adopted, modifications, verification. The team rules of `qa/m1-ai-usage-log.md` apply unchanged (generated code enters only through the module owner; no generated test accepted unread; rules and thresholds are team decisions; anything a member cannot explain is rewritten or withdrawn). The PR template asks for the log entry, each log ends with a declaration by all three members, and risk R8 tracks the residual risk.

**5.2.4 Measure processes.** Of the three M1 measures, inspection rate cannot be measured while INS-01 is not held; defect-removal effectiveness by phase comes from the defect log's source and date columns; rework share is not measured, as effort is not time-logged. Added: CI pass rate, PR review conformance, red/green pairs per PR, CAPA closure rate. Values in `qa/gqm.md` section 5 (collected 7 Dec): CI pass rate 249 of 261 runs (95.4%), in M3 152 of 161 (94.4%); review before merge 27 of 27 M3 merges, 26 of them into `develop` (M11); TDD trail 64 of 64 greens after a red, and no M3 green changes `src/test` (M12), with the red and green commits of each PR in `qa/scm-evidence.md` section 3.3; 21 of 21 Major defects with a CAPA, and of the 13 CAPAs 7 closed by the M3 final audit, 1 with its corrective action verified since (CAPA-004) and 5 open (M10). As a proxy for defect-removal effectiveness (M5), reviews found 39 of the 55 defects and 18 of the 21 Majors, tests 3 (2 Major) and static analysis 8 (all Minor).

**5.2.5 Assess staff skill and knowledge (training).** M1 recorded that concurrency, white-box design, static analysis and Fagan inspection would be taught after they had to be designed for (R7, exposure 16). The team designed structures early, deferred technique detail until each lecture, and started at M1 the evidence streams that cannot be rebuilt later (TDD trail, CI history, baselines). Each skill was then checked against a tool: V(G) computed two ways and compared with JaCoCo and PMD; the QR-06 test shown to fail in 3 of 3 runs with `LockingPoster` removed; every PMD finding triaged. Fagan inspection remains unpractised. R7 fell from 16 to 8 at M2, and to 4 (mitigated) at M3. Before the demonstration each member must explain their module, pattern, refactoring and tests without notes (`docs/planning/m3-plan.md`).

## 6. Additional considerations

### 6.1 Contract review

The joint-project guidelines are the agreement, condensed in `docs/course/joint-project-requirements.md`. Each milestone document maps every rubric criterion to its section and file (M2: `docs/M2-SE431-Verification-Baseline.md` section 1.2). The M1 documents were re-checked against the updated guidelines on 7 Oct 2026. M3: `docs/M3-SE431-Final-SQA.md` section 1.2, and the rubric table at the head of `docs/M3-SE423-Final-System.md`.

### 6.2 Quality measurement

`qa/gqm.md`, led at M3 by Hassan Khalid, holds the goal, questions, metric definitions, data, interpretation, and the script that collects the data from the final build and the repository (JUnit, JaCoCo and PIT reports, the defect log, Git and GitHub history). It uses the measures of 5.1.5 and 5.2.4. Goal G1: analyse the MicroLend construction process (code, automated tests, reviews and the CI gate) to evaluate its effectiveness at producing correct money-handling code (fault detection, defect closure and conformance to the team's own process), from the viewpoint of the QA team. Three questions (Q1.1 test effectiveness, Q1.2 defect sources and closure, Q1.3 process conformance) are answered by 14 metrics, M1 to M14. The collector is `qa/tools/gqm_metrics.py`, which writes `qa/gqm-data.md`.

### 6.3 Waivers and deviations

A departure from this plan, a frozen record or a team decision is recorded where it occurs, with reason, date and approver: a change-log row in `docs/business-rules.md`, a history line in `docs/planning/team-decisions.md`, a DEF and CAPA when a rule was broken, or a change-log entry in `qa/risk-register.md`. No separate waiver register was kept; section 12 lists every deviation from the M1 plan. A missing record is itself a defect (DEF-016: the BR-19 clarification has no change-log row).

### 6.4 Task repetition

Every push and PR re-runs the full suite, Checkstyle and (from M3) the coverage gate. PMD is re-run at least once per milestone, with stable IDs so only new findings need triage. SCM evidence and the two-way RTM audit are redone each milestone. An inspection is repeated if it finds more than 5 Major defects or its rework touches more than 20% of the inspected lines. A defect closes only after the run that shows the fix.

### 6.5 Risk management and risk to performing SQA

`qa/risk-register.md` gives each risk probability, consequence, exposure E = P x C, priority, mitigation, owner, status and residual exposure. It is re-scored each milestone and when a risk materialises or closes; rows are never rewritten, and superseded values go into its change log. Findings can add risks (R12 came from the review defects of 21 and 22 Nov). At `m2-baseline`: R1 to R12, R10 closed, R2, R3 and R6 materialised. At M3 Tughral Hussain leads the final register, which judges each mitigation against evidence and records every residual exposure. At M3 (freeze values of 6 Dec): R10 and R11 closed; R7 mitigated; R3 materialised (20); R2, R6 and R9 materialised in part, all for `products` and `reporting`; R1, R4, R5, R8, R12 and R13 open. Critical: R3 and R8. The highest residual exposure is R3 (20, the inspection that was never held), then R1 and R8 (10 each).

| Risk to SQA named at M1 (section 6.5) | Register | Outcome |
|---|---|---|
| External inspector not arranged | R3 | Materialised (exposure 20 at M2); INS-01 not held |
| Techniques taught late | R7 | Reduced from 16 to 8 at M2 |
| One member carrying the SQA load | R6 | Materialised at M2 (D-05); M3 returns to the rotation (4.1) |
| Exam weeks compressing the inspection | R3 | Not reached: the inspection was never scheduled |

### 6.6 Communications strategy

Channels with a record: PR discussions, whose findings become DEF rows; the decision record (D-01 to D-06, each with a reopen condition, confirmed on 16 Nov 2026 by one member for the team while the other two were away); handoff notes (`docs/planning/m2-handoff-hassan.md`, `m2-handoff-ibrahim.md`, `m2-code-todo.md`); and at M3 `docs/planning/m3-plan.md` with issues #17 and #18. The weekly 15-minute invariant session planned at M1 left no record.

### 6.7 Non-conformance process: problem reporting and corrective action

**Reporting.** An anomaly from any source (inspection, static analysis, a failing test on `develop`, a review comment, SCM or CI review, a validation disagreement) becomes a row in `qa/defect-log.md`: `DEF-nnn`, source and finder, date, artifact and line, description, type (Logic, Data, Interface, Standards, Documentation), severity, RTM or BR reference, status, CAPA. The log records the defect, not who wrote it; rows are appended, and status changes show in Git history.

| Severity | Meaning | Required response |
|---|---|---|
| Major | Wrong result, lost or unbalanced money, a broken invariant (BR-23, BR-24), data corruption, a security hole, or a failure visible to a user or the end-of-day run | Fix in the milestone, or defer with reason, owner and CAPA. With money impact (the "Critical" class of `qa/vv-plan.md` section 6): fix before the baseline, with a regression test |
| Minor | No change in behaviour now: naming, Javadoc, a weak test, standards | Fix or justify; may be batched |

**Status:** Open, Fixed, Verified (closed); Deferred (reason and CAPA); Rejected (reason).

**CAPA rule.** A CAPA is opened for every Major defect and for any defect type that recurs 3 or more times. "Type" means the same fault pattern, such as literals in conditions (DEF-005, DEF-017, DEF-030, under CAPA-003), not the five-value Type column. Each CAPA gives root cause, corrective action, a preventive action that changes the process (checklist item, Checkstyle rule, test pattern or review rule), owner, due date and verification evidence.

**Closure.** A defect closes with its fix commit and the run that shows it; a CAPA, when its verification evidence is recorded. Open CAPA are reviewed each milestone; the final audit closes each or keeps it open with a reason (8.4).

**State.** At `m2-baseline`: 30 defects (12 Major), 11 fixed or verified, 7 deferred, 12 open; CAPA-001 to CAPA-011, 8 open. M3 adds DEF-031 (coverage gate never executed, 9.4). Final (`develop` at the final code `4cbd7ef`, recounted on 7 Dec): 55 defects (21 Major, 34 Minor), of which 25 were found at M3 (DEF-031 to DEF-055, 9 Major; 17 fixed or verified, 1 fixed in part, 2 deferred, 5 open); 40 fixed or verified (26 verified, 14 fixed), 3 fixed in part, 5 deferred and 7 open (DEF-028's fix is only on unmerged PR #36). The count of 6 Dec, at `30dadcd`, was 37 fixed or verified, 7 deferred and 8 open; DEF-055, DEF-048 and DEF-049 have been verified since. CAPA-012 and CAPA-013 were opened at M3, 13 in all. The log marks none closed: 5 have a verified corrective action, 2 are effective and 6 are open. The final audit (6 Dec, at `30dadcd`) closes seven (CAPA-001, CAPA-005, CAPA-006, CAPA-007, CAPA-009, CAPA-012, CAPA-013) and retains six with their open or deferred defects and owners (CAPA-002, CAPA-003, CAPA-004, CAPA-008, CAPA-010, CAPA-011). Since the audit, CAPA-004's corrective action is verified: DEF-048 and DEF-049, for which it was retained, are verified (PRs #48 and #47), and the log records it as "Corrective action verified" (7 Dec).

## 7. SQA records

### 7.1 Collect, file, maintain and dispose

| Record | Kept in | Retention |
|---|---|---|
| Code, tests, build and gate configuration | Git | Permanent; each baseline reproducible from its tag |
| Plans and SQA records | Markdown in `qa/` and `docs/` | Permanent; any version by `git show <tag>:<path>` |
| CI test, coverage and Checkstyle reports | Actions artifact `build-reports` | 90 days. Quoted figures cite the run ID and are copied into the markdown, so they outlive the artifact |
| PMD and PIT reports | Local `build/reports/` | Not kept; results transcribed, with the commit, into the record that uses them |
| PR reviews, issues, CI history | GitHub | Collected into `qa/scm-evidence.md` with the `gh` commands that reproduce them |
| Submission PDFs | `docs/*.pdf` | Outputs of `docs/build-pdf.mjs`, which pulls each `qa/` file in through an `include` line, so the submitted text and the record have one source |

Nothing is disposed of; the only branches deleted by hand held pre-rewrite commits (SCM-04).

### 7.2 Availability of records

The repository `github.com/MicroLend-SE423/microlend` is the single store. Any record at any baseline can be shown at the demonstration (for example `git show m2-baseline:qa/defect-log.md`), and each names the commit it describes.

## 8. Reviews and audits

### 8.1 Review types

| Review | Closest IEEE 1028 type | When | Record | Status |
|---|---|---|---|---|
| Pull-request review by a non-author | Technical review, one reviewer | Every PR into `develop` or `main` | PR page; findings as DEF rows (DEF-009 to DEF-016, PR #8; DEF-024 to DEF-028, PRs #11 and #12) | 6 of 6 conforming at M2; at M3 every merged PR (#16 to #51) had a non-author approval (4.1) |
| Independent code review | Technical review | Once at M2; again before M3 (`qa/vv-plan.md` section 4) | DEF-018 to DEF-023 | Held at M2. At M3 the log records a review of the M3 work (Muhammad Ibrahim, 3 Dec, DEF-040 to DEF-049), not an independent review; no second independent review is recorded |
| Fagan inspection | Inspection | When an external inspector is assigned | `qa/inspections/` | Not held (8.2) |
| Static-analysis triage | Analysis feeding reviews | Each milestone | `qa/static-analysis-report.md` | 122 findings triaged at M2; 128 at the final build |
| Milestone review and risk re-assessment | Management review | Before each submission | Risk register change log | 7 Oct; 14, 21, 22 Nov; 3, 6, 7 Dec |
| Milestone and final audits | Audit | M2 (SCM, RTM); M3 | `qa/scm-evidence.md`, `qa/rtm.md` section 4, `qa/final-audit.md` | 8.4 |

### 8.2 Fagan inspection INS-01

- **Process.** Six stages (planning, overview, preparation, meeting, rework, follow-up) with entry and exit criteria and fixed rates: 100 to 125 LOC per hour for preparation; at most 150 LOC per hour, 2 hours and about 250 non-comment lines per meeting (`qa/inspections/README.md`). These replace the 100 to 200 LOC per hour of the M1 note.
- **Work product.** The repayment and ledger money path, which R1 names. Meeting A: `RepaymentAllocator`, `InstalmentDue`, `Allocation`, `LoanAccount` (about 228 NCLOC). Meeting B: `LedgerEntry`, `CompensatingEntryService`, `SqliteLedgerRepository`, `SchemaMigrator`, `CoreRepaymentPoster` (about 555 NCLOC, to be split). A 39-item checklist, including QR-05 and C-02 items.
- **Roles.** Author Tughral Hussain; moderator and recorder Muhammad Ibrahim; reader Hassan Khalid; external inspector named after the instructor's pairing.
- **Status.** Not held as of 3 Dec 2026: no inspector from another team has been assigned (R3); the package is complete. The defect log therefore counts no inspection defects, review defects are never presented as inspection results, QR-05 and FR-17 still owe their checklist item, and the `DelinquencyClassifier` inspection was not scheduled. If INS-01 is held, its defects enter the log with source "Inspection INS-01". At submission INS-01 has not been held (R3, materialised, final).

### 8.3 Static-analysis triage

Checkstyle is a build gate and has reported 0 findings throughout. PMD 7.7.0 runs from `config/pmd-init.gradle` with six rule categories, report only: on demand until M2, and in CI on every push since PR #21 (`224d913`, 3 Dec), as CAPA-002 planned. Fixed and deferred findings become DEF rows (DEF-001 to DEF-005, DEF-017, DEF-029, DEF-030); false positives stay in the report with a reason. At M2 the integrated build had 122 findings: 10 accepted, 28 deferred, 84 false positive. On `30dadcd` (locally and in CI run 47642799919) PMD reports 128: 24 accepted, 13 deferred, 91 false positive. The 8 new since `c366a67` are SA-40 to SA-44 (2 accepted, 1 deferred, 5 false positive); none shows wrong behaviour, and SA-42 is deferred with SA-07 (DEF-005). On the final code `4cbd7ef` (locally and in the final CI run 47803731177) the 128 are the same by file and rule: the fixes of PRs #47 and #48 add none, so nothing new needed triage. The CAPA-003 refactorings report their measures before and after: PMD findings 122 to 117 (SA-16, PR #22), PMD findings in `web` 19 to 8 (PR #25), and JaCoCo complexity 8 to 1 in `LoanAccount.restore` and 6 to 2 in `LedgerEntry.requireValid` (SA-05, PR #30). `pmdTest` reports 1,363 findings in `src/test` at `30dadcd`, not triaged, as the report covers production code only.

### 8.4 Milestone audits and the final audit

At M2: the two-way RTM audit (122 of 122 production classes traced, no rogue code, five partial test gaps in `qa/rtm.md` section 4) and the SCM audit (SCM-01 to SCM-05). The M3 final audit, `qa/final-audit.md`, led by Hassan Khalid, reviews every earlier finding (DEF-001 onward, CAPA-001 to CAPA-011, deferred SA findings, SCM-01 to SCM-05, the M2 known gaps in `qa/vv-plan.md` section 7, the deviations in section 12) and records each as closed, with commit and run, or open, with reason and owner. It also checks that this plan, RTM v3, the risk register, the defect log and the test execution report agree. Result, checked on 6 Dec on `30dadcd` and brought up to the final code `4cbd7ef` by the document lead on 7 Dec: eight findings. Four nonconformities: AUD-01 (INS-01 never held; retained), AUD-02 (no required status check; closed, as the `build` check is required from 6 Dec, 22:08 PKT), AUD-03 (the coverage gate never ran at M1 and M2; corrected and closed) and AUD-04 (five green commits change `src/test`, none from M3; retained). Four observations: AUD-05 (records disagreed in 14 places; corrected), AUD-06 (two severity scales; corrected), AUD-07 (C-02 has no working automated check; open) and AUD-08 (uneven contribution; open). Seven CAPAs are closed and six retained (6.7); CAPA-004, retained for DEF-048 and DEF-049, has had its corrective action verified since (7 Dec). The final audit was drafted by the document lead and reviewed and signed off by its lead, Hassan Khalid, on 6 Dec; his verdict on criterion 3 is a nonconformity at `30dadcd` (DEF-053, 5.1.3).

## 9. Test

### 9.1 Strategy

`qa/vv-plan.md` is the V&V part of this plan (IEEE 1012). It separates verification (does each work product match the business rules, the M1 design and C-01 to C-04?) from validation (does the system do what a lender needs?), assigns the integrity levels of 4.2, and gives each task an owner, timing and evidence location. Validation questions are settled as team decisions (D-01 to D-03), not logged as defects.

### 9.2 Test design

- **Black-box** (`qa/test-design/black-box.md`): EP and BVA from the business rules alone, money in steps of PKR 0.01; case IDs keep the RTM prefix. At M2: 186 cases, 174 automated.
- **White-box** (`qa/test-design/white-box.md`): hand-drawn CFGs with compound conditions split; V(G) as E - N + 2 and as P + 1, checked against JaCoCo; one test per basis path. At M2, six money-path methods: `RepaymentAllocator.allocate` (V(G) 10), `LoanAccount.restore` (8), `EndOfDayEngine.collect` (7), `LedgerEntry.requireValid`, `CoreRepaymentPoster.post` and `DelinquencyClassifier.classify` (6 each); two basis paths of `collect` untested. At M3 two methods were added, drawn on `c366a67`: `PenaltyOwingInstalmentsDueSource.unpaidPenalty` (V(G) 8), money-path code written at M3, and `ScheduleAssembler.assemble` (7), promised at M2. The eight methods have 58 basis paths, 50 of them automated (2 infeasible, 6 with no test); all eight were re-checked on 6 Dec at `30dadcd` and on 7 Dec at the final code `4cbd7ef`, with complexity, branch coverage and mutation results unchanged (white-box section 11.1).
- **Golden and invariant tests** for QR-02, FR-11, FR-16 and FR-26. DEF-027 showed the limit of an invariant that compares a schedule with its own total; the hand-computed golden totals are the independent check.

### 9.3 Test levels and special tests

| Level or kind | Examples | Verifies |
|---|---|---|
| Unit | `AgeRuleTest`, `RepaymentAllocatorTest`, `DelinquencyClassifierTest` | FRs at their BR boundaries |
| Integration on a real SQLite file | `SchemaMigratorTest`, `SqliteLedgerRepositoryTest`, `SqliteDailyResultStoreTest` | C-04; schema invariants; transactions |
| Architecture | `ArchitectureTest` | C-03, layering |
| End to end, production wiring | `CompositionRootTest`, `StatementImportWiringTest`; at M3 `EndToEndTest` (application to statement) | Integration; CAPA-010 |
| Concurrency | `ConcurrentTellerAndEndOfDayTest` (latch-driven, no `sleep`), `LockingPosterTest` | QR-06 |
| Fault injection | `PostingFaultInjectionTest` (14 write points); at M3 `EndOfDayFaultInjectionTest` (failed write; locked database) | QR-03; M3 concurrency criterion |
| Performance | `EndOfDayPerformanceTest` | QR-01 |
| Web boundary | `TellerWebServerTest` | FR-31; DEF-014 |
| Validation | Demonstration from the submitted build | `qa/vv-plan.md` section 4 |

### 9.4 Coverage and test effectiveness

- **Coverage.** JaCoCo on every build; CI keeps the report. At `m2-baseline`: 95.4% lines, 87.7% branches, 99.0% methods; `RepaymentAllocator.allocate` 18 of 18 branches, `DelinquencyClassifier.classify` 10 of 10.
- **Gate.** From M3 CI runs `./gradlew coverageGate`: branch coverage of the whole main source set at least 60%. Nothing is excluded, so it is stricter than "core business logic". Before M3 the gate did nothing: it was not in CI (DEF-008), and the separately registered `JacocoCoverageVerification` task had no execution data, so Gradle always reported it SKIPPED (DEF-031, found 2026-12-03). It now runs the plugin's own `jacocoTestCoverageVerification`, which reads the test data; set to 0.99 as a check, it failed with "branches covered ratio is 0.87" (commit `543de02`).
- **Mutation testing.** PIT (`./gradlew pitest`, on demand) mutates all production classes; `ConcurrentTellerAndEndOfDayTest`, `EndOfDayFaultInjectionTest` and `ArchitectureTest` are left out to keep the run short (`build.gradle`). First run, on `develop` at `4f8c364` (the M2 code): 701 mutants, 642 killed (92%), test strength 95% (commit `543de02`).
- **Final build** (the code of `4cbd7ef`; `qa/test-execution-report.md` section 6 and `qa/gqm.md` M1 to M3): 95.7% lines (2,137 of 2,234), 87.7% branches (689 of 786), 98.2% methods (497 of 506); `coverageGate` passed locally and in the final CI run 47803731177. Money path: `RepaymentAllocator.allocate` 18 of 18 branches and `DelinquencyClassifier.classify` 10 of 10, as the policy requires; also full in `CoreRepaymentPoster`, `SettlementPolicy`, `PenaltyAccruer` and `EndOfDayEngine` (22 of 22; 21 of 22 at `30dadcd`), and below full in `SqliteLedgerRepository` (24 of 26) and `PenaltyOwingInstalmentsDueSource.unpaidPenalty` (13 of 14). PIT: 876 mutants, 806 detected (800 killed, 6 timed out), a mutation score of 92.0% and test strength of 95.4%; 39 survived, 31 not covered. The fixes of PRs #47 and #48 add no surviving mutant.

### 9.5 Test execution and reporting

`qa/test-execution-report.md` is generated by a script from the JUnit XML results of the final build, so it reports what ran, not what was intended. It maps every black-box and white-box case ID to its JUnit test and result and lists unautomated cases as not executed. A failure on the final build becomes a DEF row and, if Major, a CAPA. The report feeds RTM v3 and the acceptance gate (5.1.3); Muhammad Ibrahim leads both at M3. The script is `qa/tools/test_execution_report.py`; it writes `qa/test-execution-report-data.md`. On the final build (the code of `4cbd7ef`, tests run on 7 Dec): 663 JUnit tests executed, 662 passed, 1 failed, 0 errors, 0 skipped. The 612 of `./gradlew build` all passed; of the 51 of `./gradlew qrEvidence`, QR-06's 50 passed and QR-01 failed on the demonstration laptop while other work ran on it (median 134.3 s; met in the final CI run 47803731177, median 11.1 s, 5.1.2). Designed cases: 230 of 249 executed (175 black-box cases, 50 basis paths and 5 QR checks), 229 passed and 1 failed (that QR-01 run); 19 are not automated (11 black-box cases, 6 of them the FR-29, FR-30 and FR-32 cases, and 8 basis paths). Black-box: 175 of 186 executed and passed; basis paths: 50 of 58 executed and passed; QR checks: 5 of 5 executed, 4 passed.

## 10. Software configuration management

### 10.1 Identification and branching

All configuration items (source, tests, build and tool configuration, CI workflow, business rules, QA records, document sources) are in one repository. `main` holds baselines only; `develop` is integration; work happens on `feature/<module>-<short-name>` (records on `docs/<name>`) cut from `develop` and merged back by pull request (`README.md`).

### 10.2 Repository controls

- **Ruleset `main-protection`** (id 24454518) on `main` and `develop`, bypass list empty since 4 Nov 2026: 1 approving review; stale approvals dismissed; approval of the most recent push; review threads resolved; merge method `merge` only; no force push; no deletion; and, from 6 Dec 2026 22:08 PKT, the `build` status check must pass (strict policy off). Squash and rebase are also off at repository level.
- **`CODEOWNERS`** requests reviews by path; code-owner approval is not required.
- **PR template:** requirement IDs, red, green and refactor hashes, and a checklist (tests, Checkstyle, `compareTo`, Javadoc, RTM and risk updates, usage log).
- **CI** on pushes to `main`, `develop` and `feature/**` and on PRs: compile, test, Checkstyle, JaCoCo report and, from M3, the coverage gate; reports kept 90 days. The `build` job is a required status check from 6 Dec, 22:08 PKT; before that CI was not one (5.2.1, AUD-02). The `qr-evidence` job runs after a merge and is not required.

### 10.3 Baselines

| Tag | Commit | Date |
|---|---|---|
| `m1-baseline` | `10688c2`, merge of PR #4 | 10 Oct 2026 |
| `m2-baseline` | `e8a80c2`, merge of PR #15 | 22 Nov 2026 |
| `m3-baseline` | the merge commit of PR #46, the final `develop` -> `main` PR (`git rev-list -n 1 m3-baseline`) | 7 Dec 2026 |

Each is an annotated tag on the merge of the `develop`-to-`main` pull request that carries the milestone's documents.

### 10.4 Change control for frozen and shared records

- **Business rules** and thresholds are frozen since M1 (version 1.1; thresholds confirmed 9 Oct 2026). A change needs a change-log row with its approver and a recorded deviation (6.3). The one change since, the BR-19 clarification (D-01), lacks that row (DEF-016, in the M3 plan).
- **Team decisions** change only through a dated history line, each with a reopen condition.
- **Interface contracts** C-1 to C-4: if one is late, the member who needs it adds the smallest version and records it in the PR.
- **Registers** (risks, defects and CAPA, RTM) are appended to or versioned; superseded values are kept.

### 10.5 Status accounting and controlled exceptions

`qa/scm-evidence.md` is re-collected from the GitHub API and Git each milestone, with the commands that reproduce it; departures are logged as SCM-nn. History is never rewritten on `main`, and on `develop` only with the team lead's approval. One exception: on 21 Nov 2026 the ruleset was switched off, `develop` force-pushed once after a message-only rewrite (each tree verified identical), and the ruleset switched back on at 22:27 PKT (SCM-04). The re-authoring of PRs #11 to #13 to their real author is SCM-05. M3: re-collected on 5 Dec (01:54 PKT, `develop` at `c366a67`), on 6 Dec (about 16:50 PKT, `develop` at `30dadcd`) and finally on 7 Dec (about 16:20 PKT, `develop` at `aaf5463`, the code of `4cbd7ef`). The 6 Dec collection records 21 M3 merges into `develop` and none into `main`, each with a non-author approval of the merged head and a passing `build` check on it; 226 of 236 CI runs passed; no force push and no ruleset change since 21 Nov. The 7 Dec collection adds five merges (#42, #45, #47, #48 and #51; 26 in all, each with a non-author approval and a passing `build` check, 20 merged by the reviewer and 6 by their author); 249 of 261 CI runs passed (M3: 152 of 161), and the `build` job passed in all 32 M3 `develop` runs. It also records one ruleset change: on 6 Dec at 22:08 PKT Tughral Hussain added the required `build` status check on `main` and `develop` (ruleset history, `gh api repos/MicroLend-SE423/microlend/rulesets/24454518/history`). New nonconformances: SCM-06 (no required status check, AUD-02; closed by that change), SCM-07 (PR #27 merged before Hassan Khalid answered a question put to him on it), SCM-08 (six M3 PRs merged by their author after the approval) and SCM-09 (PR #31 merged after the merge deadline); SCM-02 is still open. The final collection is that of 7 Dec at `develop` `aaf5463`; it was not repeated at the tag, whose `main` CI run is listed by `gh run list --branch main`.

## 11. Cost of quality

M1 estimated 162 student-hours (M1 SE431 section 4). With no time log, actual hours are not claimed; the table records what was done.

| Category | M1 estimate (h) | What was done | Actual (h) |
|---|---|---|---|
| Prevention | 29 | Rules frozen, thresholds confirmed; C-01 gate from the first build; ruleset re-applied (CAPA-001); D-01 to D-06; contracts C-1 to C-4; 3 of 30 golden schedules, written with the code rather than before it | not recorded |
| Appraisal | 98 | 492 tests at M2; six reviewed PRs and an independent review; six PMD runs; two SCM collections; inspection package (meeting not held, 12 planned hours unspent); mutation testing | not recorded |
| Internal failure | 25 | Rework before a baseline: 10 defects fixed at M2 (DEF-001 to DEF-003, DEF-009, DEF-010, DEF-012, DEF-018 to DEF-021); SCM-04, SCM-05 | not recorded |
| External failure | 10 | Escaped a baseline: unreviewed M1-period merges (DEF-006); the coverage gate that never ran (DEF-008, DEF-031) | no grader finding is recorded in the repository |

The M1 predictions, checked: (1) *appraisal dominates*: untestable without hours, which `qa/gqm.md` does not have either (section 7); (2) *rising internal failure is a good sign*: M2 logged 30 defects, all found by the team's own reviews, static analysis and SCM review, and the external failures so far are process defects that escaped M1; no grader finding is recorded in the repository; (3) *prevention is cheapest*: partly missed, as the golden schedules came with the code; schedule defects DEF-026 and DEF-027 were caught in review before loan creation made them reachable, so their fixes stay in `products`.

## 12. Plan history and deviations from the M1 outline

| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-10-04 | Outline: one line per IEEE 730 Annex C section (M1 SE431 section 3) |
| 0.2 | 2026-10-07 | Re-checked against the updated three-milestone guidelines |
| M2 | 2026-11-14 to 22 | Not reissued; its M2 parts written as separate records (V&V plan, inspection process, defect and CAPA register, static-analysis report, test designs, SCM evidence) |
| 1.0 | 2026-12-03 | This final plan; final values filled in on 2026-12-06 from the records of the final build (`develop` at `30dadcd`), with the DEF-055 corrections |
| 1.0 | 2026-12-07 | Final values refreshed by the document lead (D-06) for the final code `4cbd7ef` (PRs #42, #47 and #48 merged after `30dadcd`; final CI run 47803731177), after the M3 plan change of Sun 6 Dec, 21:30 PKT moved the submission and `m3-baseline` to Mon 7 Dec. AUD-02 and SCM-06 closed by the required `build` check; CAPA-004's corrective action verified (the final audit of 6 Dec retained it); the final audit's sign-off recorded |

| M1 plan (section) | What happened | Why | Recorded in |
|---|---|---|---|
| External inspector at M2 (4.1) | None assigned; INS-01 not held | Pairing is the instructor's | R3 |
| Inspect `RepaymentAllocator` and `DelinquencyClassifier` (3.1 note) | INS-01 covers the repayment path in two meetings; `DelinquencyClassifier` not scheduled | Scope recounted on the merged posting path (R1) | INS-01 plan |
| Rate 100 to 200 LOC per hour (3.1 note) | 100 to 125 preparation, at most 150 per meeting hour | Process defined in full at M2 | `qa/inspections/README.md` |
| 60% coverage gate (5.1.3) | Not in CI before M3, and never executed | Deferred as an M3 requirement, then found inert | DEF-008, DEF-031 |
| QR-04 metric report in CI | PMD runs in CI on every push since PR #21 (`224d913`, 3 Dec), as CAPA-002 planned, but report only: findings do not fail the build | PMD kept report-only | CAPA-002 |
| QR-06 repeated 50 times by a scheduled CI job; QR-01 timings at each milestone | Neither built at M2. Built at M3: the `qr-evidence` CI job runs QR-06 50 times and `EndOfDayPerformanceTest` on every push to `develop` (PR #23) | Moved to M3 in `docs/planning/m2-handoff-ibrahim.md` (I-07, I-11), but not listed in `docs/planning/m3-plan.md` | RTM QR-01, QR-06 |
| 30 golden schedules before coding (R1) | 3 at M2, written with the code | `products` started late (R2, R9) | RTM QR-02 |
| "Zero open critical defects" (5.1.3) | "No open Major defect with money impact" | V&V plan and defect log used different scales | 6.7 |
| Rotating SE431 leads (4.1) | M2 led by one member; two M2 slots never filled | No M2 lead by 16 Nov (D-05) | 4.1 |
| Waiver log (6.3) | Deviations recorded where they arise, listed here | Not set up | This table |
| Weekly invariant session (6.6) | No record | PR discussion, decisions and handoff notes used | 6.6 |
| Not planned | PIT mutation testing at M3 | Coverage shows what runs, not what tests detect | 9.4 |
| Not planned | Interface contracts C-1 to C-4; code freeze | Owners build their own modules against agreed signatures | `docs/planning/m3-plan.md` |
