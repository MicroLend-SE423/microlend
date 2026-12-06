# MicroLend - GQM Measurement Programme

**Milestone:** M3 (Week 13) · **SE431 M3 lead:** Hassan Khalid (rotation fixed in M1 SE423 section 2) · **Drafted by:** Muhammad Ibrahim (document lead, D-06)
**Status:** plan final; data and interpretation from the collector run of 6 Dec 2026 at `9ccfcaa` (`docs/m3-records`, whose code is `30dadcd`, the last M3 merge into `develop`, PR #31); the collector was not re-run at the tag, which carries the same code (`m3-baseline` is the merge commit of the final `develop` -> `main` pull request of 6 Dec 2026; a tag cannot name its own commit in its own files, so `git rev-list -n 1 m3-baseline` gives it)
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
./gradlew pitest                         # M3 (PIT, from PR #21)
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
  `qa/scm-evidence.md` section 3.3, plus the M1 `Money` pair). At the final build they agree with
  the build outputs: 609 tests, 2,134 of 2,230 lines and 688 of 786 branches covered, 868 mutants,
  497 methods with a mean complexity of 1.79, and 25 red and 25 green commits after `m2-baseline`.
  The self-test checks each parser against small fixed inputs.

## 5. Data

Collected 6 Dec 2026, 16:26 PKT, at `9ccfcaa`: `docs/m3-records` with `develop` merged in. Its code
is `30dadcd`, the final `develop` commit (PR #31); the commits after it change records only, nothing
under `src`. The product values come from a local build of that commit on JDK 21
(`clean build coverageGate pmdMain pitest`: 609 tests, 0 failures). `m3-baseline` was not yet
tagged, so the M3 window runs to the collection time.

| ID | At `m2-baseline` (22 Nov) | Final (6 Dec, code of `30dadcd`) | Target | Met? |
|---|---|---|---|---|
| M1 | 95.4% lines, 87.7% branches; lowest branch coverage `(root)` 58.3%, `products` 81.8% | 95.7% lines (2,134 of 2,230), 87.5% branches (688 of 786); lowest branch coverage `(root)` 82.0%, `products` 82.7%, `origination` 82.9% | >= 60% branches | Yes; `coverageGate` ran and passed, locally and in CI run 47642799919 |
| M2 | `RepaymentAllocator` 18 of 18, `DelinquencyClassifier` 10 of 10 | same: 18 of 18, 10 of 10 | 100% | Yes |
| M3 | not available | 868 mutants, 797 detected (792 killed, 5 timed out): 91.8%; test strength 95.3%. Lowest score `(root)` 79.6%, `ledger` 88.0%; lowest strength `web` 91.1%, `persistence` 91.9% | - | First measurement |
| M4 | 403 test methods, 3,953 code lines: 101.9 per KLOC (`m1-baseline`: 11 and 118, 93.2) | 500 test methods, 5,037 code lines: 99.3 per KLOC; 609 tests executed, 0 failing | - | - |
| M5 | PR review 13 (9 Major); independent review 6 (2); SCM/CI review 3 (1); static analysis 8 (0); inspection, test, CI 0 | 55 defects (21 Major): PR review 23 (12); review of M3 work 10 (4); independent review 6 (2); static analysis 8 (0); SCM/CI review 4 (1); test 3 (2); metrics analysis 1 (0); inspection, CI 0 | - | - |
| M6 | Major: 7 open, 5 fixed. Minor: 5 open, 4 fixed, 2 verified, 7 deferred | Major: 3 open, 5 fixed, 11 verified, 2 deferred. Minor: 5 open, 3 fixed in part, 9 fixed, 12 verified, 5 deferred | no open critical | See 6.2 |
| M7 | 25 code defects, 6.32 per KLOC; highest `(root)` 13.82, `web` 8.33, `ledger.importing` 8.20; `common`, `origination` 0 | 41 code defects, 8.14 per KLOC; highest `reporting` 14.71, `(root)` 14.01, `ledger.importing` 10.42, `web` 9.92; lowest `origination` 5.65; 14 process or document defects | - | - |
| M8 | mean 1.81, maximum 12, over 394 methods | mean 1.79, maximum 12, over 497 methods | <= 5; <= 15 | Yes |
| M9 | 10 fixed, median 0 days to fix; 19 open or deferred, median age 1 day (max 8) | 36 fixed with a cited commit, median 0 days (max 19); 18 unresolved, median age 3 days (max 22) | - | See 6.2 |
| M10 | 12 of 12 Major with a CAPA; CAPAs: 1 closed, 2 corrective action verified, 8 open | 21 of 21 Major with a CAPA; 13 CAPAs: 0 closed, 4 corrective action verified, 2 effective (CAPA-007, CAPA-013), 7 open | 100%; all closed or justified at M3 | 100%; closure in `qa/final-audit.md` section 4 |
| M11 | M1 0 of 5; M2 8 of 9 (PR #7, merged before the ruleset, is the exception) | M3 21 of 21; all 29 of 35 (82.9%); open at collection: #6, #36, #42, #43 | 100% | Yes since 4 Nov |
| M12 | 38 red, 37 green, 37 of 37 greens after a red, 0 reds left open; 5 greens change `src/test`, 3 of them from 21 Nov | 63 red, 62 green, 62 of 62 greens after a red, 0 reds left open; the same 5 greens change `src/test`, none from M3. Unmerged branches: 4 red, 4 green; 1 green with no red (`db4353a`, PR #6); 1 red never closed (`d8c767e`, closed PR #40) | 100%; 0 from 21 Nov | M3 commits yes; history no: the 3 M2 violations stay |
| M13 | M1 24 of 26 (92.3%); M2 73 of 74 (98.6%) | M3 129 of 136 (94.9%); all 226 of 236 (95.8%); `develop` 44 of 50 | `develop` green at the baseline | Yes at `30dadcd` (run 47642799919) |
| M14 | non-merge commits: Tughral Hussain 69, Muhammad Ibrahim 56, Hassan Khalid 20. PRs reviewed in M2: 5, 4, 2 (Ibrahim, Tughral, Hassan) | M3 commits: Ibrahim 80, Tughral 34, Hassan 8 (merged into `develop`: 46, 34, 8). M3 PRs merged: 15, 6, 0. M3 PRs reviewed: 8, 16, 2 (Ibrahim, Tughral, Hassan) | everyone reviews >= 1 PR | Yes in M2 and M3 |

## 6. Interpretation

### 6.1 Q1.1 Test effectiveness

**What the numbers say.** By execution measures the suite is strong: on the final build 95.7% of
lines and 87.5% of branches are covered, far above the 60% gate, which now runs in CI, and both
money-path classes have every branch covered (M2). Test density stayed level (101.9 to 99.3 test
methods per KLOC) while the code grew from 3,953 to 5,037 lines, so tests kept pace with code.

Mutation testing, the first direct measure of detection, gives 91.8% of 868 mutants detected and a
test strength of 95.3%: of the mutants the tests execute, 95% make a test fail. The lowest score is
the root package (79.6%), because `MicroLendApplication.main` has no test. Among the modules,
`web` (91.1%) and `persistence` (91.9%) have the lowest test strength. 39 mutants survived; those
in the eight key methods were explained at `c366a67` (`qa/test-design/white-box.md` section 11.1).

Coverage and mutation score still overstate effectiveness where an oracle is weak. `reporting` has
100% coverage and a 100% mutation score, yet review found DEF-028 (its running balance is nil on
real postings, because the tests use one-sided entries) and, in its fix on PR #36, DEF-052 (the
new test uses an instalment with no interest). DEF-053 in the paid-to-date source was also found
by review, not by a test. Mutation testing checks the tests against the code that exists; it
cannot show a rule that was never coded or tested.

**Decisions.** (1) Done: PR #21 merged and M3 is recorded per module. The next tests go to
`web`, `persistence` and the untested `main`, which have the lowest test strength. (2) Tests that
read the ledger use postings written by `CoreRepaymentPoster` or `EndOfDayEngine` (CAPA-011's
preventive action, extended to all modules); DEF-052 shows it is not yet followed in `reporting`.
(3) Golden schedules computed by hand, not by the code, towards QR-02's 30; still 3, so QR-02
stays partial (`qa/rtm.md`).

### 6.2 Q1.2 Defect sources and closure

**Where defects come from.** Reviews found most of the 55 defects: PR review 23 (12 of the 21
Majors, 57.1%), the review of the M3 work 10 (4 Majors, 19.0%) and the independent review 6
(2 Majors, 9.5%), so 39 defects and 18 of the 21 Majors. M3 is the first milestone in which tests
found logged defects: 3, two of them Major (DEF-033 and DEF-051, both from the QR-01 volume test,
the second in the `qr-evidence` CI job). The SCM and CI reviews found 4 (one Major, DEF-006),
static analysis 8, all Minor and none in M3, and the metrics analysis 1 (DEF-032). The Fagan
inspection found none, because INS-01 was never held. A failing test is the expected red state in
TDD and is not logged, so M5 counts only defects that reached a commit or a pull request.

**Where they cluster.** Density is highest in `reporting` (14.71 per KLOC: two Majors, DEF-028 and
DEF-052, in 136 lines) and the root package (14.01: the composition root, start-up and the
instalment sources, where DEF-024 and DEF-053 sit), then `ledger.importing` (10.42) and `web`
(9.92); `origination` is lowest (5.65). As at M2, most defects sit where separately built parts
meet: the wiring in the root package, the web and bank-file boundaries, and `products` and
`reporting` outputs not tested against the ledger (the root cause CAPA-010 and CAPA-011 record).
Complexity still does not predict defects: the root package has a maximum of 8, while
`origination` holds the most complex method (12) and the lowest density. QR-04 is met (mean
1.79, maximum 12). With 1 to 9 defects per module, a single defect moves a small module's density
by several points, so the ranking is indicative only.

**How quickly they close.** 36 defects were fixed with a cited commit, median 0 days, because
review findings are fixed on the branch before the merge. The slow ones are M2 review findings
fixed in M3, 12 or 13 days after they were found (DEF-011, DEF-013, DEF-014, DEF-016, DEF-017,
DEF-022, DEF-023, and DEF-024 to DEF-027 through PR #41), and DEF-008 (19 days). 18 defects are unresolved at the freeze (8 open,
7 deferred, 3 fixed in part), median age 3 days; the oldest is DEF-007 (22 days, PR #6). Among
them are three open Majors, DEF-053 and DEF-028 on `develop` (DEF-028's fix is only on unmerged PR #36) and DEF-052 on PR #36, and two deferred
Majors on `develop`, DEF-048 and DEF-049. All 21 Majors have a CAPA. No CAPA is marked closed in
the log: 4 have a verified corrective action, 2 are recorded as effective and 7 are open. The final
audit closes or retains each (`qa/final-audit.md` section 4).

**Record checks.** A first collection on 6 Dec found five log rows that misled the collector:
DEF-024 to DEF-027 began their Status with "PR #41" and no status word, and DEF-028 began "Fixed
on PR #36" although the fix is not on `develop`. Their Status now begins "Verified" and "Open on
`develop`", and M6 gives the defect log's summary: 23 verified, 14 fixed, 3 fixed in part, 7
deferred and 8 open.

**Decisions.** (1) Non-author review held on every M3 merge (M11) and stayed the activity that
finds money-path defects. (2) PMD runs in CI from PR #21 (128 findings at `30dadcd`, report only);
it found no defect in M3. (3) The end-to-end test of CAPA-010 runs from PR #19, but DEF-053 is a
module-seam defect it does not catch. (4) Each open Major is carried into the M3 records with its
owner: DEF-053 and DEF-052 (Hassan Khalid), DEF-048 and DEF-049 (Muhammad Ibrahim, deferred). The
SQAP 5.1.3 gate now reads "no open Major defect with money impact" (the Critical meaning of V&V
plan section 6); the final audit reads each open Major against it.

### 6.3 Q1.3 Process conformance

**Review.** No M1 pull request had an approving review (0 of 5). In M2, 8 of 9 did; the exception,
PR #7, was merged on 4 Nov before the ruleset was re-applied that afternoon with no bypass. Since
then every merge had a non-author approval: 8 of 8 in M2 and 21 of 21 in M3. The rule held once a
tool enforced it, not while it was only written down (CAPA-001 effective). Two gaps remain. Six M3
PRs (#24, #31, #35, #38, #39, #41) were merged by their author after the approval, which the
ruleset allows and README rule 2 does not. PR #31 was approved at 08:09 PKT on 6 Dec, before the
12:00 merge deadline, but merged at 16:15 PKT, after it.

**TDD.** At the final build all 62 green commits follow a red one and no red is left without its
green; one red was closed by a `fix:` commit (`6d30af9`). M3 added 25 red, 25 green and 4
`refactor:` commits, and no M3 green changes `src/test`, with CAPA-008's CI check in place from
PR #21. The five greens that change `src/test` are the M2 ones: DEF-015 (`34a7bb7`), `b6a0c4f`
(6 Nov, the in-memory test double) and three in PR #11 on 22 Nov (`b923906`, `37eb555`,
`816f0ec`; DEF-032), the last three after CAPA-008's manual check began. History is not rewritten,
so they stay. On unmerged branches, `db4353a` (PR #6, Oct) is a green with no red, and `d8c767e`
(closed PR #40) is a red never closed.

**CI.** 226 of 236 runs passed (95.8%); in M3, 129 of 136 (94.9%). In M3 a CI failure led to a logged
defect for the first time. On `develop`, 4 of the 22 M3 runs failed, each in the `qr-evidence` job on QR-01's
time limit while the `build` job passed (at `90d9a6a`, twice at `c366a67`, and at `c300447`); this
is how DEF-051 was found, fixed by PR #39. Every `develop` run from PR #39's merge on has passed: QR-01 medians of
5.2 to 7.1 s on 5 Dec and 11.1 s on the final run 47642799919 (slowest 11.4 s; limit 20 s). The
final run is slower on the shared runner but within the limit. The other three M3 failures are a
Maven Central rate limit on PR #35 and two runs of PR #36 whose head was a red commit. The coverage
gate now runs: CI executes `:jacocoTestCoverageVerification` and `:coverageGate` (DEF-031 fixed).
The `qr-evidence` job runs after a merge, so it reports rather than blocks, and the ruleset still
has no required status check (AUD-02).

**Contribution.** In M3, Muhammad Ibrahim authored 80 non-merge commits (46 merged into `develop`
by `30dadcd`; the other 34 are record and tool commits on `docs/m3-records`), Tughral Hussain 34
and Hassan Khalid 8. Hassan Khalid's 8 reached `develop` through PR #41, which the team lead
opened from Hassan Khalid's PR #36 on 5 Dec; PR #36 itself, with the portfolio reports (FR-29,
FR-30, FR-32), is not merged. M3 PRs merged, by author: 15, 6 and 0. Every member reviewed at
least one M3 PR (Tughral Hussain 16, Muhammad Ibrahim 8, Hassan Khalid 2: #28 and #29), so the
CAPA-001 preventive action was met again. The shares stay uneven (risk R6), and commit counts
measure activity, not value (section 7).

## 7. Limitations

- **Small samples.** 55 defects, 35 merged PRs, 236 CI runs and three milestones. The values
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
- **Snapshot.** The data was taken on 6 Dec 2026 at `9ccfcaa` (code of `30dadcd`), before
  `m3-baseline` was tagged. The GitHub figures are live, and the M3 window ends at the collection
  time.

## 8. Refresh at the M3 baseline

Done on 6 Dec 2026 at `9ccfcaa`, whose code is `30dadcd`, the last M3 merge into `develop`:
section 4 was run on a clean local build with PIT, the section 5 table was replaced from
`qa/gqm-data.md`, and sections 6.1 to 6.3 were re-read against it. The `m3-baseline` tag (the
merge of `develop` into `main`) did not exist yet, so the collector listed only `m1-baseline` and
`m2-baseline`. Rerun at the tag, section 4 gives the same product figures if no code merges after
`30dadcd` (PR #42, if merged, changes only Javadoc); the GitHub figures and the M3 window will
move, and the tag's commit goes in the status line.
