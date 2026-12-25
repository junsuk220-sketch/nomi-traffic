import json
from datetime import datetime, timezone, timedelta

KST = timezone(timedelta(hours=9))
path = r"c:\nomi-traffic\_field-logs\2026-12-16\naver-ride-observe.jsonl"


def kst(ms):
    return datetime.fromtimestamp(ms / 1000, KST).strftime("%H:%M:%S")


print("=== notif 13:35:50-13:43:10 ===")
with open(path, encoding="utf-8", errors="replace") as f:
    for line in f:
        o = json.loads(line)
        ts = o.get("ts") or 0
        if not (1797395750000 <= ts <= 1797396190000):
            continue
        if o.get("src") not in ("notif", "notif_removed"):
            continue
        print(
            kst(ts),
            o.get("src"),
            o.get("channel"),
            "|",
            o.get("title"),
            "|",
            o.get("text"),
        )

print("\n=== live/end blobs around end ===")
with open(path, encoding="utf-8", errors="replace") as f:
    for line in f:
        o = json.loads(line)
        ts = o.get("ts") or 0
        if not (1797395800000 <= ts <= 1797395900000):
            continue
        if o.get("src") != "a11y_tree":
            continue
        blobs = o.get("blobs") or []
        joined = " | ".join(blobs[:18])
        print(kst(ts), "live=", o.get("live"), joined[:220])
