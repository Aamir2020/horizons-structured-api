# Horizons Structured API

Horizons Structured API is an independent, schema-first REST facade for the
[NASA/JPL Horizons](https://ssd.jpl.nasa.gov/horizons/) service. It turns
Horizons ephemeris output into stable, typed JSON while preserving units,
reference frames, time scales, correction modes, and provenance.

The project uses Java 21 and Spring Boot. See the [architecture guide](docs/architecture.md),
[simulator migration](docs/simulator.md), [0.1.0 release instructions](docs/release.md)
and [roadmap](plan.md).

> [!IMPORTANT]
> This is an independent open-source project. It is not affiliated with or
> endorsed by NASA or JPL. JPL Horizons remains the source of truth.

## Requirements

- JDK 21 for local builds, or Docker for the container build
- Python 3.10+ for the optional simulator example
- Internet access for the first dependency download and live JPL requests

The repository includes the Gradle wrapper, so a system Gradle installation is
not required.

## Build and test

```bash
git clone https://github.com/Aamir2020/horizons-structured-api.git
cd horizons-structured-api
./gradlew check bootJar
```

The `check` lifecycle runs the tests and Checkstyle. Java compilation also
enables javac lint checks. The executable artifact is
`build/libs/horizons-structured-api-0.1.0.jar`. On Windows use `gradlew.bat`.

## Run locally

```bash
./gradlew bootRun
```

Alternatively, run `java -jar build/libs/horizons-structured-api-0.1.0.jar`.
Use a second terminal for the examples below.

The health endpoint is available after startup:

```bash
curl http://localhost:8080/actuator/health
```

Expected response:

```json
{"groups":["liveness","readiness"],"status":"UP"}
```

Actuator exposes `health`, `info`, and `metrics` over HTTP. Restrict access to
`/actuator/metrics` to monitoring clients in production.

## API documentation

After starting the application, the generated OpenAPI description and Swagger
UI are available at:

- `http://localhost:8080/v3/api-docs`
- `http://localhost:8080/swagger-ui.html`

Request a Mars state vector relative to the solar system barycenter with:

```bash
curl -X POST http://localhost:8080/api/v1/ephemerides/vectors \
  -H 'Content-Type: application/json' \
  -d '{"target":{"id":"499"},"center":{"id":"500@0"},"epochs":["2027-01-01T00:00:00Z"]}'
```

For a uniform range, replace `epochs` with
`"epochRange":{"start":"2027-01-01T00:00:00Z","stop":"2027-01-02T00:00:00Z","step":"PT1H"}`.
The stop must follow the start. Steps must be positive whole minutes.
Both forms support up to 10,000 epochs, including the start of a range.
Long explicit lists can hit upstream URL limits sooner. Prefer a range for
regular sampling. The default options are `ICRF`, `FRAME`, `KM_S` and `NONE`
for frame, plane, units and correction. Check the returned metadata before
using the XYZ position and velocity. Range and range rate may be unavailable.
Version 1 covers state vectors and object lookup. Observer tables, orbital
elements, mass, radius and orbit propagation are outside its scope.

Errors use `application/problem+json`. Invalid requests return 400, unknown
objects 404, ambiguous selections 409, and queries rejected by Horizons 422.
Unexpected responses return 502, service outages 503, and timeouts 504.

## Batch vectors

Request 1–10 targets with the same center, time selection and vector options.
Replace the single `target` with a `targets` array:

```bash
curl -X POST http://localhost:8080/api/v1/ephemerides/vectors/batch \
  -H 'Content-Type: application/json' \
  -d '{"targets":[{"id":"499"},{"id":"599"}],"center":{"id":"500@0"},"epochs":["2027-01-01T00:00:00Z"]}'
```

The service validates the whole batch before dispatch. Invalid batches return
HTTP 400. Valid batches return HTTP 200 with a `results` array in request order,
including repeated targets. Each entry contains the requested `target` and
either a full vector `response` or an `error` with Problem Details, including
the individual HTTP status. Processing continues after a target fails, even
if every target fails. Cache hits reuse single-target responses and misses run
sequentially, so large batches can take longer.

## Object search

Search by name, designation or identifier before requesting vectors:

```bash
curl -G http://localhost:8080/api/v1/objects/search --data-urlencode 'query=Juno'
```

Use a nonblank query of up to 128 characters. The response contains `count`
and `matches` in JPL order. Each match includes a string SPK `id`, `name`,
`classification`, nullable primary `designation`, and `aliases`. Use the chosen
match's `id` as `target.id` in a vector request. Zero matches return HTTP 200
with `{"count":0,"matches":[]}`. Multiple matches are returned together.

Search uses [JPL Horizons Lookup](https://ssd-api.jpl.nasa.gov/doc/horizons_lookup.html)
at `/api/horizons_lookup.api` on the configured Horizons host. Searches share
the vector request queue and retry limits. The search cache holds up to
1,000 successful queries for 10 minutes.

## Python simulator client

With the service running, fetch one typed 3D snapshot for the Sun and eight
planets in meters and meters per second:

```bash
python3 examples/simulator.py
```

The [migration guide](docs/simulator.md) shows how to reuse the snapshot in
the existing simulator's two-dimensional initialization code.

## Upstream limits and monitoring

Run **one application replica**. The queue and cache are local to the JVM.
Multiple replicas would each make independent calls to Horizons.

Equivalent mapped queries share one in-flight request. Caffeine stores parsed
successes for 10 minutes with a total budget of 50,000 state vectors.
One distinct query runs at a time. Up to 16 others can wait for 10 seconds
before receiving HTTP 429. Duplicate callers wait up to 120 seconds for the
shared result. Transient HTTP, connection and timeout failures get up to two
retries with jittered exponential backoff, starting at 250 ms.

Inspect `/actuator/metrics/{name}` for `horizons.queue.depth`,
`horizons.queue.rejected`, `horizons.cache.hits`, `horizons.cache.misses`,
`horizons.cache.coalesced`, `horizons.upstream.latency` (per attempt),
`horizons.upstream.retries`, and `horizons.parser.failures`.

## Horizons client configuration

The upstream client uses the official JPL Horizons endpoint by default. Its
runtime settings can be overridden with environment variables:

| Variable | Default |
| --- | --- |
| `HORIZONS_BASE_URL` | `https://ssd.jpl.nasa.gov/api/horizons.api` |
| `HORIZONS_USER_AGENT` | `horizons-structured-api/0.1` |
| `HORIZONS_CONNECT_TIMEOUT` | `5s` |
| `HORIZONS_READ_TIMEOUT` | `30s` |

## Run with Docker

```bash
docker build -t horizons-structured-api:0.1.0 .
docker run --rm -p 127.0.0.1:8080:8080 horizons-structured-api:0.1.0
```

## Technology

- Java 21
- Spring Boot and Spring MVC
- Gradle Kotlin DSL
- JUnit 5
- Checkstyle and javac linting
- GitHub Actions

## Contributing

Work is organized as one issue per branch and pull request. Branches use
`feat/<number>-<short-slug>` for new behavior,
`bugfix/<number>-<short-slug>` for defect corrections, or
`chore/<number>-<short-slug>` for maintenance. Run `./gradlew check` before
opening a pull request and keep unrelated changes out of the branch.

