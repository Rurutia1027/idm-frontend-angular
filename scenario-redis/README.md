# scenario-redis

`GET /api/redis` does a cache get, and a set on miss, against Redis. The handler opens span `redis.cache.get-or-set`. Lettuce/Redis instrumentation adds Redis client spans under that parent.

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
- `otel.bsp.export.timeout=30s`: the worker times out a stuck export; Redis request threads are not blocked by Collector latency.
- Matching `otel.blrp.*` keys apply to logs. A full queue drops telemetry instead of blocking business threads.

## Run

From the repo root:

```bash
docker compose up -d
```

From this directory, start Redis. Host port `6380` is used so it does not collide with an existing local Redis on `6379`:

```bash
docker compose up -d redis
```

Then:

```bash
mvn -pl scenario-redis spring-boot:run
curl http://localhost:18090/api/redis
```

The first call is a miss (`hit=false`) and writes the key. The second call is a hit.

## Jaeger

Service `scenario-redis`:

```
GET /api/redis
  redis.cache.get-or-set
    GET                         (Redis span)
    SET                         (Redis span, on miss)
```
