# Milestone 3 - SE431 Software Quality Assurance

**Companion document:** `docs/M3-SE423-Final-System.md` (construction report for the same build).
**Build verified:** <!-- TODO(M3 final): `main` at the `m3-baseline` commit, date, and the CI run on it -->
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
| Automated tests | <!-- TODO(M3 final) --> | 3 |
| Line / branch / method coverage | <!-- TODO(M3 final) --> (60% branch gate enforced in CI since PR #21; it never ran before, DEF-031) | 3 |
| Mutation testing (PIT) | At `c366a67`: 803 mutants, 740 killed (92%), 26 with no coverage, test strength 95% (M2 baseline `4f8c364`: 701 mutants, 92%) <!-- TODO(M3 final): PIT on the frozen build --> | 3, 4 |
| Designed test cases executed | <!-- TODO(M3 final): black-box, basis paths, QR checks --> | 3 |
| QR-01, end of day over 10,000 loans | Not met in CI on `develop` since PR #23 merged: three of four runs fail, with medians 22.2 s, 21.2 s and 21.0 s and the slowest over 25 s (runs 47279251899, 47340531617, 47344890783; DEF-051); the fourth passed at median 17.2 s, slowest 24.3 s (run 47279270206), with the same rise from one pass to the next. Passes on open PR #39 (index on `ledger_entry.loan_id`): median 12.4 s, slowest 13.2 s (run 47344882036) <!-- TODO(M3 final): PR #39 merged or not; qr-evidence run on the frozen develop commit --> | 3 |
| QR-06, concurrent teller and end of day | 50 of 50 runs with no lost posting and no double accrual in the `qr-evidence` CI job on `develop` (run 47344890783) and on PR #39 (run 47344882036) <!-- TODO(M3 final): qr-evidence run on the frozen develop commit --> | 3 |
| Defects / CAPA | <!-- TODO(M3 final): totals, closed, retained --> | 6, 7 |
| Risks | 13 risks re-scored with effectiveness verdicts; R3 (inspection) materialised; new R13 (quality gates that did not run) | 5 |
| Requirements verified | 24 of 38 verified (22 of 32 FR; QR-01 and QR-06), 10 partial, 0 not met; FR-29, FR-30 and FR-32 not built on `develop` (PR #36); 34 of 38 with passing CI tests; C-03 and C-04 verified (`develop` at `21b7901`, run 47544296420) <!-- TODO(M3 final): recount after #31 and on the final develop commit --> | 8 |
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
