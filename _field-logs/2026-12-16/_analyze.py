import json
import os
from collections import Counter
from datetime import datetime, timezone, timedelta

KST = timezone(timedelta(hours=9))
base = os.path.dirname(os.path.abspath(__file__))


def kst(ms):
    return datetime.fromtimestamp(ms / 1000, KST).strftime("%H:%M:%S")


def today(ts):
    return ts >= 1797379200000  # 2026-12-16 00:00 KST


print("=== NAVER notif titles 10:50-15:10 ===")
seen = None
with open(os.path.join(base, "naver-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    for line in f:
        try:
            o = json.loads(line)
        except Exception:
            continue
        ts = o.get("ts") or 0
        if not (1797385800000 <= ts <= 1797401300000):
            continue
        if o.get("src") not in ("notif", "notif_removed"):
            continue
        key = (o.get("src"), o.get("title"), o.get("text"), o.get("channel"))
        if key == seen:
            continue
        seen = key
        print(kst(ts), o.get("src"), o.get("channel"), "|", o.get("title"), "|", o.get("text"), "|", (o.get("bigText") or "")[:80])

print("\n=== NAVER near-board / 방면 / 승차 blobs 10:50-15:10 ===")
with open(os.path.join(base, "naver-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    last = None
    for line in f:
        try:
            o = json.loads(line)
        except Exception:
            continue
        ts = o.get("ts") or 0
        if not (1797385800000 <= ts <= 1797401300000):
            continue
        blobs = o.get("blobs") or []
        text = " ".join(blobs) if blobs else " ".join(
            str(o.get(k) or "") for k in ("title", "text", "bigText")
        )
        hits = []
        for needle in (
            "승차역 부근",
            "승차정류장 부근",
            "승착역 부근",
            "방면",
            "빠른 하차",
            "빠른 환승",
            "열차 승차",
            "도보길안내",
            "GTX",
            "오금",
            "마두",
        ):
            if needle in text:
                hits.append(needle)
        if not hits:
            continue
        key = (tuple(hits), o.get("src"), o.get("title") or "")
        if key == last:
            continue
        last = key
        snippet = text.replace("\n", " ")[:180]
        print(kst(ts), o.get("src"), hits, "|", o.get("title") or "", "|", snippet)

print("\n=== GOOGLE notif/titles 17:10-19:05 ===")
seen = None
with open(os.path.join(base, "google-ride-observe.jsonl"), encoding="utf-8", errors="replace") as f:
    for line in f:
        try:
            o = json.loads(line)
        except Exception:
            continue
        ts = o.get("ts") or 0
        if not (1797408800000 <= ts <= 1797415300000):
            continue
        src = o.get("src")
        if src not in ("notif", "notif_removed", "a11y_tree"):
            continue
        if src == "a11y_tree":
            blobs = o.get("blobs") or []
            joined = " | ".join(blobs[:12])
            key = ("tree", joined[:120], o.get("live"))
            if key == seen:
                continue
            seen = key
            print(kst(ts), "tree live=", o.get("live"), joined[:200])
            continue
        key = (src, o.get("title"), o.get("text"))
        if key == seen:
            continue
        seen = key
        print(kst(ts), src, "|", o.get("title"), "|", o.get("text"))

print("\n=== GOOGLE feed remaining kinds 17:10-19:05 ===")
kinds = Counter()
with open(os.path.join(base, "nomi-google-feed.log"), encoding="utf-8", errors="replace") as f:
    for line in f:
        ts = int(line.split()[0])
        if not (1797408800000 <= ts <= 1797415300000):
            continue
        print(kst(ts), line.strip()[14:180])
        if "step " in line:
            kinds[line.split("step ", 1)[1].split("(", 1)[0]] += 1
print("kinds", dict(kinds))

print("\n=== NEXTTRAIN / TRANSFER / EVENTFIRST today non-attach ===")
for name in ("nomi-nexttrain.log", "nomi-transfer.log", "nomi-eventfirst.jsonl", "nomi-nextbus.log", "nomi-bustransfer.log"):
    print("---", name)
    with open(os.path.join(base, name), encoding="utf-8", errors="replace") as f:
        n = 0
        for line in f:
            if line[:13].isdigit():
                ts = int(line.split()[0])
            else:
                try:
                    ts = json.loads(line).get("ts", 0)
                except Exception:
                    ts = 0
            if not (1797385800000 <= ts <= 1797415300000):
                continue
            if "feed_attached" in line:
                continue
            print(kst(ts) if ts else "?", line.strip()[:220])
            n += 1
            if n > 80:
                print("...truncated")
                break
        if n == 0:
            print("(none)")
