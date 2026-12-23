"""Drive the installed app on the emulator by visible text and check each step; screenshots optional.
Usage: walk.py <screenshot dir>   (needs adb on PATH; the app must be freshly installed or cleared)"""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

OUT = sys.argv[1]; os.makedirs(OUT, exist_ok=True)
def adb(*a, **k): return subprocess.run(["adb", *a], capture_output=True, **k).stdout
def nodes():
    for _ in range(4):
        adb("shell", "uiautomator dump /sdcard/ui.xml"); x = adb("shell", "cat /sdcard/ui.xml").decode("utf-8", "replace")
        if "<node" in x: break
        time.sleep(1)
    return [(n.get("text"), n.get("content-desc"), list(map(int, re.findall(r"\d+", n.get("bounds"))))) for n in ET.fromstring(x).iter("node")]
def texts(): return [t or d for t, d, _ in nodes() if t or d]
def has(p): return any(re.search(p, t) for t in texts())
def tap(p, nth=0, wait=1.2, scroll=0):
    for i in range(scroll + 1):
        m = [b for t, d, b in nodes() if re.search(p, t) or re.search(p, d)]
        if len(m) > nth or (m and nth < 0):
            b = m[nth]; adb("shell", f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); time.sleep(wait); return
        swipe()
    raise SystemExit(f"NOT FOUND: {p}\n" + "\n".join(texts()))
def swipe(): adb("shell", "input swipe 540 1700 540 700 300"); time.sleep(.6)
def back(): adb("shell", "input keyevent 4"); time.sleep(1)
def shot(n): open(f"{OUT}/{n}.png", "wb").write(adb("exec-out", "screencap", "-p"))
def ok(c, m): print(("OK   " if c else "FAIL ") + m); 
def start(): adb("shell", "am start -W -n pl.brokerstudy.app/.MainActivity"); time.sleep(2.5)
def answer(nth, skip=2):
    """Tap the nth answer option: clickable text rows between question and bottom bar."""
    ns = [(t, b) for t, d, b in nodes() if t]
    q = next(i for i, (t, b) in enumerate(ns) if re.match(r"Pytanie \d+", t))
    opts = [x for x in ns[q + skip:] if x[1][1] < 2050 and x[0] not in ("Dalej", "Wstecz", "Oznacz")]
    b = opts[nth][1]; adb("shell", f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); time.sleep(1.2)

start(); shot("01_start"); ok(has("z 2104"), "start: 2104 pytania")
tap("^Działy$"); shot("02_dzialy"); print(texts()[:8])
tap("^Start$"); tap("^Zacznij naukę$"); shot("03_nauka_pytanie"); q1 = texts()[1]
answer(0); shot("04_nauka_wynik"); print(texts()[:14])
swipe(); shot("05_nauka_wyjasnienie"); swipe(); swipe(); shot("06_nauka_przepisy"); print([t[:90] for t in texts()[-6:]])
ok(has("Następne pytanie") , "nauka: wyjaśnienie i następne pytanie")
tap("Następne pytanie"); ok(texts()[1] != q1, "nauka: kolejne pytanie")
back(); tap("^Start$") if has("^Start$") else None; print([t for t in texts() if "Przerobione" in t or "Skuteczność" in t])
tap("^Powtórki$"); shot("07_powtorki"); print(texts()[:8])
tap("^Egzamin$"); shot("08_egzamin_wybor"); print(texts()[:8])
tap("Rozpocznij egzamin losowy"); time.sleep(1)
if has("^Rozpocznij$"): tap("^Rozpocznij$")
time.sleep(1); shot("09_egzamin_pytanie"); print([t[:80] for t in texts()])
# exam header has two more rows (answer count, clock)
answer(1, 4); tap("^Dalej$"); answer(2, 4); tap("Oznacz pytanie"); tap("^Dalej$"); answer(0, 4)
before = next(t for t in texts() if t.startswith("Odpowiedzi")); clock = next(t for t in texts() if re.match(r"\d:\d\d:\d\d", t))
ok(before == "Odpowiedzi: 3/100", "egzamin: " + before + ", zegar " + clock)
adb("shell", "am force-stop pl.brokerstudy.app"); time.sleep(5); start(); print([t for t in texts()][:8])
tap("^Egzamin$") if not has("Pytanie \\d+ z 100") else None; shot("08b_egzamin_otwarty"); print([t[:70] for t in texts()][:6])
tap("Wróć do trwającego egzaminu") if not has("Pytanie \\d+ z 100") else None
t2 = texts(); clock2 = next(t for t in t2 if re.match(r"\d:\d\d:\d\d", t))
ok("Odpowiedzi: 3/100" in t2 and clock2 < clock, f"po zabiciu aplikacji: odpowiedzi zachowane, zegar {clock} -> {clock2}")
tap("^Lista$"); shot("10_egzamin_lista"); print([t[:40] for t in texts()][:12])
tap("^Zakończ", nth=-1); shot("11_egzamin_zakoncz"); print([t[:90] for t in texts()][-8:])
tap("^Zakończ$", nth=-1, wait=2); shot("12_egzamin_wynik"); r = texts(); print([t[:80] for t in r][:14]); ok(any("/100" in t or "z 100" in t for t in r), "wynik egzaminu")
swipe(); print([t[:80] for t in texts()][:12])
shot("13_egzamin_bledy")
tap("^Pytanie \\d+ · ", nth=1, scroll=3); shot("14_egzamin_omowienie"); print([t[:90] for t in texts()][:12]); ok(has("W skrócie|Poprawna odpowiedź"), "omówienie pytania z egzaminu")
adb("shell", "am force-stop pl.brokerstudy.app"); start(); tap("^O aplikacji$"); shot("15_o_aplikacji"); print([t[:90] for t in texts()][:10])
swipe(); swipe(); shot("16_o_aplikacji_2")
