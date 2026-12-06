#!/usr/bin/env python3
"""Generate qa/test-execution-report-data.md from the real build outputs.

Reads (and never changes):
  qa/test-design/black-box.md, qa/test-design/white-box.md   designed cases and the tests named for them
  src/test/java/**/*.java                                     @DisplayName / @ParameterizedTest(name=...) /
                                                              @RepeatedTest(name=...) strings
  build/test-results/test/*.xml                               JUnit results
  build/test-results/qrEvidence/*.xml                         QR-01 and QR-06 results of ./gradlew qrEvidence (optional)
  build/reports/jacoco/test/jacocoTestReport.xml              coverage
  build/reports/pitest/mutations.xml                          mutation results (optional)

Usage, from the repository root, after ./gradlew clean build coverageGate (and ./gradlew pitest):
  python qa/tools/test_execution_report.py
  python qa/tools/test_execution_report.py --self-test

Python 3.8+ standard library only.
"""
import argparse
import datetime
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = "qa/test-execution-report-data.md"
PKG_PREFIX = "pk.edu.giki.microlend"

REQ = re.compile(r"\b(?:FR|QR|BR)-\d{2}\b|\bC-0\d\b")
REQ_RANGE = re.compile(r"\b(FR|BR)-(\d{2})\s*(?:to|\u2013)\s*(?:FR|BR)-(\d{2})")
TICKS = re.compile(r"`([^`]+)`")
CASE_ID = re.compile(r"TC-[A-Z]+-\d+\.\d+")
JSTR = r'((?:"(?:[^"\\]|\\.)*"\s*\+?\s*)+)'  # a Java string literal, or several joined with +
ANN = re.compile(r'@(Test|ParameterizedTest|RepeatedTest)\b'
                 r'(?:\s*\(\s*(?:value\s*=\s*[^,()]+,\s*)?name\s*=\s*' + JSTR + r'\))?')
DISPLAY = re.compile(r'@DisplayName\(\s*' + JSTR + r'\)')
EXTENDS = re.compile(r"\bclass\s+(\w+)\s+extends\s+(\w+)")
METHOD = re.compile(r"\bvoid\s+(\w+)\s*\(")
DEFAULT_PARAM_NAME = "[{index}] {argumentsWithNames}"  # JUnit 5 default
DEFAULT_REPEAT_NAME = "repetition {currentRepetition} of {totalRepetitions}"  # JUnit 5 default
RESULT_DIRS = ("build/test-results/test", "build/test-results/qrEvidence")  # the second only after qrEvidence
WORST = ("error", "fail", "skipped")


# ---------------------------------------------------------------- markdown helpers

def cells(line):
    return [c.strip() for c in re.split(r"(?<!\\)\|", line.strip())[1:-1]]


def is_separator(line):
    return set(line.strip()) <= set("|-: ")


def req_ids(text):
    for kind, a, b in REQ_RANGE.findall(text):
        text += " " + " ".join(f"{kind}-{n:02d}" for n in range(int(a), int(b) + 1))
    return sorted(set(REQ.findall(text)), key=req_sort_key)


def req_sort_key(r):
    kind, num = r.split("-")
    return ("FR", "QR", "C", "BR").index(kind), int(num)


def design_status(text):
    t = text.lower().lstrip("*")
    if t.startswith("automated in part") or t.startswith("partly automated"):
        return "partly automated"
    for s in ("automated", "not automated", "not designed", "designed"):
        if t.startswith(s):
            return s
    return "unknown"


def expand_ids(cell):
    """'TC-ORG-05.1 to .7' -> 7 ids; 'TC-LED-08.1, .2' -> 2 ids."""
    m = re.match(r"(TC-[A-Z]+-\d+)\.(\d+)(.*)", cell)
    base, first, rest = m[1], int(m[2]), m[3]
    to = re.match(r"\s+to\s+\.(\d+)", rest)
    nums = range(first, int(to[1]) + 1) if to else [first] + [int(n) for n in re.findall(r",\s*\.(\d+)", rest)]
    return [f"{base}.{n}" for n in nums]


def section_key(text):
    """Key that ties a design heading to its row in the black-box coverage summary."""
    frs = frozenset(r for r in req_ids(text) if r.startswith("FR-"))
    if frs:
        return frs
    word = re.search(r"[A-Za-z]\w*", re.sub(r"^[\d.\s]+", "", text))
    return word[0].lower() if word else text


# ---------------------------------------------------------------- design documents

