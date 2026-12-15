"""Check manifest: unique SHA-256, 2 sets per session, and page-1 header (OCR) matches date/set."""
import json, subprocess, collections, re, os, tempfile
import pymupdf
TESS = r"C:\Program Files\Tesseract-OCR\tesseract.exe"
m = json.load(open("data/manifest.json", encoding="utf-8"))
files = m["files"]
sha = collections.Counter(f["sha256"] for f in files)
print("duplicate sha:", [s for s, c in sha.items() if c > 1])
sessions = collections.defaultdict(set)
for f in files: sessions[f["examDate"]].add(f["set"])
print("sessions:", len(sessions), "incomplete:", {d: s for d, s in sessions.items() if s != {"I", "II"}})
tmp = tempfile.mkdtemp()
for f in files:
    doc = pymupdf.open("data/pdf/" + f["file"])
    pix = doc[0].get_pixmap(dpi=200)
    img = os.path.join(tmp, "p1.png"); pix.save(img)
    txt = subprocess.run([TESS, img, "-", "-l", "pol", "--tessdata-dir", "tools/tessdata_best"], capture_output=True, text=True, encoding="utf-8").stdout
    head = " ".join(txt.split())[:400]
    f["page1Header"] = head
    y, mo, d = f["examDate"].split("-")
    date_ok = bool(re.search(rf"\b0?{int(d)}[.\-/ ]+0?{int(mo)}[.\-/ ]+{y}", head)) or bool(re.search(rf"{int(d)}\s+\w+\s+{y}", head))
    set_m = re.search(r"[Zz]estaw\w*\s*(?:nr\s*)?(II|I|1|2)\b", head)
    set_ok = set_m and set_m.group(1) in ({"I": ("I", "1"), "II": ("II", "2")}[f["set"]])
    f["page1Check"] = {"dateFound": date_ok, "setFound": bool(set_ok)}
    print(f["file"], "date" if date_ok else "DATE?", "set" if set_ok else "SET?", "|", head[:160])
json.dump(m, open("data/manifest.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
