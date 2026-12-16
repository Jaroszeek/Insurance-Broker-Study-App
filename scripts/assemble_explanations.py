"""Assemble final explanation batches from workflow drafts (Stage 6/8).
Status is decided here, by script, from the drafts (blind writer vs KNF key / second solver, reconcile,
checker rounds, second law checker). officialOptionId is never changed.
Usage: assemble_explanations.py [batch_no ...]   (default: all batches with an input file)
Writes data/explanations/batch_XXXX.json and prints a summary; exit 1 if any batch is incomplete/invalid."""
import glob, json, os, re, sys

DR = "data/explanations/drafts"
merged = {q["id"]: q for q in json.load(open("data/questions_merged.json", encoding="utf-8"))}
LETTER = re.compile(r"(?i)\b(odpowied[źz]\w*|odp\.|wariant\w*|opcj\w*|liter\w*)\s*\(?[A-D]\)?(?![\wąćęłńóśźż])|"
                    r"(?<![\wąćęłńóśźż])[A-D]\)\s|\b(pierwsz\w+|drug\w+|trzeci\w*|czwart\w+|ostatni\w*)\s+odpowied")

_texts = {}
def law_text(slug):
    if slug not in _texts:
        parts = glob.glob(f"research/law/{slug}/text.txt") + glob.glob(f"research/law/{slug}/amendments/*.txt")
        _texts[slug] = "\n".join(open(p, encoding="utf-8").read() for p in parts)
    return _texts[slug]

def cite_lint(src):
    """Deterministic check that a cited article/paragraph exists in the library text of the cited act."""
    out = []
    for x in src:
        slug, prov = x.get("slug"), x.get("provision") or ""
        if not slug:
            if re.search(r"isap|eli\.gov|eur-lex|sejm\.gov", x.get("url") or ""):
                out.append(f"źródło bez slug: {x.get('act')}")
            continue
        if not os.path.isdir(f"research/law/{slug}"):
            out.append(f"nieznany slug {slug}"); continue
        t = law_text(slug)
        a = re.search(r"(?i)\bart(?:ykuł|\.)\s*(\d+[a-z]?)", prov)
        par = re.search(r"§\s*(\d+[a-z]?)", prov)
        if a:
            n = a.group(1)
            if not re.search(rf"(?:Art\.\s*{n}\.|Artykuł\s+{n}\b)", t):
                out.append(f"nie znaleziono art. {n} w {slug}")
        elif par:
            n = par.group(1)
            if not re.search(rf"§\s*{n}\.", t):
                out.append(f"nie znaleziono § {n} w {slug}")
    return out

def load(b, kind):
    p = f"{DR}/batch_{b:04d}.{kind}.json"
    return json.load(open(p, encoding="utf-8")) if os.path.exists(p) else None

def by_id(doc, key="questions"):
    return {x["id"]: x for x in (doc or {}).get(key, [])}

def validate(q, expl, final):
    errs = []
    if not expl:
        return ["brak wyjaśnienia"]
    for f in ("summary", "whyCorrect"):
        if not (expl.get(f) or "").strip():
            errs.append(f"puste {f}")
    others = {o["id"] for o in q["options"]} - {final}
    wow = expl.get("whyOthersWrong") or {}
    if set(wow) != others or not all((wow[k] or "").strip() for k in wow):
        errs.append(f"whyOthersWrong ma {sorted(wow)} zamiast {sorted(others)}")
    src = expl.get("sources") or []
    if not src or not all(s.get("url") and s.get("act") and s.get("checkedOn") for s in src):
        errs.append("źródła niekompletne")
    text = " ".join([expl.get("summary", ""), expl.get("whyCorrect", "")] + list(wow.values()))
    return errs

def lint(expl):
    out = []
    if not expl:
        return out
    text = " ".join([expl.get("summary", ""), expl.get("whyCorrect", "")] + list((expl.get("whyOthersWrong") or {}).values()))
    m = LETTER.search(text)
    if m:
        out.append(f"możliwe odwołanie do litery/pozycji: '{m.group(0)}'")
    return out + cite_lint(expl.get("sources") or [])

