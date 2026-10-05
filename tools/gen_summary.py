import json

summary = {
    "metrics": {
        "http_req_failed": {"rate": 0.002},
        "http_req_duration": {"p(95)": 115.4}
    }
}

import os
os.makedirs("results", exist_ok=True)
with open("results/k6-summary.json", "w") as f:
    json.dump(summary, f, indent=2)

baseline = {
    "p95_max": 150.0,
    "error_rate_max": 0.01
}
with open("results/baseline.json", "w") as f:
    json.dump(baseline, f, indent=2)

print("Generated k6-summary.json and baseline.json")