def bb_refs(status):
    """`Class#method`, `#method` (same class as the last one named) and bare `ClassTest`."""
    refs, cls = [], None
    for span in TICKS.findall(status):
        m = re.fullmatch(r"(\w*Test)(?:#(\w+))?", span)
        if m:
            cls = m[1]
            refs.append((cls, m[2]))
        elif cls and re.fullmatch(r"#\w+", span):
            refs.append((cls, span[1:]))
    return refs


def heading_reqs(heading, case_id):
    reqs = req_ids(heading)
    frs = [r for r in reqs if r.startswith("FR-")]
    groups = re.findall(r"TC-[A-Z]+-\d+", heading)
    group = case_id.rsplit(".", 1)[0]
    if len(frs) > 1 and len(frs) == len(groups) and group in groups:  # 'FR-30 and FR-32 ... TC-REP-03, TC-REP-04'
        return [frs[groups.index(group)]] + [r for r in reqs if not r.startswith("FR-")]
    return reqs


def parse_black_box(text):
    cases, summary, warnings = [], [], []
    heading, cols = "", None
    for line in text.splitlines():
        if line.startswith("#"):
            heading, cols = line.lstrip("#").strip(), None
            continue
        if not line.startswith("|"):
            cols = None
            continue
        if is_separator(line):
            continue
        row = cells(line)
        if cols is None:
            cols = row
            continue
        if len(row) != len(cols):
            warnings.append(f"black-box.md: row has {len(row)} cells, header {len(cols)}: {row[0]}")
            continue
        first = row[0]
        if first.startswith("TC-") and "Status" in cols:
            status = row[cols.index("Status")]
            covers = row[cols.index("Covers")] if "Covers" in cols else ""
            ids, refs = expand_ids(first), bb_refs(status)
            paired = len(ids) > 1 and len(refs) == len(ids)  # 'TC-ORG-05.1 to .7' naming 7 tests in order
            for i, cid in enumerate(ids):
                cases.append({
                    "id": cid, "kind": "BB", "section": heading, "design": design_status(status),
                    "reqs": sorted(set(heading_reqs(heading, cid) + req_ids(covers)), key=req_sort_key),
                    "refs": [refs[i]] if paired else refs,
                })
        elif re.fullmatch(r"QR-\d{2}", first) and "Status" in cols:
            status = row[cols.index("Status")]
            cases.append({"id": first, "kind": "QR", "section": heading, "design": design_status(status),
                          "reqs": [first], "refs": bb_refs(status)})
        elif cols[0] == "Requirement" and "Test cases" in cols:
            num = lambda c: int(re.match(r"\d+", c.strip("* "))[0])  # noqa: E731
            label = first.strip("* ")
            summary.append((label, num(row[cols.index("Test cases")]), num(row[cols.index("Automated")])))
    return cases, summary, warnings


def wb_refs(cell, cls):
    """`ClassTest.method`, `Nested.method` and bare `method` (class from the header or last named)."""
    refs = []
    for span in TICKS.findall(cell):
        m = re.fullmatch(r"(\w+Test)\.(\w+)", span)
        if m:
            cls = m[1]
            refs.append((cls, m[2]))
        elif cls and re.fullmatch(r"[A-Z]\w*\.[a-z]\w*", span):
            refs.append((cls, span.split(".")[1]))
        elif cls and re.fullmatch(r"[a-z]\w*", span):
            refs.append((cls, span))
    return refs, cls


def parse_white_box(text):
    paths, reqs, design_vg, design_cov = [], {}, {}, {}
    sec = method = cols = cls = None
    for line in text.splitlines():
        m = re.match(r"## (\d+)\. `([\w.]+)`", line)
        if m:
            sec, method = m[1], m[2]
        if not line.startswith("|"):
            cols = None
            continue
        if is_separator(line):
            continue
        row = cells(line)
        if cols is None:
            cols = row
            hit = re.search(r"`(\w+Test)`", row[-1])
            cls = hit[1] if hit else None
            continue
        key = re.sub(r"\(.*", "", row[0].strip("`* ")).rstrip("`")
        if "Requirement" in cols:
            reqs[key] = req_ids(row[cols.index("Requirement")])
        elif any(c.startswith("V(G)") for c in cols):
            vg_col = next(i for i, c in enumerate(cols) if c.startswith("V(G)"))
            design_vg[key] = int(re.sub(r"\D", "", row[vg_col]))
            design_cov[key] = row[-1]
        elif re.fullmatch(r"BP-\d+", row[0]) and method:
            refs, cls = wb_refs(row[-1], cls)
            if "infeasible" in line.lower():
                design = "infeasible"
            elif "not automated" in row[-1].lower() or not refs:
                design = "not automated"
            else:
                design = "automated"
            paths.append({"id": f"WB-{sec}/{row[0]}", "kind": "WB", "method": method, "path": row[0],
                          "design": design, "refs": refs, "reqs": []})
    for p in paths:
        p["reqs"] = reqs.get(p["method"], [])
    return paths, design_vg, design_cov


