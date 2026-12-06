# Milestone 3 - SE431 Software Quality Assurance

**Companion document:** `docs/M3-SE423-Final-System.md` (construction report for the same build).
**Build verified:** `develop` at `30dadcd` (6 Dec 2026, the merge of PR #31), CI run 47642799919, both jobs passed; merged into `main` and tagged `m3-baseline` (the merge commit of the final `develop` -> `main` pull request; `git rev-list -n 1 m3-baseline`)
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
- the final audit, with every earlier finding reviewed and every CAPA closed or retained
  (section 6);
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
| Automated tests | 609 in `./gradlew build`, 0 failures (`develop` at `30dadcd`; CI run 47642799919); the QR-01 test and the 50 QR-06 runs in the separate `qr-evidence` job | 3 |
| Line / branch / method coverage | 95.7% / 87.5% / 98.2% (JaCoCo at `30dadcd`; 60% branch gate enforced in CI since PR #21; it never ran before, DEF-031) | 3 |
| Mutation testing (PIT) | At `30dadcd`: 868 mutants, 797 killed (792, and 5 timed out; 92%), 39 survived, 32 with no coverage, test strength 95% (at `c366a67`: 803 mutants, 92%; M2 baseline `4f8c364`: 701 mutants, 92%) | 3, 4 |
| Designed test cases executed | 230 automated designed cases executed: 175 black-box cases and 50 basis paths, all passed, and 5 QR checks, of which QR-01 failed in a local run on the busy demonstration laptop and passes in CI; 19 designed cases not automated (11 black-box, of which 6 are the unmerged portfolio report, and 8 basis paths) | 3 |
| QR-01, end of day over 10,000 loans | **Met.** Final `develop` run 47642799919 (`30dadcd`): median 11.1 s, slowest 11.4 s, no failed task (limits 20 s and 25 s). It failed in four `develop` runs before PR #39 indexed `ledger_entry` by loan (DEF-051): at `90d9a6a`, twice at `c366a67`, and at `c300447` (median 28.9 s, run 47531821467). The six runs since PR #39 all passed, with medians from 5.2 s to 11.1 s on the shared runner. On the demonstration laptop, busy with other work on 6 Dec, two local runs missed the limit (medians 55.7 s and 38.8 s); the PR #23 code took 45.5 s there that day against 19.3 s on 3 Dec, so the load, not the code, explains it. QR-01 is judged on CI and re-run on the idle laptop before the demonstration | 3 |
| QR-06, concurrent teller and end of day | **Met.** 50 of 50 runs with no lost posting, no double accrual and a balanced ledger, in the `qr-evidence` job of all 11 `develop` runs since PR #23 merged (47279251899 to 47642799919) | 3 |
| Defects / CAPA | 55 defects (21 Major, 34 Minor): 37 fixed or verified (23 verified), 3 fixed in part, 7 deferred with a reason, 8 open (DEF-028's fix is only on unmerged PR #36), counted at 16:40 on 6 Dec; DEF-055 was corrected after that count (`qa/defect-log.md`). 25 of the 55 were found at M3. 13 CAPAs: 6 verified or effective, 7 open | 6, 7 |
| Risks | 13 risks re-scored with effectiveness verdicts; R3 (inspection) materialised; new R13 (quality gates that did not run) | 5 |
| Requirements verified | 24 of 38 verified (22 of 32 FR; QR-01 and QR-06), 10 partial, 0 not met; FR-29, FR-30 and FR-32 not built on `develop` (PR #36 not merged); 34 of 38 with passing CI tests; C-03 and C-04 verified (`develop` at `30dadcd`, run 47642799919). PR #31 merged the write-off, but FR-25 stays partial for DEF-053 | 8 |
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
