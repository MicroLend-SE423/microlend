#!/usr/bin/env python3
"""Collect the MicroLend GQM metrics (qa/gqm.md) from the project's own records.

Sources: git history and trees, the JaCoCo XML report, the PIT mutations report, the JUnit
result files, qa/defect-log.md (working tree and at the M2 tag) and GitHub (gh pr list,
gh run list). A missing source prints "not available"; nothing is estimated.

Run from anywhere inside the repository:
    ./gradlew test jacocoTestReport          # coverage and test results (current build)
    ./gradlew pitest                         # optional: mutation score
    python qa/tools/gqm_metrics.py           # writes qa/gqm-data.md
    python qa/tools/gqm_metrics.py --self-test
Python 3 standard library only; git and gh are called as subprocesses.
"""
import argparse
import datetime
import json
import re
import statistics
import subprocess
import sys
import xml.etree.ElementTree as ET
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "qa" / "gqm-data.md"
JACOCO = ROOT / "build" / "reports" / "jacoco" / "test" / "jacocoTestReport.xml"
PIT = ROOT / "build" / "reports" / "pitest" / "mutations.xml"
JUNIT = ROOT / "build" / "test-results" / "test"
REPO = "MicroLend-SE423/microlend"
BASE = "m2-baseline"
TAGS = ("m1-baseline", "m2-baseline", "m3-baseline")
PKG = "pk/edu/giki/microlend"
MONEY_PATH = ("RepaymentAllocator", "DelinquencyClassifier")  # SQAP 4.4: 100% decision coverage
CAPA008_FROM = "2026-11-21"  # green commits stop changing src/test from this date (CAPA-008)
MEMBERS = {"mIBRAHIM707": "Muhammad Ibrahim", "Muhammad Ibrahim": "Muhammad Ibrahim",
           "tughral1": "Tughral Hussain", "Tughral Hussain": "Tughral Hussain",
           "Hassan242-kk": "Hassan Khalid", "Hassan Khalid": "Hassan Khalid"}
NA = "not available"


# ---------------------------------------------------------------- helpers

def run(*cmd):
    """Stdout of a command run at the repository root, or None if it cannot run or fails."""
    try:
        return subprocess.run(cmd, cwd=ROOT, capture_output=True, text=True, encoding="utf-8",
                              errors="replace", check=True).stdout
    except (OSError, subprocess.CalledProcessError):
        return None


def pct(part, whole):
    return f"{100 * part / whole:.1f}%" if whole else NA


def table(headers, rows):
    lines = ["| " + " | ".join(headers) + " |", "|" + "---|" * len(headers)]
    lines += ["| " + " | ".join(str(c) for c in row) + " |" for row in rows]
    return "\n".join(lines)


def md_tables(text):
    """Pipe tables in markdown text, each a list of row dicts keyed by header cell."""
    tables, block = [], []
    for line in text.splitlines() + [""]:
        if line.startswith("|"):
            block.append([c.strip() for c in line.strip().strip("|").split("|")])
            continue
        if len(block) > 2 and set("".join(block[1])) <= set("-: "):
            tables.append([dict(zip(block[0], row)) for row in block[2:]])
        block = []
    return tables


def cell(row, prefix):
    return next((v for k, v in row.items() if k.startswith(prefix)), "")


def module_of_path(path):
    """src/main/java/pk/edu/giki/microlend/ledger/importing/X.java -> ledger.importing."""
    rest = path.split(PKG + "/", 1)[1] if PKG + "/" in path else ""
    return ".".join(rest.split("/")[:-1]) or "(root)"


def module_of_class(name):
    """pk.edu.giki.microlend.ledger.LedgerEntry$1 or pk/edu/.../LedgerEntry -> ledger."""
    return module_of_path(name.replace(".", "/") + ".java")


def rel(path):
    return path.relative_to(ROOT).as_posix()


def codes(hashes):
    return ", ".join(f"`{h}`" for h in hashes) or "-"


def when(iso):
    return datetime.datetime.fromisoformat(iso.replace("Z", "+00:00"))


# ---------------------------------------------------------------- git trees

def per_module_count(rev, pattern, folder):
    """Lines matching an extended regex per module in a git tree (git grep -c)."""
    out = run("git", "grep", "-c", "-E", pattern, rev, "--", folder)
    if out is None:
        return None
    counts = Counter()
    for line in out.splitlines():
        path, n = line.rsplit(":", 1)
        counts[module_of_path(path.split(":", 1)[1])] += int(n)
    return counts


def code_lines(rev):
    # Non-blank lines whose first character is not / or * (comment lines excluded).
    return per_module_count(rev, r"^[[:space:]]*[^[:space:]/*]", "src/main/java")