# ---------------------------------------------------------------- test sources and JUnit results

def java_unescape(literals):
    """'"a" + "b\\"c"' (one or more Java string literals) -> 'ab"c'."""
    def rep(m):
        e = m[1]
        if e[0] == "u" and len(e) == 5:
            return chr(int(e[1:], 16))
        return {"n": "\n", "t": "\t"}.get(e, e)
    return "".join(re.sub(r"\\(u[0-9a-fA-F]{4}|.)", rep, s) for s in re.findall(r'"((?:[^"\\]|\\.)*)"', literals))


def index_source(cls, text):
    """One entry per test method: how its JUnit testcase name(s) look."""
    entries = []
    for a in ANN.finditer(text):
        m = METHOD.search(text, a.end())
        if not m:
            continue
        d = DISPLAY.search(text, a.end(), m.start())
        display = java_unescape(d[1]) if d else None
        e = {"cls": cls, "method": m[1], "exact": None, "regex": None, "lit": 0}
        if a[1] == "Test" and display:
            e["exact"] = display
        elif a[1] == "Test":  # reported as method(ParamType, ...)
            e["regex"], e["lit"] = re.compile(re.escape(m[1]) + r"\([^()]*\)"), 1000
        else:
            default = DEFAULT_REPEAT_NAME if a[1] == "RepeatedTest" else DEFAULT_PARAM_NAME
            pattern = java_unescape(a[2]) if a[2] is not None else default
            literals = [p.replace("''", "'") for p in re.split(r"\{[^{}]*\}", pattern.replace("{displayName}", display or m[1]))]
            e["regex"] = re.compile(".*".join(map(re.escape, literals)), re.S)
            e["lit"] = sum(map(len, literals))
        entries.append(e)
    return entries


def parse_junit(root):
    out = []
    for tc in root.iter("testcase"):
        status = "pass"
        for tag, s in (("error", "error"), ("failure", "fail"), ("skipped", "skipped")):
            if tc.find(tag) is not None:
                status = s
                break
        classname = tc.get("classname", "")
        out.append({"cls": classname.rsplit(".", 1)[-1].split("$")[0], "classname": classname,
                    "name": tc.get("name", ""), "status": status, "time": float(tc.get("time") or 0)})
    return out


def assign(results, index):
    """Map each JUnit testcase to the source method that produced it."""
    by_method, by_class, unassigned, ambiguous = defaultdict(list), defaultdict(list), [], []
    for r in results:
        by_class[r["cls"]].append(r)
        cands = index.get(r["cls"], [])
        best = [e for e in cands if e["exact"] == r["name"]]
        if not best:
            hits = [e for e in cands if e["regex"] and e["regex"].fullmatch(r["name"])]
            top = max((e["lit"] for e in hits), default=None)
            best = [e for e in hits if e["lit"] == top]
        if not best:
            unassigned.append(r)
            continue
        if len({e["method"] for e in best}) > 1:
            ambiguous.append(r)
        by_method[(r["cls"], best[0]["method"])].append(r)
    return by_method, by_class, unassigned, ambiguous


def evaluate(case, index, by_method, by_class):
    """Fill result, runs, executed and missing refs for one designed case."""
    case["runs"], case["missing"] = [], []
    if case["design"] in ("designed", "not designed", "not automated", "infeasible", "unknown"):
        case["result"] = "infeasible" if case["design"] == "infeasible" else "not automated"
        case["executed"] = False
        return case
    tag = re.compile(re.escape(case["id"]) + r"(?!\d)")
    sibling = []  # runs of a cited test whose names all carry another case's ID
    for cls, meth in case["refs"]:
        name = f"{cls}#{meth}" if meth else cls
        if cls not in index:
            case["missing"].append(f"{name} (class not in src/test/java)")
            continue
        if meth and meth not in {e["method"] for e in index[cls]}:
            case["missing"].append(f"{name} (method not in source)")
            continue
        got = by_class.get(cls, []) if meth is None else by_method.get((cls, meth), [])
        if not got:
            case["missing"].append(f"{name} (no result in JUnit XML)")
            continue
        tagged = [r for r in got if tag.search(r["name"])]  # e.g. the parameterised row named after the case
        if not tagged and all(CASE_ID.search(r["name"]) for r in got):
            sibling += got
        else:
            case["runs"] += tagged or got
    case["runs"] = case["runs"] or sibling
    statuses = {r["status"] for r in case["runs"]}
    if not case["refs"]:
        case["missing"].append("no automating test named in the design")
    case["result"] = next((s for s in WORST if s in statuses), "pass") if statuses else "test not found"
    case["executed"] = any(r["status"] != "skipped" for r in case["runs"])
    return case


