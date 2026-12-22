# Horizons Structured API

Horizons Structured API is an independent, schema-first REST facade for the
[NASA/JPL Horizons](https://ssd.jpl.nasa.gov/horizons/) service. It will turn
Horizons ephemeris output into stable, typed JSON while preserving units,
reference frames, time scales, correction modes, and provenance.

The project is under active development. The current foundation uses Java 21
and Spring Boot; ephemeris endpoints will be added in subsequent issues. See
[plan.md](plan.md) for the roadmap.

> [!IMPORTANT]
> This is an independent open-source project. It is not affiliated with or
> endorsed by NASA or JPL. JPL Horizons remains the source of truth.

## Requirements

- Java 21
- Docker, optionally

The repository includes the Gradle wrapper, so a system Gradle installation is
not required.

## Build and test

```bash
./gradlew check
```

The `check` lifecycle runs the tests and Checkstyle. Java compilation also
enables javac lint checks.

## Run locally

```bash
./gradlew bootRun
```

The health endpoint is available after startup:

```bash
curl http://localhost:8080/actuator/health
```

Expected response:

```json
{"groups":["liveness","readiness"],"status":"UP"}
```

Only the `health` and `info` Actuator endpoints are exposed over HTTP.

## API documentation

After starting the application, the generated OpenAPI description and Swagger
UI are available at:

- `http://localhost:8080/v3/api-docs`
- `http://localhost:8080/swagger-ui.html`

The first documented operation is `POST /api/v1/ephemerides/vectors`. It
validates the vector request contract but returns `501 Not Implemented` until
the client and parser are connected to the public endpoint in roadmap issue 5.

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
docker build -t horizons-structured-api .
docker run --rm -p 8080:8080 horizons-structured-api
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

