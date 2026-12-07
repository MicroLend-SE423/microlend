# MicroLend - SCM Quality-Gate Evidence (M3)

**Deliverable:** SE431 M2, "SCM quality-gate evidence"; SE431 M3, "Final RTM, SCM and defect traceability" (section 9 of the M3 SE431 document) · **Document lead:** Muhammad Ibrahim (M2 Team Lead; M3 document lead, D-06)
**Evidence collected:** from the GitHub API (`gh api`, `gh pr`, `gh run`) and `git` on `github.com/MicroLend-SE423/microlend`.
- M2: 21 Nov 2026 after PR #9 merged, brought up to date on 22 Nov after PRs #10 to #13 merged (supersedes the 14 Nov collection).
- M3: 5 Dec 2026, 01:54 PKT, with `develop` at `c366a67` (PR #28 merged). Sections 2 to 4 add the M3 state to the M2 record; nothing from M2 is removed.
- M3 final: 6 Dec 2026, about 16:50 PKT, with `develop` at `30dadcd` (PR #31 merged, the last code merge at that time). Rows, tables and paragraphs marked "M3 final" add this state; the 5 Dec text stays as collected.
- M3 final, 7 Dec: 7 Dec 2026, about 16:20 PKT, with `develop` at `aaf5463` (PR #51 merged). The final code is `4cbd7ef` (PR #48 merged, 6 Dec 22:08 PKT); after it only documents merged (#51). Rows, tables and paragraphs marked "M3 final, 7 Dec" add this state; the 5 Dec and 6 Dec text stays as collected. The collection was not repeated at the tag; section 3.5 says how to find it.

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
| Commit convention | `test(red):`, `feat(green):`, `refactor:`, `fix:`, `docs:`, `chore:`, `test:`. In use at M3: `fix(green):` for a green commit that fixes a logged defect, and `build:`; the README lists both since PR #45 merged (6 Dec; commit `dee32b5`) |
| Quality gate | CI must pass: compile, unit tests, Checkstyle (constraint C-01: no `double`/`float`), JaCoCo report. In `.github/workflows/build.yml` from PR #21 (3 Dec) also the 60% branch-coverage gate, with a PMD report and a TDD-trail warning, and from PR #23 (4 Dec) the QR-01 and QR-06 job after each merge into `develop` or `main`. From 6 Dec 22:08 PKT the `build` job is a required status check on `main` and `develop` (section 2) |
| Baselines | Annotated tags `m1-baseline`, `m2-baseline`, `m3-baseline` on `main` at each milestone |

## 2. Repository controls in force

| Control | Setting (read on 21 Nov 2026; re-read on 5 Dec 2026, 6 Dec 2026 and 7 Dec 2026) | Gate it enforces |
|---|---|---|
| Ruleset `main-protection` (id 24454518) | Active; targets the default branch (`main`) **and** `refs/heads/develop`; bypass list empty, so admins cannot bypass it. Changed on 21 Nov 2026 22:27 PKT, when it was switched back on after the controlled exception in section 3.6; unchanged on 5 Dec and at the 6 Dec collection. M3 final, 7 Dec: changed once since, on 6 Dec 2026 at 22:08:47 PKT by tughral1, to add the required status check below; nothing else changed (`gh api .../rulesets/24454518/history`, version 61330170) | No direct push to either branch |
| Rule `pull_request` | 1 approving review; stale approvals dismissed on push; approval of the most recent push required; all review threads resolved | Independent review before merge |
| Rule `pull_request.allowed_merge_methods` | `merge` only | TDD history cannot be squashed away |
| Rule `non_fast_forward` | On | No force push, so published history cannot be rewritten |
| Rule `deletion` | On | `main` and `develop` cannot be deleted |
| Required status checks | Until 6 Dec 2026 22:08 PKT: **none.** The ruleset had no `required_status_checks` rule. M3 final, 7 Dec: rule `required_status_checks` with context `build` (GitHub Actions), on `main` and `develop`, strict policy off. Neither branch has classic branch protection (`branches/<branch>/protection` answers 404) | Until 6 Dec 22:08 PKT, nothing: a failing CI run did not block the merge button (SCM-06, AUD-02). Since then a pull request into `main` or `develop` cannot merge unless its `build` check passed. PR #51 (7 Dec) is the first merge under it (3.1) |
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
| #6 | `feat/hassan-product-schedule-tests` -> `main` | Hassan242-kk | mIBRAHIM707: changes requested (21 Nov) | open | **No** (targets `main`, not `develop`; CI failing; one `feat(green)` commit with no red commit). Still open on 5 Dec and 6 Dec |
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
| #24 (M3 final) | `feature/importing-audit-line` -> `develop` | mIBRAHIM707 | tughral1: two approvals dismissed automatically when the merge base changed (3 Dec), approved again (4 Dec) | mIBRAHIM707, the author (5 Dec) | Partly (non-author approval of the merged head, but README rule 2 says the reviewer merges; SCM-08) |
| #29 (M3 final) | `feature/ledger-posting-transaction` -> `develop` | tughral1 | mIBRAHIM707: two comment reviews (DEF-037, DEF-038); approval of 5 Dec dismissed automatically when the merge base changed, approved again after the author merged `develop` in (`2c5cbf6`, 5 Dec). Hassan242-kk: changes requested (3 Dec), dismissed by the team lead on 5 Dec after no reply | mIBRAHIM707, the reviewer (5 Dec) | **Yes** |
| #31 (M3 final) | `feature/delinquency-write-off` -> `develop` | mIBRAHIM707 | tughral1: approved (6 Dec, 08:09 PKT) | mIBRAHIM707, the author (6 Dec, 16:15 PKT) | Partly (as #24; also merged after the 12:00 merge deadline, SCM-09) |
| #35 (M3 final) | `feature/origination-new-loan-page` -> `develop` | mIBRAHIM707 | tughral1: changes requested (4 Dec; DEF-050), approved (5 Dec) | mIBRAHIM707, the author (5 Dec) | Partly (as #24) |
| #38 (M3 final) | `feature/origination-review-fixes` -> `develop` | mIBRAHIM707 | tughral1: changes requested (4 Dec), approved (5 Dec) | mIBRAHIM707, the author (5 Dec) | Partly (as #24) |
| #39 (M3 final) | `feature/persistence-ledger-index` -> `develop` | mIBRAHIM707 | tughral1: approved (5 Dec) | mIBRAHIM707, the author (5 Dec) | Partly (as #24) |
| #41 (M3 final) | `feature/products-m3-fixes` -> `develop` | mIBRAHIM707 (opened from Hassan Khalid's PR #36; the 8 commits are his) | tughral1: approved (5 Dec) | mIBRAHIM707, the author (5 Dec) | Partly (as #24) |
| #45 (M3 final, 7 Dec) | `docs/m3-records` -> `develop` | mIBRAHIM707 | tughral1: approved (6 Dec, 20:40 PKT) | tughral1, the reviewer (6 Dec, 20:40 PKT) | **Yes** |
| #42 (M3 final, 7 Dec) | `docs/javadoc-after-merges` -> `develop` | mIBRAHIM707 | Hassan242-kk: one comment review (6 Dec); tughral1: approved (6 Dec) | tughral1, the reviewer (6 Dec, 20:41 PKT) | **Yes** |
| #47 (M3 final, 7 Dec) | `feature/delinquency-eod-closed-loan` -> `develop` | mIBRAHIM707 | tughral1: approved (6 Dec, 22:08 PKT) | tughral1, the reviewer (6 Dec, 22:08 PKT) | **Yes** |
| #48 (M3 final, 7 Dec) | `feature/origination-active-loan-race` -> `develop` | mIBRAHIM707 | tughral1: approved (6 Dec, 22:08 PKT) | tughral1, the reviewer (6 Dec, 22:08 PKT) | **Yes** |
| #51 (M3 final, 7 Dec) | `docs/r8-individual-prep` -> `develop` | tughral1 | mIBRAHIM707: approved (7 Dec, 15:47 PKT) | mIBRAHIM707, the reviewer (7 Dec, 15:48 PKT) | **Yes** |

Not merged at the M3 collection (5 Dec, 01:54 PKT); the outcome of each at the M3 final collection is in the table after this one:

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

| PR | Outcome at the M3 final collection (6 Dec 2026) |
|---|---|
| #24 | Merged 5 Dec, 19:40 PKT (`c300447`) |
| #29 | Merged 5 Dec, 21:48 PKT (`8196d01`) |
| #31 | Merged 6 Dec, 16:15 PKT (`30dadcd`), after the 12:00 merge deadline (SCM-09) |
| #34 | Closed unmerged (3 Dec) |
| #35 | Merged 5 Dec, 21:49 PKT (`21b7901`) |
| #36 | Open, not merged. Still targets `main`, head still `550135a` (a red commit). 8 of its 13 commits reached `develop` through PR #41; the other 5 (3 red, 2 green: the portfolio report, its page test and the DEF-028 fix) are only on PR #36 |
| #38 | Merged 5 Dec, 21:49 PKT (`33c158a`) |
| #39 | Merged 5 Dec, 21:48 PKT (`e97970e`) |
| #40 | Closed unmerged (5 Dec, 21:50 PKT): PR #41 merged Hassan Khalid's own C-3 commits (`557ab39`, `b81d3c0`) instead |

M3 final, 7 Dec: pull requests not merged at the 6 Dec collection, or opened after it, and their state on 7 Dec (#42, #45, #47, #48 and #51 merged; see the first table):

| PR | Head -> base | Author | Reviews | State at the 7 Dec collection |
|---|---|---|---|---|
| #6 | `feat/hassan-product-schedule-tests` -> `main` | Hassan242-kk | mIBRAHIM707: changes requested (21 Nov) | Open (SCM-02) |
| #36 | `feature/products-reporting-m3-hassan` -> `main` | Hassan242-kk | mIBRAHIM707: changes requested (3 Dec), one comment review (4 Dec) | Draft, not merged for M3; still targets `main` (SCM-02). Its head is now `fc1069e`, a green commit, and its `build` check passes (runs 47677390349, 47677395222). Tughral Hussain's decision comment of 7 Dec (09:59 PKT), agreed by the team lead: not merged for M3, because the DEF-028 fix (`9002dc3`) introduces DEF-052, whose fix shares a commit with the portfolio report, so the statement path cannot be split out with a test; the report pages and exporter (about 1,500 lines) are past the code freeze and unreviewed; and the records already state FR-29, FR-30 and FR-32 as not delivered. After M3: retarget to `develop`, address the review, add a statement-path test for DEF-052 |
| #43 | `docs/m3-lead-risk-sqap` -> `docs/m3-records` | tughral1 | mIBRAHIM707: one comment review, then approved head `604edb7` (6 Dec); Hassan242-kk: one comment review (6 Dec) | Merged into `docs/m3-records` (6 Dec, 18:37 PKT) by mIBRAHIM707, the reviewer, with a merge commit (`5bdbdb8`); it reached `develop` with #45 |
| #44 | `docs/viva-prep` -> `develop` | tughral1 | none | Closed unmerged by its author (6 Dec, 22:40 PKT), replaced by #51: the viva packs stay with each member, not in the repository |
| #46 | `develop` -> `main` (M3 baseline) | mIBRAHIM707 | tughral1: approval of head `1e2abf1` (6 Dec, 20:43 PKT) dismissed by the ruleset when #47 merged and moved `develop`; Hassan242-kk: one comment review (6 Dec) | Draft since 6 Dec 20:44 PKT, set back by the team lead because the submission is on 7 Dec; head `aaf5463`, whose `build` check passed (runs 47803731177, 47803746059). Its merge commit becomes `m3-baseline` (3.5) |
| #49 | `fix/def-053-advance-credit` -> `main` | Hassan242-kk | none; Tughral Hussain asked on 7 Dec (09:10 PKT) for it to be closed as a duplicate of #50 | Open. **Does not conform:** targets `main` and carries all of `develop`'s history (SCM-02). DEF-053 pair: red `79f614a`, green `3f5d6c4` |
| #50 | `feature/products-advance-credit` -> `develop` | Hassan242-kk | tughral1: changes requested (7 Dec, 09:10 PKT): two blocking money-path problems | Open, not merged. DEF-053 pair: red `d23c716`, green `1b6885b`; DEF-053 stays open on `develop` |

All six nonconforming merges (9 Oct to 4 Nov 2026) predate the ruleset's re-application with an empty
bypass list on **4 Nov 2026 15:43 PKT**. All six later M2 merges (PRs #8 to #13) had a non-author approval and
were merged by the reviewer.

**M3.** All 14 M3 merges (PRs #16 to #37, 3 and 4 Dec 2026) conform. In each, a non-author approved the head
commit that was merged, the approver merged it with a merge commit, and the `build` check on that head had
passed before the merge. Approvals were dismissed by the ruleset when a later push changed the branch (#25, #30) or GitHub
reported a changed merge base (#23), and were given again before the merge. Every member reviewed at M3 (CAPA-001's preventive action): Tughral Hussain 12 PRs, Muhammad
Ibrahim 7, Hassan Khalid 2 (#28 and #29). PR #15, the M2 baseline merge into `main` (22 Nov), was approved by both
other members and merged by its author. The ruleset allows that; README rule 2 does not.

**M3 final** (6 Dec 2026). Seven more PRs merged into `develop`: #24 (5 Dec, 19:40 PKT), then #39, #29, #41,
#38 and #35 (5 Dec, 21:48 to 21:49 PKT), and #31 (6 Dec, 16:15 PKT). That makes 21 M3 merges into `develop`, and
none into `main`. 15 were merged by the reviewer (the 14 above and #29). 6 (#24, #31, #35, #38, #39, #41) were
merged by their author, mIBRAHIM707, after Tughral Hussain's approval: the ruleset allows that, README rule 2
does not, as for PR #15 (SCM-08). In all 21, a non-author approved the head commit that was merged, and the
`build` check on that head had passed before the merge (`gh pr view N --json statusCheckRollup`; for #31, runs
47544536014 and 47544544243 on `43306a7`). #31 was approved before the Sun 12:00 merge deadline but merged after
it (SCM-09). Open at the M3 final collection: #36 (Hassan Khalid, into `main`, not merged; changes requested on
3 Dec), #42 (`docs/javadoc-after-merges` -> `develop`, mIBRAHIM707, Javadoc only, no review yet), #43
(`docs/m3-lead-risk-sqap` -> `docs/m3-records`, tughral1, one comment review by mIBRAHIM707 on 6 Dec), and #6
(Hassan Khalid, into `main`; SCM-02).

**M3 final, 7 Dec** (7 Dec 2026, about 16:20 PKT). Five more PRs merged into `develop`: #45 (the documents of
6 Dec, 20:40 PKT), #42 (Javadoc only, 20:41 PKT), #47 and #48 (the DEF-049 and DEF-048 fixes, 22:08 PKT), and
#51 (documents, 7 Dec, 15:48 PKT). That makes 26 M3 merges into `develop` (#16, #19 to #33, #35, #37,
#38, #39, #41, #42, #45, #47, #48, #51), and none into `main` yet (#46, 3.5). 20 were merged by the reviewer: the
15 above, #42, #45, #47 and #48 by Tughral Hussain, and #51 by Muhammad Ibrahim. The 6 author-merges of SCM-08
are unchanged: no PR has been merged by its author since 6 Dec 16:15 PKT. In all 26, a non-author approved the
head commit that was merged, the PR was merged with a merge commit (two parents, no squash), and the `build`
check on that head had passed before the merge; for the five new ones, runs 47668052763 (#45), 47643173397 (#42),
47673758686 and 47673812585 (#47), 47674119382 and 47674158173 (#48), and 47680583958 (#51). #47 and #48 are
fixes for logged defects, each a red-green pair reviewed by another member, merged after the M3 plan change of
Sun 6 Dec 21:30 PKT that allows them (3.5). #42 changes only Javadoc; it was opened on 5 Dec at 22:22 PKT, after
the code freeze. #51 is the first merge under the required `build` check (section 2; SCM-06). PR #43 merged into
`docs/m3-records`, not `develop`: CI does not run on pull requests into that branch, so its `build` evidence is
that of #45, which carried it. Closed unmerged since 6 Dec: #44. Open at the 7 Dec collection: #6, #36 (draft),
#46 (draft, the baseline PR), #49 and #50 (table above). SCM-09 is unchanged.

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

**M3 final collection** (`gh run list --workflow build.yml --limit 400`, 6 Dec 2026, about 16:50 PKT; same split):

| Window | Runs | Passed | Failed |
|---|---|---|---|
| 4 Oct to `m2-baseline` (M1, M2) | 100 | 97 | 3 (the first table) |
| After `m2-baseline` (M3) | 136 (77 push, 56 pull request, 3 by hand) | 129 | 7 (the six above and the one below) |
| **Total** | **236** | **226** | **10** |

| Failed run (M3 final) | Branch | Cause | Resolution |
|---|---|---|---|
| 47531821467 | `develop` at `c300447` (PR #24 merge, 5 Dec) | Job `build` passed; job `qr-evidence` failed on QR-01 (median 28.9 s, slowest 35.6 s) | DEF-051; fixed by PR #39, merged next, whose `develop` run 47544103819 passed |

Of the 25 runs after the 5 Dec collection, 24 passed; the failure is the run above. `develop` since the
baseline: 22 runs, all with a passing `build` job. The `qr-evidence` job has run 11 times on `develop`: 4 failed
(`90d9a6a`, `c366a67` twice, `c300447`), all before PR #39, and 7 passed (`10432af`, and every merge from PR #39
on). After PR #39 the QR-01 median was 5.2, 6.5, 6.7, 7.1 and 5.5 s on 5 Dec (runs 47544103819 at `e97970e`,
47544157549 at `8196d01`, 47544200270 at `ecf5a6a`, 47544243704 at `33c158a`, 47544296420 at `21b7901`).
The final `develop` run at that collection was 47642799919 on `30dadcd` (push, 6 Dec, 16:15 PKT); both jobs passed. QR-01 runs
11186, 11119, 11020, 11056 and 11448 ms: median 11.1 s, slowest 11.4 s, no failed task, 4 processors (limit:
median within 20 s, none over 25 s). QR-06: 50 of 50 runs passed. The `build` job reported 128 PMD rule
violations (main). The final median is slower than the 5 Dec runs on the shared runner, but within the limit.
`main` still has one M3-window run (45050930070, the `m2-baseline` merge). The `m3-baseline` merge adds one `main` push run after this collection (`gh run list --branch main`).

**M3 final collection, 7 Dec** (`gh run list --workflow build.yml --limit 400`, 7 Dec 2026, about 16:20 PKT; same split):

| Window | Runs | Passed | Failed |
|---|---|---|---|
| 4 Oct to `m2-baseline` (M1, M2) | 100 | 97 | 3 (the first table) |
| After `m2-baseline` (M3) | 161 (87 push, 71 pull request, 3 by hand) | 152 | 9 (the seven above and the two below) |
| **Total** | **261** | **249** | **12** |

| Failed run (M3 final, 7 Dec) | Branch | Cause | Resolution |
|---|---|---|---|
| 47677713608 | `fix/def-053-advance-credit` (PR #49) | Pull-request run at `54109dd`: the scratch test that commit added to `StatementRendererTest` does not compile (`compileTestJava`) | `5f405d8` removed the test; the next run, 47678074426, passed. PR #49 is not merged |
| 47679384108 | `feature/products-advance-credit` (PR #50) | Push run at `1b6885b`: Maven Central answered HTTP 429, so Gradle could not resolve `sqlite-jdbc` and `commons-csv` | Not a code fault; the pull-request run on the same commit, 47679621267, passed. PR #50 is not merged |

Of the 25 runs after the 6 Dec collection, 23 passed; the two failures above are on PRs that are not merged.
`develop` since the baseline: 32 runs (26 push, 1 by hand, and 5 pull-request runs of PR #46, whose head is
`develop`), all with a passing `build` job. The `qr-evidence` job has run 16 times on `develop`: 4 failed, all
before PR #39 (above), and 12 passed. The five new `develop` push runs, one per merge, passed both jobs:
47668405114 at `80071b0` (#45), 47668443150 at `1e2abf1` (#42), 47677272388 at `a50a9f8` (#47), 47677278798 at
`4cbd7ef` (#48, the final code; QR-01 median 10.2 s, slowest 10.7 s; QR-06 50 of 50), and 47803731177 at
`aaf5463` (#51). The final `develop` run is 47803731177 on `aaf5463` (push, 7 Dec, 15:48 PKT; the code of
`4cbd7ef`); both jobs passed. QR-01 runs 11246, 11231, 11130, 10852 and 10980 ms: median 11.1 s, slowest 11.2 s,
no failed task, 4 processors (limit: median within 20 s, none over 25 s). QR-06: 50 of 50 runs passed. The
`build` job reported 128 PMD rule violations (main). `main` still has one M3-window run (45050930070); the
`m3-baseline` merge adds one `main` push run after this collection.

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
| #24 (importing, Muhammad Ibrahim; M3 final) | 2 | 1 `feat(green)`, 1 `fix(green)` | FR-31 audit line, then the review pair (an import refused part-way) |
| #29 (ledger, Tughral Hussain; M3 final) | 1 | 1 `feat(green)` (DEF-022) | 1 `test:` commit (DEF-022 through `CompositionRoot`, QR-03 faults), 3 `docs:` |
| #31 (delinquency, Muhammad Ibrahim; M3 final) | 1 | 1 `feat(green)` | I-07 write-off; 1 `test:` commit (an on-time payer is not written off) |
| #35 (origination, Muhammad Ibrahim; M3 final) | 2 | 1 `feat(green)`, 1 `fix(green)` | New-loan page, then the pair answering the changes request (DEF-050) |
| #38 (origination, Muhammad Ibrahim; M3 final) | 3 | 2 `feat(green)`, 1 `fix(green)` | DEF-040, DEF-042, DEF-043; 1 `docs:` |
| #39 (persistence, Muhammad Ibrahim; M3 final) | 1 | 1 `feat(green)` | DEF-051, schema version 6 index |
| #41 (products, Hassan Khalid; M3 final) | 4 | 1 `feat(green)`, 3 `fix(green)` | His commits from PR #36: C-3 (DEF-025), then DEF-027, DEF-026, DEF-024 |
| #47 (delinquency, Muhammad Ibrahim; M3 final, 7 Dec) | 1 | 1 `fix(green)` (DEF-049) | Red `c8b0e5d`, green `526fbb1` |
| #48 (origination, Muhammad Ibrahim; M3 final, 7 Dec) | 1 | 1 `fix(green)` (DEF-048) | Red `03bea35`, green `70b47c1` |
| #42, #45, #51 (M3 final, 7 Dec) | 0 | 0 | `docs:` commits only, and in #45 3 `fix:` commits to the record scripts in `qa/tools` |
| **Total** (M3 final, 7 Dec) | **27** | **27** | 4 `refactor:` commits (#19, #22, #25, #30). At the 5 Dec collection: 11 red, 11 green; at the 6 Dec collection (`30dadcd`): 25 red, 25 green |

In every merged M3 PR each red commit precedes its green commit, no red commit changes `src/main`, and no green
commit changes `src/test` (checked per commit with `git diff-tree`; the CI step of CAPA-008 makes the same green
check on every pull request). The open PRs follow the same pattern; PR #36 holds 7 red and 6 green commits by
Hassan Khalid (4 Dec, 20:01 to 22:24), and its newest commit is red.

M3 final: the same holds for the seven PRs merged after the 5 Dec collection (14 red and 14 green commits, each
checked with `git diff-tree`). Over `m2-baseline..30dadcd`, merge commits left out, there are 25 `test(red)`, 25
green (`feat(green)` or `fix(green)`) and 4 `refactor:` commits, the same as the table total. 8 of PR #36's 13
commits (4 red, 4 green) reached `develop` through PR #41; the other 5 (3 red, 2 green) are only on PR #36, whose
newest commit is still red.

M3 final, 7 Dec: the same holds for #47 and #48 (2 red and 2 green commits). The check re-run over the whole
range `m2-baseline..origin/develop` (`aaf5463`) with `git diff-tree` finds no green commit that changes
`src/test` and no red commit that changes `src/main`. The range has 27 `test(red)`, 27 green and 4 `refactor:`
commits, the same as the table total; `m2-baseline..4cbd7ef` gives the same counts, as #51 holds only documents.
PR #36 now holds 16 commits by Hassan Khalid (8 red, 8 green), and its newest commit, `fc1069e`, is green. 8 of
them (4 red, 4 green) reached `develop` through PR #41; the other 8 (4 red, 4 green: the portfolio report and
exporter, the report pages, the DEF-028 fix and the DEF-052 and DEF-054 fixes) are only on PR #36. The unmerged
DEF-053 pairs on PR #49 (`79f614a`, `3f5d6c4`) and PR #50 (`d23c716`, `1b6885b`) follow the same pattern.

Each red commit precedes its green commit and names the same item. Re-count with:

```powershell
git log --format=%s 10688c2..47c713e^2
git log --format=%s 47c713e..ac14ba9^2
git log --format=%s 0beed0f..318bad6^2
git log --format=%s 318bad6..4309bf1^2
# M3: one line per merged PR, merge commit M (for example 118fa91 for #19)
git log --no-merges --reverse --format="%h %s" M^1..M^2
git diff-tree --no-commit-id --name-only -r <green-hash>     # no path under src/test
# M3 final: the whole range
git log --no-merges --format=%s m2-baseline..30dadcd | Select-String '^test\(red\)'
# M3 final, 7 Dec: the final code
git log --no-merges --format=%s m2-baseline..4cbd7ef | Select-String '^test\(red\)'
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
needed again.

M3 final (6 Dec 2026, same commands, `develop` at `30dadcd`):

| Author | On all published branches | Merged into `develop` |
|---|---|---|
| mIBRAHIM707 | 85 | 46 |
| tughral1 | 35 | 34 |
| Hassan242-kk | 13 | 8 |

Hassan Khalid's 8 merged commits came through PR #41, opened by the team lead from his PR #36. They are his own
commits, unchanged (`557ab39` to `389410f`, authored under his account); his other 5 are only on PR #36.

M3 final, 7 Dec (7 Dec 2026, about 16:20 PKT, same commands, `develop` at `aaf5463`):

| Author | On all published branches | Merged into `develop` |
|---|---|---|
| mIBRAHIM707 | 101 | 97 |
| tughral1 | 40 | 37 |
| Hassan242-kk / Hassan Khalid | 24 (22 + 2) | 8 |

The merged count for mIBRAHIM707 rose from 46 to 97 mainly through PR #45, which brought 46 of his commits into
`develop` (43 `docs:`, 3 `fix:` to the record scripts); #42 added 1 and #47 and #48 added 4. Leaving out `docs:`
commits, the merged counts are 45, 19 and 8. Hassan Khalid's 24 published commits: 16 on PR #36 (8 of them
merged through #41), 4 on PR #49, 2 on PR #50 (authored under the name "Hassan Khalid"), and 2 copies of his PR #49
commits `54109dd` and `5f405d8`, carried with him as author into `docs/m3-monday` for the final documents PR
(`11db663`, `9c6b7b1`). Those two reach `develop` only when that PR merges, after this collection.

### 3.5 Baselines

| Tag | Commit | Status |
|---|---|---|
| `m1-baseline` | `10688c2` (merge of PR #4 into `main`, 10 Oct 2026) | Done |
| `m2-baseline` | `e8a80c2` (merge of PR #15 into `main`, 22 Nov 2026 22:42 PKT) | Done |
| `m3-baseline` | the merge commit of PR #46 (`develop` -> `main`), which carries the M3 documents (`git rev-list -n 1 m3-baseline`) | Done on 7 Dec 2026 as the final submission step, before the Mon 7 Dec 23:59 PKT deadline; a tag cannot name its own commit in its own files |

GitHub holds exactly the two baseline tags so far (`git ls-remote --tags origin`); still two at the M3 final collection (6 Dec, about 16:50 PKT) and at the 7 Dec collection (about 16:20 PKT).

M3 schedule change (Sat 5 Dec, 19:30 PKT, team lead's decision, recorded in `docs/planning/m3-plan.md`): no PR
was reviewed on Sat 5 Dec, so the merge deadline moved from Sat 23:59 to Sun 6 Dec 12:00. The Sat 18:00 code
freeze stands: only work on an open PR by then may merge.

M3 plan change (Sun 6 Dec, 21:30 PKT, team lead's decision, recorded in `docs/planning/m3-plan.md`): the
submission is Mon 7 Dec 2026, 23:59 PKT, not Sun 6 Dec. After that only PR #36, with fixes for its review
defects, and fixes for defects already in `qa/defect-log.md` may merge, each a red-green pair reviewed by another
member; no new features. The measurements, documents and PDFs are then redone, and `develop` goes into `main` as
`m3-baseline` on 7 Dec. PRs #47 and #48 (DEF-049, DEF-048) merged under this change; PR #36 did not (3.1).

### 3.6 A controlled exception: one force push to `develop`

On 21 Nov 2026 the team lead approved one rewrite of `develop`'s published history to remove
tool-generated trailer lines from commit messages since the M1 baseline:

1. The 54 commits after `m1-baseline` were rewritten locally, messages only; each was checked to keep its original tree, so file content and commit order are unchanged.
2. Muhammad Ibrahim switched the ruleset off, force-pushed `develop` once (`--force-with-lease`, expected old head `5916371` -> `47c713e`) and switched it back on at 22:27 PKT. `main` was not touched.
3. Merged branches holding the old commits (`feature/ledger-entry`, `docs/claude-handoff`, `docs/repo-url`) were deleted by hand, so no branch still carries the pre-rewrite history.
4. Commit `7784a6a` updated the 141 hashes quoted in the documents and QA records.

GitHub's PR #7 and PR #8 pages still list the original hashes. There has been no other force push to
`develop` or `main`: the ruleset's only change since 21 Nov 22:27 PKT is the required status check added on
6 Dec at 22:08:47 PKT, with the ruleset active and `non_fast_forward` on before and after (ruleset history).

## 4. Nonconformances and CAPA

In `qa/defect-log.md`: SCM-01 = DEF-006 (CAPA-001), SCM-02 = DEF-007, SCM-03 = DEF-008 (with DEF-031, CAPA-012). SCM-04 and SCM-05 are controlled changes with no defect number. SCM-06 is audit finding AUD-02 in `qa/final-audit.md`; SCM-07, SCM-08 and SCM-09 have no defect number.

| ID | Finding | Root cause | Corrective action | Preventive action | Status |
|---|---|---|---|---|---|
| SCM-01 | PRs #1, #3, #4, #5, #7 were self-merged with no review; #2 had no recorded approval | Ruleset bypass list let admins merge; the review rule was documented but not enforced | Ruleset re-applied 4 Nov 2026 with an empty bypass list, targeting `main` and `develop` | Every member reviews at least one PR per milestone; this table is re-collected at each milestone | Verified at M2: PR #8 and PR #9 each waited for a non-author approval and were merged by the reviewer. M3: all 14 merges approved by a non-author, and every member reviewed (3.1). M3 final: all 21 merges approved by a non-author; 6 were merged by their author (SCM-08). M3 final, 7 Dec: all 26 merges approved by a non-author; 20 merged by the reviewer, the same 6 by their author |
| SCM-02 | PR #6 targets `main` instead of `develop` and fails CI; PRs #11 to #13 were also opened against `main` on 22 Nov | The member's branches are created from the GitHub default branch (`main`) | PRs #11 to #13 retargeted to `develop` before review; PR #6 to be closed as superseded by #11 (owner: Hassan Khalid) | Branch naming and target checked in review; add the base branch to the PR template checklist (M3) | Open. PR #6 is still open; the same member's PR #36 was opened against `main` on 3 Dec; the template checklist item was not added (`.github/pull_request_template.md` unchanged since `6faca30`, 4 Oct). M3 final (6 Dec): unchanged; PR #6 and PR #36 are still open against `main`. M3 final, 7 Dec: PR #6 and PR #36 (now a draft, not merged for M3) still target `main`; the same member opened PR #49 against `main` on 6 Dec, carrying all of `develop`'s history, and the reviewer asked for it to be closed as a duplicate of PR #50, which targets `develop`. The template is still unchanged |
| SCM-05 | PRs #11 to #13: all 20 commits were authored by the generating tool, with tool trailer lines, so the member had no author credit | The member committed through a tool that wrote itself as author | Before review, Muhammad Ibrahim re-authored the commits to Hassan Khalid on the feature branches (author and message only; every tree verified identical), force-pushed those branches with a lease, and then reviewed and merged. The reviewer therefore also made the last push; the push changed metadata only | Members commit under their own identity; add a commit-author and trailer check to the PR template checklist (M3) | Corrective action closed. Preventive: every M3 commit is under its member's own account (3.4), but the template check was not added |
| SCM-03 | `coverageGate` (branch coverage >= 60%) exists in `build.gradle` but CI does not run it | Gate deferred because 60% is only required at M3 | Add `coverageGate` to CI before M3 | V&V plan lists it as an M3 exit criterion | Closed. The gate also never ran locally (DEF-031). Fixed in `543de02` (PR #21): CI run 46995596607 on the branch and run 47340531617 on `develop` execute `:jacocoTestCoverageVerification` and `:coverageGate`; shown failing at a 0.99 threshold first (CAPA-012) |
| SCM-04 | The ruleset was switched off once to force-push `develop` (section 3.6) | Commit messages carried trailer lines from an automated runner, which the team chose to remove before the baseline | Message-only rewrite with trees verified identical; ruleset switched back on at once; quoted hashes updated (`7784a6a`) | The runner scripts and their configuration were removed from the repository (`7784a6a`); no further rewrite is planned, and `main` was never rewritten | Closed; no rewrite since (3.6) |
| SCM-06 | CI is documented as a merge gate (section 1), but the ruleset has no required status check, so a red build would not block a merge | The ruleset was configured for review and history rules only; the CI rule was left to the reviewer's practice | Add the `build` check as a required status check on `main` and `develop` (needs a repository administrator). Not done: the repository settings are unchanged on 5 Dec. M3 final (6 Dec): not added; the ruleset is unchanged (rules `deletion`, `non_fast_forward`, `pull_request`; last changed 21 Nov 2026 22:27 PKT). M3 final, 7 Dec: done. Tughral Hussain added a `required_status_checks` rule (context `build`, GitHub Actions; strict policy off) to ruleset 24454518 on 6 Dec 2026 at 22:08:47 PKT; it covers `main` and `develop` (section 2) | Until then the reviewer approves only a head whose `build` check passed; that held for all 14 M3 merges (3.1), for all 21 at the M3 final collection, and for all 26 on 7 Dec. #47 (22:08:19 PKT) and #48 (22:08:24 PKT) merged seconds before the rule was saved, so #51 (7 Dec) is the first merge made under it; all three had a passing `build` check. The `qr-evidence` job runs after a merge, so a required check could not cover it in any case | Closed (7 Dec; `gh api repos/MicroLend-SE423/microlend/rulesets/24454518`). Owner: Tughral Hussain, as AUD-02 |
| SCM-07 | PR #27 changed the D-03 and T-05 notes in `docs/planning/team-decisions.md` and was merged at 13:35 UTC on 3 Dec, eight minutes after its author asked Hassan Khalid on the PR to confirm that the T-05 note matched his plan (13:27 UTC); the question has no answer on the PR | The question was a PR comment, not a review thread, so the "all review threads resolved" rule did not hold the merge, and the approval (13:34 UTC) did not wait for an answer | Hassan Khalid to confirm T-05 on PR #27, or to reopen it by a dated history line in `team-decisions.md` (owner of the settlement plan). M3 final (6 Dec): no answer from Hassan Khalid on PR #27 (no comment or review by him), and no history line reopens T-05, so T-05 stands as merged. M3 final, 7 Dec (`gh pr view 27 --comments`): still no answer; the only comment on PR #27 is the author's question of 3 Dec, Hassan242-kk has no comment or review on it, and `team-decisions.md` is unchanged since `30dadcd`, so T-05 still stands as merged | A PR that asks another member to confirm something is not merged until that member answers or the author withdraws the question in the PR | Open |
| SCM-08 | Six M3 PRs (#24, #31, #35, #38, #39, #41) were merged by their author, mIBRAHIM707, after a non-author approval by Tughral Hussain, against README rule 2 ("the reviewer merges it"), as PR #15 at M2 (3.1) | The team lead merged the approved PRs of 5 Dec himself to control their order before the merge deadline: #24 first (19:40 PKT), because #29 conflicted with it in `CompositionRoot` and had to merge `develop` in after it (`2c5cbf6`); then, from 21:48 PKT, #39 first, so that QR-01 passed on `develop` (run 47544103819), then #29, #41, #38 and #35. #31's approver approved it on the morning of 6 Dec without merging it | Recorded here. Every one of the six merges still had a non-author approval of the merged head and a passing `build` check on it (3.1) | The approver merges, or the PR states why the author merges (for the next project) | Open (recorded) |
| SCM-09 | PR #31 was approved at 08:09 PKT on 6 Dec, before the Sun 12:00 merge deadline (`docs/planning/m3-plan.md`), but merged at 16:15 PKT, after it. The same applies to PR #42 (Javadoc only, two comments): opened on 5 Dec at 22:22 PKT, after the Sat 18:00 freeze, and merged by its reviewer on 6 Dec at 20:41 PKT, after the Sun 12:00 deadline and before the plan change of 21:30 PKT that allowed Monday merges | The approval came while the team lead was offline, and the approver did not merge it | Recorded. The merged code is the approved head `43306a7`; its `build` check passed on 5 Dec (push run 47544536014, pull-request run 47544544243), and the `develop` run on the merge, 47642799919 at `30dadcd`, passed both jobs (3.2) | As SCM-08 | Open (recorded) |

## 5. Reproducing this evidence

```powershell
gh api repos/MicroLend-SE423/microlend/rulesets
gh api repos/MicroLend-SE423/microlend/rulesets/24454518
gh api repos/MicroLend-SE423/microlend/rulesets/24454518/history        # one version per change, with its time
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
