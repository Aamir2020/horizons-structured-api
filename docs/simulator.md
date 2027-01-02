# Migrating the solar-system simulator

The [simulator handler](https://github.com/Aamir2020/solar-system-simulator/blob/main/src/ephemeris_request_handler.py)
requests one body at a time, parses X/Y and VX/VY with regular expressions,
converts kilometers to meters and returns a local mass. The plotting code
calls `send_request(name)` for each body.

Start the API using the [README](../README.md#run-locally). From the API
repository root, run the standalone client with Python 3.10 or newer:

```bash
python3 examples/simulator.py
```

Set `HORIZONS_API_URL` to override `http://localhost:8080`. The client uses only
the standard library. One batch requests the Sun and eight planets relative
to the solar system barycenter at a common UTC instant. The example selects
geometric ecliptic vectors, checks metadata, and converts all three axes from
km and km/s to m and m/s. A failed target stops initialization so the
integrator cannot silently run with a missing body.

## Keep the current two-dimensional integrator

Copy [simulator.py](../examples/simulator.py) into the simulator's `src/`
directory. In `ephemeris_request_handler.py`, keep the existing
`ephemeris_request_handler_impl.planetary_ids` dictionary. Replace the direct
Horizons request and text parser with this adapter, keeping the imports at
module scope and the methods inside the class:

```python
from datetime import datetime, timezone
from functools import lru_cache
from simulator import snapshot


class ephemeris_request_handler_impl:
    # Keep the existing planetary_ids dictionary here.

    @classmethod
    @lru_cache(maxsize=1)
    def initial_states(cls):
        ids = [str(body[0]) for body in cls.planetary_ids.values()]
        return snapshot(ids, datetime.now(timezone.utc).isoformat(timespec="seconds"))

    @classmethod
    def send_request(cls, celestial_object):
        target, mass = cls.planetary_ids[celestial_object]
        state = cls.initial_states()[str(target)]
        p, v = state.position_m, state.velocity_m_s
        return [p.x, p.y], [v.x, v.y], mass
```

The first call loads all bodies. Subsequent calls reuse that snapshot for
the lifetime of the simulation. The adapter projects onto the ecliptic XY
plane because the current integrator uses two-element arrays. A 3D integrator
can also use `p.z` and `v.z`. The server's epoch string carries the Horizons
calendar label. The example requests UTC explicitly through an offset-aware
timestamp instead of passing a local wall-clock time.
