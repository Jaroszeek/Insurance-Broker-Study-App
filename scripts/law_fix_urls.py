"""Complete research/law/*/meta.json for Polish acts from the ELI API: ISAP URLs (from 'address'),
entry into force, repeal info and in-force status as of today; count amendments without a date."""
import glob, json, time, urllib.request
H = {"User-Agent": "Mozilla/5.0"}
TODAY = time.strftime("%Y-%m-%d")
cache = {}

def meta(eli):
    if eli not in cache:
        cache[eli] = json.loads(urllib.request.urlopen(urllib.request.Request("https://api.sejm.gov.pl/eli/acts/" + eli, headers=H), timeout=60).read())
        time.sleep(0.2)
    return cache[eli]

def isap(eli):
    return "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=" + meta(eli)["address"]

for f in glob.glob("research/law/*/meta.json"):
    m = json.load(open(f, encoding="utf-8"))
    if m["kind"] != "PL":
        continue
    d = meta(m["eli"])
    m["isapUrl"] = isap(m["eli"])
    if m.get("consolidatedText"):
        m["consolidatedIsapUrl"] = isap(m["consolidatedText"])
        m["consolidatedEliUrl"] = "https://eli.gov.pl/eli/" + m["consolidatedText"]
    for a in m.get("laterAmendments", []):
        a["url"] = "https://eli.gov.pl/eli/" + a["eli"]
        a["isapUrl"] = isap(a["eli"])
    refs = d.get("references", {})
    m["entryIntoForce"] = d.get("entryIntoForce")
    m["eliInForce"] = d.get("inForce")
    m["repeal"] = [{"kind": k, "eli": r["id"], "date": r.get("date")} for k, v in refs.items() if k in ("Akty uchylające", "Uchylenia wynikające z") or "uchylając" in k.lower() or "uznając" in k.lower() for r in v]
    m["undatedAmendments"] = [r["id"] for r in refs.get("Akty zmieniające", []) if not r.get("date")]
    repealed = [r for r in m["repeal"] if r["date"] and r["date"] <= TODAY]
    started = not m["entryIntoForce"] or m["entryIntoForce"] <= TODAY
    m["inForce"] = d.get("inForce") == "IN_FORCE" and started and not repealed or (d.get("status") in ("obowiązujący", "akt posiada tekst jednolity") and started and not repealed and d.get("inForce") is None)
    notes = []
    if not started:
        notes.append(f"wchodzi w życie {m['entryIntoForce']}")
    for r in m["repeal"]:
        if r["date"] and r["date"] > TODAY:
            notes.append(f"uchylany z dniem {r['date']} ({r['eli']})")
        elif r["date"]:
            notes.append(f"uchylony z dniem {r['date']} ({r['eli']})")
    m["statusNote"] = "; ".join(notes) or None
    json.dump(m, open(f, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    if notes or m["undatedAmendments"]:
        print(m["slug"], "|", m["statusNote"], "| bez daty:", m["undatedAmendments"])
print("done")
