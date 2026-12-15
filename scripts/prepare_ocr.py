"""Prepare OCR inputs per file: half-page crops for vision reading, key-page column crops,
page plan (question pages / key pages), pixel key read.
Requires render_pages.py output in data/pages/<stem>/.
Usage: prepare_ocr.py [stem ...]  (default: all files in manifest)"""
import json, os, re, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from key_pixels import read_page

CHUNK = 4  # question pages per vision agent

def stems():
    if len(sys.argv) > 1:
        return sys.argv[1:]
    return [f["file"][:-4] for f in json.load(open("data/manifest.json", encoding="utf-8"))["files"]]

for stem in stems():
    pdir, cdir, odir = f"data/pages/{stem}", f"data/crops/{stem}", f"data/ocr/{stem}"
    os.makedirs(cdir, exist_ok=True); os.makedirs(odir, exist_ok=True)
    pages = sorted(int(m.group(1)) for f in os.listdir(pdir) if (m := re.fullmatch(r"p(\d+)\.png", f)))
    # last question page = last page whose Tesseract text has a "Pyt." label with number 100
    last_q = None
    for p in pages:
        t = open(f"{pdir}/p{p:02d}.tess.txt", encoding="utf-8").read()
        if re.search(r"[Pp]yt\.?\s*100\b", t) and not re.search(r"KLUCZ", t, re.I):
            last_q = p
    if last_q is None:
        raise SystemExit(f"{stem}: no page with Pyt. 100")
    qpages = [p for p in pages if p <= last_q]
    kpages = [p for p in pages if p > last_q]
    for p in pages:
        im = Image.open(f"{pdir}/p{p:02d}.png")
        W, H = im.size
        if p in qpages:
            im.crop((0, 0, W, int(H * 0.54))).save(f"{cdir}/p{p:02d}_a.png")
            im.crop((0, int(H * 0.46), W, H)).save(f"{cdir}/p{p:02d}_b.png")
        else:  # key page: 2 columns x 2 vertical halves
            for ci, (x0, x1) in enumerate(((0, W // 2 + 30), (W // 2 - 30, W))):
                for ri, (y0, y1) in enumerate(((0, int(H * 0.55)), (int(H * 0.45), H))):
                    im.crop((x0, y0, x1, y1)).save(f"{cdir}/p{p:02d}_k{ci}{ri}.png")
    chunks = [qpages[i:i + CHUNK] for i in range(0, len(qpages), CHUNK)]
    key = {}
    for p in kpages:
        key.update(read_page(f"{pdir}/p{p:02d}.png"))
    pixel = {}
    for n in range(1, 101):
        inks = key.get(n)
        if inks is None:
            pixel[str(n)] = {"marked": None, "ink": None}
            continue
        mx = max(inks)
        marked = [L for L, v in zip("ABCD", inks) if v > 0.025 and v > 0.4 * mx]
        pixel[str(n)] = {"marked": "".join(marked), "ink": [round(v, 4) for v in inks]}
    plan = {"stem": stem, "questionPages": qpages, "keyPages": kpages, "chunks": chunks,
            "pixelKey": pixel if kpages else None}
    json.dump(plan, open(f"{odir}/plan.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    bad = [n for n, v in pixel.items() if v["marked"] is None or len(v["marked"]) != 1] if kpages else []
    print(stem, "q-pages", len(qpages), "key-pages", kpages, "chunks", len(chunks),
          "pixel-key anomalies", bad if kpages else "-")
