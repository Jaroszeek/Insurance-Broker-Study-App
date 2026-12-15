"""Re-evaluate page-1 headers stored in manifest (date in ISO or DMY form; set number)."""
import json, re, datetime
m = json.load(open("data/manifest.json", encoding="utf-8"))
for f in m["files"]:
    h = f["page1Header"]
    dm = re.search(r"Data\s*:\s*(\d{4}-\d{2}-\d{2}|\d{2}-\d{2}-\d{4})", h)
    printed = None
    if dm:
        s = dm.group(1)
        printed = s if s[4] == "-" else f"{s[6:]}-{s[3:5]}-{s[:2]}"
    sm = re.search(r"ZESTAW\s*(1|2|I{1,2})\b", h, re.I)
    pset = {"1": "I", "2": "II"}.get(sm.group(1), sm.group(1)) if sm else None
    notes = []
    if printed and printed != f["examDate"]: notes.append(f"na skanie data {printed}, w nagłówku strony KNF {f['examDate']}")
    if pset and pset != f["set"]: notes.append(f"na skanie zestaw {pset}, link: zestaw {f['set']}")
    f["page1Check"] = {"printedDate": printed, "printedSet": pset, "notes": notes}
    print(f["file"], printed, pset, "; ".join(notes))
json.dump(m, open("data/manifest.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
