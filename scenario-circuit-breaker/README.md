# scenario-circuit-breaker

A single Spring Boot service calls its own `/internal/downstream` endpoint through a Resilience4j circuit breaker named `downstream`. Successful calls produce HTTP client/server spans. Failed downstream calls record an error span and a fallback span. After the failure window fills, the breaker opens and later requests skip the downstream call entirely.

## Breaker config

```yaml
resilience4j:
  circuitbreaker:
    instances:
      downstream:
        sliding-window-type: COUNT_BASED
        sliding-window-size: 4
        minimum-number-of-calls: 4
        failure-rate-threshold: 50
        wait-duration-in-open-state: 30s
        permitted-number-of-calls-in-half-open-state: 1
        automatic-transition-from-open-to-half-open-enabled: false
```

The breaker stays closed until it has seen 4 calls. Four failures in that window open it. The fourth failure still reaches downstream and then opens the breaker. While it is open, Resilience4j throws `CallNotPermittedException` and the fallback runs without contacting downstream.

## YAML

```yaml
otel:
  bsp:
    max:
      queue:
        size: 2048
      export:
        batch:
          size: 512
    schedule:
      delay: 5s
    export:
      timeout: 30s
```

- `otel.bsp.max.queue.size=2048`: bounded span queue. The request thread only enqueues finished spans.
- `otel.bsp.max.export.batch.size=512`: at most 512 spans per Collector export.
- `otel.bsp.schedule.delay=5s`: export at least every 5 seconds.
- `otel.bsp.export.timeout=30s`: the worker times out a stuck export; request threads stay free.
- Matching `otel.blrp.*` keys apply to logs. A full queue drops telemetry instead of blocking business threads.

## Run

From the repo root:

```bash
docker compose up -d
mvn -pl scenario-circuit-breaker spring-boot:run
```

Closed breaker, successful downstream call:

```bash
curl http://localhost:18093/api/circuit/ok
curl -X POST http://localhost:18093/api/circuit/reset
```

Trip the breaker with four failing downstream calls, then call again while it is open:

```bash
curl http://localhost:18093/api/circuit/fail
curl http://localhost:18093/api/circuit/fail
curl http://localhost:18093/api/circuit/fail
curl http://localhost:18093/api/circuit/fail
curl http://localhost:18093/api/circuit/state
curl http://localhost:18093/api/circuit/ok
```

Reset for another run:

```bash
curl -X POST http://localhost:18093/api/circuit/reset
```

## Jaeger

Service `scenario-circuit-breaker`.

Breaker closed, downstream succeeds:

```
GET /api/circuit/ok
  circuit.downstream-call
    GET /internal/downstream          (HTTP client span)
      GET /internal/downstream        (HTTP server span)
```

Breaker closed, downstream fails (fallback still runs):

```
GET /api/circuit/fail
  circuit.downstream-call             (ERROR)
    GET /internal/downstream          (HTTP client span, ERROR)
      GET /internal/downstream        (HTTP server span, ERROR)
  circuit.fallback
```

Breaker open:

```
GET /api/circuit/ok
  circuit.breaker.open
```

The open-state trace has no downstream HTTP spans, because the breaker rejects the call before RestClient runs.