def test_methods(rev):
    return per_module_count(rev, r"^[[:space:]]*@(Test|ParameterizedTest|RepeatedTest)([^[:alnum:]]|$)",
                            "src/test/java")


def class_index(rev):
    out = run("git", "ls-tree", "-r", "--name-only", rev, "src/main/java") or ""
    return {Path(p).stem: module_of_path(p) for p in out.splitlines() if p.endswith(".java")}


# ---------------------------------------------------------------- git history

def history(*revs):
    """Commits (merges included) in topological order, oldest first."""
    out = run("git", "log", "--topo-order", "--reverse", "--name-only",
              "--format=%x1e%H%x1f%P%x1f%an%x1f%as%x1f%s", *revs)
    commits = []
    for rec in (out or "").split("\x1e")[1:]:
        head, _, files = rec.partition("\n")
        sha, parents, author, date, subject = head.split("\x1f")
        commits.append({"hash": sha, "parents": parents.split(), "author": author, "date": date,
                        "subject": subject, "files": [f for f in files.splitlines() if f]})
    return commits


def tdd_kind(subject):
    m = re.match(r"\w+\((red|green)\)", subject)
    return m.group(1) if m else "fix" if subject.startswith("fix") else ""


def tdd(commits):
    """Red-green trail. A green (or fix) closes the oldest open red before it in topological
    order; a merge commit ends the line, so reds still open there never got their green.
    Simplification: it checks order only, not that red and green name the same item."""
    open_reds, closed_by_fix, reds_left, greens, unpaired, touch = [], 0, [], 0, [], []
    for c in commits:
        if len(c["parents"]) > 1:
            reds_left += open_reds
            open_reds = []
            continue
        kind = tdd_kind(c["subject"])
        if kind == "red":
            open_reds.append(c["hash"][:7])
        elif kind == "green":
            greens += 1
            if open_reds:
                open_reds.pop(0)
            else:
                unpaired.append(c["hash"][:7])
            if any(f.startswith("src/test/") for f in c["files"]):
                touch.append((c["hash"][:7], c["date"]))
        elif kind == "fix" and open_reds:
            open_reds.pop(0)
            closed_by_fix += 1
    reds = sum(tdd_kind(c["subject"]) == "red" and len(c["parents"]) < 2 for c in commits)
    return {"reds": reds, "greens": greens, "unpaired": unpaired, "fix": closed_by_fix,
            "reds_left": reds_left + open_reds, "touch": touch}


def member(name):
    return MEMBERS.get(name, name)


# ---------------------------------------------------------------- reports

def jacoco(root):
    """Per-module counters, method complexities and per-class counters from a JaCoCo report."""
    def counters(el):
        return {c.get("type"): (int(c.get("missed")), int(c.get("covered"))) for c in el.findall("counter")}
    mods, classes = {}, {}
    for pkg in root.findall("package"):
        ccs = []
        for cls in pkg.findall("class"):
            classes[cls.get("name").rsplit("/", 1)[-1]] = counters(cls)
            ccs += [sum(counters(m).get("COMPLEXITY", (0, 0))) for m in cls.findall("method")]
        mods[module_of_class(pkg.get("name") + "/X")] = {"c": counters(pkg), "cc": ccs}
    return mods, counters(root), classes


def pit(root):
    """Per-module mutation counts from a PIT mutations.xml (non-viable mutants left out)."""
    per = defaultdict(Counter)
    for m in root.iter("mutation"):
        status = m.get("status")
        if status == "NON_VIABLE":
            continue
        mod = module_of_class(m.findtext("mutatedClass", ""))
        per[mod]["total"] += 1
        per[mod]["detected"] += m.get("detected") == "true"
        per[mod]["no_coverage"] += status == "NO_COVERAGE"
    return per


def junit(folder):
    totals = Counter()
    for f in folder.glob("TEST-*.xml"):
        suite = ET.parse(f).getroot()
        for key in ("tests", "failures", "errors", "skipped"):
            totals[key] += int(suite.get(key, 0))
    return totals


def load_xml(path):
    try:
        return ET.parse(path).getroot()
    except (OSError, ET.ParseError):
        return None


# ---------------------------------------------------------------- defect log

ACTIVITIES = (("static analysis", "Static analysis"), ("review pr", "PR review"),
              ("review of", "Milestone work review"),
              ("independent", "Independent code review"), ("repository", "SCM / CI review"),
              ("ci configuration", "SCM / CI review"), ("inspection", "Fagan inspection"),
              ("metrics", "Metrics analysis"), ("test", "Test"), ("ci", "CI"))


def activity(source):
    s = source.lower()
    return next((name for key, name in ACTIVITIES if s.startswith(key)), "Other")


def status(text):
    """First word of a Status cell; "Fixed in part" is its own, unresolved, state."""
    if re.match(r"fixed in part\b", text, re.I):
        return "Fixed in part"
    word = re.match(r"[A-Za-z]+", text)
    return word.group(0).capitalize() if word else "Unknown"


