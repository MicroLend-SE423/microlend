# MicroLend - Static Analysis Report (M2, updated for M3)

**Deliverable:** SE431 M2, "Static analysis report"; at M3 the source of the SE423 refactoring evidence (M3 SE423 document, section 3) and of the final audit's static-analysis review (`qa/final-audit.md` section 3.2) · **Document lead:** Muhammad Ibrahim (M2 Team Lead; M3 document lead, D-06)
**Code analysed:** main source set.
- First run: `c80b9c9` on `feature/ledger-entry` (14 Nov 2026, part-way through the ledger queue).
- Ledger run: `e0f9ecb` (whole ledger queue L-01 to L-19): `common`, `ledger`, `persistence`, `web`.
- After fixes: `701c161`; a re-run after PR #8 merged into `develop` (21 Nov) gives the same 62 findings.
- M2 integrated runs on `feature/delinquency-origination-import`, 21 Nov 2026:
  - `7784a6a` adds `origination`, `delinquency`, `ledger.importing`, `common.LockRegistry`, `ledger.LockingPoster`, `persistence.SqliteDailyResultStore`, schema version 2 in `SchemaMigrator`, and end-of-day changes to `CompositionRoot`, `MicroLendApplication` and `TellerWebServer`.
  - `4067d2f`, the code head triaged in section 3.1, adds the independent code-review fixes (`delinquency.DailySnapshot`, `ledger.importing.StatementText`; changes to `PenaltyAccruer`, `EndOfDayEngine`, `SqliteDailyResultStore`, both adapters and `TellerWebServer`) and the durable reference store `persistence.SqlitePaymentReferences` (table in `SchemaMigrator`, wiring in `CompositionRoot`).
- M2 integrated build of 22 Nov 2026: `develop` with Hassan Khalid's PRs #11 to #13 merged (heads `297df8f`, `57ccdc6`, `6cb488a`). It adds `products`, `reporting`, the SQLite schedule and product storage, `ScheduleInstalmentsDueSource` and `CompositionRoot.production`; triaged in section 3.2. `develop` at the M2 baseline is `4f8c364`; a local re-run there on 5 Dec 2026 gives the same 122 findings.
- M3: from PR #21 (`224d913`, merged 3 Dec) PMD runs in CI on every push and pull request, so each merge into `develop` has a PMD count in its CI log (section 2). The current code is `develop` at `c366a67` (5 Dec 2026, PRs #16 to #37 merged: #16, #19 to #23, #25 to #28, #30, #32, #33, #37), triaged in sections 3.3 and 3.4. The finding-by-finding comparison with `4f8c364` used both PMD XML reports. <!-- TODO(M3 final): re-run on the frozen build (PRs merged after the freeze, among them #36 with products and reporting, #29, #35, #38, #39) and triage any new findings from SA-40 -->

Finding IDs are stable between runs; the 21 Nov runs add SA-15 onward, the 22 Nov run SA-29 onward and the M3 run SA-35 onward.

## 1. Tools and configuration

| Tool | Version | How it runs | Rules | Gate |
|---|---|---|---|---|
| Checkstyle | 10.18.2 | Gradle plugin, every CI run (`.\gradlew.bat checkstyleMain checkstyleTest`) | `config/checkstyle.xml`: project coding standard, including **C-01** (IllegalType `double`/`float`, IllegalToken `NUM_DOUBLE`/`NUM_FLOAT`), Javadoc on public API, final newline | `maxWarnings = 0`, `ignoreFailures = false`: any finding fails the build |
| PMD | 7.7.0 | Gradle `pmd` plugin applied from an init script, so `build.gradle` is unchanged (command below). From PR #21 (3 Dec) also a CI step, "PMD report", on every push and pull request, with the report kept as a CI artifact (CAPA-002) | Java categories: best practices, error prone, design, multithreading, security, performance | Report only at M2 and M3 (`ignoreFailures = true`): findings are triaged here, not gated |

```powershell
.\gradlew.bat --init-script config/pmd-init.gradle pmdMain checkstyleMain checkstyleTest
# reports: build/reports/pmd/main.xml|html, build/reports/checkstyle/main.xml|test.xml
```

`config/pmd-init.gradle` sets `toolVersion = '7.7.0'`, the six categories and `ignoreFailures = true`. PMD was added for M2 because Checkstyle, the existing gate, checks only form; PMD finds error-prone and design problems.

## 2. Results

