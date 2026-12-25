import json
import os
from datetime import datetime, timezone, timedelta

KST = timezone(timedelta(hours=9))
base = os.path.dirname(os.path.abspath(__file__))
start, end = 1797408800000, 1797415300000


def kst(ms):
    return datetime.fromtimestamp(ms / 1000, KST).strftime("%H:%M:%S")


print("=== SPEECH dispatch/hold/swallow evening ===")
with open(os.path.join(base, "nomi-speech.log"), encoding="utf-8", errors="replace") as f:
    for line in f:
        parts = line.split()
        if not parts or not parts[0].isdigit():
            continue
        ts = int(parts[0])
        if not (start <= ts <= end):
            continue
        if any(k in line for k in ("dispatch", "hold ", "swallow", "mute", "drop", "skip", "carry", "text=")):
            print(kst(ts), line.strip()[14:260])

print("\n=== COUNTDOWN evening non-watch ===")
with open(os.path.join(base, "nomi-google-countdown.log"), encoding="utf-8", errors="replace") as f:
    last = None
    for line in f:
        parts = line.split()
        if not parts or not parts[0].isdigit():
            continue
        ts = int(parts[0])
        if not (start <= ts <= end):
            continue
        if "watch" in line:
            continue
        key = line.strip()[14:]
        if key == last:
            continue
        last = key
        print(kst(ts), line.strip()[14:240])

print("\n=== OBSERVE notifs evening with title/text ===")
seen = None
with open(os.path.join(base, "google-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    for line in f:
        try:
            o = json.loads(line)
        except Exception:
            continue
        ts = o.get("ts") or 0
        if not (start <= ts <= end):
            continue
        src = o.get("src")
        if src not in ("notif", "notif_removed", "notification"):
            continue
        title = o.get("title")
        text = o.get("text")
        big = o.get("bigText")
        extras = {k: o.get(k) for k in o if k not in ("blobs",)}
        key = (src, title, text, big)
        if key == seen:
            continue
        seen = key
        print(kst(ts), src, json.dumps(extras, ensure_ascii=False)[:400])

print("\n=== OBSERVE trees mentioning 하차/정류장/9711/환승/다음 18:05-18:20 and 18:48-18:56 ===")
windows = [(1797411900000, 1797412800000), (1797414480000, 1797415000000)]
last = None
with open(os.path.join(base, "google-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    for line in f:
        try:
            o = json.loads(line)
        except Exception:
            continue
        ts = o.get("ts") or 0
        if not any(a <= ts <= b for a, b in windows):
            continue
        if o.get("src") != "a11y_tree":
            continue
        blobs = o.get("blobs") or []
        joined = " | ".join(blobs)
        needles = ("하차", "정류장", "9711", "환승", "다음 경유지", "이동", "탑승", "노선을")
        if not any(n in joined for n in needles):
            continue
        snippet = joined.replace("\n", " ")[:280]
        key = snippet[:160]
        if key == last:
            continue
        last = key
        print(kst(ts), "live=", o.get("live"), snippet)

print("\n=== FEED alight/prepare/ride last of 740 and 9711 around remaining <=3 ===")
with open(os.path.join(base, "nomi-google-feed.log"), encoding="utf-8", errors="replace") as f:
    for line in f:
        parts = line.split()
        if not parts or not parts[0].isdigit():
            continue
        ts = int(parts[0])
        if not (start <= ts <= end):
            continue
        if "Alight" in line or "Board" in line or "Wait" in line:
            print(kst(ts), line.strip()[14:220])
        elif "stopsLeft=3" in line or "stopsLeft=2" in line or "stopsLeft=1" in line:
            print(kst(ts), line.strip()[14:220])
