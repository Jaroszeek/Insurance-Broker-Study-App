"""Build workflow task list for vision transcription and key reading.
Usage: make_ocr_tasks.py out.json [--full-variant STEM] stem ...
Skips tasks whose output file already exists (resume support)."""
import json, os, sys

ROOT = os.path.abspath(".").replace("\\", "/")
args = sys.argv[1:]
out = args.pop(0)
full_variant = None
if "--full-variant" in args:
    i = args.index("--full-variant"); full_variant = args[i + 1]; del args[i:i + 2]
stems = args or [f["file"][:-4] for f in json.load(open("data/manifest.json", encoding="utf-8"))["files"]]

transcribe, keys = [], []
for stem in stems:
    plan = json.load(open(f"data/ocr/{stem}/plan.json", encoding="utf-8"))
    chunks = plan["chunks"]
    for ci, pages in enumerate(chunks):
        nxt = chunks[ci + 1][0] if ci + 1 < len(chunks) else None
        o = f"{ROOT}/data/ocr/{stem}/vision_c{ci}.json"
        if not os.path.exists(o):
            transcribe.append({
                "stem": stem, "chunk": ci, "pages": pages, "out": o,
                "images": [f"{ROOT}/data/crops/{stem}/p{p:02d}_{h}.png" for p in pages for h in "ab"],
                "next": [f"{ROOT}/data/crops/{stem}/p{nxt:02d}_{h}.png" for h in "ab"] if nxt else []})
        if stem == full_variant and ci < 2:
            o = f"{ROOT}/data/ocr/{stem}/visionfull_c{ci}.json"
            if not os.path.exists(o):
                transcribe.append({
                    "stem": stem, "chunk": ci, "pages": pages, "out": o, "variant": "full",
                    "images": [f"{ROOT}/data/pages/{stem}/p{p:02d}.png" for p in pages],
                    "next": [f"{ROOT}/data/pages/{stem}/p{nxt:02d}.png"] if nxt else []})
    if plan["keyPages"]:
        imgs = [f"{ROOT}/data/crops/{stem}/p{p:02d}_k{c}{r}.png" for p in plan["keyPages"] for c in "01" for r in "01"]
        for reader in ("A", "B"):
            o = f"{ROOT}/data/ocr/{stem}/key_vision_{reader}.json"
            if not os.path.exists(o):
                keys.append({"stem": stem, "reader": reader, "images": imgs, "out": o})
json.dump({"transcribe": transcribe, "keys": keys}, open(out, "w", encoding="utf-8"), indent=1)
print(len(transcribe), "transcribe tasks,", len(keys), "key tasks")
