#!/usr/bin/env python3
"""Reads the whole Inventory list (and reminders) off the phone screen via uiautomator, without
touching any data, and writes it in the app's backup format. Usage: scrape.py PACKAGE OUT.json"""
import json, re, subprocess, sys, time, datetime, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import adb_ui as ui

PKG, OUT = sys.argv[1], sys.argv[2]
LOCS = {"FRIDGE": "FRIDGE", "PANTRY": "PANTRY", "FREEZER": "FREEZER", "SPICE RACK": "SPICE_RACK"}
STATUS = {"Enough": "ENOUGH", "Low": "LOW", "Out": "OUT", "Use first": "USE_FIRST"}
MON = {m: i for i, m in enumerate(["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"], 1)}
today = datetime.date.fromisoformat(subprocess.run(["adb","shell","date","+%F"],capture_output=True,text=True).stdout.strip())

def raw_nodes():
    xml = ui.dump(); out = []
    for m in re.finditer(r"<node [^>]*>", xml):
        n = m.group(0); g = lambda k: (re.search(k + r'="([^"]*)"', n) or [None, ""])[1]
        out.append(dict(text=g("text").replace("&amp;", "&").replace("&quot;", '"').replace("&#39;", "'").replace("&lt;","<").replace("&gt;",">"),
                        desc=g("content-desc").replace("&amp;", "&").replace("&quot;", '"').replace("&#39;", "'"),
                        cls=g("class"), selected=g("selected"), checked=g("checked"), checkable=g("checkable"), b=list(map(int, re.findall(r"\d+", g("bounds"))))))
    return out

def swipe(up=True):
    subprocess.run(["adb","shell","input","swipe","540","1700","540","700" if up else "2000","350"] if up else ["adb","shell","input","swipe","540","700","540","1900","200"])
    time.sleep(0.9)

def date_of(s):  # "24 Dec" (this year, v1.1+) or "24 Dec 2027"; v1.0 never showed a year, so guess the nearest
    parts = s.split()
    if len(parts) == 3: return datetime.date(int(parts[2]), MON[parts[1]], int(parts[0])).isoformat()
    d, m = parts; cands = [datetime.date(today.year + k, MON[m], int(d)) for k in (-1, 0, 1)]
    return min(cands, key=lambda x: abs((x - today).days)).isoformat()

def scrape_items():
    ui.tap("Inventory"); time.sleep(1)
    if ui.find("Clear search", exact=True): ui.tap("Clear search")
    ui.tap("All"); time.sleep(0.8)
    for _ in range(12): swipe(up=False)  # to top
    rows = {}; seen_headers = []; counts = {}; section = None; stable = 0; last_sig = None
    while stable < 2:
        nodes = raw_nodes()
        headers = [(i, n["text"]) for i, n in enumerate(nodes) if n["text"] in LOCS or n["text"] == "NEEDS ATTENTION"]
        for i, h in headers:
            if h not in seen_headers: seen_headers.append(h)
            nxt = nodes[i + 1]["text"] if i + 1 < len(nodes) else ""
            if h in LOCS and re.match(r"^\d+$", nxt): counts[LOCS[h]] = int(nxt)
        # Rows above this screen's first header belong to the header before it (we scroll top to bottom).
        if headers:
            first = headers[0][1]; k = seen_headers.index(first)
            section = seen_headers[k - 1] if k > 0 else None
        last_checkable = None
        for i, n in enumerate(nodes):
            if n["checkable"] == "true": last_checkable = n
            if n["text"] in LOCS or n["text"] == "NEEDS ATTENTION": section = n["text"]; continue
            m = re.match(r"^(.*): (Enough|Low|Out|Use first)$", n["desc"])
            if not (m and last_checkable is not None and last_checkable["checked"] == "true" and section in LOCS): continue
            name, st = m.group(1), STATUS[m.group(2)]; y0, y1 = n["b"][1], n["b"][3]
            details = [x["text"] for x in nodes if x["text"] and x["text"] != name and x["cls"].endswith("TextView")
                       and x["b"][1] >= y0 - 25 and x["b"][3] <= y1 + 25 and x["b"][2] <= n["b"][0] and not re.match(r"^\d+$", x["text"])]
            qty = chk = None
            for d in details:
                for part in [p.strip() for p in d.split(" · ")]:
                    if part.endswith(" left"): qty = part[:-5]
                m2 = re.search(r"Check(?: due)?(?: ·)? (\d{1,2} \w{3}(?: \d{4})?)$", d)
                if m2: chk = date_of(m2.group(1))
            rows[(LOCS[section], name)] = dict(name=name, location=LOCS[section], status=st, quantity=qty, checkDate=chk)
        sig = [n["text"] or n["desc"] for n in nodes]
        stable = stable + 1 if sig == last_sig else 0; last_sig = sig
        swipe(up=True)
    result = [{k: v for k, v in r.items() if v is not None} for r in rows.values()]
    got = {}
    for r in result: got[r["location"]] = got.get(r["location"], 0) + 1
    if got != counts:
        sys.exit(f"ERROR: scraped per-location counts {got} differ from the app's header counts {counts}")
    else:
        print("Counts match the app's section headers:", counts)
    return result

def scrape_reminders():
    ui.tap("Routine"); time.sleep(1)
    for _ in range(4): swipe(up=False)
    nodes = raw_nodes(); out = []
    sw = [n for n in nodes if n["checkable"] == "true"]
    for i, n in enumerate(nodes):
        if re.match(r"^\d{1,2}:\d{2}( [AP]M)?$", n["text"]):
            line = nodes[i+1]["text"]; label, days = line.rsplit(" · ", 1)
            t = n["text"]; h, mi = map(int, re.match(r"(\d+):(\d+)", t).groups())
            if t.endswith("PM") and h != 12: h += 12
            if t.endswith("AM") and h == 12: h = 0
            names = {"Every day": "MONDAY TUESDAY WEDNESDAY THURSDAY FRIDAY SATURDAY SUNDAY", "Weekends": "SATURDAY SUNDAY",
                     "Weekdays": "MONDAY TUESDAY WEDNESDAY THURSDAY FRIDAY"}
            full = {"Mon":"MONDAY","Tue":"TUESDAY","Wed":"WEDNESDAY","Thu":"THURSDAY","Fri":"FRIDAY","Sat":"SATURDAY","Sun":"SUNDAY"}
            dl = names[days].split() if days in names else [full[d.strip()] for d in days.split(",")]
            y = n["b"][1]; s = [x for x in sw if abs(x["b"][1] - y) < 120]
            out.append(dict(label=label, days=dl, time=f"{h:02d}:{mi:02d}", enabled=(s[0]["checked"] == "true") if s else True))
    ui.tap("Inventory"); time.sleep(0.8)
    return out

subprocess.run(["adb","shell","monkey","-p",PKG,"-c","android.intent.category.LAUNCHER","1"],capture_output=True); time.sleep(2.5)
items = scrape_items(); reminders = scrape_reminders()
json.dump(dict(app="Inventory", format=1, exportedAt=datetime.datetime.now().replace(microsecond=0).isoformat(),
               note="Read off the phone screen by scrape.py (no export in v1.0)", items=sorted(items, key=lambda x: (x["location"], x["name"])),
               reminders=reminders), open(OUT, "w"), indent=2, ensure_ascii=False)
print(len(items), "items,", len(reminders), "reminders ->", OUT)
