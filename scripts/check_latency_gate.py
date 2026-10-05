#!/usr/bin/env python3
import json
import sys

with open("results/k6-summary.json") as f:
    summary = json.load(f)

with open("results/baseline.json") as f:
    baseline = json.load(f)

p95 = summary["metrics"]["http_req_duration"]["p(95)"]
error_rate = summary["metrics"]["http_req_failed"]["rate"]

print(f"Load test results: p95 = {p95}ms, error rate = {error_rate * 100}%")

if p95 > baseline["p95_max"]:
    print(f"ERROR: p95 latency {p95}ms exceeds threshold {baseline['p95_max']}ms")
    sys.exit(1)

if error_rate > baseline["error_rate_max"]:
    print(f"ERROR: error rate {error_rate} exceeds threshold {baseline['error_rate_max']}")
    sys.exit(1)

print("Latency gate passed successfully!")
sys.exit(0)
