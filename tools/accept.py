"""Verify a real server log. ModDevGradle may return success after a mod-loading failure."""
import argparse
from pathlib import Path
import re


def verify(text, benchmark):
    expected = 13 if benchmark else 12
    if not re.search(rf"\bAll {expected} required tests passed\b", text):
        raise SystemExit(f"No confirmation that all {expected} required tests passed")
    if "Mixin apply failed" in text or "MixinInitialisationError" in text:
        raise SystemExit("Failed to apply an observation hook")
    if benchmark:
        matches = re.findall(r"Machinometry tanks=(\d+) server_mean_ms=([\d.]+) "
                             r"server_p95_ms=([\d.]+) heap_bytes=(\d+)", text)
        if [int(row[0]) for row in matches] != [10, 100, 1000]:
            raise SystemExit("Expected one record per tank farm stage")
        for count, mean, p95, heap in matches:
            if min(float(mean), float(p95), int(heap)) <= 0:
                raise SystemExit("Invalid server benchmark measurement")
            print(f"{count} gauges   mean {mean} ms   p95 {p95} ms   heap {int(heap) / (2**20):.1f} MiB")
    print(f"Confirmed {expected} required tests")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log", type=Path)
    parser.add_argument("--benchmark", action="store_true")
    args = parser.parse_args()
    verify(args.log.read_text(errors="replace"), args.benchmark)
