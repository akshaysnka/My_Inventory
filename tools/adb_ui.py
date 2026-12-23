#!/usr/bin/env python3
"""Tiny adb UI driver: ui.py dump | find TEXT | tap TEXT [n] | type TEXT | key K | ime | texts"""
import os, re, subprocess, sys, time
S = os.path.dirname(os.path.abspath(__file__)); X = os.path.join(S, "u.xml")
def adb(*a): return subprocess.run(["adb", *a], capture_output=True, text=True).stdout
def dump():
    for _ in range(3):
        adb("shell", "uiautomator", "dump", "/sdcard/u.xml"); adb("pull", "/sdcard/u.xml", X)
        try: return open(X).read()
        except Exception: time.sleep(0.5)
def nodes():
    out = []
    for m in re.finditer(r"<node [^>]*>", dump()):
        n = m.group(0); g = lambda k: (re.search(k + r'="([^"]*)"', n) or [None, ""])[1]
        b = list(map(int, re.findall(r"\d+", g("bounds"))))
        out.append(dict(text=g("text"), desc=g("content-desc"), cls=g("class"), b=b, focused=g("focused"), enabled=g("enabled")))
    return out
def find(q, exact=False):
    return [n for n in nodes() if (q in (n["text"], n["desc"])) or (not exact and (q in n["text"] or q in n["desc"]))]
def tap(q, i=0):
    hits = find(q, exact=True) or find(q)
    if not hits: print("NOT FOUND:", q); return False
    b = hits[int(i)]["b"]; adb("shell", "input", "tap", str((b[0]+b[2])//2), str((b[1]+b[3])//2)); time.sleep(0.8); return True
if __name__ == "__main__":
    c = sys.argv[1]
    if c == "find":
        for n in find(sys.argv[2]): print(repr(n["text"] or n["desc"]), n["b"], n["cls"].split(".")[-1], "enabled=" + n["enabled"])
    elif c == "tap": tap(sys.argv[2], sys.argv[3] if len(sys.argv) > 3 else 0)
    elif c == "type": adb("shell", "input", "text", sys.argv[2].replace(" ", "%s")); time.sleep(0.6)
    elif c == "key": adb("shell", "input", "keyevent", sys.argv[2]); time.sleep(0.6)
    elif c == "ime": print(re.findall(r"mInputShown=\w+", adb("shell", "dumpsys", "input_method"))[:1])
    elif c == "texts": print([n["text"] or n["desc"] for n in nodes() if n["text"] or n["desc"]])
    elif c == "edit": # tap the Nth EditText
        e = [n for n in nodes() if n["cls"].endswith("EditText")]; b = e[int(sys.argv[2]) if len(sys.argv) > 2 else 0]["b"]
        adb("shell", "input", "tap", str((b[0]+b[2])//2), str((b[1]+b[3])//2)); time.sleep(0.8)
