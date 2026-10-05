import json
import random
import uuid
from datetime import datetime, timezone

random.seed(42)

events = []
base_lat = 40.7580
base_lon = -73.9855

for i in range(2000):
    event_type = random.choice(["driver_ping", "ride_request", "completion"])
    d_id = str(uuid.uuid4())
    lat = base_lat + random.uniform(-0.05, 0.05)
    lon = base_lon + random.uniform(-0.05, 0.05)
    ts = int(datetime.now(timezone.utc).timestamp() * 1000) - (2000 - i) * 1000

    events.append({
        "type": event_type,
        "driverId": d_id,
        "lat": lat,
        "lon": lon,
        "ts": ts,
        "actualDuration": random.uniform(100, 600)
    })

with open("src/test/resources/traces/city-trace.jsonl", "w") as f:
    for ev in events:
        f.write(json.dumps(ev) + "\n")

print("Generated city-trace.jsonl with 2000 events.")
