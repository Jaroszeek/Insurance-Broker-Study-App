"""Build data/questions.json (final records, PROMPT.md format) and the prepackaged Room database
app/src/main/assets/databases/questions.db from questions_merged.json + data/explanations/batch_XXXX.json.
Schema comes from Room's exported schema (app/schemas/...QuestionDatabase/<version>.json), so Room's validation passes.
Usage: build_db.py [--allow-missing]   (--allow-missing: development build with placeholder explanations)"""
import glob, json, os, re, sqlite3, sys, time

ALLOW_MISSING = "--allow-missing" in sys.argv
STATUSES = {"confirmed", "changed_by_law", "obsolete", "key_disputed", "needs_review"}
SCHEMA_DIR = "app/schemas/pl.brokerstudy.app.data.QuestionDatabase"
OUT_DB = "app/src/main/assets/databases/questions.db"

merged = json.load(open("data/questions_merged.json", encoding="utf-8"))
topics = json.load(open("data/topics.json", encoding="utf-8"))
manifest = json.load(open("data/manifest.json", encoding="utf-8"))

expl = {}
for p in sorted(glob.glob("data/explanations/batch_*.json")):
    if int(re.search(r"batch_(\d+)", p).group(1)) >= 9000 and not ALLOW_MISSING:   # stage-6 samples; the full run redoes them
        continue
    for x in json.load(open(p, encoding="utf-8"))["questions"]:
        expl[x["id"]] = x

errors, final = [], []
# Own practice questions (ids a_...) for topics without KNF questions: no occurrences, never in exams. See make_authored.py.
AUTHORED = json.load(open("data/authored/questions.json", encoding="utf-8")) if os.path.exists("data/authored/questions.json") else []
for a in AUTHORED:
    expl[a["id"]] = a
merged = merged + [{k: a[k] for k in ("id", "occurrences", "topic", "text", "options", "shuffleOptions", "officialOptionId")} for a in AUTHORED]
for q in merged:
    e = expl.get(q["id"])
    if e is None:
        if not ALLOW_MISSING:
            errors.append(f"{q['id']}: brak wyjaśnienia"); continue
        e = {"currentOptionId": q["officialOptionId"] or q["options"][0]["id"], "status": "needs_review",
             "statusNote": "Wersja robocza – wyjaśnienie w przygotowaniu.",
             "explanation": {"summary": "Wyjaśnienie w przygotowaniu.", "whyCorrect": "Wyjaśnienie w przygotowaniu.",
                             "whyOthersWrong": {}, "sources": []}, "lawChange": None}
    if e["status"] not in STATUSES:
        errors.append(f"{q['id']}: zły status {e['status']}")
    if e.get("officialOptionId", q["officialOptionId"]) != q["officialOptionId"]:
        errors.append(f"{q['id']}: officialOptionId zmieniony!")
    ids = {o["id"] for o in q["options"]}
    if e["currentOptionId"] not in ids:
        errors.append(f"{q['id']}: currentOptionId {e['currentOptionId']} spoza opcji")
    x = e["explanation"] or {}
    if not ALLOW_MISSING and e["status"] != "obsolete":
        if not x.get("summary") or not x.get("whyCorrect") or set(x.get("whyOthersWrong", {})) != ids - {e["currentOptionId"]}:
            errors.append(f"{q['id']}: niekompletne wyjaśnienie")
    rec = dict(q)
    rec.update({"currentOptionId": e["currentOptionId"], "status": e["status"], "statusNote": e.get("statusNote"),
                "explanation": {"summary": x.get("summary", ""), "whyCorrect": x.get("whyCorrect", ""),
                                "whyOthersWrong": x.get("whyOthersWrong", {}),
                                "sources": [{k: s.get(k) for k in ("act", "provision", "url", "checkedOn")} for s in x.get("sources", [])]},
                "lawChange": e.get("lawChange")})
    final.append(rec)

if errors:
    print(f"BŁĘDY ({len(errors)}):"); [print("  ", m) for m in errors[:50]]
    sys.exit(1)

json.dump(final, open("data/questions.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)

# ---- database ----
version = max(int(os.path.splitext(os.path.basename(p))[0]) for p in glob.glob(f"{SCHEMA_DIR}/*.json"))
schema = json.load(open(f"{SCHEMA_DIR}/{version}.json", encoding="utf-8"))["database"]
os.makedirs(os.path.dirname(OUT_DB), exist_ok=True)
if os.path.exists(OUT_DB):
    os.remove(OUT_DB)
db = sqlite3.connect(OUT_DB)
for ent in schema["entities"]:
    db.execute(ent["createSql"].replace("${TABLE_NAME}", ent["tableName"]))
    for idx in ent.get("indices", []):
        db.execute(idx["createSql"].replace("${TABLE_NAME}", ent["tableName"]))
for sql in schema["setupQueries"]:
    db.execute(sql)
db.execute(f"PRAGMA user_version = {version}")

for r in final:
    x = r["explanation"]
    db.execute("INSERT INTO questions (id, topic, text, shuffleOptions, officialOptionId, currentOptionId, status, statusNote, summary, whyCorrect, sourcesJson, lawChangeJson, newestExamDate) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
               (r["id"], r["topic"], r["text"], int(r["shuffleOptions"]), r["officialOptionId"], r["currentOptionId"], r["status"], r["statusNote"],
                x["summary"], x["whyCorrect"], json.dumps(x["sources"], ensure_ascii=False),
                json.dumps(r["lawChange"], ensure_ascii=False) if r.get("lawChange") else None,
                max((o["examDate"] for o in r["occurrences"]), default="")))
    for o in r["options"]:
        db.execute("INSERT INTO options (questionId, optionId, text, whyWrong) VALUES (?,?,?,?)",
                   (r["id"], o["id"], o["text"], None if o["id"] == r["currentOptionId"] else x["whyOthersWrong"].get(o["id"])))
    for oc in r["occurrences"]:
        db.execute("INSERT INTO occurrences (examDate, examSet, number, questionId, officialLetter, optionOrder) VALUES (?,?,?,?,?,?)",
                   (oc["examDate"], oc["set"], oc["number"], r["id"], oc["officialLetter"], ",".join(oc["optionOrder"])))
for i, t in enumerate(topics["topics"]):
    db.execute("INSERT INTO topics (code, name, position) VALUES (?,?,?)", (t["id"], t["name"], i))
dates = sorted({f["examDate"] for f in manifest["files"]})
checked = sorted({s["checkedOn"] for r in final for s in r["explanation"]["sources"] if s.get("checkedOn")})
meta = {"knfUrl": manifest["source"], "legalStatusDate": checked[-1] if checked else time.strftime("%Y-%m-%d"),
        "questionCount": str(len(final) - len(AUTHORED)), "authoredCount": str(len(AUTHORED)), "sessionRange": f"sesje {dates[0][:4]}–{dates[-1][:4]}", "builtOn": time.strftime("%Y-%m-%d")}
for k, v in meta.items():
    db.execute("INSERT INTO meta (key, value) VALUES (?,?)", (k, v))
db.commit()
db.execute("VACUUM")
db.close()
stat = {}
for r in final:
    stat[r["status"]] = stat.get(r["status"], 0) + 1
print(f"{len(final)} pytań, statusy: {stat}, baza: {OUT_DB} ({os.path.getsize(OUT_DB) // 1024} KB), wersja schematu {version}")
