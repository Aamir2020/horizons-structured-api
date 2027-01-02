# Architecture

One Java 21 Spring MVC process serves all endpoints. JPL provides the trajectories.
The service translates requests and validates responses. Clients handle propagation,
rendering, and physical properties such as mass.

## Vector request path

1. `VectorEphemerisController` validates the entire JSON body. Both request types
   inherit `VectorOptions`, including the exclusive choice of range or epochs.
2. `VectorEphemerisService` constructs a `HorizonsVectorRequest` for each target.
   A batch iterates in input order. Each target uses the same path as a single request.
3. `VectorRequestCoordinator` keys its Caffeine cache and pending futures by the
   allow-listed parameter map from `HorizonsQueryMapper`. Concurrent callers for
   the same query share a future. A cache hit bypasses the upstream queue.
4. `HorizonsGateway` bounds admission and holds one permit across the HTTP call
   and any retries. `HorizonsClient` uses Spring RestClient with connection and
   read timeouts. The gateway maps transport and HTTP failures to API errors.
5. `HorizonsVectorParser` checks for errors inside the JSON envelope, extracts
   metadata and parses the CSV between `$$SOE` and `$$EOE`. Successful parsed
   responses enter the cache. A target failure becomes Problem Details, either
   at the HTTP level or inside that target's batch result.

## Object search

`ObjectLookupService` uses a separate Caffeine cache keyed by the trimmed search
string. It uses the same gateway and client to call the Horizons Lookup API,
checks the reported count and maps each match to a typed result. An empty
match list is a successful search. Vector selection can still fail if the
requested trajectory or time span is unavailable.

## Operating boundaries

The queue, in-flight requests and caches live in one JVM. Restarting clears
them. Multiple processes would bypass the global one-call limit. Deploy one
replica and avoid overlapping deployments until coordination is distributed.

Actuator health measures local application readiness. It does not query JPL.
Use [the metrics and limits](../README.md#upstream-limits-and-monitoring) to
distinguish queue pressure, transient failures and changes in response format.
Normal CI uses fixtures, a local HTTP server and mocked clients. The simulator
example makes live requests and is a manual smoke test.
