"""Download insurance-broker test PDFs (sets I and II) one by one; write data/manifest.json."""
import hashlib, json, re, time, urllib.request, os
import pymupdf

links = json.load(open("research/knf_links.json", encoding="utf-8"))["links"]
UA = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"}
os.makedirs("data/pdf", exist_ok=True)
old = {e["file"]: e for e in json.load(open("data/manifest.json", encoding="utf-8"))["files"]} if os.path.exists("data/manifest.json") else {}
files = []
for l in links:
    h = l["heading"]
    if not re.search(r"Ubezpieczeniowych", h):  # skip reinsurance
        continue
    d, m, y = map(int, re.search(r"(\d{1,2})-(\d{1,2})-(\d{4})", h).groups())
    date = f"{y:04d}-{m:02d}-{d:02d}"
    s = re.search(r"Zestaw\s+(I{1,2})\b", l["linkText"]).group(1)
    name = f"{date}_{s}.pdf"; path = f"data/pdf/{name}"
    if not os.path.exists(path):
        req = urllib.request.Request(l["url"], headers=UA)
        data = urllib.request.urlopen(req, timeout=120).read()
        open(path, "wb").write(data)
        time.sleep(2)
    data = open(path, "rb").read()
    doc = pymupdf.open(path)
    textChars = sum(len(p.get_text().strip()) for p in doc)
    files.append({"examDate": date, "set": s, "file": name, "url": l["url"], "linkText": l["linkText"],
                  "sha256": hashlib.sha256(data).hexdigest(), "bytes": len(data), "pages": doc.page_count,
                  "textLayerChars": textChars})
    print(name, doc.page_count, "pages", textChars, "text chars")
json.dump({"source": "https://www.knf.gov.pl/dla_rynku/egzaminy/Brokerzy_ubezpieczeniowi_egzaminy/testy",
           "downloadedOn": time.strftime("%Y-%m-%d"), "files": files},
          open("data/manifest.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
