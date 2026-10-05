#!/usr/bin/env bash
set -e

echo "Running load test verification script..."
python3 scripts/check_latency_gate.py
