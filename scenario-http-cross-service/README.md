# scenario-http-cross-service

The gateway endpoint `GET /api/cross-service` calls the downstream service over HTTP. The OpenTelemetry starter injects W3C `tracecontext` and `baggage` on the client request and extracts them on the server, so both services share one trace.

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

- `otel.bsp.max.queue.size=2048`: bounded queue of finished spans. Gateway and downstream request threads only enqueue.
- `otel.bsp.max.export.batch.size=512`: at most 512 spans per Collector export.
- `otel.bsp.schedule.delay=5s`: export at least every 5 seconds.
- `otel.bsp.export.timeout=30s`: the export worker times out; HTTP threads are not blocked by Collector latency.
- Matching `otel.blrp.*` keys apply to logs. A full queue drops telemetry instead of blocking business threads.

## Run

```bash
docker compose up -d
```

Terminal 1:

```bash
mvn -pl scenario-http-cross-service spring-boot:run -Dspring-boot.run.main-class=demo.otel.httpcross.downstream.DownstreamApplication
```

Terminal 2:

```bash
mvn -pl scenario-http-cross-service spring-boot:run
```

```bash
curl http://localhost:18086/api/cross-service
```

## Jaeger

One trace with two services:

```
http-gateway     GET /api/cross-service
  http-gateway   GET /internal/hello          (client span)
    http-downstream GET /internal/hello       (server span)
```