# ---------------------------------------------------------------- coverage and mutation

def counters(el):
    return {c.get("type"): (int(c.get("covered")), int(c.get("covered")) + int(c.get("missed")))
            for c in el.findall("counter")}


def pkg_name(slashed):
    name = slashed.replace("/", ".")
    return name[len(PKG_PREFIX) + 1:] if name.startswith(PKG_PREFIX + ".") else "(root)" if name == PKG_PREFIX else name


def method_coverage(jacoco_root, qualified):
    """Measured complexity and branch counters of `Class.method` (overloads summed)."""
    cls, meth = qualified.rsplit(".", 1)
    total = Counter()
    for c in jacoco_root.iter("class"):
        if c.get("name", "").rsplit("/", 1)[-1] == cls:
            for m in c.findall("method"):
                if m.get("name") == meth:
                    for k, (cov, tot) in counters(m).items():
                        total[k + "_c"] += cov
                        total[k + "_t"] += tot
    return total


def pct(cov, tot):
    return f"{100 * cov / tot:.1f}%" if tot else "n/a"


def parse_mutations(root):
    per = defaultdict(Counter)
    for m in root.iter("mutation"):
        cls = (m.findtext("mutatedClass") or "").strip()
        per[pkg_name(cls.rsplit(".", 1)[0].replace(".", "/"))][m.get("status", "UNKNOWN")] += 1
    return per


# ---------------------------------------------------------------- output

def esc(text):
    return str(text).replace("|", "\\|").replace("\n", " ")


def table(headers, rows):
    out = ["| " + " | ".join(headers) + " |", "|" + "---|" * len(headers)]
    out += ["| " + " | ".join(esc(c) for c in row) + " |" for row in rows]
    return "\n".join(out)


def ref_text(case):
    names = [f"{c}#{m}" if m else c for c, m in case["refs"]]
    return ", ".join(f"`{n}`" for n in names) or "-"


def result_text(case):
    if case["design"] == "partly automated" and case["result"] == "pass":
        return "pass (partly automated)"
    return case["result"]


def is_exception(case):
    return case["result"] != "pass" or case["design"] == "partly automated" or case["missing"]


def reason(case):
    if case["result"] == "infeasible":
        return "infeasible path (design: by inspection)"
    if case["result"] == "not automated":
        return f"design status: {case['design']}"
    bits = []
    if case["design"] == "partly automated":
        bits.append("design marks the automation as partial")
    bad = [f"{r['classname'].rsplit('.', 1)[-1]}: {r['name']} = {r['status']}" for r in case["runs"] if r["status"] != "pass"]
    bits += bad[:3] + ([f"... {len(bad) - 3} more"] if len(bad) > 3 else [])
    bits += [f"missing {m}" for m in case["missing"]]
    return "; ".join(bits)


def git(root, *args):
    try:
        return subprocess.run(["git", *args], cwd=root, capture_output=True, text=True, check=True).stdout.strip()
    except (OSError, subprocess.CalledProcessError):
        return None


def tally(cases):
    t = Counter(designed=len(cases))
    for c in cases:
        t["automated"] += c["design"] in ("automated", "partly automated")
        t["executed"] += c["executed"]
        t["passed"] += c["result"] == "pass"
        t["failed"] += c["result"] in ("fail", "error")
        t["not automated"] += c["result"] in ("not automated", "infeasible")
        t["not run"] += c["result"] in ("skipped", "test not found")
    return t


TALLY_COLS = ("designed", "automated", "executed", "passed", "failed", "not automated", "not run")


