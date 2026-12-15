"""Fix ISAP URLs in research/law/*/meta.json using the 'address' field from the ELI API (e.g. WDU19640160093)."""
import glob, json, time, urllib.request
H = {"User-Agent": "Mozilla/5.0"}
cache = {}
def addr(eli):
    if eli not in cache:
        cache[eli] = json.loads(urllib.request.urlopen(urllib.request.Request("https://api.sejm.gov.pl/eli/acts/" + eli, headers=H), timeout=60).read()).get("address")
        time.sleep(0.2)
    return cache[eli]
for f in glob.glob("research/law/*/meta.json"):
    m = json.load(open(f, encoding="utf-8"))
    if m["kind"] != "PL":
        continue
    m["isapUrl"] = "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=" + addr(m["eli"])
    if m.get("consolidatedText"):
        m["consolidatedIsapUrl"] = "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=" + addr(m["consolidatedText"])
        m["consolidatedEliUrl"] = "https://eli.gov.pl/eli/" + m["consolidatedText"]
    for a in m.get("laterAmendments", []):
        a["url"] = "https://eli.gov.pl/eli/" + a["eli"]
        a["isapUrl"] = "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=" + addr(a["eli"])
    json.dump(m, open(f, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("fixed")
