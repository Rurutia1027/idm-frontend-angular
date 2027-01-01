# OTel in Action

Independent OpenTelemetry scenarios. Each directory is a small Spring Boot app you can run and inspect in Jaeger.

Start the shared Collector and Jaeger from the repo root, then open the scenario you want:

| Scenario | What it shows |
| --- | --- |
| [`scenario-http-cross-service`](scenario-http-cross-service/README.md) | HTTP gateway calling a downstream service with trace context propagation |
| [`scenario-thread-context`](scenario-thread-context/README.md) | Parent-child thread propagation with a baggage user ID |
| [`scenario-async-callback`](scenario-async-callback/README.md) | Async callback context loss/restore and batch-processor backpressure |
| [`scenario-messaging`](scenario-messaging/README.md) | Kafka and RabbitMQ produce/consume with trace propagation |
| [`scenario-jdbc`](scenario-jdbc/README.md) | Single service with traced JDBC calls |
| [`scenario-redis`](scenario-redis/README.md) | Redis cache get/set with a Redis span |
| [`scenario-circuit-breaker`](scenario-circuit-breaker/README.md) | Resilience4j circuit breaker closed, failing, and open traces |

```bash
docker compose up -d
```

Jaeger UI: [http://localhost:16686](http://localhost:16686). Collector OTLP: `localhost:4317`.
