"""Deterministic key read: measure ink inside each answer box on KNF key pages.
Rows/columns located from Tesseract TSV ("pyt." labels and "A/".."D/" letters); ink measured
in the box right of each letter. Output per question: ink of A-D and the marked letters."""
import subprocess, sys, json, os, re, tempfile
import numpy as np
from PIL import Image
TESS = r"C:\Program Files\Tesseract-OCR\tesseract.exe"

def tsv(png):
    base = os.path.join(tempfile.mkdtemp(), "o")
    subprocess.run([TESS, png, base, "-l", "pol", "--tessdata-dir", "tools/tessdata_best", "--psm", "11",
                    "-c", "tessedit_create_tsv=1"], capture_output=True)
    rows = []
    for line in open(base + ".tsv", encoding="utf-8").read().splitlines()[1:]:
        p = line.split("\t")
        if len(p) == 12 and p[11].strip():
            rows.append(dict(x=int(p[6]), y=int(p[7]), w=int(p[8]), h=int(p[9]), t=p[11].strip()))
    return rows

def read_page(png):
    toks = tsv(png)
    img = np.array(Image.open(png).convert("L")).astype(np.float32)
    W = img.shape[1]
    # number labels: numeric token just right of a "pyt" token on the same line
    labels = []
    pyts = [t for t in toks if re.fullmatch(r"[Pp]yt\.?", t["t"])]
    nums = [t for t in toks if re.fullmatch(r"\d{1,3}\.?", t["t"])]
    for t in pyts:
        for u in nums:
            if 0 <= u["x"] - (t["x"] + t["w"]) < 120 and abs(u["y"] - t["y"]) < 15:
                labels.append((int(u["t"].rstrip(".")), t["x"], t["y"] + t["h"] // 2)); break
    if not labels: return {}
    # answer letters ("A/", "B/|", "p/[" ...): clustered by left x -> 4 box columns per half
    letters = [t for t in toks if re.match(r"^[A-Za-z]/", t["t"])]
    out = {}
    halves = {}
    for half in (0, 1):
        lo, hi = (0, W // 2) if half == 0 else (W // 2, W)
        lab = [(n, x, y) for n, x, y in labels if lo <= x < hi]
        if len(lab) < 5: continue
        lx0 = float(np.median([x for _, x, _ in lab]))
        # block of 25 rows this column holds (1-25, 26-50, 51-75, 76-100)
        block = int(round((np.median([n for n, _, _ in lab]) - 13) / 25))
        first = block * 25 + 1
        lab = [(n, x, y) for n, x, y in lab if first <= n < first + 25 and abs(x - lx0) < 40]
        if len(lab) < 5: continue
        # robust (Theil-Sen) fit y = k*n + b: tolerates misread labels
        pairs = [(lab[j][2] - lab[i][2]) / (lab[j][0] - lab[i][0])
                 for i in range(len(lab)) for j in range(i + 1, len(lab)) if lab[j][0] != lab[i][0]]
        k = float(np.median(pairs)); b = float(np.median([y - k * n for n, _, y in lab]))
        xs = sorted(t["x"] for t in letters if lo <= t["x"] < hi and t["x"] > lx0 + 100)
        groups = []
        for x in xs:
            if groups and x - groups[-1][-1] < 60: groups[-1].append(x)
            else: groups.append([x])
        groups = sorted(sorted(groups, key=len, reverse=True)[:4], key=lambda g: g[0])
        groups = [g for g in groups if len(g) >= 3]
        offs = [int(np.median(g)) - lx0 for g in groups] if len(groups) == 4 else None
        halves[half] = dict(lx0=lx0, k=k, b=b, offs=offs, rows=range(first, first + 25))
    if not halves: return {}
    known = [h["offs"] for h in halves.values() if h["offs"]]
    if not known: return {}
    for h in halves.values():
        offs = h["offs"] or known[0]
        for n in h["rows"]:
            ly = int(h["k"] * n + h["b"])
            inks = []
            for o in offs:
                bx = int(h["lx0"] + o)
                reg = img[ly - 22: ly + 22, bx + 60: bx + 112] < 150
                # drop straight box-border lines (X strokes are diagonal, so no column/row is mostly ink)
                reg[:, reg.mean(0) > 0.5] = False
                reg[reg.mean(1) > 0.5, :] = False
                inks.append(float(reg.mean()))
            out[n] = inks
    return out

if __name__ == "__main__":
    res = {}
    for png in sys.argv[1:]:
        res.update(read_page(png))
    for n in sorted(res):
        inks = res[n]; base = sorted(inks)[1]
        marks = "".join("ABCD"[i] for i, v in enumerate(inks) if v - base > 0.04)
        print(n, marks, " ".join(f"{v:.3f}" for v in inks))
