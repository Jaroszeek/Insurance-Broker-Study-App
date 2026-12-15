"""Verify WCAG contrast of design-system/broker-knf/tokens.json pairs (text >= 4.5, non-text >= 3)."""
import json, sys
def lum(h):
    c = [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    c = [x / 12.92 if x <= 0.03928 else ((x + 0.055) / 1.055) ** 2.4 for x in c]
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]
def ratio(a, b):
    la, lb = sorted((lum(a), lum(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)
t = json.load(open("design-system/broker-knf/tokens.json", encoding="utf-8"))
bad = 0
for mode, c in t["colors"].items():
    for fg, bg, kind in t["pairs"]:
        r = ratio(c[fg], c[bg]); need = 4.5 if kind == "text" else 3.0
        ok = r >= need; bad += not ok
        print(f"{mode:5} {fg:22} on {bg:20} {r:5.2f} {'OK' if ok else 'FAIL'}")
sys.exit(1 if bad else 0)