| Run | Commit | Checkstyle | PMD findings |
|---|---|---|---|
| First | `c80b9c9` | 0 | 53 |
| Ledger code | `e0f9ecb` | 0 | 66 |
| After fixes | `701c161` | 0 | 62 |
| M2 integrated build | `7784a6a` | 0 | 98 |
| M2 integrated build after the review fixes | `4067d2f` | 0 | 100 |
| M2 integrated build with `products` and `reporting` (22 Nov) | `develop` + PRs #11 to #13 | 0 | **122** |
| M2 baseline, re-run locally 5 Dec | `4f8c364` | - | 122 |

M3, `develop` after each merge (PMD count from the CI log of the push run named; Checkstyle passed in each run with `maxWarnings = 0`). PRs #16 and #22 merged before PMD was in CI; PR #22's own figure, 117, is in the M3 SE423 document, section 3.2.

| `develop` after | Commit | CI run | PMD findings | Change and cause |
|---|---|---|---|---|
| PRs #16, #22, #21 | `69c7671` | 47067556687 | 117 | -5: SA-16 literal dispatch refactored (PR #22) |
| PR #20 | `8a0a37d` | 47067577018 | 117 | none |
| PR #19 | `118fa91` | 47067652375 | 119 | +3 new (SA-36, SA-37); -1: the `SchemaMigrator.apply` literal of SA-16 replaced by the version table |
| PR #26 | `17985e8` | 47082787724 | 128 | +9: schema version 4 copies the `ledger_entry` DDL (SA-35) |
| PR #30 | `52a35ed` | 47113714495 | 127 | -2: SA-05 guard runs extracted; +1: `LoanAccount` now has too many methods (SA-38) |
| PR #25 | `da51172` | 47113980440 | 116 | -12 in `TellerWebServer` (SA-06, SA-07, SA-18, SA-19, SA-26); +1 in `RouteTable` (SA-39) |
| PR #27 | `8454eb3` | 47117230923 | 120 | +4: schema version 5 copies the DDL again (SA-35) |
| PRs #33, #37, #23, #32, #28 | `c366a67` | 47340531617 | **120** | none; the same 120 in a local run on 5 Dec, triaged below |

Disposition of the 66 ledger-code findings:

| Disposition | Findings |
|---|---|
| Fixed | 4 |
| Accepted | 2 |
| Deferred | 12 |
| False positive | 48 |

**21 Nov runs.** The rise from 62 to 100 is 39 new findings less 1 old SA-07 literal in `TellerWebServer.endOfDay` that is no longer reported (see SA-07). 37 of the 39 appeared at `7784a6a`; the other 2 are the `CLAIM` and `RELEASE` constants of `SqlitePaymentReferences` at `4067d2f` (SA-17). The review fixes added or removed nothing else; only line numbers moved. Triage of the 39 (SA-15 to SA-28):

| Disposition (new findings, 21 Nov) | Findings |
|---|---|
| Fixed | 0 (code is not changed by this report) |
| Accepted | 8 |
| Deferred | 9 |
| False positive | 22 |
| **Total new** | **39** |

Open at `4067d2f`: 61 carried over from the ledger triage plus the 39 new:

| Disposition (open at `4067d2f`) | Findings |
|---|---|
| Accepted | 2 + 8 = 10 |
| Deferred | 11 + 9 = 20 |
| False positive | 48 + 22 = 70 |
| **Total** | **100** |

**22 Nov run.** The rise from 100 to 122 is 22 new findings, all in Hassan Khalid's code: 21 in `products` and `reporting`, 1 in `persistence.SqliteScheduleRepository`. The 100 already triaged are all still reported. None is fixed, because this report does not change code. Triage of the 22 (SA-29 to SA-34) and the current totals:

| Disposition | New, 22 Nov | Open in the 22 Nov build (current) |
|---|---|---|
| Accepted | 0 | 10 + 0 = 10 |
| Deferred | 8 | 20 + 8 = 28 |
| False positive | 14 | 70 + 14 = 84 |
| **Total** | **22** | **122** |

