"""Stage 5: build the law library in research/law/.
Polish acts: Sejm ELI API (latest consolidated text = newest "Inf. o tekście jednolitym", else the act itself),
amendments taking effect after the consolidated text's legal-status date are listed and their texts fetched.
EU acts: EU Publications Office (Cellar), Polish XHTML; latest consolidated version via SPARQL when available.
Output per act: research/law/<slug>/text.txt (+ amendments/*.txt), meta.json; research/law/index.json, INDEX.md.
Usage: fetch_law.py [slug ...]"""
import json, os, re, sys, time, html, urllib.request, urllib.parse
import pymupdf

API = "https://api.sejm.gov.pl/eli/acts/"
UA = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"}
LAW = "research/law"
TODAY = time.strftime("%Y-%m-%d")

def get(url, accept=None, tries=3):
    for i in range(tries):
        try:
            h = dict(UA)
            if accept:
                h["Accept"] = accept; h["Accept-Language"] = "pol"
            with urllib.request.urlopen(urllib.request.Request(url, headers=h), timeout=120) as r:
                return r.read()
        except Exception as e:
            if i == tries - 1:
                raise
            time.sleep(3)

def meta(eli):
    return json.loads(get(API + eli))

def pdf_text(data):
    doc = pymupdf.open(stream=data, filetype="pdf")
    return "\n".join(p.get_text() for p in doc)

def html_text(data):
    s = data.decode("utf-8", "replace")
    s = re.sub(r"(?s)<(script|style|head)\b.*?</\1>", "", s)
    s = re.sub(r"<br\s*/?>|</p>|</div>|</li>|</tr>|</h\d>", "\n", s)
    s = html.unescape(re.sub(r"<[^>]+>", " ", s))
    s = re.sub(r"[ \t\xa0]+", " ", s)
    return re.sub(r"\n\s*\n+", "\n", s).strip()

def act_text(eli, m):
    if m.get("textHTML"):
        t = html_text(get(API + eli + "/text.html"))
        if len(t) > 500:
            return t, API + eli + "/text.html"
    if m.get("textPDF"):
        return pdf_text(get(API + eli + "/text.pdf")), API + eli + "/text.pdf"
    return "", None