def build(root):
    bb_text = (root / "qa/test-design/black-box.md").read_text(encoding="utf-8")
    wb_text = (root / "qa/test-design/white-box.md").read_text(encoding="utf-8")
    bb_all, summary, warnings = parse_black_box(bb_text)
    bb = [c for c in bb_all if c["kind"] == "BB"]
    qr = [c for c in bb_all if c["kind"] == "QR"]
    wb, design_vg, design_cov = parse_white_box(wb_text)

    index, parent = defaultdict(list), {}
    for path in sorted((root / "src/test/java").rglob("*.java")):
        text = path.read_text(encoding="utf-8")
        index[path.stem] += index_source(path.stem, text)
        parent.update(EXTENDS.findall(text))
    for cls in list(parent):  # inherited test methods run under the subclass's name
        sup = parent.get(cls)
        while sup in index:
            index[cls] += [dict(e, cls=cls) for e in index[sup]]
            sup = parent.get(sup)
    xml_files = [f for d in RESULT_DIRS for f in sorted((root / d).glob("*.xml"))]
    if not any(f.parent.name == "test" for f in xml_files):
        sys.exit("No JUnit XML under build/test-results/test: run ./gradlew test first.")
    results, suite_time, stamps, qr_runs = [], 0.0, [], 0
    for f in xml_files:
        suite = ET.parse(f).getroot()
        suite_time += float(suite.get("time") or 0)
        stamps.append(suite.get("timestamp", ""))
        parsed = parse_junit(suite)
        qr_runs += len(parsed) if f.parent.name == "qrEvidence" else 0
        results += parsed
    by_method, by_class, unassigned, ambiguous = assign(results, index)
    for case in bb + qr + wb:
        evaluate(case, index, by_method, by_class)
    cited = {id(r) for c in bb + qr + wb for r in c["runs"]}

    head = git(root, "rev-parse", "--short", "HEAD") or "unknown"
    dirty = git(root, "status", "--porcelain", "--untracked-files=no")
    st = Counter(r["status"] for r in results)
    L = ["# MicroLend - Test execution data (generated)", "",
         "<!-- GENERATED by qa/tools/test_execution_report.py; do not edit by hand. Regenerate after the final build:",
         "       ./gradlew clean build coverageGate",
         "       ./gradlew pitest                              (mutation results, if configured)",
         "       ./gradlew qrEvidence                          (QR-01 and QR-06 at volume, if the task exists)",
         "       python qa/tools/test_execution_report.py",
         "     Inputs: build/test-results/test/*.xml, build/test-results/qrEvidence/*.xml (optional),",
         "     build/reports/jacoco/test/jacocoTestReport.xml,",
         "     build/reports/pitest/mutations.xml (optional), qa/test-design/*.md, src/test/java. -->", "",
         f"**Build under test:** commit `{head}`"
         + (" with uncommitted changes to tracked files" if dirty else "")
         + f"; tests executed {min(stamps)} to {max(stamps)} (JUnit XML timestamps); generated {datetime.date.today()}.", "",
         "#### Whole-suite results (JUnit XML)", "",
         table(["Tests", "Passed", "Failed", "Errors", "Skipped", "Time (s)", "Test classes", "XML suites (incl. nested)"],
               [[len(results), st["pass"], st["fail"], st["error"], st["skipped"], f"{suite_time:.1f}",
                 len({r['cls'] for r in results}), len(xml_files)]]), "",
         f"Of these, {qr_runs} come from `./gradlew qrEvidence` (`build/test-results/qrEvidence`)"
         + ("." if qr_runs else "; that task's results were not present."), "",
         f"{len(cited)} of the {len(results)} executed test cases are cited by a designed case below.", "",
         "#### Designed cases against the build", "",
         table(["Design", *(c.capitalize() for c in TALLY_COLS)],
               [[label, *(tally(cs)[k] for k in TALLY_COLS)] for label, cs in
                (("Black-box EP/BVA cases (`black-box.md`)", bb), ("Quality-requirement checks (`black-box.md` section 8)", qr),
                 ("White-box basis paths (`white-box.md`)", wb), ("**Total**", bb + qr + wb))]), "",
         "*Executed*: at least one JUnit run of the automating test(s). *Result* is the worst of those runs "
         "(error > fail > skipped > pass); a parameterised test is narrowed to the rows whose name carries the case ID. "
         "*Not run*: automated in the design, but no result was found for the named test.", ""]

    # cross-checks against the design documents' own counts
    checks = []
    by_section = defaultdict(list)
    for c in bb:
        by_section[section_key(c["section"])].append(c)
    for label, n_cases, n_auto in summary:
        cs = bb if label == "Total" else by_section.get(section_key(label), [])
        got_auto = sum(c["design"] in ("automated", "partly automated") for c in cs)
        if (len(cs), got_auto) != (n_cases, n_auto):
            checks.append(f"black-box.md section 9, row {label}: states {n_cases} cases / {n_auto} automated; "
                          f"the tables hold {len(cs)} / {got_auto}.")
    for meth, vg in design_vg.items():
        n = sum(p["method"] == meth for p in wb)
        if n != vg:
            checks.append(f"white-box.md `{meth}`: V(G) {vg} but {n} basis paths listed.")
    checks += warnings
    checks += [f"{c['id']}: status text not recognised" for c in bb + qr + wb if c["design"] == "unknown"]
    checks += [f"{c['id']}: automating test {m}" for c in bb + qr + wb for m in c["missing"]]
    L += ["#### Cross-check against the design documents", ""]
    L += [f"- {c}" for c in checks] or ["- No disagreement: the parsed case counts match each design document's own summary, "
                                        "every basis-path set has V(G) paths, and every named test was found and run."]
    L += [""]

    L += ["#### Exceptions: cases not passing or not fully automated", ""]
    exc = [c for c in bb + qr + wb if is_exception(c)]
    L += [table(["Case", "Requirement", "Result", "Reason"],
                [[c["id"] + (f" (`{c['method']}`)" if c["kind"] == "WB" else ""), ", ".join(c["reqs"]) or "-",
                  result_text(c), reason(c)] for c in exc]) if exc else "None: every designed case passed.", ""]

    per = defaultdict(list)
    for c in bb + qr + wb:
        for r in c["reqs"] or ["(none stated)"]:
            per[r].append(c)
    order = sorted((r for r in per if r != "(none stated)"), key=req_sort_key) + (["(none stated)"] if "(none stated)" in per else [])

    def rollup(keys):
        return table(["Requirement", *(c.capitalize() for c in TALLY_COLS)],
                     [[r, *(tally(per[r])[k] for k in TALLY_COLS)] for r in keys])
    L += ["#### Per-requirement roll-up (FR, QR, C)", "",
          "Black-box cases, quality-requirement checks and white-box paths together; a case counts once for each requirement it traces to.", "",
          rollup([r for r in order if not r.startswith("BR-")]), ""]

    # coverage
    jacoco = root / "build/reports/jacoco/test/jacocoTestReport.xml"
    L += ["#### Coverage (JaCoCo)", ""]
    if jacoco.exists():
        jr = ET.parse(jacoco).getroot()
        rows = []
        for p in sorted(jr.findall("package"), key=lambda p: pkg_name(p.get("name"))):
            k = counters(p)
            rows.append([f"`{pkg_name(p.get('name'))}`", *(f"{k.get(t, (0, 0))[0]} / {k.get(t, (0, 0))[1]} ({pct(*k.get(t, (0, 0)))})"
                                                          for t in ("LINE", "BRANCH", "METHOD"))])
        k = counters(jr)
        rows.append(["**Total**", *(f"**{k[t][0]} / {k[t][1]} ({pct(*k[t])})**" for t in ("LINE", "BRANCH", "METHOD"))])
        L += [table(["Package", "Lines", "Branches", "Methods"], rows), "",
              f"Branch gate (`coverageGate`, minimum 60%): measured {pct(*k['BRANCH'])}, "
              + ("met." if k["BRANCH"][1] and k["BRANCH"][0] / k["BRANCH"][1] >= 0.60 else "**not met**."), "",
              "**White-box methods, measured on this build:**", ""]
        wrows = []
        for meth, vg in design_vg.items():
            mc = method_coverage(jr, meth)
            wrows.append([f"`{meth}`", vg, mc["COMPLEXITY_t"] or "n/a",
                          f"{mc['BRANCH_c']} / {mc['BRANCH_t']}" if mc["BRANCH_t"] else "no branches",
                          design_cov.get(meth, "-")])
        L += [table(["Method", "V(G) (design)", "JaCoCo complexity", "Branches covered (measured)", "Branches (design document)"], wrows), ""]
    else:
        L += ["Coverage results were not available: `build/reports/jacoco/test/jacocoTestReport.xml` was not found.", ""]

    # mutation
    pit = root / "build/reports/pitest/mutations.xml"
    L += ["#### Mutation testing (PIT)", ""]
    if pit.exists():
        mp = parse_mutations(ET.parse(pit).getroot())
        known = ("KILLED", "SURVIVED", "NO_COVERAGE", "TIMED_OUT")
        rows, tot = [], Counter()
        for pkg in sorted(mp):
            tot.update(mp[pkg])
        for name, c in [(f"`{p}`", mp[p]) for p in sorted(mp)] + [("**Total**", tot)]:
            n, det = sum(c.values()), c["KILLED"] + c["TIMED_OUT"]
            rows.append([name, n, *(c[s] for s in known), n - sum(c[s] for s in known),
                         pct(det, n), pct(det, n - c["NO_COVERAGE"])])
        L += [table(["Package", "Mutants", "Killed", "Survived", "No coverage", "Timed out", "Other",
                     "Mutation score", "Test strength"], rows), "",
              "Mutation score = (killed + timed out) / mutants; test strength = (killed + timed out) / (mutants - no coverage).", ""]
    else:
        L += ["Mutation results were not available: `build/reports/pitest/mutations.xml` was not found when this file was generated.", ""]

    # full detail, kept in the repository but out of the PDF
    L += ["<!-- pdf:skip -->", "", "#### Per-business-rule roll-up (BR)", "", rollup([r for r in order if r.startswith("BR-")]), "",
          "#### All black-box cases", "",
          table(["Case", "Requirement", "Design", "Automating test(s)", "Runs", "Result"],
                [[c["id"], ", ".join(c["reqs"]) or "-", c["design"], ref_text(c), len(c["runs"]), result_text(c)] for c in bb]), "",
          "#### Quality-requirement checks", "",
          table(["Check", "Design", "Automating test(s)", "Runs", "Result"],
                [[c["id"], c["design"], ref_text(c), len(c["runs"]), result_text(c)] for c in qr]), "",
          "#### White-box basis paths", "",
          table(["Method", "Path", "Requirement", "Automating test(s)", "Runs", "Result"],
                [[f"`{c['method']}`", c["path"], ", ".join(c["reqs"]), ref_text(c), len(c["runs"]), result_text(c)] for c in wb]), "",
          "#### JUnit test cases not mapped to a test method", ""]
    odd = [[r["classname"], r["name"], "no source method"] for r in unassigned] + \
          [[r["classname"], r["name"], "matches more than one method"] for r in ambiguous]
    L += [table(["Class", "Test case", "Problem"], odd) if odd else "None: every JUnit test case maps to exactly one test method.",
          "", "<!-- /pdf:skip -->", ""]

    stats = {"bb": tally(bb), "qr": tally(qr), "wb": tally(wb), "tests": len(results), "status": st,
             "unassigned": len(unassigned), "ambiguous": len(ambiguous), "checks": checks,
             "exceptions": [(c["id"], result_text(c)) for c in exc]}
    return "\n".join(L), stats


