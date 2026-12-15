"""Render PDF pages at 300 DPI to data/pages/<file-stem>/p<NN>.png and run Tesseract (pol, tessdata_best).
Usage: render_pages.py [file.pdf ...]  (default: all in manifest)"""
import json, os, subprocess, sys
from concurrent.futures import ThreadPoolExecutor
import pymupdf
TESS = r"C:\Program Files\Tesseract-OCR\tesseract.exe"
files = sys.argv[1:] or [f["file"] for f in json.load(open("data/manifest.json", encoding="utf-8"))["files"]]
def ocr(png):
    txt = png[:-4] + ".tess.txt"
    if not os.path.exists(txt):
        out = subprocess.run([TESS, png, "-", "-l", "pol", "--tessdata-dir", "tools/tessdata_best", "--psm", "4"],
                             capture_output=True, text=True, encoding="utf-8").stdout
        open(txt, "w", encoding="utf-8").write(out)
jobs = []
for name in files:
    stem = name[:-4]; d = f"data/pages/{stem}"; os.makedirs(d, exist_ok=True)
    doc = pymupdf.open(f"data/pdf/{name}")
    for i, page in enumerate(doc, 1):
        png = f"{d}/p{i:02d}.png"
        if not os.path.exists(png):
            page.get_pixmap(dpi=300, colorspace=pymupdf.csGRAY).save(png)
        jobs.append(png)
with ThreadPoolExecutor(10) as ex: list(ex.map(ocr, jobs))
print(len(jobs), "pages rendered+OCR")
