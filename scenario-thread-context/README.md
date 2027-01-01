# scenario-thread-context

The request thread stores a user ID in OTel baggage and on the current span, then forks 10 child threads. Each child restores context with `Context.wrap`, reads the same user ID, and opens a child span. Alibaba TTL is not used.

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

- `otel.bsp.max.queue.size=2048`: bounded queue of finished spans. The request thread only enqueues; it does not wait for the Collector.
- `otel.bsp.max.export.batch.size=512`: at most 512 spans leave in one export.
- `otel.bsp.schedule.delay=5s`: the worker exports at least every 5 seconds.
- `otel.bsp.export.timeout=30s`: a stuck export fails on the worker thread, not on the business thread.
- The same keys exist under `otel.blrp.*` for logs. If a queue is full, new spans/logs are dropped instead of blocking the app.

## Run

```bash
docker compose up -d
mvn -pl scenario-thread-context spring-boot:run
curl -H 'X-User-Id: user-42' http://localhost:18084/api/fanout
```

If the root Collector/Jaeger stack is already running, skip the scenario `docker compose up`.

## Jaeger

Service `scenario-thread-context`. One trace:

```
GET /api/fanout
  thread.fanout                  user.id=user-42
    thread.db.load-profile
    thread.db.load-orders
    ...
    thread.db.load-entitlements
```

The 10 `thread.db.*` spans are children of `thread.fanout`.
