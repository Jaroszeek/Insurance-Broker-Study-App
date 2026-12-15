"""Parse the KNF tests page: assign each PDF link to the nearest preceding date heading.
Links with empty visible text (hidden duplicates of the 26.09.2023 file) are ignored."""
import html.parser, json, re, sys, urllib.parse

BASE = "https://www.knf.gov.pl"
raw = open("research/knf_testy.html", "rb").read()
for enc in ("utf-8", "cp1250", "iso-8859-2"):
    try:
        text = raw.decode(enc); break
    except UnicodeDecodeError:
        continue
print("encoding:", enc, file=sys.stderr)

class P(html.parser.HTMLParser):
    def __init__(self):
        super().__init__(); self.events = []; self.buf = None; self.href = None; self.tbuf = []
    def handle_starttag(self, tag, attrs):
        if tag == "a":
            self.href = dict(attrs).get("href"); self.buf = []
    def handle_endtag(self, tag):
        if tag == "a" and self.href is not None:
            self.events.append(("link", self.href, "".join(self.buf).strip()))
            self.href = None; self.buf = None
    def handle_data(self, d):
        if self.buf is not None: self.buf.append(d)
        else: self.events.append(("text", d.strip()))

p = P(); p.feed(text)
heading = None; out = []; ignored = []
for ev in p.events:
    if ev[0] == "text" and re.search(r"Pytania egzaminacyjne", ev[1], re.I):
        heading = ev[1]
    elif ev[0] == "link" and ev[1] and ev[1].lower().endswith(".pdf"):
        if not ev[2]:
            ignored.append({"heading": heading, "href": ev[1]}); continue
        out.append({"heading": heading, "linkText": ev[2], "url": urllib.parse.urljoin(BASE, ev[1])})
json.dump({"links": out, "ignoredEmptyLinks": ignored}, open("research/knf_links.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
for o in out: print(o["heading"], "|", o["linkText"], "|", o["url"].rsplit("/",1)[1])
print(len(out), "links;", len(ignored), "empty links ignored", file=sys.stderr)