# ---------------------------------------------------------------- self-test

def self_test():
    bb_md = "\n".join([
        "### 3.5 FR-05 - rule order (BR-08) - TC-ORG-05", "",
        "<!-- pdf:skip -->",
        "| TC | Input | Covers | Status |", "|---|---|---|---|",
        "| TC-ORG-05.1 to .2 | x | EC-25, C-02 | automated `EvalTest#a`, `#b` |",
        "| TC-ORG-05.3 | y | EC-26 | designed; see `EvalTest#a` |",
        "<!-- /pdf:skip -->", "",
        "### 7.3 FR-30 and FR-32 - reports (BR-36 to BR-37) - TC-REP-03, TC-REP-04", "",
        "| TC | Input | Expected | Status |", "|---|---|---|---|",
        "| TC-REP-04.1 | r | csv | partly automated: `RowTest` |", "",
        "| Requirement | BR | Test cases | Automated |", "|---|---|---|---|",
        "| FR-05 | BR-08 | 3 | 2 |", "| **Total** | | **4** | **3** |",
    ])
    cases, summary, warnings = parse_black_box(bb_md)
    assert [c["id"] for c in cases] == ["TC-ORG-05.1", "TC-ORG-05.2", "TC-ORG-05.3", "TC-REP-04.1"], cases
    assert cases[0]["refs"] == [("EvalTest", "a")] and cases[1]["refs"] == [("EvalTest", "b")]
    assert cases[0]["reqs"] == ["FR-05", "C-02", "BR-08"] and cases[2]["design"] == "designed"
    assert cases[3]["reqs"] == ["FR-32", "BR-36", "BR-37"] and cases[3]["refs"] == [("RowTest", None)]
    assert summary == [("FR-05", 3, 2), ("Total", 4, 3)] and not warnings

    java = '''
        @Test
        @DisplayName("a \\"quoted\\" name")
        void a() {}
        @ParameterizedTest(name = "{0}: value {1}")
        @CsvSource({"TC-ORG-05.2, 1", "other, 2"})
        void b(String id, int v) {}
        @Test
        @DisplayName("joined "
            + "name")
        void c() {}
        @Test
        void d() {}
        @RepeatedTest(value = RUNS, name = "QR-06 run {currentRepetition} of {totalRepetitions}")
        @Tag("qr-evidence")
        @DisplayName("fifty runs")
        void e() {}
        @RepeatedTest(3)
        void f() {}
    '''
    index = {"EvalTest": index_source("EvalTest", java)}
    xml = ET.fromstring(
        '<testsuite><testcase classname="p.EvalTest" name="a &quot;quoted&quot; name"/>'
        '<testcase classname="p.EvalTest$Inner" name="TC-ORG-05.2: value 1"><failure message="x"/></testcase>'
        '<testcase classname="p.EvalTest$Inner" name="other: value 2"/>'
        '<testcase classname="p.EvalTest" name="joined name"><skipped/></testcase>'
        '<testcase classname="p.EvalTest" name="d()"/>'
        '<testcase classname="p.EvalTest" name="QR-06 run 1 of 50"/>'
        '<testcase classname="p.EvalTest" name="QR-06 run 2 of 50"/>'
        '<testcase classname="p.EvalTest" name="repetition 1 of 3"/>'
        '<testcase classname="p.EvalTest" name="mystery"/></testsuite>')
    by_method, by_class, unassigned, ambiguous = assign(parse_junit(xml), index)
    assert [r["name"] for r in unassigned] == ["mystery"] and not ambiguous
    assert len(by_method[("EvalTest", "b")]) == 2 and by_method[("EvalTest", "c")][0]["status"] == "skipped"
    assert len(by_method[("EvalTest", "d")]) == 1
    assert len(by_method[("EvalTest", "e")]) == 2, "@RepeatedTest(name = ...) runs map to their method"
    assert len(by_method[("EvalTest", "f")]) == 1, "@RepeatedTest with the default name"
    r = [evaluate(c, index, by_method, by_class) for c in cases]
    assert (r[0]["result"], r[1]["result"], r[2]["result"]) == ("pass", "fail", "not automated")
    assert len(r[1]["runs"]) == 1, "parameterised rows narrow to the case ID"
    assert r[3]["result"] == "test not found" and "class not in" in r[3]["missing"][0]

    wb_md = "\n".join([
        "| Method | Requirement | Why |", "|---|---|---|", "| `Alloc.go(int)` | FR-13 (BR-18) | key |", "",
        "| Method | P | V(G) = E - N + 2 | Branch coverage (JaCoCo) |", "|---|---|---|---|", "| `Alloc.go` | 1 | **3** | 2 / 2 |", "",
        "## 2. `Alloc.go`", "",
        "| Path | Expected | Automated in `EvalTest` |", "|---|---|---|",
        "| BP-1 | ok | `a`, `Inner.b` |", "| BP-2 | **Infeasible.** | n/a |", "| BP-3 | x | **Not automated** |",
    ])
    paths, vg, cov = parse_white_box(wb_md)
    assert [p["design"] for p in paths] == ["automated", "infeasible", "not automated"]
    assert paths[0]["refs"] == [("EvalTest", "a"), ("EvalTest", "b")] and paths[0]["reqs"] == ["FR-13", "BR-18"]
    assert vg == {"Alloc.go": 3} and cov == {"Alloc.go": "2 / 2"}
    pm = parse_mutations(ET.fromstring(
        '<mutations><mutation detected="true" status="KILLED"><mutatedClass>pk.edu.giki.microlend.ledger.A</mutatedClass></mutation>'
        '<mutation detected="false" status="NO_COVERAGE"><mutatedClass>pk.edu.giki.microlend.ledger.B</mutatedClass></mutation></mutations>'))
    assert pm == {"ledger": Counter(KILLED=1, NO_COVERAGE=1)}, pm
    assert expand_ids("TC-LED-08.1, .2") == ["TC-LED-08.1", "TC-LED-08.2"]
    assert req_ids("FR-29 (BR-36 to BR-38)") == ["FR-29", "BR-36", "BR-37", "BR-38"]
    print("self-test passed")


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--root", type=Path, default=ROOT, help="repository root (default: this script's repository)")
    ap.add_argument("--out", default=OUT, help=f"output path relative to the root (default: {OUT})")
    ap.add_argument("--self-test", action="store_true", help="run the parser self-check and exit")
    args = ap.parse_args()
    if args.self_test:
        self_test()
        return
    text, s = build(args.root)
    (args.root / args.out).write_text(text, encoding="utf-8", newline="\n")
    print(f"wrote {args.out}")
    print(f"JUnit: {s['tests']} tests, {dict(s['status'])}; unmapped {s['unassigned']}, ambiguous {s['ambiguous']}")
    for label in ("bb", "qr", "wb"):
        print(f"{label}: " + ", ".join(f"{k} {s[label][k]}" for k in TALLY_COLS))
    print(f"exceptions: {len(s['exceptions'])}; cross-check findings: {len(s['checks'])}")
    for c in s["checks"]:
        print("  - " + c.encode("ascii", "replace").decode())


if __name__ == "__main__":
    main()
