import json
import os
from datetime import datetime, timezone, timedelta

KST = timezone(timedelta(hours=9))
base = os.path.dirname(os.path.abspath(__file__))


def kst(ms):
    return datetime.fromtimestamp(ms / 1000, KST).strftime("%H:%M:%S")


print("=== ALL google observe notif (any title) evening ===")
with open(os.path.join(base, "google-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    last = None
    n = 0
    for line in f:
        try:
            o = json.loads(line)
        except Exception:
            continue
        ts = o.get("ts") or 0
        if not (1797408800000 <= ts <= 1797415300000):
            continue
        src = o.get("src")
        title = o.get("android.title") or o.get("title")
        text = o.get("android.text") or o.get("text")
        sub = o.get("android.subText") or o.get("subText")
        if src not in ("notif", "notif_removed") and title is None:
            continue
        if src not in ("notif", "notif_removed"):
            continue
        key = (src, title, text, sub)
        if key == last:
            continue
        last = key
        print(kst(ts), src, "|", title, "|", text, "|", sub)
        n += 1
print("notif unique", n)

print("\n=== trees 18:05-18:15 remaining/HUD ===")
last = None
with open(os.path.join(base, "google-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    for line in f:
        try:
            o = json.loads(line)
        except Exception:
            continue
        ts = o.get("ts") or 0
        if not (1797411900000 <= ts <= 1797412500000):  # 18:05-18:15
            continue
        if o.get("src") != "a11y_tree":
            continue
        blobs = o.get("blobs") or []
        joined = " | ".join(str(b) for b in blobs)
        hits = [b for b in blobs if any(x in str(b) for x in (
            "정류장", "하차", "다음 경유지", "이동", "탑승", "DMC", "9711", "분", "Get off", "stops"
        ))]
        snippet = " || ".join(str(h)[:80] for h in hits[:20])
        if snippet == last:
            continue
        last = snippet
        print(kst(ts), "live", o.get("live"), snippet[:400])

print("\n=== trees 18:48-18:57 remaining/HUD ===")
last = None
with open(os.path.join(base, "google-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    for line in f:
        try:
            o = json.loads(line)
        except Exception:
            continue
        ts = o.get("ts") or 0
        if not (1797414480000 <= ts <= 1797415050000):
            continue
        if o.get("src") != "a11y_tree":
            continue
        blobs = o.get("blobs") or []
        hits = [b for b in blobs if any(x in str(b) for x in (
            "정류장", "하차", "다음 경유지", "이동", "일산", "분", "도착"
        ))]
        snippet = " || ".join(str(h)[:80] for h in hits[:20])
        if snippet == last:
            continue
        last = snippet
        print(kst(ts), "live", o.get("live"), snippet[:400])

print("\n=== observe src counts evening ===")
from collections import Counter
c = Counter()
with open(os.path.join(base, "google-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    for line in f:
        try:
            o = json.loads(line)
        except Exception:
            continue
        ts = o.get("ts") or 0
        if 1797408800000 <= ts <= 1797415300000:
            c[o.get("src")] += 1
print(dict(c))
print("sample keys", )
with open(os.path.join(base, "google-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    for line in f:
        o = json.loads(line)
        ts = o.get("ts") or 0
        if ts >= 1797408880000:
            print("first evening keys", sorted(o.keys()))
            print(json.dumps({k: o[k] for k in o if k != "blobs"}, ensure_ascii=False)[:500])
            break