def fix_hash(text):
    """The fix commit cited in a Status cell: the first labelled fix or green, else the first
    not labelled red."""
    cited = [(label.lower(), sha) for label, sha in re.findall(r"(\w*)\W{0,2}`([0-9a-f]{7,40})`", text)]
    for label, sha in cited:
        if label in ("fix", "green"):
            return sha
    return next((sha for label, sha in cited if label != "red"), None)


def defect_module(artifact, index):
    """Module of the first production class named in the Artifact cell."""
    for name in re.findall(r"[A-Z]\w+", artifact):
        if name in index:
            return index[name]
    return "process / docs"


def defect_log(text):
    defects, capas = [], []
    for t in md_tables(text):
        first = next(iter(t[0]), "") if t else ""
        if first == "Defect ID":
            defects = t
        elif first == "CAPA ID":
            capas = t
    return defects, capas


_dates = {}


def commit_date(sha):
    if sha not in _dates:
        out = run("git", "show", "-s", "--format=%as", sha)
        _dates[sha] = out.strip() if out else None
    return _dates[sha]


def defect_metrics(text, index, as_of=None):
    """Defect-log metrics; open and deferred defects are aged at the date as_of."""
    defects, capas = defect_log(text)
    d = {"n": len(defects), "by_act": Counter(), "major_by_act": Counter(), "status": Counter(),
         "by_mod": Counter(), "major_by_mod": Counter(), "days": [], "no_fix": [], "ages": [], "checks": []}
    capa_rows = {r["CAPA ID"]: r for r in capas}
    for r in defects:
        did, sev, st = r["Defect ID"], r.get("Severity", ""), status(r.get("Status", ""))
        act, mod = activity(cell(r, "Source")), defect_module(cell(r, "Artifact"), index)
        major = sev == "Major"
        d["by_act"][act] += 1
        d["major_by_act"][act] += major
        d["status"][(sev, st)] += 1
        d["by_mod"][mod] += 1
        d["major_by_mod"][mod] += major
        if st in ("Fixed", "Verified"):
            sha = fix_hash(r["Status"])
            fixed = commit_date(sha) if sha else None
            try:
                days = (datetime.date.fromisoformat(fixed) - datetime.date.fromisoformat(r["Date found"])).days
                d["days"].append((did, days, sha))
            except (TypeError, ValueError, KeyError):
                d["no_fix"].append(did)
        elif st in ("Open", "Deferred", "Fixed in part") and as_of:
            try:
                d["ages"].append((as_of - datetime.date.fromisoformat(r["Date found"])).days)
            except (ValueError, KeyError):
                pass
        capa = r.get("CAPA ID", "-")
        if major and capa in ("", "-"):
            d["checks"].append(f"{did} is Major but has no CAPA")
        if capa not in ("", "-"):
            row = capa_rows.get(capa)
            if row is None:
                d["checks"].append(f"{did} cites {capa}, which has no row in the CAPA table")
            elif did not in row.get("Defect(s)", ""):
                d["checks"].append(f"{did} cites {capa}, but {capa}'s Defect(s) cell does not list it "
                                   f"(CAPA status: {row.get('Status', '')[:40]})")
    d["majors"] = sum(d["major_by_act"].values())
    d["majors_with_capa"] = sum(1 for r in defects if r.get("Severity") == "Major"
                                and r.get("CAPA ID", "-") not in ("", "-"))
    d["capa"] = Counter(capa_state(r.get("Status", "")) for r in capas)
    return d


CAPA_STATES = ("Closed", "Corrective action verified", "Open")


def capa_state(text):
    """CAPA status from its cell: a reopened CAPA is open again, and a corrective action
    verified only locally is not yet verified."""
    lower = text.lower()
    if "reopened" in lower or "verified locally" in lower:
        return "Open"
    return next((s for s in CAPA_STATES if text.startswith(s)), "Other")


# ---------------------------------------------------------------- GitHub

def gh_json(*args):
    out = run("gh", *args, "--repo", REPO)
    try:
        return json.loads(out) if out else None
    except ValueError:
        return None


def milestone_ends():
    ends = []
    for tag in TAGS:
        out = run("git", "log", "-1", "--format=%cI", tag)
        if out:
            ends.append((f"M{len(ends) + 1}", when(out.strip())))
    return ends


def milestone(ts, ends):
    t = when(ts)
    return next((name for name, end in ends if t <= end), after_last(ends))


def after_last(ends):
    """The window after the last tag: the milestone in progress, or none once every milestone is tagged."""
    return f"M{len(ends) + 1}" if len(ends) < len(TAGS) else f"after {TAGS[-1]}"


# ---------------------------------------------------------------- report

