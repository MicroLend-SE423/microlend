# MicroLend - SCM Quality-Gate Evidence (M3)

**Deliverable:** SE431 M2, "SCM quality-gate evidence"; SE431 M3, "Final RTM, SCM and defect traceability" (section 9 of the M3 SE431 document) · **Document lead:** Muhammad Ibrahim (M2 Team Lead; M3 document lead, D-06)
**Evidence collected:** from the GitHub API (`gh api`, `gh pr`, `gh run`) and `git` on `github.com/MicroLend-SE423/microlend`.
- M2: 21 Nov 2026 after PR #9 merged, brought up to date on 22 Nov after PRs #10 to #13 merged (supersedes the 14 Nov collection).
- M3: 5 Dec 2026, 01:54 PKT, with `develop` at `c366a67` (PR #28 merged). Sections 2 to 4 add the M3 state to the M2 record; nothing from M2 is removed. <!-- TODO(M3 final): re-collect after the freeze merges and on the m3-baseline build (same commands, section 5) -->

Where the history departs from the documented strategy, it is recorded as a nonconformance with a CAPA
(section 4), not left out.

## 1. Documented strategy

Source: `README.md` (Branching strategy, Baselines).

| Item | Rule |
|---|---|
| Branches | `main` holds baselines only; `develop` is integration; work happens on `feature/<module>-<short-name>` branched from `develop` |
| Change path | Every change reaches `develop` and `main` only by pull request |
| Review | Every pull request is approved by a member who is not the author; the reviewer merges it |
| History | Merge commits only (`--no-ff`); squash and rebase merges disabled so the `test(red)` -> `feat(green)` -> `refactor:` trail survives |
| Commit convention | `test(red):`, `feat(green):`, `refactor:`, `fix:`, `docs:`, `chore:`, `test:`. In use at M3 but not yet in the README: `fix(green):` for a green commit that fixes a logged defect, and `build:` |
| Quality gate | CI must pass: compile, unit tests, Checkstyle (constraint C-01: no `double`/`float`), JaCoCo report. In `.github/workflows/build.yml` from PR #21 (3 Dec) also the 60% branch-coverage gate, with a PMD report and a TDD-trail warning, and from PR #23 (4 Dec) the QR-01 and QR-06 job after each merge into `develop` or `main` |
| Baselines | Annotated tags `m1-baseline`, `m2-baseline`, `m3-baseline` on `main` at each milestone |

## 2. Repository controls in force

| Control | Setting (read on 21 Nov 2026; re-read on 5 Dec 2026) | Gate it enforces |
|---|---|---|
| Ruleset `main-protection` (id 24454518) | Active; targets the default branch (`main`) **and** `refs/heads/develop`; bypass list empty, so admins cannot bypass it. Last changed 21 Nov 2026 22:27 PKT, when it was switched back on after the controlled exception in section 3.6; unchanged on 5 Dec | No direct push to either branch |
| Rule `pull_request` | 1 approving review; stale approvals dismissed on push; approval of the most recent push required; all review threads resolved | Independent review before merge |
| Rule `pull_request.allowed_merge_methods` | `merge` only | TDD history cannot be squashed away |
| Rule `non_fast_forward` | On | No force push, so published history cannot be rewritten |
| Rule `deletion` | On | `main` and `develop` cannot be deleted |
| Required status checks | **None.** The ruleset has no `required_status_checks` rule, and neither branch has classic branch protection (`branches/<branch>/protection` answers 404) | Nothing: a failing CI run does not block the merge button (SCM-06, AUD-02) |
| Repository merge buttons | merge commit on; squash off; rebase off | Same as above, at repository level |
| Auto-delete head branches | Off | Feature branches, and the commits on them, stay visible for assessment (three were deleted by hand after the rewrite in 3.6) |
| Access | `mIBRAHIM707` admin, `tughral1` admin, `Hassan242-kk` write | Every member can push feature branches; nobody can bypass the ruleset |
| CI | `.github/workflows/build.yml` on push to `main`, `develop`, `feature/**`, on pull requests into `main`/`develop`, and by hand. Job `build`: compile, tests, Checkstyle, PMD report, TDD-trail warning (pull requests), JaCoCo report, `coverageGate`; test, JaCoCo, Checkstyle and PMD reports kept 90 days. Job `qr-evidence` (after a push to `develop` or `main`, or by hand): `./gradlew qrEvidence` | Build, tests, static analysis and coverage on every change; QR-01 and QR-06 after every merge |

## 3. What the history shows

### 3.1 Pull requests

| PR | Head -> base | Author | Reviews | Merged by | Conforms? |
|---|---|---|---|---|---|
| #1 | `docs/m1-review-fixes` -> `develop` | mIBRAHIM707 | none | mIBRAHIM707 | **No** (self-merge, no review) |
| #2 | `develop` -> `main` | mIBRAHIM707 | none | tughral1 | Partly (merged by another member, but no recorded approval) |
| #3 | `docs/m1-trim` -> `develop` | mIBRAHIM707 | none | mIBRAHIM707 | **No** |
| #4 | `develop` -> `main` (M1 baseline) | mIBRAHIM707 | none | mIBRAHIM707 | **No** |
| #5 | `docs/repo-url` -> `develop` | mIBRAHIM707 | none | mIBRAHIM707 | **No** |
| #6 | `feat/hassan-product-schedule-tests` -> `main` | Hassan242-kk | mIBRAHIM707: changes requested (21 Nov) | open | **No** (targets `main`, not `develop`; CI failing; one `feat(green)` commit with no red commit). Still open on 5 Dec |
| #7 | `docs/claude-handoff` -> `develop` | tughral1 | none | tughral1 | **No** (self-merge, no review) |
| #8 | `feature/ledger-entry` -> `develop` | tughral1 | mIBRAHIM707: approved (21 Nov), with seven follow-ups | mIBRAHIM707, the reviewer | **Yes** |
| #9 | `feature/delinquency-origination-import` -> `develop` | mIBRAHIM707 | tughral1: approved (21 Nov) | tughral1, the reviewer | **Yes** |
| #10 | `docs/m2-final` -> `develop` | mIBRAHIM707 | tughral1: approved (22 Nov) | tughral1, the reviewer | **Yes** |
| #11 | `feature/products-m2` -> `develop` | Hassan242-kk | mIBRAHIM707: approved with follow-ups DEF-024 to DEF-027 (22 Nov) | mIBRAHIM707, the reviewer | **Yes**, after retargeting from `main` and re-authoring (SCM-05) |
| #12 | `feature/reporting-statement` -> `develop` | Hassan242-kk | mIBRAHIM707: approved with follow-up DEF-028 (22 Nov) | mIBRAHIM707, the reviewer | **Yes**, as for #11 |
| #13 | `docs/hassan-m2-records` -> `develop` | Hassan242-kk | mIBRAHIM707: approved (22 Nov) | mIBRAHIM707, the reviewer | **Yes**, as for #11 |
| #14 | `docs/m2-integration` -> `develop` | mIBRAHIM707 | tughral1: approved (22 Nov) | tughral1, the reviewer | **Yes** |
| #15 | `develop` -> `main` (M2 baseline) | mIBRAHIM707 | tughral1, Hassan242-kk: approved (22 Nov) | mIBRAHIM707, the author | Partly (two non-author approvals, but README rule 2 says the reviewer merges) |
| #16 | `docs/m3-plan` -> `develop` | mIBRAHIM707 | tughral1: approved (3 Dec) | tughral1, the reviewer | **Yes** |
| #19 | `feature/origination-loan-creation` -> `develop` | mIBRAHIM707 | tughral1: approved (3 Dec) | tughral1, the reviewer | **Yes** |
| #20 | `feature/delinquency-fault-injection` -> `develop` | mIBRAHIM707 | tughral1: approved (3 Dec) | tughral1, the reviewer | **Yes** |
| #21 | `feature/build-coverage-gate-pit` -> `develop` | mIBRAHIM707 | tughral1: approved (3 Dec) | tughral1, the reviewer | **Yes** |
| #22 | `feature/importing-refactor-sa16` -> `develop` | mIBRAHIM707 | tughral1: approved (3 Dec) | tughral1, the reviewer | **Yes** |
| #23 | `feature/delinquency-qr-evidence` -> `develop` | mIBRAHIM707 | tughral1: two approvals dismissed automatically when the merge base changed (3 Dec), approved again (4 Dec) | tughral1, the reviewer | **Yes** |
| #25 | `feature/web-handler-split` -> `develop` | tughral1 | mIBRAHIM707: approval dismissed by the push of `1436502` (review fixes), approved again (3 Dec) | mIBRAHIM707, the reviewer | **Yes** |
| #26 | `feature/ledger-write-off` -> `develop` | tughral1 | mIBRAHIM707: approved (3 Dec) | mIBRAHIM707, the reviewer | **Yes** |
| #27 | `feature/ledger-rebate-line` -> `develop` | tughral1 | mIBRAHIM707: two comment reviews (DEF-036), approved (3 Dec) | mIBRAHIM707, the reviewer | **Yes**, but merged eight minutes after the author asked Hassan Khalid to confirm the T-05 note, with no answer (SCM-07) |
| #28 | `feature/web-input-limits` -> `develop` | tughral1 | mIBRAHIM707: three comment reviews (DEF-034, DEF-035), approved (4 Dec); Hassan242-kk: approval of 3 Dec dismissed by the push of `386be6e` | mIBRAHIM707, the reviewer | **Yes** |
| #30 | `feature/ledger-guard-refactor` -> `develop` | tughral1 | mIBRAHIM707: approval dismissed by the push of `52f6b3c`, approved again (3 Dec) | mIBRAHIM707, the reviewer | **Yes** |
| #32 | `feature/persistence-def023` -> `develop` | mIBRAHIM707 | tughral1: approved (4 Dec) | tughral1, the reviewer | **Yes** |
| #33 | `feature/composition-javadoc` -> `develop` | mIBRAHIM707 | tughral1: approved (4 Dec) | tughral1, the reviewer | **Yes** |
| #37 | `feature/origination-mutation-tests` -> `develop` | mIBRAHIM707 | tughral1: approved (4 Dec) | tughral1, the reviewer | **Yes** |

Not merged at the M3 collection (5 Dec, 01:54 PKT): <!-- TODO(M3 final): outcome of each after the freeze -->

| PR | Head -> base | Author | Reviews | State |
|---|---|---|---|---|
| #24 | `feature/importing-audit-line` -> `develop` | mIBRAHIM707 | tughral1: approved (4 Dec) | Open, approved |
| #29 | `feature/ledger-posting-transaction` -> `develop` | tughral1 | mIBRAHIM707: two comment reviews (DEF-037, DEF-038); Hassan242-kk: changes requested (3 Dec) | Open |
| #31 | `feature/delinquency-write-off` -> `develop` | mIBRAHIM707 | none | Draft, held until paid-to-date exists (DEF-024) |
| #34 | `feature/persistence-transaction-template` -> `develop` | mIBRAHIM707 | none | Closed unmerged (3 Dec) |
| #35 | `feature/origination-new-loan-page` -> `develop` | mIBRAHIM707 | tughral1: changes requested (4 Dec; DEF-050) | Open |
| #36 | `feature/products-reporting-m3-hassan` -> `main` | Hassan242-kk | mIBRAHIM707: changes requested (3 Dec) | Open. **Does not conform:** targets `main` (SCM-02); the branch does not contain current `develop`; its head `550135a` is a red commit, and both CI runs on it fail at compile |
| #38 | `feature/origination-review-fixes` -> `develop` | mIBRAHIM707 | tughral1: changes requested (4 Dec) | Open |
| #39 | `feature/persistence-ledger-index` -> `develop` | mIBRAHIM707 | none yet | Open |
| #40 | `feature/products-rate-aware-schedule` -> `develop` | mIBRAHIM707 | none | Draft: the C-3 fallback, closed if PR #36 merges |

All six nonconforming merges (9 Oct to 4 Nov 2026) predate the ruleset's re-application with an empty
bypass list on **4 Nov 2026 15:43 PKT**. All six later M2 merges (PRs #8 to #13) had a non-author approval and
were merged by the reviewer.

**M3.** All 14 M3 merges (PRs #16 to #37, 3 and 4 Dec 2026) conform. In each, a non-author approved the head
commit that was merged, the approver merged it with a merge commit, and the `build` check on that head had
passed before the merge. Approvals were dismissed by the ruleset when a later push changed the branch (#25, #30) or GitHub
reported a changed merge base (#23), and were given again before the merge. Every member reviewed at M3 (CAPA-001's preventive action): Tughral Hussain 12 PRs, Muhammad
Ibrahim 7, Hassan Khalid 2 (#28 and #29). PR #15, the M2 baseline merge into `main` (22 Nov), was approved by both
other members and merged by its author. The ruleset allows that; README rule 2 does not.

### 3.2 CI runs

Workflow runs from 4 Oct 2026 (the first) to 22 Nov 2026: **97**; **94** succeeded, **3** failed.

| Failed run | Branch | Cause | Resolution |
|---|---|---|---|
| 37203232415, 37203284296 | `develop` | Workflow bootstrap on 4 Oct: `gradlew` lost its executable bit | Fixed in the next commit (`git update-index --chmod=+x gradlew`); every later run on `develop` passed |
| 38076363948 | `feat/hassan-product-schedule-tests` | PR #6 check fails (Checkstyle `NewlineAtEndOfFile`) | Open; review on PR #6 asks for the fix and for retargeting to `develop` |

Runs per branch: `feature/ledger-entry` 46, all passed (per-push evidence for PR #8);
`feature/delinquency-origination-import` 2, both passed (push run 44930284914, pull-request run
44930290499, at `9af3f31`); `feature/products-m2`, `feature/reporting-statement` and `docs/hassan-m2-records`
all passed, before and after re-authoring (PR runs 45028938297, 45028943565, 45028949262); `develop` 26, the
last 24 passed, including run 44931805244 at `ac14ba9` (the PR #9 merge) and run 45030126014 at `e7ecce6`
(the PR #13 merge, the build the M2 documents describe).

**M3 collection** (`gh run list --workflow build.yml`, 5 Dec 2026, 01:54 PKT; runs split at the `m2-baseline`
commit, 22 Nov 2026 22:42 PKT):

| Window | Runs | Passed | Failed |
|---|---|---|---|
| 4 Oct to `m2-baseline` (M1, M2) | 100 | 97 | 3 (the table above) |
| After `m2-baseline` (M3) | 111 (62 push, 46 pull request, 3 by hand) | 105 | 6 (below) |
| **Total** | **211** | **202** | **9** |

| Failed run (M3) | Branch | Cause | Resolution |
|---|---|---|---|
| 47085779800 | `feature/origination-new-loan-page` (PR #35) | Maven Central answered HTTP 429, so Gradle could not resolve `sqlite-jdbc` | Not a code fault; the next push passed (47114321776) |
| 47279251899 | `develop` at `90d9a6a` (PR #23 merge) | Job `build` passed; job `qr-evidence` failed on QR-01's time limit | DEF-051; fix on PR #39 |
| 47340531617, 47344890783 | `develop` at `c366a67` (PR #28 merge; the second run by hand) | As above: `build` passed, `qr-evidence` failed on QR-01 (median 21.0 s in 47344890783) | DEF-051; on PR #39's branch, run 47344882036 passed (median 12.4 s) |
| 47387000457, 47387015408 | `feature/products-reporting-m3-hassan` (PR #36) | The head commit `550135a` is a `test(red)` commit, and its tests do not compile | Open with PR #36 |

`develop` since the baseline: 15 runs, all with a passing `build` job; the 3 failures are the `qr-evidence`
job, which runs after a merge and so reports rather than blocks. That job has run 4 times on `develop`: it
failed at `90d9a6a` (47279251899), passed at `10432af` (47279270206), and failed twice at `c366a67`
(47340531617, 47344890783). Every other M3 branch run passed, apart from the PR #35 and PR #36 runs above.
`main` has one M3-window run, the push of the `m2-baseline` merge (45050930070, passed). The last `develop` run at
`c366a67` (47340531617) shows `:jacocoTestCoverageVerification` and `:coverageGate` executed and "120 PMD rule
violations" reported.
<!-- TODO(M3 final): the develop and main runs of the frozen build and of m3-baseline, and the qr-evidence result after PR #39 -->

### 3.3 TDD commit trail

| Pull request | `test(red)` commits | Green commits | Notes |
|---|---|---|---|
| #8 (ledger, Tughral Hussain) | 19 | 19 `feat(green)` | One red/green pair per queue item L-01 to L-19; 2 `refactor:` and 1 `fix:` commit after them |
| #9 (origination, delinquency, importing; Muhammad Ibrahim) | 9 | 8 `feat(green)` and 1 `fix:` | The `fix:` commit `6d30af9` is the green for red `5541f0b` (independent-review fixes); 2 `test:` commits change no assertion |
| #11 (products, Hassan Khalid) | 8 | 8 `feat(green)` | One pair per item H-01 to H-08 (two for H-08); 1 `test:` commit adds the golden schedules. Every red commit contains test code only |
| #12 (reporting, Hassan Khalid) | 1 | 1 `feat(green)` | H-09 `StatementRenderer` |
| #6 (products, Hassan Khalid) | 0 | 1 `feat(green)` | No red commit precedes the code (noted in the PR #6 review); superseded by #11 |

M3, merged PRs:

| Pull request | `test(red)` commits | Green commits | Notes |
|---|---|---|---|
| #19 (origination, Muhammad Ibrahim) | 2 | 2 `feat(green)` | Loan creation; production wiring and `EndToEndTest`; 1 `refactor:`, 1 `docs:` |
| #20 (delinquency, Muhammad Ibrahim) | 1 | 1 `feat(green)` | 1 `test:` commit adds the two injected end-of-day failures (the engine needed no change) |
| #22 (importing, Muhammad Ibrahim) | 0 | 0 | Characterisation `test:` `0c0f6b8`, then `refactor:` `bc91e52` |
| #23 (delinquency, Muhammad Ibrahim) | 1 | 1 `fix(green)` (DEF-033) | 1 `test:` commit adds the QR-06 50-run job |
| #25 (web, Tughral Hussain) | 2 | 2 `feat(green)` | C-1 pair, `refactor:` `560f18f`, then the review fix pair; 3 `docs:` |
| #26 (ledger, Tughral Hussain) | 1 | 1 `feat(green)` | C-2; 1 `docs:` |
| #27 (ledger, Tughral Hussain) | 1 | 1 `feat(green)` | DEF-013; 2 `test:` commits (a final newline between red and green, a review assertion after), 5 `docs:` |
| #28 (web, Tughral Hussain) | 2 | 2 `feat(green)` | DEF-014, then the review pair for DEF-034 and DEF-035; 2 `docs:` |
| #30 (ledger, Tughral Hussain) | 0 | 0 | `refactor:` `0e51f2f` (SA-05); 1 `docs:` |
| #32 (persistence, Muhammad Ibrahim) | 1 | 1 `fix(green)` (DEF-023) | |
| #16, #21, #33, #37 | 0 | 0 | `docs:`, `build:` and `test:` commits only |
| **Total** | **11** | **11** | 4 `refactor:` commits (#19, #22, #25, #30) |

In every merged M3 PR each red commit precedes its green commit, no red commit changes `src/main`, and no green
commit changes `src/test` (checked per commit with `git diff-tree`; the CI step of CAPA-008 makes the same green
check on every pull request). The open PRs follow the same pattern; PR #36 holds 7 red and 6 green commits by
Hassan Khalid (4 Dec, 20:01 to 22:24), and its newest commit is red.

Each red commit precedes its green commit and names the same item. Re-count with:

```powershell
git log --format=%s 10688c2..47c713e^2
git log --format=%s 47c713e..ac14ba9^2
git log --format=%s 0beed0f..318bad6^2
git log --format=%s 318bad6..4309bf1^2
# M3: one line per merged PR, merge commit M (for example 118fa91 for #19)
git log --no-merges --reverse --format="%h %s" M^1..M^2
git diff-tree --no-commit-id --name-only -r <green-hash>     # no path under src/test
```

### 3.4 Attribution

Commits on published branches, by author (`git shortlog -sn --remotes`, 22 Nov 2026):

| Author | Commits |
|---|---|
| tughral1 | 73 |
| mIBRAHIM707 / Muhammad Ibrahim | 69 |
| Hassan Khalid / Hassan242-kk | 21 |

Hassan Khalid's 20 commits on PRs #11 to #13 all date from 22 Nov, the submission day: the counts are uneven and late (risk register R6).

M3 commits (made after `m2-baseline`, merge commits left out), 5 Dec 2026:

| Author | On all published branches (`git shortlog -sn --no-merges --remotes --since=2026-11-22T17:42:13Z`) | Merged into `develop` (`git shortlog -sn --no-merges m2-baseline..origin/develop`) |
|---|---|---|
| mIBRAHIM707 | 70 | 26 |
| tughral1 | 34 | 28 |
| Hassan242-kk | 13 | 0 |

All 13 of Hassan Khalid's M3 commits are on PR #36 and date from 4 Dec, the day before the code freeze; none is
merged (risk R6). Every M3 commit is authored under the member's own account, so the SCM-05 re-authoring was not
needed again. <!-- TODO(M3 final): the same counts at the freeze -->

### 3.5 Baselines

| Tag | Commit | Status |
|---|---|---|
| `m1-baseline` | `10688c2` (merge of PR #4 into `main`, 10 Oct 2026) | Done |
| `m2-baseline` | `e8a80c2` (merge of PR #15 into `main`, 22 Nov 2026 22:42 PKT) | Done |
| `m3-baseline` | the merge commit of the `develop` -> `main` pull request that carries the M3 documents (`git rev-list -n 1 m3-baseline`) | Final submission step <!-- TODO(M3 final): commit and date --> |

GitHub holds exactly the two baseline tags so far (`git ls-remote --tags origin`).

M3 schedule change (Sat 5 Dec, 19:30 PKT, team lead's decision, recorded in `docs/planning/m3-plan.md`): no PR
was reviewed on Sat 5 Dec, so the merge deadline moved from Sat 23:59 to Sun 6 Dec 12:00. The Sat 18:00 code
freeze stands: only work on an open PR by then may merge.

### 3.6 A controlled exception: one force push to `develop`

On 21 Nov 2026 the team lead approved one rewrite of `develop`'s published history to remove
tool-generated trailer lines from commit messages since the M1 baseline:

1. The 54 commits after `m1-baseline` were rewritten locally, messages only; each was checked to keep its original tree, so file content and commit order are unchanged.
2. Muhammad Ibrahim switched the ruleset off, force-pushed `develop` once (`--force-with-lease`, expected old head `5916371` -> `47c713e`) and switched it back on at 22:27 PKT. `main` was not touched.
3. Merged branches holding the old commits (`feature/ledger-entry`, `docs/claude-handoff`, `docs/repo-url`) were deleted by hand, so no branch still carries the pre-rewrite history.
4. Commit `7784a6a` updated the 141 hashes quoted in the documents and QA records.

GitHub's PR #7 and PR #8 pages still list the original hashes. There has been no other force push to
`develop` or `main`: the ruleset's last change is still that of 21 Nov 22:27 PKT.

## 4. Nonconformances and CAPA

In `qa/defect-log.md`: SCM-01 = DEF-006 (CAPA-001), SCM-02 = DEF-007, SCM-03 = DEF-008 (with DEF-031, CAPA-012). SCM-04 and SCM-05 are controlled changes with no defect number. SCM-06 is audit finding AUD-02 in `qa/final-audit.md`; SCM-07 has no defect number.

| ID | Finding | Root cause | Corrective action | Preventive action | Status |
|---|---|---|---|---|---|
| SCM-01 | PRs #1, #3, #4, #5, #7 were self-merged with no review; #2 had no recorded approval | Ruleset bypass list let admins merge; the review rule was documented but not enforced | Ruleset re-applied 4 Nov 2026 with an empty bypass list, targeting `main` and `develop` | Every member reviews at least one PR per milestone; this table is re-collected at each milestone | Verified at M2: PR #8 and PR #9 each waited for a non-author approval and were merged by the reviewer. M3: all 14 merges approved by a non-author, and every member reviewed (3.1) |
| SCM-02 | PR #6 targets `main` instead of `develop` and fails CI; PRs #11 to #13 were also opened against `main` on 22 Nov | The member's branches are created from the GitHub default branch (`main`) | PRs #11 to #13 retargeted to `develop` before review; PR #6 to be closed as superseded by #11 (owner: Hassan Khalid) | Branch naming and target checked in review; add the base branch to the PR template checklist (M3) | Open. PR #6 is still open; the same member's PR #36 was opened against `main` on 3 Dec; the template checklist item was not added (`.github/pull_request_template.md` unchanged since `6faca30`, 4 Oct) |
| SCM-05 | PRs #11 to #13: all 20 commits were authored by the generating tool, with tool trailer lines, so the member had no author credit | The member committed through a tool that wrote itself as author | Before review, Muhammad Ibrahim re-authored the commits to Hassan Khalid on the feature branches (author and message only; every tree verified identical), force-pushed those branches with a lease, and then reviewed and merged. The reviewer therefore also made the last push; the push changed metadata only | Members commit under their own identity; add a commit-author and trailer check to the PR template checklist (M3) | Corrective action closed. Preventive: every M3 commit is under its member's own account (3.4), but the template check was not added |
| SCM-03 | `coverageGate` (branch coverage >= 60%) exists in `build.gradle` but CI does not run it | Gate deferred because 60% is only required at M3 | Add `coverageGate` to CI before M3 | V&V plan lists it as an M3 exit criterion | Closed. The gate also never ran locally (DEF-031). Fixed in `543de02` (PR #21): CI run 46995596607 on the branch and run 47340531617 on `develop` execute `:jacocoTestCoverageVerification` and `:coverageGate`; shown failing at a 0.99 threshold first (CAPA-012) |
| SCM-04 | The ruleset was switched off once to force-push `develop` (section 3.6) | Commit messages carried trailer lines from an automated runner, which the team chose to remove before the baseline | Message-only rewrite with trees verified identical; ruleset switched back on at once; quoted hashes updated (`7784a6a`) | The runner scripts and their configuration were removed from the repository (`7784a6a`); no further rewrite is planned, and `main` was never rewritten | Closed; no rewrite since (3.6) |
| SCM-06 | CI is documented as a merge gate (section 1), but the ruleset has no required status check, so a red build would not block a merge | The ruleset was configured for review and history rules only; the CI rule was left to the reviewer's practice | Add the `build` check as a required status check on `main` and `develop` (needs a repository administrator). Not done: the repository settings are unchanged on 5 Dec <!-- TODO(M3 final): record the team's decision --> | Until then the reviewer approves only a head whose `build` check passed; that held for all 14 M3 merges (3.1). The `qr-evidence` job runs after a merge, so a required check could not cover it in any case | Open (owner: Tughral Hussain, as AUD-02) |
| SCM-07 | PR #27 changed the D-03 and T-05 notes in `docs/planning/team-decisions.md` and was merged at 13:35 UTC on 3 Dec, eight minutes after its author asked Hassan Khalid on the PR to confirm that the T-05 note matched his plan (13:27 UTC); the question has no answer on the PR | The question was a PR comment, not a review thread, so the "all review threads resolved" rule did not hold the merge, and the approval (13:34 UTC) did not wait for an answer | Hassan Khalid to confirm T-05 on PR #27, or to reopen it by a dated history line in `team-decisions.md` (owner of the settlement plan) <!-- TODO(M3 final): confirmed or reopened --> | A PR that asks another member to confirm something is not merged until that member answers or the author withdraws the question in the PR | Open |

## 5. Reproducing this evidence

```powershell
gh api repos/MicroLend-SE423/microlend/rulesets
gh api repos/MicroLend-SE423/microlend/rulesets/24454518
gh api repos/MicroLend-SE423/microlend/branches/develop/protection      # 404: no classic protection
gh pr list --repo MicroLend-SE423/microlend --state all --limit 60 --json number,author,state,baseRefName,mergedBy,mergeCommit,reviewDecision
gh api repos/MicroLend-SE423/microlend/pulls/<n>/reviews
gh pr view <n> --repo MicroLend-SE423/microlend --json headRefOid,mergedAt,statusCheckRollup
gh run list --repo MicroLend-SE423/microlend --workflow build.yml --limit 400 --json databaseId,conclusion,headBranch,event,createdAt
gh run view <run-id> --repo MicroLend-SE423/microlend --json jobs
git shortlog -sn --remotes
git ls-remote --tags origin
```

Repository settings (merge buttons, collaborators) are returned only to an admin token.
