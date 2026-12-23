"""Bounded, read-only API benchmark; default local test server."""
import argparse
import concurrent.futures
import json
import math
import statistics
import time
import urllib.request

parser = argparse.ArgumentParser()
parser.add_argument("--base", default="http://127.0.0.1:8081")
parser.add_argument("--requests", type=int, choices=range(5, 51), default=20)
args = parser.parse_args()

def measure(_):
    start = time.monotonic()
    try:
        with urllib.request.urlopen(args.base.rstrip("/") + "/api/products?size=12", timeout=15) as response:
            data = json.load(response)
            if not isinstance(data.get("content"), list):
                raise ValueError("Response is not a catalog page")
        return round((time.monotonic() - start) * 1000, 2), None
    except Exception as exc:
        return None, type(exc).__name__

with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
    results = list(pool.map(measure, range(args.requests)))

times = sorted(duration for duration, error in results if error is None)
errors = [error for _, error in results if error is not None]
print(json.dumps({
    "requests": args.requests, "errors": errors, "successful": len(times),
    "median_ms": statistics.median(times) if times else None,
    "p95_ms": times[math.ceil(len(times) * 0.95) - 1] if times else None
}, indent=2))
raise SystemExit(1 if errors else 0)