def build_report():
    out = []
    head = (run("git", "rev-parse", "--short", "HEAD") or "?").strip()
    dirty = (run("git", "status", "--porcelain", "--untracked-files=no") or "").strip()
    ends = milestone_ends()
    tags = [t for t in TAGS if run("git", "rev-parse", "-q", "--verify", t + "^{commit}")]
    tag_sha = {t: run("git", "rev-parse", "--short", t + "^{commit}").strip() for t in tags}
    now = datetime.datetime.now().astimezone().strftime("%Y-%m-%d %H:%M %z")
    out += ["<!-- Generated by qa/tools/gqm_metrics.py - do not edit by hand. Rerun from the repository root:",
            "     ./gradlew test jacocoTestReport   (and ./gradlew pitest for the mutation score)",
            "     python qa/tools/gqm_metrics.py -->",
            "# MicroLend - GQM data (generated)", "",
            f"Collected {now} at `{head}` (`HEAD`; working tree {'has uncommitted changes' if dirty else 'clean'}). "
            + ", ".join(f"`{t}` = `{s}`" for t, s in tag_sha.items())
            + ". Milestone windows end at the tag's commit time; later data falls in the next milestone. "
              "Definitions and interpretation: [`gqm.md`](gqm.md).", ""]

    # ---- per-module product data (M1, M3, M4, M7, M8)
    jroot, proot = load_xml(JACOCO), load_xml(PIT)
    jac = jacoco(jroot) if jroot is not None else None
    mut = pit(proot) if proot is not None else None
    loc_now, tests_now = code_lines("HEAD"), test_methods("HEAD")
    index = class_index("HEAD")
    work_log = ROOT / "qa" / "defect-log.md"
    today = datetime.date.today()
    dm_now = defect_metrics(work_log.read_text(encoding="utf-8"), index, today) if work_log.exists() else None
    base_text = run("git", "show", f"{BASE}:qa/defect-log.md")
    base_day = dict(ends).get(f"M{TAGS.index(BASE) + 1}")
    dm_base = defect_metrics(base_text, class_index(BASE), base_day.date() if base_day else None) \
        if base_text else None

    out += ["## Per-module data, current build (M1, M3, M4, M7, M8)", ""]
    mods = sorted(set(loc_now or {}) | set(jac[0] if jac else {}))
    rows, all_cc = [], []
    for m in mods + ["Total"]:
        if m == "Total":
            loc, tst = sum((loc_now or {}).values()), sum((tests_now or {}).values())
            c = jac[1] if jac else None
            cc = all_cc
            mu = sum(mut.values(), Counter()) if mut else None
            dn = sum(dm_now["by_mod"][x] for x in mods) if dm_now else None
            dj = sum(dm_now["major_by_mod"][x] for x in mods) if dm_now else None
        else:
            loc, tst = (loc_now or {}).get(m, 0), (tests_now or {}).get(m, 0)
            c = jac[0][m]["c"] if jac and m in jac[0] else None
            cc = jac[0][m]["cc"] if jac and m in jac[0] else []
            all_cc += cc
            mu = mut.get(m) if mut else None
            dn = dm_now["by_mod"][m] if dm_now else None
            dj = dm_now["major_by_mod"][m] if dm_now else None
        rows.append([f"**{m}**" if m == "Total" else f"`{m}`", loc, tst,
                     pct(c["LINE"][1], sum(c["LINE"])) if c else NA,
                     pct(c["BRANCH"][1], sum(c["BRANCH"])) if c and "BRANCH" in c else NA,
                     pct(mu["detected"], mu["total"]) if mu else NA,
                     pct(mu["detected"], mu["total"] - mu["no_coverage"]) if mu else NA,
                     len(cc), f"{statistics.mean(cc):.2f}" if cc else NA, max(cc) if cc else NA,
                     NA if dn is None else f"{dn} ({dj})",
                     f"{1000 * dn / loc:.2f}" if dn is not None and loc else NA])
    rows.append(["`process / docs`", "", "", "", "", "", "", "", "", "",
                 f"{dm_now['by_mod']['process / docs']} ({dm_now['major_by_mod']['process / docs']})" if dm_now else NA,
                 ""])
    out += [table(["Module", "Code lines", "Test methods", "Line cov.", "Branch cov.", "Mutation score",
                   "Test strength", "Methods", "Mean CC", "Max CC", "Defects (Major)", "Defects/KLOC"], rows), ""]
    jt = junit(JUNIT)
    out += [f"- JaCoCo `{rel(JACOCO)}`: {'read' if jac else NA}. PIT `{rel(PIT)}`: {'read' if mut else NA}.",
            f"- JUnit results: {jt['tests']} tests executed, {jt['failures']} failures, {jt['errors']} errors, "
            f"{jt['skipped']} skipped." if jt["tests"] else f"- JUnit results: {NA}.",
            "- Code lines: non-blank, non-comment lines of `src/main/java` at `HEAD`. Test methods: `@Test`, "
            "`@ParameterizedTest` and `@RepeatedTest` annotations in `src/test/java` (a parameterised method counts once).",
            "- Defects: current `qa/defect-log.md`, each counted once, under the module of the first production class "
            "its Artifact cell names; rows naming no class are `process / docs`. Mean/Max CC: JaCoCo cyclomatic "
            "complexity per method (lambdas and constructors included).", ""]

    # ---- M2 money path
    out += ["## M2 Money-path decision coverage", ""]
    rows = []
    for name in MONEY_PATH:
        if not jac:
            rows.append([f"`{name}`", NA, NA])
            continue
        missed = covered = 0
        for cls, c in jac[2].items():
            if (cls == name or cls.startswith(name + "$")) and "BRANCH" in c:
                missed, covered = missed + c["BRANCH"][0], covered + c["BRANCH"][1]
        rows.append([f"`{name}`", f"{covered} of {missed + covered}", pct(covered, missed + covered)])
    out += [table(["Class", "Branches covered", "Branch coverage (target 100%)"], rows), ""]

    # ---- M4 test density over time
    out += ["## M4 Test density by revision", ""]
    rows = []
    for rev in tags[:2] + ["HEAD"]:
        loc, tst = code_lines(rev), test_methods(rev)
        if loc is None:
            rows.append([f"`{rev}`", NA, NA, NA])
            continue
        lines, tests = sum(loc.values()), sum((tst or {}).values())
        rows.append([f"`{rev}`", lines, tests, f"{1000 * tests / lines:.1f}" if lines else NA])
    out += [table(["Revision", "Code lines", "Test methods", "Test methods per KLOC"], rows), ""]

    # ---- Q1.2 defects
    logs = [(f"`{BASE}`", dm_base), ("working tree", dm_now)]
    out += ["## M5 Defects by detection activity", "",
            "Source: `qa/defect-log.md` at the tag and in the working tree; activity from the Source column.", ""]
    acts = list(dict.fromkeys([name for _, name in ACTIVITIES] + [a for _, d in logs if d for a in d["by_act"]]))
    rows = [[a] + [f"{d['by_act'][a]} ({d['major_by_act'][a]})" if d else NA for _, d in logs]
            + ([pct(dm_now["major_by_act"][a], dm_now["majors"])] if dm_now else [NA]) for a in acts]
    rows.append(["**Total**"] + [f"{d['n']} ({d['majors']})" if d else NA for _, d in logs] + [""])
    out += [table(["Activity"] + [f"Defects (Major), {n}" for n, _ in logs] + ["Share of Majors, working tree"],
                  rows), ""]

    out += ["## M6 Defect status by severity", ""]
    sts = ["Open", "Fixed in part", "Fixed", "Verified", "Deferred", "Rejected"]
    rows = []
    for name, d in logs:
        for sev in ("Major", "Minor"):
            rows.append([name, sev] + [d["status"][(sev, s)] if d else NA for s in sts])
    out += [table(["Log", "Severity"] + sts, rows), ""]

    out += ["## M9 Days to fix, and age of unresolved defects", "",
            "Fixed or Verified: author date of the fix commit cited in the Status cell (the hash labelled fix or "
            "green, else the first not labelled red) minus Date found. Open, Deferred or Fixed in part: days from Date found to "
            f"the log's date (`{BASE}` commit date for the tag; the collection date for the working tree).", ""]
    rows = []
    for name, d in logs:
        if not d:
            rows.append([name] + [NA] * 7)
            continue
        days, ages = [x[1] for x in d["days"]], d["ages"]
        rows.append([name, len(days), statistics.median(days) if days else NA, max(days) if days else NA,
                     ", ".join(d["no_fix"]) or "-",
                     len(ages), statistics.median(ages) if ages else NA, max(ages) if ages else NA])
    out += [table(["Log", "Fixed with a cited commit", "Median days to fix", "Max days to fix",
                   "Fixed, no commit cited", "Unresolved", "Median age (days)", "Max age (days)"], rows), ""]
    if dm_now and dm_now["days"]:
        out += ["Fix commits (working tree): " + ", ".join(f"{i} `{s}` ({n} d)" for i, n, s in dm_now["days"]) + ".",
                ""]

    out += ["## M10 CAPA coverage and closure", ""]
    rows = [[name, f"{d['majors_with_capa']} of {d['majors']} ({pct(d['majors_with_capa'], d['majors'])})",
             sum(d["capa"].values())] + [d["capa"][s] for s in CAPA_STATES + ("Other",)]
            if d else [name] + [NA] * 6 for name, d in logs]
    out += [table(["Log", "Major defects with a CAPA (target 100%)", "CAPAs"]
                  + [f"Status: {s}" for s in CAPA_STATES + ("other",)], rows), ""]
    if dm_now:
        out += ["Record checks on the working-tree log (defect to CAPA cross-references):", ""]
        out += [f"- {c}" for c in dm_now["checks"]] or ["- none"]
        out += [""]

    # ---- Q1.3 process
    prs = gh_json("pr", "list", "--state", "all", "--limit", "500", "--json",
                  "number,author,reviews,baseRefName,mergedAt,state")
    out += ["## M11 Review before merge", ""]
    if prs is None:
        out += [f"GitHub pull requests: {NA} (`gh` missing or not signed in).", ""]
    else:
        per = defaultdict(lambda: [0, 0, []])
        for p in prs:
            if not p.get("mergedAt"):
                continue
            w = per[milestone(p["mergedAt"], ends)]
            w[0] += 1
            author = p["author"]["login"]
            if any(r["state"] == "APPROVED" and r["author"]["login"] != author for r in p["reviews"]):
                w[1] += 1
            else:
                w[2].append(f"#{p['number']}")
        rows = [[w, v[0], v[1], pct(v[1], v[0]), ", ".join(sorted(v[2], key=lambda s: int(s[1:]))) or "-"]
                for w, v in sorted(per.items())]
        tot = [sum(v[0] for v in per.values()), sum(v[1] for v in per.values())]
        rows.append(["**All**", tot[0], tot[1], pct(tot[1], tot[0]), ""])
        opened = [f"#{p['number']}" for p in prs if p["state"] == "OPEN"]
        out += [table(["Merged in", "PRs merged", "With a non-author approval", "Share (target 100%)",
                       "Merged without one"], rows), "",
                f"Open PRs at collection: {', '.join(sorted(opened, key=lambda s: int(s[1:]))) or 'none'}.", ""]

    scopes = [(f"`{t}`", [t]) for t in tags[:2]] + [("`HEAD`", ["HEAD"]),
                                                    ("pushed, not in `HEAD`", ["--remotes", "--not", "HEAD"])]
    hist = {name: history(*revs) for name, revs in scopes}
    out += ["## M12 TDD trail", "",
            "A `test(red)` commit is closed by the next `(green)` commit (or `fix:`) on its line of history, in "
            f"topological order. CAPA-008: a green commit dated {CAPA008_FROM} or later must not change `src/test`.", ""]
    rows = []
    for name, commits in hist.items():
        t = tdd(commits)
        late = [h for h, d in t["touch"] if d >= CAPA008_FROM]
        paired = t["greens"] - len(t["unpaired"])
        rows.append([name, t["reds"], t["greens"], f"{paired} ({pct(paired, t['greens'])})", codes(t["unpaired"]),
                     f"{len(t['reds_left'])}: {codes(t['reds_left'])}", t["fix"],
                     f"{len(t['touch'])}: {codes(h for h, _ in t['touch'])}", len(late)])
    out += [table(["Scope", "Red", "Green", "Greens after a red", "Greens with no red", "Reds never closed",
                   "Reds closed by fix:", "Greens changing src/test", f"Of those from {CAPA008_FROM}"], rows), ""]

    runs = gh_json("run", "list", "--limit", "1000", "--json", "conclusion,status,headBranch,createdAt")
    out += ["## M13 CI pass rate", ""]
    if runs is None:
        out += [f"GitHub Actions runs: {NA}.", ""]
    else:
        def summary(rs):
            c = Counter(r["conclusion"] if r["status"] == "completed" else "running" for r in rs)
            done = c["success"] + c["failure"]
            return [len(rs), c["success"], c["failure"], sum(c.values()) - done - c["running"], c["running"],
                    pct(c["success"], done)]
        by_w, by_b = defaultdict(list), defaultdict(list)
        for r in runs:
            by_w[milestone(r["createdAt"], ends)].append(r)
            by_b[r["headBranch"]].append(r)
        rows = [[w] + summary(rs) for w, rs in sorted(by_w.items())] + [["**All**"] + summary(runs)]
        heads = ["Runs", "Success", "Failure", "Other", "Running", "Pass rate (success / finished)"]
        out += [table(["Window"] + heads, rows), ""]
        rows = [[f"`{b}`"] + summary(rs) for b, rs in sorted(by_b.items(), key=lambda kv: -len(kv[1]))]
        out += [table(["Branch"] + heads, rows), ""]

    out += ["## M14 Contribution by member", "",
            "Non-merge commits by git author name as recorded (names mapped to members: "
            + ", ".join(f"{k} -> {v}" for k, v in MEMBERS.items() if k != v)
            + "); pull requests authored and reviewed from GitHub. A review counts once per pull request "
              "and only on another member's pull request.", ""]
    rows = []
    names = sorted(set(MEMBERS.values()) | {member(c["author"]) for cs in hist.values() for c in cs})
    for n in names:
        rows.append([n] + [sum(1 for c in cs if len(c["parents"]) < 2 and member(c["author"]) == n)
                           for cs in hist.values()])
    out += [table(["Member"] + [f"Commits, {s}" for s in hist], rows), ""]
    if prs is not None:
        windows = [name for name, _ in ends] + [after_last(ends)]
        authored, reviewed = defaultdict(Counter), defaultdict(Counter)
        for p in prs:
            a = member(p["author"]["login"])
            if p.get("mergedAt"):
                authored[a][milestone(p["mergedAt"], ends)] += 1
            seen = set()
            for r in p["reviews"]:
                who = member(r["author"]["login"])
                if who != a and who not in seen:
                    seen.add(who)
                    reviewed[who][milestone(r["submittedAt"], ends)] += 1
        rows = [[n] + [authored[n][w] for w in windows] + [reviewed[n][w] for w in windows] for n in names]
        out += [table(["Member"] + [f"PRs merged, {w}" for w in windows] + [f"PRs reviewed, {w}" for w in windows],
                      rows), ""]
    return "\n".join(out)