**M3 run (`c366a67`, 5 Dec).** The fall from 122 to 120 is 20 findings no longer reported less 18 new ones. Of the
20, 16 were fixed by the M3 refactorings (section 3.4): SA-05 (2, PR #30), SA-16 (6, PRs #22 and #19), SA-18 (3,
PR #25) and the `TellerWebServer` parts of SA-06 (1) and SA-07 (4, PR #25). The other 4 left with code that PR #25
moved out of `TellerWebServer`: SA-19 (1, false positive) and SA-26 (3, accepted). The 18 new findings (SA-35 to
SA-39, section 3.3) come from schema versions 4 and 5, loan creation, the write-off and guard refactoring in
`LoanAccount`, and the route table. None is a defect.

| Disposition | Open at 22 Nov | No longer reported | New, M3 | Open at `c366a67` (current) |
|---|---|---|---|---|
| Accepted | 10 | 3 (SA-26) | 15 | 22 |
| Deferred | 28 | 16 (fixed) | 0 | 12 |
| False positive | 84 | 1 (SA-19) | 3 | 86 |
| **Total** | **122** | **20** | **18** | **120** |

The 12 still deferred: SA-06 on `LedgerEntry` and `RepaymentCommand` (2), SA-07 on `InstalmentDue` and
`SqliteLoanRepository.save` (2), SA-29 (1, DEF-029), and SA-30 to SA-32 in `products` (7, DEF-030). The last
eight are Hassan Khalid's; his PR #36 changes `SqliteScheduleRepository` and `LoanProduct` but is not merged.
<!-- TODO(M3 final): status of SA-29 to SA-32 after PR #36, and of SA-06/SA-07 (DEF-004, DEF-005) -->

Checkstyle reports zero because it is a gate: `./gradlew build` on `4067d2f` passed `checkstyleMain` and `checkstyleTest` with `maxWarnings = 0`, as did every `feature/ledger-entry` commit in CI (`qa/scm-evidence.md` section 3.2) and the CI runs on the PR #11 to #13 heads, so C-01 holds: no `double` or `float`, new modules included.

PMD reports no `CyclomaticComplexity` finding in the 21 Nov code; its three (SA-04, SA-05) are ledger methods. The 22 Nov code adds two, both in `products.LoanProduct` (SA-31). The most complex method by JaCoCo is still the compact constructor of `origination.Applicant` (12: five validation guards and one conditional expression, 11 simple conditions), below the QR-04 limit of 15; next are `RepaymentAllocator.allocate` (10) and the `LoanProduct` constructor (9).

**M3 (`c366a67`).** `./gradlew build` passed locally with Checkstyle at 0, and so did the `build` job of every
`develop` CI run since the M2 baseline, so C-01 holds for the M3 code. PMD's three `CyclomaticComplexity` findings
are SA-04 and SA-31; SA-05's two went with PR #30. By JaCoCo, 452 methods have a total complexity of 823, a mean of
1.82 (QR-04: at most 5). The highest is still the `Applicant` compact constructor (12); then the `OpenedLoan`
constructor (PR #19), `RepaymentAllocator.allocate` and `LedgerEntry.equals` (10 each). No method is above 15.
<!-- TODO(M3 final): the same figures on the frozen build -->

```powershell
# M3 measurement (JDK 21), run in a clean checkout of develop at c366a67
.\gradlew.bat --init-script config/pmd-init.gradle clean build coverageGate pmdMain
# reports: build/reports/pmd/main.xml; build/reports/jacoco/test/jacocoTestReport.xml (COMPLEXITY counter per method)
```

## 3. Triage

Disposition key: **Fixed**, a real defect or weakness corrected through a CAPA in `qa/defect-log.md`; **Accepted**, real but kept on purpose; **Deferred**, real and tracked to a later change; **False positive**, the rule does not apply to this design. Every row records its reason so the decision can be checked.

| ID | PMD rule | Count | Location | Disposition | Reasoning / action |
|---|---|---|---|---|---|
| SA-01 | InefficientEmptyStringCheck | 3 | `LedgerEntry.reversalOf`, `RepaymentCommand.requireText`, `AuditLoggingPoster` (operator name) | **Fixed** in `e3f585d` | `value.trim().isEmpty()` made a trimmed copy only to test for blank text. It now uses `String.isBlank()` (Java 11+). Behaviour is the same, and the existing tests pass. DEF-001, CAPA-002 |
| SA-02 | CheckResultSet | 1 | `SchemaMigrator.currentVersion` | **Fixed** in `701c161` | `rows.next()` was ignored. `PRAGMA user_version` always returns one row in SQLite, but if none came back, the code would have read an empty cursor and failed with a raw `SQLException`. It now raises an explicit error that `migrate()` wraps in `PersistenceException`. DEF-002, CAPA-002 |
| SA-03 | SystemPrintln | 1 (was 9) | `MicroLendApplication.main` | **Accepted** | L-17/L-18 replaced the M1 console stub, which removed 8 of the 9 findings (DEF-003). The one remaining line prints the local address of the teller page once at start-up. That message is meant for the operator at the console, so it is not diagnostic logging |
| SA-04 | CyclomaticComplexity | 1 | `RepaymentAllocator.allocate` (PMD 13; McCabe 10) | **Accepted** | Kept as one method on purpose: it is the Fagan inspection target, and the queue requires it to read top to bottom. PMD counts the 3 `throw` statements as extra decisions. Its graph complexity of 10 is at, not above, McCabe's commonly used limit of 10, and all 18 branches are covered (`qa/test-design/white-box.md`). Re-assessed after inspection INS-01 |
| SA-05 | CyclomaticComplexity | 2 | `LoanAccount.restore` (13; McCabe 8), `LedgerEntry.requireValid` (11; McCabe 6) | **Deferred** to M3 refactoring | These are sequential guard clauses, each with its own message. They are a candidate for the M3 "refactoring and code smells" evidence: extract a validation helper and measure before and after. DEF-004 |
| SA-06 | TooManyMethods | 3 | `LedgerEntry`, `RepaymentCommand`, `TellerWebServer` | **Deferred** to M3 | The first two are immutable value types whose methods are mostly accessors. `TellerWebServer` does routing, form parsing and HTML rendering in one class, which is a real cohesion smell: split it at M3. DEF-004 |
| SA-07 | AvoidLiteralsInIfCondition | 7 (6 from 21 Nov) | `InstalmentDue` (`sequence < 1`), `TellerWebServer` (5: paths and HTTP methods in `route`, `endOfDay`; 4 from 21 Nov, all in `route`), `SqliteLoanRepository.save` (`executeUpdate() != 1`) | **Deferred** to M3 | Name the routes and HTTP methods as constants when `TellerWebServer` is split (SA-06), and name `FIRST_SEQUENCE` if INS-01 agrees. "Exactly one row updated" is self-explanatory, but it is changed with the rest for consistency. DEF-005. On 21 Nov the `endOfDay` literal was no longer reported, because that handler was rewritten to run the engine |
| SA-08 | AvoidFieldNameMatchingMethodName | 34 | Value and exception types in `ledger` and `common` | **False positive** | Record-style accessors (`amount()` returning field `amount`) are the project's deliberate convention for immutable types, the same convention Java records use |
| SA-09 | SimplifyBooleanReturns | 2 | `LoanId.equals`, `Money.equals` | **False positive** | This is the conventional `equals` shape (identity check, type check, then compare). The rewrite PMD suggests is harder to read and changes no behaviour |
| SA-10 | AvoidDuplicateLiterals | 2 | `SchemaMigrator` DDL (`" id INTEGER PRIMARY KEY,"`, `" loan_id TEXT NOT NULL REFERENCES loan (id),"`) | **False positive** | The DDL is kept literal so that each table definition can be read and inspected against the schema in the M1 design (section 3.7). Constants would hide the schema |
| SA-11 | UseConcurrentHashMap | 3 | `SqliteLedgerRepository.readAll`, `RepaymentAllocator.allocate`, `TellerWebServer.readForm` | **False positive** | All three maps are local variables, created and discarded inside one call and never shared between threads. The map that **is** shared, the duplicate-reference store in `InMemoryPaymentReferences`, already uses `ConcurrentHashMap.newKeySet()`, and its claim is atomic. Since `4067d2f` production uses `SqlitePaymentReferences` instead, whose claim is made atomic by the table's primary key |
| SA-12 | AvoidUsingVolatile, AvoidSynchronizedStatement | 2 | `SqliteDatabase` (`migrated` flag, `ensureMigrated`) | **False positive** | This is the correct double-checked locking idiom: a `volatile` flag plus a `synchronized` block, so the schema is migrated exactly once even if several end-of-day workers connect at the same moment (concurrency strategy, M1 section 3.6). The per-loan `ReentrantLock` registry is a separate mechanism for posting |
| SA-13 | LawOfDemeter | 4 | `TellerWebServer` (`exchange.getRequestURI().getPath()`, `server.getAddress().getAddress()`, `exchange.getResponseHeaders()`) | **False positive** | These are calls into the JDK `HttpServer`/`HttpExchange` API, which is designed to be navigated this way. Wrapping it would add a layer with no behaviour |
| SA-14 | DataClass | 1 | `CompositionRoot` | **False positive** | A composition root's job is to build objects and hand out the wired chains (teller and import posters). Having accessors and no business logic is the intended design, not a misplaced-behaviour smell |

| Disposition | IDs | Findings |
|---|---|---|
| Fixed | SA-01, SA-02 | 3 + 1 = 4 |
| Accepted | SA-03, SA-04 | 1 + 1 = 2 |
| Deferred | SA-05, SA-06, SA-07 | 2 + 3 + 7 = 12 |
| False positive | SA-08 to SA-14 | 34 + 2 + 2 + 3 + 2 + 4 + 1 = 48 |
| **Total** | | **66** |

### 3.1 New findings in the M2 integrated build (`4067d2f`, 21 Nov 2026)

Paths under `src/main/java/pk/edu/giki/microlend/`; line numbers from the PMD report at `4067d2f`.

| ID | PMD rule | Count | Location | Disposition | Reasoning / action |
|---|---|---|---|---|---|
| SA-15 | SystemPrintln | 1 | `MicroLendApplication.main`, line 49 (the `import` command-line mode) | **Accepted** | The command-line import prints one result line: rows posted and references refused as duplicates. It is meant for the operator, so the reason given for SA-03 applies here too |
| SA-16 | AvoidLiteralsInIfCondition | 6 | `CompositionRoot.importStatement` 136, 138 (`"HBL"`, `"MCB"`); `ledger/importing/HblStatementAdapter.isCredit` 117, 120 (`"CR"`, `"DR"`); `origination/LoanApplication` 38 (`tenureMonths < 1`); `persistence/SchemaMigrator.apply` 172 (`fromVersion < 1`) | **Deferred** to M3, with SA-07 | Real but minor. The bank codes repeat the adapters' own `BANK` constants, and `importStatement` should use those. `"CR"`/`"DR"` are the HBL file's direction codes, and `1` is a lower bound. Name them in the M3 refactoring pass. DEF-017 |
| SA-17 | AvoidFieldNameMatchingMethodName | 10 | `CompositionRoot.endOfDayEngine`; `ledger/importing/InvalidStatementException` (`sourceName`, `line`); `origination/Decision` (`grade`, `approvedAmount`); `origination/IneligibleApplicantException.outcome`; `origination/RiskGrade.spreadPercent`; `persistence/SqliteDailyResultStore.EXISTS`; `persistence/SqlitePaymentReferences` (`CLAIM`, `RELEASE`, new at `4067d2f`) | **False positive** | The first seven are record-style accessors, the project convention described in SA-08. `EXISTS`, `CLAIM` and `RELEASE` are SQL text constants, and `exists(...)`, `claim(...)` and `release(...)` are methods. Java naming separates a constant from a method, and the two never meet at a call site |
| SA-18 | AvoidFieldNameMatchingMethodName, AvoidDuplicateLiterals, ExcessiveImports | 3 | `web/TellerWebServer`: field `endOfDay` (the engine runner) next to the handler method `endOfDay(...)`, line 52; form field name `"businessDate"` written 4 times, line 125; the class's import count, line 1 | **Deferred** to M3, with SA-06 | All three come from the class doing routing, form parsing and rendering at once, the cohesion smell in SA-06. When it is split, the field is renamed, the form field names become constants that the form and the parser share, and the imports divide between the new classes. DEF-017 |
| SA-19 | AvoidDuplicateLiterals | 1 | `web/TellerWebServer`, `"</p>"` (7 times), line 129 | **False positive** | This is an HTML closing tag inside inline markup. Naming it as a constant would make the pages harder to read and would not remove a real duplication of meaning |
| SA-20 | UseConcurrentHashMap | 2 | `delinquency/EndOfDayEngine.run` 87 (`tasks`), `EndOfDayEngine.collect` 139 (`failures`) | **False positive** | Both maps are local to the thread that calls `run`. Workers never touch them: each task returns its result through its `Future`, and the calling thread fills both maps. `LinkedHashMap` is chosen to keep loan order in the report. The state the workers do share (`LockRegistry`, the database) is thread-safe |
| SA-21 | DoNotUseThreads | 6 | `delinquency/EndOfDayEngine` 85, 89, 93, 148 (pool, `submit`, `shutdownNow`, re-interrupt); `web/TellerWebServer` 55, 88 (request pool) | **False positive** | The rule protects Java EE containers, which manage threads themselves. MicroLend is a stand-alone Java SE application. The four-thread pool is the required design (M1 section 3.6, QR-01), and the 4 request threads let tellers at several counters post at once |
| SA-22 | CloseResource | 1 | `delinquency/EndOfDayEngine.run`, line 85 (`ExecutorService`) | **Accepted** | The pool is released by `shutdownNow()` in a `finally` block. On the normal path every task's `Future` has completed before that call. `close()` (Java 19+) would instead wait for termination, and on the interrupt path that would block the caller that was interrupted |
| SA-23 | CouplingBetweenObjects | 1 | `delinquency/EndOfDayEngine` (26 types; threshold 20) | **Accepted** | The engine is the end-of-day orchestrator, so it meets four calculators, the store, the lock registry and the ledger types. Most of the 26 types are JDK types (`Clock`, `Instant`, `LocalDate`, `ExecutorService`, `Future`, collections). Re-assessed at M3 together with QR-01 |
| SA-24 | ExcessiveImports | 1 | `CompositionRoot` | **False positive** | The composition root's job is to know every concrete class it wires (M1 section 4.5), the same reason SA-14 was triaged as a false positive. No other class needs these imports |
| SA-25 | BigIntegerInstantiation | 2 | `delinquency/PenaltyAccruer` 27 (`new BigDecimal("10")`), `delinquency/ProvisioningPolicy` 15 (`new BigDecimal("1")`) | **Accepted** | Each is a `static final` constant created once, so the allocation cost the rule targets does not occur. The percentages are written as string literals, like their neighbours (`"0.05"`, `"25"`, `"50"`), so each table reads as BR-28 and BR-31 state it. `BigDecimal.TEN` and `ONE` would be equal in value |
| SA-26 | ConsecutiveLiteralAppends (2), InsufficientStringBufferDeclaration (1) | 3 | `web/TellerWebServer.eodSummary`, lines 184 to 190 | **Accepted** | The end-of-day summary is built once per run on a local, single-user page. One `append` per label and value keeps the markup readable. Pre-sizing the builder or merging literals saves a few bytes, which nobody would notice |
| SA-27 | LooseCoupling | 1 | `common/LockRegistry`, line 19 (field typed `ConcurrentHashMap`) | **False positive** | The concrete type is deliberate. `ConcurrentHashMap.computeIfAbsent` guarantees the mapping function runs at most once per key, atomically, so every caller gets the same `ReentrantLock` for an account. The `Map` and `ConcurrentMap` interfaces do not promise that, and the per-account lock (M1 section 3.6, QR-06) depends on it |
| SA-28 | AvoidInstantiatingObjectsInLoops | 1 | `ledger/importing/McbStatementAdapter.nextBatch`, line 96 (`new BigDecimal(amount)`) | **False positive** | Each statement row carries one amount, so one `BigDecimal` per row is the minimum possible. There is nothing to hoist out of the loop |

| Disposition (21 Nov) | IDs | Findings |
|---|---|---|
| Accepted | SA-15, SA-22, SA-23, SA-25, SA-26 | 1 + 1 + 1 + 2 + 3 = 8 |
| Deferred | SA-16, SA-18 | 6 + 3 = 9 |
| False positive | SA-17, SA-19, SA-20, SA-21, SA-24, SA-27, SA-28 | 10 + 1 + 2 + 6 + 1 + 1 + 1 = 22 |
| **Total new** | | **39** |

### 3.2 New findings in the 22 Nov integrated build (`develop` with PRs #11 to #13)

Paths under `src/main/java/pk/edu/giki/microlend/`; line numbers from the PMD report of that build.

| ID | PMD rule | Count | Location | Disposition | Reasoning / action |
|---|---|---|---|---|---|
| SA-29 | CheckResultSet | 1 | `persistence/SqliteScheduleRepository.countFor`, line 98 | **Deferred** to M3 | The defect type of SA-02 (DEF-002), now occurring a second time. `row.next()` is ignored on a `SELECT COUNT(*)`, which always returns one row, so it cannot fail today. If no row came back, `getLong` would read an empty cursor and `save` would report a driver error instead of the cause. Fix it the way DEF-002 was fixed: check `next()` and throw `PersistenceException`. CAPA-002's preventive action covers it: the milestone PMD run found it, and the INS-01 checklist item on result-set handling applies once INS-01 is held. One more occurrence reaches the defect-log threshold of 3 for a CAPA |
| SA-30 | AvoidLiteralsInIfCondition | 4 | `products/DueDateCalculator.dueDates` 45, 50 (`firstOffsetMonths < 1`, `count < 1`); `products/Instalment` 25 (`sequence < 1`); `products/Rounding.requireValid` 65 (`tenureMonths < 1`) | **Deferred** to M3, with SA-07 and SA-16 | All four are lower bounds of 1, the case deferred in SA-16, and `Instalment`'s `sequence < 1` is the `InstalmentDue` literal of SA-07. Name them in the same M3 refactoring pass |
| SA-31 | CyclomaticComplexity | 2 | `products/LoanProduct` constructor, line 46 (PMD 12; McCabe 9), `LoanProduct.validate`, line 188 (PMD 10; McCabe 7) | **Deferred** to M3, with SA-05 | Sequential guard clauses, each with its own message, as in SA-05; PMD again counts each `throw` as a decision. Both check the product's amount and tenure bands: extract one band check in the M3 refactoring and measure before and after |
| SA-32 | TooManyMethods | 1 | `products/LoanProduct`, line 22 | **Deferred** to M3, with SA-06 | As with `LedgerEntry` in SA-06, half of the 12 methods are accessors (code, rate, amount and tenure bands); the rest are the Factory Method workflow. Re-assessed with SA-31 |
| SA-33 | AvoidFieldNameMatchingMethodName | 13 | `products/LoanProduct` 24 to 29 (`code`, `annualRateBp`, `minAmount`, `maxAmount`, `minTenureMonths`, `maxTenureMonths`); `products/Schedule` 14 (`instalments`); `reporting/Statement` 16 to 21 (`loanId`, `from`, `to`, `openingBalance`, `lines`, `closingBalance`) | **False positive** | Record-style accessors, the project convention described in SA-08 |
| SA-34 | DataClass | 1 | `reporting/Statement`, line 14 | **False positive** | An immutable value object: `StatementRenderer` computes it, and a printer or page reads it. Accessors with no business logic are the intended design, as for SA-14 |

| Disposition (22 Nov) | IDs | Findings |
|---|---|---|
| Accepted | none | 0 |
| Deferred | SA-29 to SA-32 | 1 + 4 + 2 + 1 = 8 |
| False positive | SA-33, SA-34 | 13 + 1 = 14 |
| **Total new** | | **22** |

### 3.3 New findings at M3 (`develop` at `c366a67`, 5 Dec 2026)

Paths under `src/main/java/pk/edu/giki/microlend/`; line numbers from the PMD report at `c366a67`.

| ID | PMD rule | Count | Location | Disposition | Reasoning / action |
|---|---|---|---|---|---|
| SA-35 | AvoidDuplicateLiterals | 13 | `persistence/SchemaMigrator`, lines 69 to 81 and 127 to 131: the `ledger_entry` column and `CHECK` lines, and the copy, drop and index statements of a table rebuild (9 from version 4, PR #26; 4 from version 5, PR #27) | **Accepted** | Real duplication, kept on purpose. SQLite cannot alter a `CHECK` constraint, so each version that adds an entry type (2: `PENALTY_INCOME`; 3: `DISBURSEMENT_PAYOUT`; 4: `PRINCIPAL_WRITTEN_OFF`; 5: `REBATE_REFUND_DUE`) rebuilds `ledger_entry` with its full DDL, and versions 4 and 5 took each repeated line to PMD's threshold. Each version's statements are a fixed record of what that upgrade did, and `VERSION_1` says it is never edited. A shared constant would let a change made for version 6 also change what versions 2 to 5 run on an old database. SA-10's reason, that the DDL stays readable against the schema, applies too |
| SA-36 | AvoidFieldNameMatchingMethodName | 2 | `CompositionRoot.originationService`, line 75; `origination/OriginationOutcome.loan`, line 11 (PR #19) | **False positive** | Record-style accessors, the project convention described in SA-08 and SA-17 |
| SA-37 | SystemPrintln | 1 | `MicroLendApplication.main`, line 46 (`seed-demo` mode, PR #19) | **Accepted** | Prints once how many demonstration products were added, for the operator who ran the command; the reason given for SA-03 and SA-15 applies |
| SA-38 | TooManyMethods | 1 | `ledger/LoanAccount`, line 19 | **Accepted** | PR #26 added `writeOff` (contract C-2) and PR #30 extracted the private guards `requirePresent` and `requireClosureDateMatchesStatus` (SA-05), which took the class over PMD's limit (the CI count rose at PR #30). Of the 12 methods PMD counts, 4 are accessors and 2 are those guards; the rest are the account's own state changes (open, restore, pay, close, write off), each enforcing BR-26. Splitting the class to meet a method count would undo the SA-05 refactoring and spread one entity's invariants over two classes |
| SA-39 | UseConcurrentHashMap | 1 | `web/RouteTable.route`, line 40 (PR #25) | **False positive** | The flagged `EnumMap` is built inside `ConcurrentHashMap.compute` for one path and published whole; it is never changed after that (copy on write, commented in the code), so readers in `dispatch` need no lock. The shared map, `byPath`, is a `ConcurrentHashMap`. The same reasoning as SA-11 and SA-20 |

| Disposition (M3) | IDs | Findings |
|---|---|---|
| Accepted | SA-35, SA-37, SA-38 | 13 + 1 + 1 = 15 |
| Deferred | none | 0 |
| False positive | SA-36, SA-39 | 2 + 1 = 3 |
| **Total new** | | **18** |

### 3.4 Findings resolved at M3

Each fix is a refactoring by the owner of the code, measured before and after (CAPA-003; M3 SE423 document,
section 3). "No longer reported" means PMD stopped reporting it when PR #25 moved the code, not that it was fixed.

| ID | Findings | How | PR, commit | PMD evidence |
|---|---|---|---|---|
| SA-05 | 2 | Guard runs of `LoanAccount.restore` and `LedgerEntry.requireValid` extracted into named checks; JaCoCo complexity 8 to 1 and 6 to 2 (the checks moved into helpers, section 3.4 of the SE423 document) | #30, `0e51f2f` | 128 -> 127 at `52a35ed` (with SA-38 added) |
| SA-16 | 6 | Bank-to-adapter lookup table and direction-code map instead of literal conditions; `MINIMUM_TENURE_MONTHS`; version table in `SchemaMigrator.apply` | #22, `bc91e52`; #19, `1bca7b9` | 122 -> 117 (PR #22); 0 SA-16 findings at `c366a67` |
| SA-18 | 3 | `TellerWebServer` split into a route table and one handler class per page (contract C-1) | #25, `560f18f` | 127 -> 116 at `da51172` |
| SA-06 (part) | 1 | As SA-18: `TellerWebServer` no longer has too many methods | #25, `560f18f` | as above |
| SA-07 (part) | 4 | As SA-18: routes and methods are table entries, not literal conditions | #25, `560f18f` | as above |
| SA-19 | 1 | No longer reported: the `"</p>"` literals moved to the page classes | #25 | as above |
| SA-26 | 3 | No longer reported: the end-of-day summary moved to `EndOfDayRunPage`, whose builder is pre-sized | #25 | as above |

## 4. Significant findings linked to corrective action

| Finding | Defect | CAPA | Owner | Due | Verification |
|---|---|---|---|---|---|
| SA-01 | DEF-001 | CAPA-002: use `isBlank()`; the INS-01 checklist covers blank-text checks | Tughral Hussain | before `m2-baseline` | Verified: `e3f585d`, PMD re-run has 0 InefficientEmptyStringCheck; 182 tests pass; CI run 43829233377 passed |
| SA-02 | DEF-002 | CAPA-002: check `ResultSet.next()` | Tughral Hussain | before `m2-baseline` | Verified: `701c161`, PMD re-run has 0 CheckResultSet; `SchemaMigratorTest` passes; CI run 43829233377 passed |
| SA-03 | DEF-003 | CAPA-003: stub replaced by L-17/L-18 | Tughral Hussain | M2 build | Done in `9db0657`: SystemPrintln went from 9 to 1, and the remaining line is accepted |
| SA-05 to SA-07 | DEF-004, DEF-005 | CAPA-003: M3 refactoring with before/after metrics | Tughral Hussain | M3 (Week 13) | PMD and JaCoCo complexity before and after; tests unchanged and passing. M3: SA-05 verified (PR #30; 0 `CyclomaticComplexity` findings in both classes, no test changed; CI run 47113714495). The `TellerWebServer` parts of SA-06 and SA-07 verified (PR #25; CI run 47113980440). Still deferred at `c366a67`: SA-06 on `LedgerEntry` and `RepaymentCommand`, SA-07 on `InstalmentDue` and `SqliteLoanRepository.save` |
| SA-16, SA-18 | DEF-017 | CAPA-003: named constants and the `TellerWebServer` split, in the same M3 refactoring | Muhammad Ibrahim (SA-16), Tughral Hussain (SA-18, `web` owner) | M3 (Week 13) | PMD re-run shows 0 findings for SA-16 and SA-18; tests unchanged and passing. M3: verified, 0 findings of either at `c366a67` (PRs #22, #19, #25; CI runs 47067523898, 47067652375, 47113980440) |
| SA-29 | DEF-029 | CAPA-002 preventive action (PMD each milestone, INS-01 result-set item); fix as for DEF-002: check `next()`, throw `PersistenceException` | Hassan Khalid | M3 (Week 13) | PMD re-run shows 0 CheckResultSet; `SqliteScheduleRepositoryTest` passes. M3: still reported at `c366a67` (line 98); PR #36 changes the class but is not merged |
| SA-30 to SA-32 | DEF-030 | Named constants and one band check, in the M3 refactoring of CAPA-003, with before/after metrics | Hassan Khalid | M3 (Week 13) | PMD re-run shows 0 findings for SA-30 to SA-32; tests unchanged and passing. M3: all 7 still reported at `c366a67`; PR #36 has no `refactor:` commit |

## 5. Not yet analysed

Nothing: `products` and `reporting` joined the analysis on 22 Nov (section 3.2). M3 recommendation, also CAPA-002's preventive action: wire PMD into `build.gradle` as a CI step with an agreed rule set, so findings are triaged per pull request.

**M3.** Done in part: PMD runs in CI from PR #21 and each `develop` count is in section 2, but as a report, with the
M2 rule categories rather than an agreed rule set, and triage is still done here per milestone rather than per pull
request. Not analysed at M3: the code of PRs not merged at `c366a67` (#24, #29, #31, #35, #36, #38, #39, #40), which
is analysed when merged; and the test source set. With the init script, `./gradlew build` also runs `pmdTest`
(1,218 findings in `src/test` at `c366a67`); these are not triaged, as at M2 the report covers production code only.
