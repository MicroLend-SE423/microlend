# MicroLend - GQM Measurement Programme

**Milestone:** M3 (Week 13) · **SE431 M3 lead:** Hassan Khalid (rotation fixed in M1 SE423 section 2) · **Drafted by:** Muhammad Ibrahim (document lead, D-06)
**Status:** plan final; data and interpretation from the collector run of 3 Dec 2026 at `e8a80c2` (= `m2-baseline`; M3 work was still on open PRs #16 and #19 to #22) <!-- TODO(M3 final): refresh -->
**Related records:** `qa/gqm-data.md` (generated data), `qa/tools/gqm_metrics.py` (collector),
`qa/defect-log.md`, `qa/scm-evidence.md`, `qa/static-analysis-report.md`, `qa/vv-plan.md`,
`docs/M1-SE431-Quality-Requirements-RTM-SQAP.md` (SQAP sections 5.1.5, 5.2.4 and 6.2)

## 1. Purpose and scope

SQAP section 6.2 commits the team to a Goal-Question-Metric programme with one goal and three
questions, fed by the product metrics of SQAP 5.1.5 and the process metrics of 5.2.4. This
document defines the goal, the questions and the metrics, states how each metric is collected,
and interprets the data the project actually produced.

Every number in sections 5 and 6 comes from `qa/gqm-data.md`, which `qa/tools/gqm_metrics.py`
generates from git, the build reports, the defect log and GitHub, or from the existing record
cited beside it. No value is typed in from memory or estimated: a source that does not exist yet
is reported as "not available".

## 2. Goal

| GQM template | G1 |
|---|---|
| Analyse | the MicroLend construction process: code, automated tests, reviews and the CI gate |
| for the purpose of | evaluating |
| with respect to | its effectiveness at producing correct money-handling code: fault detection, defect closure, and conformance to the team's own process |
| from the viewpoint of | the QA team (all three members; the SE431 lead rotates per milestone) |
| in the context of | a three-person, 13-week course project (Java 21, Gradle, SQLite), whose money path is integrity level 4 (V&V plan section 3) |

## 3. Questions and metrics

### 3.1 Goal, questions and metrics

| Question | Metrics | Why these metrics answer it |
|---|---|---|
| **Q1.1** How effective is the automated test suite at detecting faults? | M1 coverage per module; M2 money-path decision coverage; M3 mutation score and test strength; M4 test density | Coverage shows what the tests execute; mutation testing shows whether they would notice a fault there; density shows whether tests kept pace with code |
| **Q1.2** Where do defects come from, and how quickly are they closed? | M5 defects by detection activity; M6 status by severity; M7 defect density per module; M8 complexity per method; M9 days to fix and age of unresolved defects; M10 CAPA coverage and closure | Which activity finds which defects, where they cluster, whether complexity predicts them, and whether found defects are actually resolved |
| **Q1.3** Is the team following its own process (TDD, review, CI gate)? | M11 review before merge; M12 TDD trail; M13 CI pass rate; M14 contribution by member | Each rule in `README.md` and the SCM plan has a metric that the history can confirm or contradict |

The SQAP named seven metrics in advance. Five are measured; two could not be (section 7):

| SQAP commitment | Metric here |
|---|---|
| 5.1.5 Defect density per module | M7 |
| 5.1.5 Branch coverage | M1, M2 |
| 5.1.5 Cyclomatic complexity per method | M8 |
| 5.1.5 Open and closed defect counts | M6 |
| 5.2.4 Defect-removal effectiveness by phase | M5, as a proxy: defects by detection activity (no defect data after release exists) |
| 5.2.4 Inspection rate (LOC per hour) | Not measured: inspection INS-01 has not been held (risk R3) |
| 5.2.4 Rework as a percentage of effort; section 4.2 cost-of-quality actuals | Not measured: no effort log was kept |

### 3.2 Metric definitions

All metrics are collected per milestone, at the baseline tag, by `qa/tools/gqm_metrics.py`
(function in the Collection column). M1 to M3 and M8 need a fresh build.

| ID | Metric | Formula | Source | Collection | Target (existing project rule) |
|---|---|---|---|---|---|
| M1 | Line and branch coverage per module | covered / (covered + missed), lines and branches | JaCoCo XML | `jacoco()` | branch coverage >= 60% overall (`coverageGate`, SQAP 5.1.3) |
| M2 | Money-path decision coverage | covered / total branches of `RepaymentAllocator` and `DelinquencyClassifier` | JaCoCo XML | `jacoco()` | 100% (SQAP 4.4) |
| M3 | Mutation score; test strength | detected / mutants; detected / (mutants - not covered); non-viable mutants excluded | PIT `mutations.xml` | `pit()` | none yet: first measurement at M3 |
| M4 | Test density | test methods (`@Test`, `@ParameterizedTest`, `@RepeatedTest`) per 1,000 code lines | git tree | `test_methods()`, `code_lines()` | none; trend |
| M5 | Defects by detection activity | count and Major count per activity; share of all Major defects | defect log, Source column | `activity()` | none; descriptive |
| M6 | Defect status by severity | count per Status and Severity | defect log | `status()` | M3 gate: zero open critical defects (SQAP 5.1.3) |
| M7 | Defect density per module | defects / KLOC; a defect counts under the first production class its Artifact cell names | defect log, git tree | `defect_module()` | none; compared across modules |
| M8 | Cyclomatic complexity per method | mean and maximum of JaCoCo's per-method complexity | JaCoCo XML | `jacoco()` | mean <= 5, none above 15 (QR-04) |
| M9 | Days to fix; age of unresolved defects | author date of the cited fix commit - date found; date of the log - date found | defect log, `git show` | `fix_hash()`, `commit_date()` | Major: fixed in the milestone found, or deferred with reason (V&V plan section 6) |
| M10 | CAPA coverage and closure | Major defects with a CAPA / Major defects; CAPAs by status | defect log | `defect_metrics()` | 100% (defect-log rule); M2 CAPAs closed or justified at M3 (V&V plan section 7) |
| M11 | Review before merge | merged PRs with an approving review by a non-author / merged PRs, per milestone | `gh pr list` | section M11 | 100% (README branching rule 2; ruleset) |
| M12 | TDD trail | greens preceded by an open red / greens; reds never closed; greens that change `src/test` | `git log --topo-order` | `tdd()` | 100%; no green commit changes `src/test` from 21 Nov 2026 (CAPA-008) |
| M13 | CI pass rate | successful / finished workflow runs, per milestone and branch | `gh run list` | section M13 | `develop` green at each baseline (V&V plan section 7) |
| M14 | Contribution by member | non-merge commits, PRs merged, PRs reviewed | git, `gh pr list` | `member()` | every member reviews at least one PR per milestone (CAPA-001) |

## 4. Data collection

```bash
./gradlew test jacocoTestReport          # M1, M2, M8 and the JUnit totals
./gradlew pitest                         # M3, once PR #21 is merged
python qa/tools/gqm_metrics.py           # writes qa/gqm-data.md
python qa/tools/gqm_metrics.py --self-test
```

- **Revisions.** Tree and history metrics are computed at `m1-baseline`, `m2-baseline` and
  `HEAD`; the defect metrics on the log as tagged at `m2-baseline` and in the working tree.
  GitHub data is split into milestone windows that end at each tag's commit time. One extra
  scope, *pushed, not in `HEAD`*, holds commits on GitHub branches that are not yet merged.
- **Rerunning at a tag gives the same git figures.** GitHub figures are live and grow over time.
- **Checks on the collector.** Its figures agree with the records written by hand at M2: 492
  tests, 95.4% lines and 87.7% branches (V&V plan section 4); mean complexity 1.8 and maximum 12
  (QR-04 row); 30 defects with 12 Major, 11 fixed or verified, 7 deferred, 12 open and 8 open
  CAPAs (defect-log summary); 38 red and 37 green commits (the 37 red and 36 green of
  `qa/scm-evidence.md` section 3.3, plus the M1 `Money` pair). The self-test checks each parser
  against small fixed inputs.

## 5. Data

<!-- TODO(M3 final): refresh every value in this section from qa/gqm-data.md at m3-baseline -->

Collected 3 Dec 2026 at `e8a80c2`. `HEAD` is `m2-baseline`, so the M2 and current product
values coincide; M3 work appears only in the process metrics (open PRs, unmerged branches).

| ID | At `m2-baseline` (22 Nov) | Current (3 Dec) | Target | Met? |
|---|---|---|---|---|
| M1 | 95.4% lines, 87.7% branches; lowest branch coverage `(root)` 58.3%, `products` 81.8% | same build | >= 60% branches | Yes (the gate task itself did not run, section 6.3) |
| M2 | `RepaymentAllocator` 18 of 18, `DelinquencyClassifier` 10 of 10 | same | 100% | Yes |
| M3 | not available | not available | - | Not measured |
| M4 | 403 test methods, 3,953 code lines: 101.9 per KLOC (`m1-baseline`: 11 and 118, 93.2) | same; 492 tests executed, 0 failing | - | - |
| M5 | PR review 13 (9 Major); independent review 6 (2); SCM/CI review 3 (1); static analysis 8 (0); inspection, test, CI 0 | same | - | - |
| M6 | Major: 7 open, 5 fixed. Minor: 5 open, 4 fixed, 2 verified, 7 deferred | same | no open critical | See 6.2 |
| M7 | 25 code defects, 6.32 per KLOC; highest `(root)` 13.82, `web` 8.33, `ledger.importing` 8.20; `common`, `origination` 0 | same | - | - |
| M8 | mean 1.81, maximum 12, over 394 methods | same | <= 5; <= 15 | Yes |
| M9 | 10 fixed, median 0 days to fix; 19 open or deferred, median age 1 day (max 8) | 10 fixed, median 0; 19 unresolved, median age 12 days (max 19) | - | See 6.2 |
| M10 | 12 of 12 Major with a CAPA; CAPAs: 1 closed, 2 corrective action verified, 8 open | same | 100%; all closed or justified at M3 | 100%; closure not yet |
| M11 | M1 0 of 5; M2 8 of 9 (PR #7, merged before the ruleset, is the exception) | no PR merged in M3; 6 open | 100% | Yes since 4 Nov |
| M12 | 38 red, 37 green, 37 of 37 greens after a red, 0 reds left open; 5 greens change `src/test`, 3 of them from 21 Nov | unmerged branches: 4 red, 5 green, 1 green with no red (`db4353a`, PR #6, Oct); 0 greens change `src/test` | 100%; 0 from 21 Nov | No: 3 violations |
| M13 | M1 24 of 26 (92.3%); M2 73 of 74 (98.6%) | M3 12 of 12 (100%); all 109 of 112 (97.3%) | - | - |
| M14 | non-merge commits: Tughral Hussain 69, Muhammad Ibrahim 56, Hassan Khalid 20. PRs reviewed in M2: 5, 4, 2 (Ibrahim, Tughral, Hassan) | M3 commits pushed: Ibrahim 15, others 0; M3 PRs reviewed: 0 | everyone reviews >= 1 PR | M2 yes; M3 not yet |

## 6. Interpretation

### 6.1 Q1.1 Test effectiveness

<!-- TODO(M3 final): refresh -->
**What the numbers say.** By execution measures the suite is strong: 95.4% of lines and 87.7% of
branches are covered, far above the 60% gate, and both money-path classes have every branch
covered (M2). Test density rose from 93.2 to 101.9 test methods per KLOC while the code grew from
118 to 3,953 lines, so tests kept pace with code, as test-first development should give.

Coverage does not show detection, and the defect data shows the gap. `reporting` has 100% line
and branch coverage, yet review found DEF-028: its running balance is nil on real postings,
because every test uses one-sided entries the ledger never writes. DEF-027 in `products` (81.8%
branches) went unseen because the sum-invariant test compares a schedule with its own total.
Eleven of the twelve Major defects lie in modules with at least 75% line coverage (the twelfth,
DEF-006, is a process defect). The tests execute the code but their oracles are weak in places,
so coverage overstates effectiveness. M3 mutation score is the metric that answers Q1.1 directly, and it is not yet
available: PIT is added by PR #21, which is open. The weakest coverage is the root package
(composition root and start-up, 58.3% branches).

**Decisions.** (1) Merge PR #21 and record M3 per module on the M3 build; the module with the
lowest test strength gets the next tests. (2) Tests that read the ledger use postings written by
`CoreRepaymentPoster` or `EndOfDayEngine` (CAPA-011's preventive action, extended to all
modules). (3) Golden schedules computed by hand, not by the code, towards QR-02's 30 (3 at M2).

### 6.2 Q1.2 Defect sources and closure

<!-- TODO(M3 final): refresh -->
**Where defects come from.** Code reviews (PR review and the independent review) found 19 of the
30 defects and 11 of the 12 Major ones: PR review 9 Major (75.0% of all Majors) and the
independent review 2 (16.7%). The SCM review found the remaining Major (DEF-006, PRs merged
without review). Static analysis found 8 defects, all Minor standards or robustness issues. No
logged defect comes from a test or a CI run, and none from the Fagan inspection, because INS-01
has not been held. A failing test is the expected red state in TDD and is not logged, so M5
counts only defects that reached a commit or a pull request.

**Where they cluster.** Density is highest in the root package (13.82 per KLOC: the application
entry point, the composition root and `ScheduleInstalmentsDueSource`), then `web` (8.33),
`ledger.importing` (8.20), `products` (7.65) and `reporting` (7.35). Most of these defects sit
where separately built parts meet: the wiring in the root package, the web and bank-file
boundaries, and `products` and `reporting` outputs never tested against the ledger (the root cause
CAPA-010 and CAPA-011 record). Complexity does not predict defects here: `origination` contains the
most complex method (12) and has no defect, while the root package has a maximum of 3. QR-04 is
met (mean 1.81, maximum 12). With 1 to 7 defects per module, a single defect moves a small
module's density by several points, so the ranking is indicative only.

**How quickly they close.** All 10 defects fixed with a cited commit were fixed on the day they were
found (median 0 days), because review findings were fixed on the branch before the merge. The
rest are not being closed: 19 of 30 are open or deferred, 7 of them Major, and their median age
rose from 1 day at `m2-baseline` to 12 days on 3 Dec with no fix merged into `develop`. All 12
Major defects have a CAPA, as the log's rule requires, but only 1 CAPA is closed and 2 have a
verified corrective action; 8 are open, against the M3 exit criterion that every M2 CAPA is
closed or justified.

**Decisions.** (1) Keep non-author review on every PR and use the INS-01 checklist as the review
checklist, since review is the activity that finds money-path defects. (2) Run PMD in CI (CAPA-002
preventive action): it is cheap, but it finds standards issues, not money defects. (3) The
end-to-end test of CAPA-010 is the main test addition for M3, because the defects sit at module
seams. (4) Each open Major is either fixed by the code freeze or carried into the M3 report as an
open defect with its owner. The defect log uses only Major and Minor, while the SQAP 5.1.3 gate
names critical defects (V&V plan section 6 defines Critical), so the gate is trivially met as the
log stands; this programme proposes reading it as "no open Major defect on the money path".

### 6.3 Q1.3 Process conformance

<!-- TODO(M3 final): refresh -->
**Review.** No M1 pull request had an approving review (0 of 5). In M2, 8 of 9 did; the exception,
PR #7, was merged on 4 Nov before the ruleset was re-applied that afternoon with no bypass. Since
then every merge had a non-author approval (8 of 8). The rule held once a tool enforced it, not
while it was only written down (CAPA-001 effective).

**TDD.** At `m2-baseline`, all 37 green commits follow a red one and no red is left without its
green; one red was closed by a `fix:` commit (`6d30af9`). Five green commits also change
`src/test`. One is the recorded DEF-015 (`34a7bb7`); `b6a0c4f` (6 Nov) adds the in-memory test
double with the ledger roles. Three are in PR #11 on 22 Nov (`b923906`, `37eb555`, `816f0ec`),
after CAPA-008 made the reviewer responsible for this check, and they passed review. The
preventive action failed at its first use: a check that a reviewer must remember to run by hand
was missed. **Decision:** log the three as one defect under CAPA-008, and make the check
mechanical: the reviewer runs the collector, whose M12 table lists every violating hash, before
approving. The M3 commits pushed so far have no violation.

**CI.** 109 of 112 runs passed (97.3%). Two failures are the workflow bootstrap on 4 Oct and one is
PR #6 (Checkstyle); every run since has passed. A pass rate this high also means CI rarely finds
anything the developer's local build did not, which matches M5 (CI found no defect). The figure
also overstates the gate: at `m2-baseline`, `./gradlew coverageGate` reports `SKIPPED` (checked on
3 Dec), so the 60% branch gate has never actually run, locally or in CI. PR #21 fixes it.

**Contribution.** Up to `m2-baseline`, Tughral Hussain authored 69 non-merge commits, Muhammad
Ibrahim 56 and Hassan Khalid 20, all of them in M2 for Hassan (risk R6). Every member reviewed at
least one PR in M2 (5, 4 and 2), so the CAPA-001 preventive action was met. As of 3 Dec, three days
before the code freeze, the 15 M3 commits on GitHub are all Muhammad Ibrahim's and none of the
five M3 PRs has a review. Work kept only on a member's machine is invisible to this metric.
**Decision:** each member pushes M3 work to a feature branch as it is done, and each of the five
open M3 PRs is assigned a reviewer before the freeze.

## 7. Limitations

- **Small samples.** 30 defects, 14 merged PRs, 112 CI runs and three milestones. The values
  describe this project; no statistical inference or benchmark comparison is attempted.
- **Self-assessment bias.** Team members logged and classified every defect, and the
  "independent" review is internal. M5 shows where the team looked as much as where defects were:
  no inspection was held, and test failures are not logged.
- **Validity of individual metrics.** Coverage shows execution, not detection (6.1). Commit counts
  measure activity, not value or difficulty. M12 checks that a red precedes each green in
  topological order, not that both name the same item. M7 assigns a defect to the first class its
  Artifact cell names, so a defect spanning modules counts once.
- **Not measurable.** Inspection rate (INS-01 not held); defect-removal effectiveness in the strict
  sense, which needs defects found after release; rework as a share of effort and cost-of-quality
  actuals (SQAP 4.2), because no effort log was kept and hours cannot be reconstructed afterwards.
  These are deviations from SQAP 5.2.4 under SQAP 6.3.
- **Authorship and dates.** Commits are counted by git author name as recorded, with each member's
  two names mapped to one person. Hassan Khalid's PR #11 to #13 commits were re-authored to him
  before merge (SCM-05) and count under him. The message-only rewrite of 21 Nov (SCM-04) kept the
  commit dates (for example, `d09780d` still carries 4 Nov as author and commit date), so M9 is
  unaffected.
- **Snapshot.** The data was taken on 3 Dec 2026, before any M3 merge. The product metrics and M3
  must be refreshed on the M3 build.

## 8. Refresh at the M3 baseline

<!-- TODO(M3 final): refresh -->
After the last M3 merge into `main`: run section 4 on the merged build with PR #21 in it; replace
the section 5 table from `qa/gqm-data.md`; re-read sections 6.1 to 6.3 against the new values,
in particular M3 (first mutation score), M6 and M10 (defects and CAPAs closed in M3), M11 to M14
for the M3 window; and record the collection commit and date in the status line.