def fetch_pl(slug, name, eli):
    m = meta(eli)
    refs = m.get("references", {})
    tjs = [r["id"] for r in refs.get("Inf. o tekście jednolitym", [])]
    tjs.sort(key=lambda x: (int(x.split("/")[1]), int(x.split("/")[2])), reverse=True)
    src_eli, src_meta = eli, m
    if tjs:
        src_eli = tjs[0]; src_meta = meta(src_eli)
    text, url = act_text(src_eli, src_meta)
    status_date = src_meta.get("legalStatusDate") or src_meta.get("announcementDate") or m.get("announcementDate")
    later = []
    for a in refs.get("Akty zmieniające", []):
        if a.get("date") and status_date and a["date"] > status_date:
            later.append(a)
    os.makedirs(f"{LAW}/{slug}/amendments", exist_ok=True)
    amend = []
    for a in sorted(later, key=lambda a: a["date"]):
        try:
            am = meta(a["id"]); at, aurl = act_text(a["id"], am)
        except Exception as e:
            am, at, aurl = {"title": f"(błąd pobrania: {e})"}, "", None
        fn = a["id"].replace("/", "_") + ".txt"
        if at:
            open(f"{LAW}/{slug}/amendments/{fn}", "w", encoding="utf-8").write(at)
        amend.append({"eli": a["id"], "title": am.get("title"), "effectiveDate": a["date"],
                      "status": am.get("status"), "url": f"https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=W{a['id'].replace('/', '').replace('DU', 'DU')}",
                      "textFile": f"amendments/{fn}" if at else None})
        time.sleep(0.5)
    open(f"{LAW}/{slug}/text.txt", "w", encoding="utf-8").write(text)
    in_force = m.get("inForce") == "IN_FORCE" or m.get("status") in ("obowiązujący", "akt posiada tekst jednolity")
    info = {"slug": slug, "name": name, "kind": "PL", "eli": eli, "title": m.get("title"),
            "displayAddress": m.get("displayAddress"), "status": m.get("status"), "inForce": in_force,
            "consolidatedText": src_eli if src_eli != eli else None,
            "consolidatedTitle": src_meta.get("title") if src_eli != eli else None,
            "legalStatusDate": status_date, "sourceUrl": url,
            "isapUrl": "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=W" + eli.replace("/", "").replace("DU", "DU") ,
            "eliUrl": "https://eli.gov.pl/eli/" + eli, "laterAmendments": amend, "textChars": len(text), "fetchedOn": TODAY}
    json.dump(info, open(f"{LAW}/{slug}/meta.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    return info

SPARQL = "https://publications.europa.eu/webapi/rdf/sparql"

def consolidated_versions(celex):
    base = "0" + celex[1:]
    q = f"""PREFIX cdm: <http://publications.europa.eu/ontology/cdm#>
SELECT DISTINCT ?c WHERE {{ ?w cdm:resource_legal_id_celex ?c . FILTER(STRSTARTS(STR(?c), "{base}-")) }}"""
    try:
        d = json.loads(get(SPARQL + "?" + urllib.parse.urlencode({"query": q, "format": "application/sparql-results+json"})))
        return sorted(b["c"]["value"] for b in d["results"]["bindings"])
    except Exception:
        return []

def eu_in_force(celex):
    q = f"""PREFIX cdm: <http://publications.europa.eu/ontology/cdm#>
SELECT ?f WHERE {{ ?w cdm:resource_legal_id_celex "{celex}"^^<http://www.w3.org/2001/XMLSchema#string> . ?w cdm:resource_legal_in-force ?f }}"""
    try:
        d = json.loads(get(SPARQL + "?" + urllib.parse.urlencode({"query": q, "format": "application/sparql-results+json"})))
        v = [b["f"]["value"] for b in d["results"]["bindings"]]
        return v[0] in ("true", "1") if v else None
    except Exception:
        return None

def ymd(c):
    d = c.split("-")[1]
    return f"{d[:4]}-{d[4:6]}-{d[6:]}"

def cellar(celex):
    for acc in ("application/xhtml+xml", "text/html"):
        try:
            t = html_text(get("http://publications.europa.eu/resource/celex/" + celex, accept=acc))
            if len(t) > 1000:
                return t
        except Exception:
            pass
    return pdf_text(get("http://publications.europa.eu/resource/celex/" + celex, accept="application/pdf"))

def fetch_eu(slug, name, celex, pub_date=None):
    versions = consolidated_versions(celex)
    current = [c for c in versions if ymd(c) <= TODAY]
    future = [c for c in versions if ymd(c) > TODAY]
    use, text = celex, None
    for c in reversed(current):          # newest consolidated version already applicable today
        try:
            text = cellar(c); use = c; break
        except Exception:
            continue
    if text is None:
        text = cellar(celex)
    os.makedirs(f"{LAW}/{slug}", exist_ok=True)
    open(f"{LAW}/{slug}/text.txt", "w", encoding="utf-8").write(text)
    later = [{"celex": c, "effectiveDate": ymd(c), "title": "wersja skonsolidowana z przyszłą datą stosowania",
              "url": f"https://eur-lex.europa.eu/legal-content/PL/TXT/?uri=CELEX:{c}"} for c in future]
    info = {"slug": slug, "name": name, "kind": "EU", "celex": celex, "consolidatedCelex": use if use != celex else None,
            "legalStatusDate": ymd(use) if use != celex else pub_date, "inForce": eu_in_force(celex),
            "sourceUrl": f"https://eur-lex.europa.eu/legal-content/PL/TXT/?uri=CELEX:{use}",
            "laterAmendments": later, "textChars": len(text), "fetchedOn": TODAY,
            "note": None if use != celex else "tekst pierwotny (brak wersji skonsolidowanej obowiązującej dziś)"}
    json.dump(info, open(f"{LAW}/{slug}/meta.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    return info

if __name__ == "__main__":
    reg = json.load(open(f"{LAW}/acts.json", encoding="utf-8"))
    only = set(sys.argv[1:])
    for a in reg:
        if only and a["slug"] not in only:
            continue
        try:
            info = fetch_pl(a["slug"], a["name"], a["eli"]) if a.get("eli") else fetch_eu(a["slug"], a["name"], a["celex"], a.get("pubDate"))
            print(f"{a['slug']}: {info.get('title') or info.get('celex')} | stan {info['legalStatusDate']} | "
                  f"obowiązuje={info['inForce']} | zmiany po t.j.: {len(info['laterAmendments'])} | {info['textChars']} zn.")
        except Exception as e:
            print(f"{a['slug']}: ERROR {e}")
        time.sleep(1)
