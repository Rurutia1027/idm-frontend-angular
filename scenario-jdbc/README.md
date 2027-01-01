# scenario-jdbc

`GET /api/jdbc` queries an in-memory H2 database. The handler opens span `jdbc.load-user`, and the OpenTelemetry starter adds a JDBC span around the SQL call.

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

- `otel.bsp.max.queue.size=2048`: bounded span queue. The JDBC request thread enqueues finished spans and returns.
- `otel.bsp.max.export.batch.size=512`: at most 512 spans per Collector export.
- `otel.bsp.schedule.delay=5s`: export at least every 5 seconds.
- `otel.bsp.export.timeout=30s`: export timeout is on the worker thread, so a slow Collector does not block the query thread.
- Matching `otel.blrp.*` keys apply to logs. A full queue drops telemetry instead of blocking business threads.

## Run

```bash
docker compose up -d
mvn -pl scenario-jdbc spring-boot:run
curl http://localhost:18088/api/jdbc
```

## Jaeger

Service `scenario-jdbc`:

```
GET /api/jdbc
  jdbc.load-user
    SELECT users          (JDBC span)
```
