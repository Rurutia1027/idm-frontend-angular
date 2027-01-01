# scenario-async-callback

This scenario shows two async callbacks. `@Async` does not copy OpenTelemetry context, so `async.callback.lost` usually starts a new trace. The second callback captures `Context.current()` and restores it with `Context.wrap`, so `async.callback.restored` stays under `async.request`.

Finished spans are handed to `BatchSpanProcessor`. The request thread only enqueues them. Export to the Collector happens later on the processor worker thread.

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

- `otel.bsp.max.queue.size=2048`: bounded queue. If it fills, spans are dropped instead of blocking the app thread.
- `otel.bsp.max.export.batch.size=512`: the worker sends at most 512 spans per Collector export.
- `otel.bsp.schedule.delay=5s`: export at least every 5 seconds.
- `otel.bsp.export.timeout=30s`: the worker times out a stuck export. Collector slowness stays off the business thread.
- Matching `otel.blrp.*` keys apply to logs.

## Run

```bash
docker compose up -d
mvn -pl scenario-async-callback spring-boot:run
curl http://localhost:18089/api/async
```

The JSON response includes `parentTraceId`, `lostCallbackTraceId`, and `restoredCallbackTraceId`.

## Jaeger

Service `scenario-async-callback`.

Restored path, one trace:

```
GET /api/async
  async.request
    async.callback.restored
```

Lost path: `async.callback.lost` appears as a separate trace because the callback thread had no parent context.
