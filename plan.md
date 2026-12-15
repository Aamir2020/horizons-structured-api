# Horizons Structured API — Project Plan

## Purpose

Horizons Structured API is an independent, schema-first REST facade over the NASA/JPL Horizons service. It converts Horizons' text-oriented ephemeris output into stable, typed JSON while preserving the scientific context required to interpret every value.

The service is an adapter, not an orbital calculator. JPL Horizons remains the source of truth.

## Goals

- Provide stable, versioned schemas for JPL Horizons data.
- Make units, reference frames, reference planes, time scales, corrections, and coordinate origins explicit.
- Normalize upstream errors, including errors returned inside HTTP 200 responses.
- Respect JPL fair-use requirements through serialized upstream calls, caching, timeouts, and backoff.
- Publish an OpenAPI specification with useful examples.
- Support language-neutral clients, including the existing solar-system simulator.

## Initial scope

Version 1 focuses on:

1. Vector ephemerides for one target.
2. Object lookup and ambiguity handling.
3. Cached, serialized access to JPL Horizons.
4. A batch vector endpoint for clients such as the solar-system simulator.
5. Documentation, operational health endpoints, and a container image.

The vector response will always include all three position and velocity axes. Two-dimensional clients may ignore the Z axis.

## Out of scope for version 1

- Observer ephemerides
- Orbital elements
- Close-approach tables
- SPK file generation
- Orbit propagation or N-body simulation
- Normalized physical properties such as mass and radius
- User accounts, billing, or persistent user data
- Arbitrary pass-through of Horizons query parameters

## Technical baseline

- Kotlin 2.2 or newer
- Java 21 LTS
- Spring Boot 4.2
- Gradle Kotlin DSL
- Spring MVC and Spring RestClient
- Jackson Kotlin module
- Bean Validation
- springdoc-openapi
- Spring Cache with Caffeine
- Spring Boot Actuator and Micrometer
- JUnit 5, MockK, and MockWebServer or WireMock
- ktlint and Detekt

A single Gradle module will be used initially. The code will keep the public API, application logic, domain model, and Horizons integration separated without introducing a multi-module build prematurely.

## Proposed architecture

```text
src/main/kotlin/io/github/aamir2020/horizons/
├── HorizonsApplication.kt
├── ephemeris/
│   ├── api/
│   ├── application/
│   └── domain/
├── objectlookup/
│   ├── api/
│   ├── application/
│   └── domain/
├── horizons/
│   ├── HorizonsClient.kt
│   ├── HorizonsQueryMapper.kt
│   ├── HorizonsVectorParser.kt
│   └── HorizonsErrorDetector.kt
├── error/
└── config/
```

## API direction

The first public operation will be:

```http
POST /api/v1/ephemerides/vectors
```

A request selects a target, center, time range or explicit epoch list, reference frame, reference plane, units, and correction mode.

A response includes:

- Resolved target and center
- Reference frame and plane
- Time scale and units
- Epoch and Julian date
- Three-dimensional position and velocity
- Optional range and range rate
- Upstream source and API version
- Warnings and provenance metadata

Later version 1 operations:

```http
GET  /api/v1/objects/search?query=mars
POST /api/v1/ephemerides/vectors/batch
```

The service will never accept arbitrary upstream parameters. Public inputs will be validated and mapped to an allow-listed Horizons query.

## Error model

Errors will use RFC Problem Details with `application/problem+json`.

Expected mappings:

- `400`: malformed request
- `404`: target not found
- `409`: ambiguous target selection
- `422`: scientifically invalid Horizons request
- `429`: local capacity or rate limit exceeded
- `502`: malformed or unexpected upstream response
- `503`: Horizons unavailable
- `504`: Horizons timeout

## Upstream safety

JPL asks automated clients to cache results, avoid redundant traffic, make only one request at a time, back off during failures, and identify themselves with an application-specific User-Agent.

Version 1 will therefore:

- Canonicalize requests for deterministic cache keys.
- Cache successful responses.
- Collapse identical concurrent requests into one upstream call.
- Permit only one in-flight Horizons request.
- Bound the local waiting queue.
- Configure connection and response timeouts.
- Retry only transient failures with limited exponential backoff and jitter.
- Run as a single application replica until distributed coordination is implemented.
- Record cache, queue, upstream latency, and parser-failure metrics.

## Testing strategy

- Unit tests for domain validation and query mapping.
- Golden-file parser tests using unmodified Horizons responses.
- Coverage for scientific notation, negative values, unavailable values, and format variations.
- HTTP client tests against a controlled fake server.
- MockMvc controller and error-contract tests.
- OpenAPI snapshot validation.
- A concurrency test proving upstream calls are serialized.
- Optional live Horizons smoke tests excluded from normal CI.

## Roadmap

1. Bootstrap the Kotlin/Spring project and CI.
2. Define the vector ephemeris domain model and OpenAPI contract.
3. Implement the Horizons client and capture upstream fixtures.
4. Implement and regression-test the vector response parser.
5. Expose the vector endpoint with validation and normalized errors.
6. Add caching, request coalescing, serialization, resilience, and metrics.
7. Add structured object lookup.
8. Add the sequential batch vector endpoint.
9. Complete documentation, simulator migration example, container build, and the first release.

Each roadmap item is tracked by a short GitHub issue and should normally be delivered by one pull request.

## Contribution workflow

1. Select the next open roadmap issue.
2. Create a typed branch using `feat/<number>-<short-slug>`, `bugfix/<number>-<short-slug>`, or `chore/<number>-<short-slug>` according to the work's primary purpose.
3. Implement only that issue's scope.
4. Run all relevant checks.
5. Commit and push the branch.
6. Open a pull request that links and closes the issue, and assign it to `Aamir2020`.
7. Wait for maintainer review, comments, and merge.

Pull requests must not include unrelated changes. Follow-up work discovered during implementation should become a separate issue unless it is required to satisfy the current issue's acceptance criteria.

## Definition of done

A roadmap issue is complete when:

- Its acceptance criteria are met.
- Relevant automated tests are present and passing.
- Static analysis and formatting checks pass.
- Public behavior is documented in OpenAPI and the README where applicable.
- The branch is pushed and a focused pull request is ready for review.