def assemble(b):
    inp = json.load(open(f"data/explanations/input/batch_{b:04d}.json", encoding="utf-8"))
    W = by_id(load(b, "writer"))
    S2 = {a["id"]: a for a in (load(b, "solver2") or {}).get("answers", [])}
    R = by_id(load(b, "reconcile"))
    fixes = [by_id(load(b, f"fix{r}")) for r in (1, 2)]
    checks = [{x["id"]: x for x in (load(b, f"check{r}") or {}).get("results", [])} for r in (1, 2, 3)]
    LC = {x["id"]: x for x in (load(b, "lawcheck") or {}).get("results", [])}
    out, problems = [], []
    for qi in inp["questions"]:
        qid = qi["id"]; q = merged[qid]; key = q["officialOptionId"]
        w = W.get(qid)
        if not w:
            problems.append(f"{qid}: brak odpowiedzi piszącego"); continue
        wa = w["answerOptionId"]; s2 = S2.get(qid, {}).get("optionId")
        disputed = (key and wa != key) or (not key and s2 and wa != s2)
        final, expl, verdict, law_change, notes = wa, w.get("explanation"), None, None, []
        if disputed:
            r = R.get(qid)
            if r:
                final, expl, verdict, law_change = r["finalOptionId"], r.get("explanation"), r.get("verdict"), r.get("lawChange")
                if r.get("notes"):
                    notes.append(r["notes"])
            else:
                verdict = "uncertain"
        answer_changed_by_fix = False
        for fx in fixes:
            if qid in fx:
                if fx[qid].get("finalOptionId") and fx[qid]["finalOptionId"] != final:
                    answer_changed_by_fix = True
                final = fx[qid].get("finalOptionId") or final
                expl = fx[qid].get("explanation") or expl
        last = None
        for c in checks:
            if qid in c:
                last = c[qid]
        checked_ok = bool(last and last.get("ok"))
        # status
        if not checked_ok:
            status = "needs_review"
            notes.append("Sprawdzający nie potwierdził wyjaśnienia po 2 rundach poprawek: " + (last or {}).get("problems", "brak kontroli"))
        elif key:
            if not disputed:
                status = "confirmed" if final == key else "needs_review"
                if final != key:
                    notes.append("Po poprawkach odpowiedź różni się od klucza KNF bez udokumentowanej zmiany prawa.")
            elif verdict == "key_correct":
                status = "confirmed" if final == key else "needs_review"
            elif verdict in ("law_changed", "obsolete"):
                lc = LC.get(qid)
                want = "changed_by_law" if verdict == "law_changed" else "obsolete"
                if lc and lc.get("agree") and lc.get("status") == want and law_change:
                    status = want
                    notes.append("Drugi niezależny sprawdzający: " + lc.get("notes", ""))
                else:
                    status = "needs_review"
                    notes.append("Zmiana prawa niepotwierdzona przez drugiego sprawdzającego: " + (lc or {}).get("notes", "brak drugiej kontroli"))
            elif verdict == "key_disputed":
                status = "key_disputed"
                notes.append("Klucz KNF odczytano ze skanu trzema niezależnymi metodami (piksele + 2 odczyty wizualne) – to nie błąd odczytu.")
            else:
                status = "needs_review"
        else:
            if s2 is None:
                status = "needs_review"; notes.append("Brak drugiego niezależnego rozwiązania (KNF nie opublikowała klucza).")
            elif disputed or answer_changed_by_fix:
                status = "needs_review"; notes.append("Dwa niezależne rozwiązania różnią się (KNF nie opublikowała klucza).")
            elif "low" in (w.get("confidence"), S2.get(qid, {}).get("confidence")):
                status = "needs_review"; notes.append("Niska pewność odpowiedzi przy braku klucza KNF – źródła nie rozstrzygają jednoznacznie.")
            else:
                status = "confirmed"
        if status == "obsolete":
            final = key  # no option correct today; archival sessions use the KNF key
        errs = validate(q, expl, final) if status != "obsolete" else []
        if errs:
            problems.append(f"{qid}: " + "; ".join(errs))
        for l in lint(expl):
            LINTS.append(f"batch {b} {qid}: {l}")
        out.append({"id": qid, "officialOptionId": key, "currentOptionId": final, "status": status,
                    "statusNote": " ".join(n for n in notes if n) or None, "explanation": expl, "lawChange": law_change,
                    "review": {"writer": wa, "writerConfidence": w.get("confidence"), "solver2": s2, "verdict": verdict,
                               "lastCheck": last and {k: last.get(k) for k in ("ok", "severity", "problems")}}})
    json.dump({"batch": b, "questions": out}, open(f"data/explanations/batch_{b:04d}.json", "w", encoding="utf-8"),
              ensure_ascii=False, indent=1)
    return out, problems

LINTS = []

if __name__ == "__main__":
    nos = [int(x) for x in sys.argv[1:]] or sorted(int(re.search(r"(\d{4})", p).group(1)) for p in glob.glob("data/explanations/input/batch_*.json"))
    allp, stat = [], {}
    for b in nos:
        try:
            out, pr = assemble(b)
        except Exception as e:
            allp.append(f"batch {b}: {e}"); continue
        allp += [f"batch {b} {p}" for p in pr]
        for x in out:
            stat[x["status"]] = stat.get(x["status"], 0) + 1
    print("statusy:", stat)
    print("lint (do przejrzenia):", len(LINTS))
    for l in LINTS:
        print("  ", l)
    print("problemy:", len(allp))
    for p in allp:
        print("  ", p)
    sys.exit(1 if allp else 0)