# ---------------------------------------------------------------- self-test

def self_test():
    t = md_tables("x\n| A | B |\n|---|---|\n| 1 | `x` |\n| 2 | y |\n\ntext")
    assert t == [[{"A": "1", "B": "`x`"}, {"A": "2", "B": "y"}]], t
    assert activity("Static analysis (PMD 7.7.0, SA-01), Tughral Hussain") == "Static analysis"
    assert activity("Review PR #8, Muhammad Ibrahim") == "PR review"
    assert activity("CI configuration review (SCM-03), Tughral Hussain") == "SCM / CI review"
    assert activity("Repository history review (SCM-01)") == "SCM / CI review"
    assert activity("Independent code review") == "Independent code review"
    assert activity("CI run 123") == "CI" and activity("Test") == "Test"
    assert activity("Metrics analysis (GQM metric M12), Muhammad Ibrahim") == "Metrics analysis"
    assert activity("Review of M3 work, Muhammad Ibrahim") == "Milestone work review"
    assert status("Verified (`e3f585d`; CI run 1 passed)") == "Verified"
    assert status("Deferred: history is not rewritten") == "Deferred"
    assert status("Fixed in part. SA-05: refactor `0e51f2f`") == "Fixed in part"
    assert status("Fixed (`9db0657`, 9 to 1 finding)") == "Fixed"
    assert capa_state("Closed for DEF-001 and DEF-002. Reopened 3 Dec for DEF-029") == "Open"
    assert capa_state("Corrective action verified locally") == "Open"
    assert capa_state("Corrective action verified (`c7640e5`)") == "Corrective action verified"
    assert capa_state("Closed: verified") == "Closed" and capa_state("Withdrawn") == "Other"
    ends = [("M1", when("2026-10-10T00:00:00Z")), ("M2", when("2026-11-22T00:00:00Z"))]
    assert milestone("2026-12-01T00:00:00Z", ends) == "M3"
    ends.append(("M3", when("2026-12-06T00:00:00Z")))
    assert milestone("2026-12-07T00:00:00Z", ends) == f"after {TAGS[-1]}", "no M4 window after the last tag"
    assert fix_hash("Fixed (red `5541f0b`, fix `6d30af9`): blank lines") == "6d30af9"
    assert fix_hash("Fixed (red `5b758e9`, green `8401031`, test fix `2a64b0a`)") == "8401031"
    assert fix_hash("Fixed (`3b167bf`: `LockingPoster` innermost; red `16d8ea5`). pass at `4067d2f`") == "3b167bf"
    assert fix_hash("Verified (`e3f585d`; CI run 43829233377 passed)") == "e3f585d"
    assert fix_hash("Fixed") is None
    assert module_of_path(f"src/main/java/{PKG}/ledger/importing/HblStatementAdapter.java") == "ledger.importing"
    assert module_of_path(f"src/main/java/{PKG}/CompositionRoot.java") == "(root)"
    assert module_of_class("pk.edu.giki.microlend.ledger.LedgerEntry$1") == "ledger"
    index = {"CoreRepaymentPoster": "ledger", "TellerWebServer": "web"}
    assert defect_module("`ledger/CoreRepaymentPoster.java:69` (`post`)", index) == "ledger"
    assert defect_module("PRs #1, #2; `TellerWebServer`", index) == "web"
    assert defect_module("`.github/workflows/build.yml`", index) == "process / docs"
    log = ("| Defect ID | Source (and finder) | Date found | Artifact and line | Severity | Status | CAPA ID |\n"
           "|---|---|---|---|---|---|---|\n"
           "| DEF-001 | Review PR #8, X | 2026-11-21 | `TellerWebServer` | Major | Open | CAPA-001 |\n"
           "| DEF-002 | Static analysis (PMD) | 2026-11-21 | `CoreRepaymentPoster` | Major | Open | CAPA-002 |\n"
           "| DEF-003 | Test | 2026-11-21 | docs | Minor | Rejected | - |\n"
           "| DEF-004 | Static analysis (PMD) | 2026-11-21 | docs | Minor | Fixed in part. `0e51f2f` | - |\n\n"
           "| CAPA ID | Defect(s) | Status |\n|---|---|---|\n| CAPA-001 | DEF-001 | Open |\n"
           "| CAPA-002 | DEF-009 | Closed: verified |\n"
           "| CAPA-003 | DEF-010 | Closed for DEF-010. Reopened 3 Dec |\n")
    d = defect_metrics(log, index, datetime.date(2026, 11, 25))
    assert d["n"] == 4 and d["majors"] == 2 and d["majors_with_capa"] == 2 and d["ages"] == [4, 4, 4]
    assert d["days"] == [] and d["status"][("Minor", "Fixed in part")] == 1, "fixed in part stays unresolved"
    assert d["by_act"] == Counter({"PR review": 1, "Static analysis": 2, "Test": 1})
    assert d["by_mod"] == Counter({"web": 1, "ledger": 1, "process / docs": 2})
    assert d["capa"] == Counter({"Open": 2, "Closed": 1})
    assert len(d["checks"]) == 1 and "DEF-002 cites CAPA-002" in d["checks"][0]
    xml = ('<report name="r"><package name="pk/edu/giki/microlend/ledger">'
           '<class name="pk/edu/giki/microlend/ledger/A"><method name="m">'
           '<counter type="COMPLEXITY" missed="1" covered="2"/></method>'
           '<counter type="BRANCH" missed="1" covered="3"/></class>'
           '<counter type="LINE" missed="2" covered="8"/><counter type="BRANCH" missed="1" covered="3"/></package>'
           '<counter type="LINE" missed="2" covered="8"/></report>')
    mods, total, classes = jacoco(ET.fromstring(xml))
    assert mods["ledger"]["cc"] == [3] and mods["ledger"]["c"]["BRANCH"] == (1, 3)
    assert total["LINE"] == (2, 8) and classes["A"]["BRANCH"] == (1, 3)
    xml = ('<mutations><mutation detected="true" status="KILLED"><mutatedClass>pk.edu.giki.microlend.common.Money'
           '</mutatedClass></mutation><mutation detected="false" status="NO_COVERAGE"><mutatedClass>'
           'pk.edu.giki.microlend.common.Money</mutatedClass></mutation><mutation detected="false" '
           'status="SURVIVED"><mutatedClass>pk.edu.giki.microlend.common.LoanId</mutatedClass></mutation>'
           '<mutation detected="false" status="NON_VIABLE"><mutatedClass>pk.edu.giki.microlend.web.X'
           '</mutatedClass></mutation></mutations>')
    assert pit(ET.fromstring(xml)) == {"common": Counter(total=3, detected=1, no_coverage=1)}

    def c(h, subject, parents=1, files=()):
        return {"hash": h * 7, "parents": ["p"] * parents, "author": "a", "date": "2026-11-22",
                "subject": subject, "files": list(files)}
    commits = [c("a", "test(red): a"), c("b", "test(red): b"), c("c", "feat(green): a"),
               c("d", "fix: b"), c("e", "feat(green): orphan", files=["src/test/X.java"]),
               c("f", "test(red): never closed"), c("g", "Merge", parents=2),
               c("h", "test(red): z"), c("i", "fix(green): z")]
    r = tdd(commits)
    assert (r["reds"], r["greens"], r["fix"]) == (4, 3, 1), r
    assert r["unpaired"] == ["eeeeeee"] and r["reds_left"] == ["fffffff"], r
    assert r["touch"] == [("eeeeeee", "2026-11-22")]
    assert tdd_kind("fix(green): x") == "green" and tdd_kind("docs: x") == ""
    assert pct(1, 3) == "33.3%" and pct(1, 0) == NA
    print("self-test passed")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--self-test", action="store_true", help="run the parser checks and exit")
    parser.add_argument("--out", type=Path, default=OUT, help=f"output file (default {OUT.relative_to(ROOT)})")
    args = parser.parse_args()
    if args.self_test:
        self_test()
        return
    if run("git", "rev-parse", "HEAD") is None:
        sys.exit("not inside the MicroLend git repository, or git is not installed")
    args.out.write_text(build_report() + "\n", encoding="utf-8")
    print(f"wrote {args.out}")


if __name__ == "__main__":
    main()
