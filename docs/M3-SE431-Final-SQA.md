# Milestone 3 - SE431 Software Quality Assurance

**Companion document:** `docs/M3-SE423-Final-System.md` (construction report for the same build).
**Build verified:** `develop` at `4cbd7ef` (6 Dec 2026, 22:08 PKT, the merge of PR #48), the final code; final CI run 47803731177 (on `aaf5463`, the merge of documents PR #51, with the same code), both jobs passed; merged into `main` by PR #46 on 7 Dec 2026 and tagged `m3-baseline` (the merge commit of PR #46, the final `develop` -> `main` pull request; `git rev-list -n 1 m3-baseline`). The submission is due Mon 7 Dec 2026, 23:59 PKT.
**Leads (rotation fixed in the M1 SE423 document, section 2):** Tughral Hussain, final SQAP and risk register; Muhammad Ibrahim, test execution report and RTM, and document lead (D-06); Hassan Khalid, GQM programme and final audit with CAPA closure.
**Repository:** github.com/MicroLend-SE423/microlend. Every artifact below is a file in `qa/`, and `docs/build-pdf.mjs` builds this PDF from those files, so the submitted text and the repository cannot drift apart.

## 1. Overview

### 1.1 What this milestone verifies

M3 is the final system: all five modules integrated, with loans now created end to end (application,
schedule, disbursement, teller posting, end of day, statement). This document closes the quality
programme for that build:

- the final IEEE 730 SQAP, consistent with what was built (section 2);
- the M2 test designs executed against the final build, with coverage, mutation testing and the
  failures found (section 3);
- a GQM programme on the project's own data (section 4);
- the risk register re-scored a third time, with each mitigation judged on evidence (section 5);
- the final audit, with every earlier finding reviewed, every CAPA closed or retained, and its
  lead's verdict and sign-off (section 6);
- the defect log, RTM and SCM evidence brought to the final build (sections 7 to 9).

### 1.2 Where each rubric criterion is evidenced

| SE431 M3 criterion | Weight | Section | Repository source |
|---|---|---|---|
| Final IEEE 730 SQAP | 25 | 2 | `qa/sqap.md` |
| Final test execution and coverage report | 20 | 3 | `qa/test-execution-report.md`; generated tables `qa/test-execution-report-data.md` from `qa/tools/test_execution_report.py` |
| GQM measurement programme | 15 | 4 | `qa/gqm.md`; generated data `qa/gqm-data.md` from `qa/tools/gqm_metrics.py` |
| Final risk register | 15 | 5 | `qa/risk-register.md` |
| Final audit and CAPA closure | 10 | 6, 7 | `qa/final-audit.md`, `qa/defect-log.md` |
| Final RTM, SCM and defect traceability | 5 | 8, 9, 7 | `qa/rtm.md`, `qa/scm-evidence.md`, `qa/defect-log.md` |
| Final presentation and individual Q&A | 10 | after submission | the submitted build and these records |

### 1.3 Key results on the final build

| Measure | Value | Section |
|---|---|---|
| Automated tests | 612 in `./gradlew build`, 0 failures (the final code `4cbd7ef`; final CI run 47803731177 and a local build on 7 Dec). 609 at `30dadcd`; PR #47 added two tests for DEF-049 and PR #48 one for DEF-048. In CI the QR-01 test and the 50 QR-06 runs are in the separate `qr-evidence` job. With the local `qrEvidence` run, 663 tests were executed in all: 662 passed and 1 failed (QR-01 on the busy demonstration laptop) | 3 |
| Line / branch / method coverage | 95.7% / 87.7% / 98.2% (JaCoCo, final build of `4cbd7ef`; branches 87.5% at `30dadcd`; 60% branch gate enforced in CI since PR #21; it never ran before, DEF-031) | 3 |
| Mutation testing (PIT) | Final build (`4cbd7ef`): 876 mutants, 806 detected (800 killed, 6 timed out; 92%), 39 survived, 31 with no coverage, test strength 95% (at `30dadcd`: 868 mutants, 797 detected; at `c366a67`: 803 mutants, 92%; M2 baseline `4f8c364`: 701 mutants, 92%) | 3, 4 |
| Designed test cases executed | 230 automated designed cases executed, 229 passed: 175 black-box cases and 50 basis paths, all passed, and 5 QR checks, of which QR-01 failed in the local run of 7 Dec on the busy demonstration laptop and passes in CI; 19 designed cases not automated (11 black-box, of which 6 are the unmerged portfolio report, and 8 basis paths) | 3 |
| QR-01, end of day over 10,000 loans | **Met on CI.** Final `develop` run 47803731177 (the code of `4cbd7ef`): median 11.1 s, slowest 11.2 s, no failed task (limits 20 s and 25 s). It failed in four `develop` runs before PR #39 indexed `ledger_entry` by loan (DEF-051): at `90d9a6a`, twice at `c366a67`, and at `c300447` (median 28.9 s, run 47531821467). The eleven runs since PR #39 all passed, with recorded medians from 5.2 s to 11.1 s on the shared runner. On the demonstration laptop, busy with other work, local runs missed the limit: on 6 Dec two runs (medians 55.7 s and 38.8 s; the PR #23 code took 45.5 s there that day against 19.3 s on 3 Dec, so the load, not the code, explains it), and on 7 Dec the run of the final code (median 134.3 s, slowest 149.8 s, no failed task). QR-01 is judged on CI and re-run on the idle laptop before the demonstration | 3 |
| QR-06, concurrent teller and end of day | **Met.** 50 of 50 runs with no lost posting, no double accrual and a balanced ledger, in the `qr-evidence` job of every `develop` run since PR #23 merged, 16 runs from 47279251899 to the final run 47803731177; also 50 of 50 in the local run of 7 Dec | 3 |
| Defects / CAPA | 55 defects (21 Major, 34 Minor): 40 fixed or verified (26 verified), 3 fixed in part, 5 deferred with a reason, 7 open (DEF-028's fix is only on unmerged PR #36), counted from the rows on 7 Dec at the final code `4cbd7ef` (`qa/defect-log.md`). DEF-048 and DEF-049 are verified (PRs #48 and #47). DEF-053 (Major, money impact) is still open: its fix attempts, PRs #50 and #49, were not merged. 25 of the 55 were found at M3. 13 CAPAs: 7 closed by the final audit, 6 retained, of which CAPA-004's corrective action has been verified since (7 Dec) and 5 are open | 6, 7 |
| Final audit | Verdict and sign-off by its lead, Hassan Khalid (6 Dec, at `30dadcd`). On zero open critical defects: "Nonconformity at `30dadcd` (DEF-053 has money impact; fixed in `fix/def-053-advance-credit`)". The document lead's note of 7 Dec: DEF-048 and DEF-049 are verified since; DEF-053's fix was not merged, so at the final code `4cbd7ef` it is still open with money impact; DEF-028's fix is still only on PR #36. AUD-02 is closed | 6 |
| Risks | 12 risks scored at M3 with effectiveness verdicts (R1 to R9, R11, R12 and the new R13; R10 was closed at M2); R3 (inspection) materialised; R13 (quality gates that did not run) reduced since `build` became a required check; R8: each member prepares individually for the instructor's Q&A, with no team session (PR #51) | 5 |
| Requirements verified | 24 of 38 verified (22 of 32 FR; QR-01 and QR-06), 10 partial, 0 not met at the final code `4cbd7ef` (`qa/rtm.md` v3.2, final run 47803731177); FR-29, FR-30 and FR-32 not built on `develop` (PR #36 not merged for M3); 34 of 38 with passing CI tests; C-03 and C-04 verified. PR #31 merged the write-off, but FR-25 stays partial for DEF-053 | 8 |
| CI and repository controls | 261 CI runs, 249 passed, 12 failed (M3: 161 runs, 152 passed, 9 failed); the `build` job passed on all 32 `develop` runs of M3. Since 6 Dec, 22:08 PKT, `build` is a required status check on `main` and `develop` (AUD-02 and SCM-06 closed); PR #51 (7 Dec) is the first merge under it. `m3-baseline` is the merge commit of PR #46 (7 Dec) | 9 |
| Fagan inspection INS-01 | Not held at M2 or M3: no inspector from another team was assigned (AUD-01) | 6 |

### 1.4 How to reproduce

```powershell
.\gradlew.bat clean build coverageGate                # tests, Checkstyle, JaCoCo, 60% branch gate
.\gradlew.bat pitest                                  # mutation testing
.\gradlew.bat qrEvidence                              # QR-01 at 10,000 loans and QR-06 50 runs (PR #23)
.\gradlew.bat --init-script config/pmd-init.gradle pmdMain
python qa\tools\test_execution_report.py              # writes qa\test-execution-report-data.md
python qa\tools\gqm_metrics.py                        # writes qa\gqm-data.md
cd docs; npm install; npm run build                   # rebuilds this PDF and the SE423 one
```

<!-- include 2 ../qa/sqap.md -->

<!-- include 3 ../qa/test-execution-report.md -->

<!-- include 3.9 ../qa/test-execution-report-data.md -->

<!-- include 4 ../qa/gqm.md -->

<!-- include 5 ../qa/risk-register.md -->

<!-- include 6 ../qa/final-audit.md -->

<!-- include 7 ../qa/defect-log.md -->

<!-- include 8 ../qa/rtm.md -->

<!-- include 9 ../qa/scm-evidence.md -->
