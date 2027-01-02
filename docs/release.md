# Release 0.1.0

Run these steps from a clean checkout of the reviewed, merged commit on
`main`. Confirm its CI run passed, including the image startup check.

## Build and verify

```bash
./gradlew clean check bootJar
sha256sum build/libs/horizons-structured-api-0.1.0.jar
docker build -t horizons-structured-api:0.1.0 .
docker run --rm -p 127.0.0.1:8080:8080 horizons-structured-api:0.1.0
```

In another terminal:

```bash
curl -fsS http://localhost:8080/actuator/health
curl -fsS http://localhost:8080/v3/api-docs -o build/openapi-0.1.0.json
python3 examples/simulator.py
```

Expect health status `UP`, the three versioned API operations in OpenAPI,
and nine bodies sharing one epoch. The last command needs access to JPL.
Stop the container after verification.

## Publish after maintainer approval

1. Verify `git status --short` is clean and `git rev-parse HEAD` matches the
   reviewed commit. Check that `v0.1.0` is unused on the remote.
2. Run `git tag -a v0.1.0 -m "Horizons Structured API 0.1.0"` and
   `git push origin refs/tags/v0.1.0`.
3. Draft a GitHub release from that tag. Attach the executable JAR and the
   exported OpenAPI document. Include the JAR SHA-256, Java 21 requirement,
   single-replica restriction and JPL availability dependency in the notes.
4. Verify the attachments and tag commit before publishing. Users can build
   the container from the tagged Dockerfile. The API path remains `/api/v1`.
