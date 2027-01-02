"""Fetch one barycentric snapshot for the Sun and eight planets (Python 3.10+)."""

import json
import os
from dataclasses import dataclass
from datetime import datetime, timezone
from urllib.request import Request, urlopen


@dataclass(frozen=True)
class Vector3:
    x: float
    y: float
    z: float

    @classmethod
    def from_kilometers(cls, value: dict) -> "Vector3":
        return cls(*(value[axis] * 1000.0 for axis in ("x", "y", "z")))


@dataclass(frozen=True)
class State:
    epoch_utc: str
    position_m: Vector3
    velocity_m_s: Vector3


def snapshot(ids: list[str], epoch_utc: str) -> dict[str, State]:
    base = os.environ.get("HORIZONS_API_URL", "http://localhost:8080").rstrip("/")
    payload = {
        "targets": [{"id": target} for target in ids],
        "center": {"id": "500@0"},
        "epochs": [epoch_utc],
        "referenceFrame": "ICRF",
        "referencePlane": "ECLIPTIC",
        "units": "KM_S",
        "correction": "NONE",
    }
    request = Request(
        base + "/api/v1/ephemerides/vectors/batch",
        data=json.dumps(payload).encode(),
        headers={"Content-Type": "application/json"},
    )
    with urlopen(request, timeout=180) as response:
        results = json.load(response)["results"]

    states = {}
    for target, result in zip(ids, results, strict=True):
        if result["target"]["id"] != target:
            raise ValueError(f"Unexpected target order at {target}")
        if "error" in result:
            error = result["error"]
            raise RuntimeError(f"Target {target}: {error['status']} {error['detail']}")
        data = result["response"]
        if (data["target"]["id"] != target or data["center"]["id"] != "0"
                or data["timeScale"] != "UTC" or data["referenceFrame"] != "ICRF"
                or data["referencePlane"] != "ECLIPTIC" or data["correction"] != "NONE"
                or data["units"]["position"] != "KILOMETER"
                or data["units"]["velocity"] != "KILOMETERS_PER_SECOND"):
            raise ValueError(f"Unexpected vector metadata for {target}")
        state, = data["states"]
        states[target] = State(
            state["epoch"],
            Vector3.from_kilometers(state["position"]),
            Vector3.from_kilometers(state["velocity"]),
        )
    if len({state.epoch_utc for state in states.values()}) != 1:
        raise ValueError("Expected a single common epoch")
    return states


if __name__ == "__main__":
    now = datetime.now(timezone.utc).isoformat(timespec="seconds")
    bodies = ["10", "199", "299", "399", "499", "599", "699", "799", "899"]
    for body, initial_state in snapshot(bodies, now).items():
        print(body, initial_state)
