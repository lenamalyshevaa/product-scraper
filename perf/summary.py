"""Таблица из отчётов JMeter: python3 perf/summary.py before after"""
import json
import sys

print(f"{'прогон':10}{'запрос':30}{'кол-во':>8}{'ошибки':>8}{'среднее':>9}{'p95':>8}{'запр/с':>8}")
for label in sys.argv[1:]:
    with open(f"perf/results/{label}/statistics.json") as file:
        rows = json.load(file)
    for name, row in sorted(rows.items()):
        print(f"{label:10}{name:30}{row['sampleCount']:8}{row['errorPct']:7.1f}%"
              f"{row['meanResTime']:9.0f}{row['pct2ResTime']:8.0f}{row['throughput']:8.1f}")
