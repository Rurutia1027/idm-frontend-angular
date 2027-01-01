# scenario-messaging

One HTTP request produces and consumes a Kafka message, then produces and consumes a RabbitMQ message. Kafka instrumentation carries W3C context automatically. RabbitMQ does not, so this app injects and extracts context on AMQP headers.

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

- `otel.bsp.max.queue.size=2048`: bounded span queue. The request thread enqueues and continues; it does not wait for the Collector.
- `otel.bsp.max.export.batch.size=512`: at most 512 spans per export.
- `otel.bsp.schedule.delay=5s`: export at least every 5 seconds.
- `otel.bsp.export.timeout=30s`: export timeout applies to the worker thread. A full queue drops spans instead of blocking business threads.
- The same keys exist under `otel.blrp.*` for logs.

## Run

From the repo root, start Collector and Jaeger:

```bash
docker compose up -d
```

From this directory, start Kafka and RabbitMQ if they are not already running:

```bash
docker compose up -d kafka rabbitmq
```

Then:

```bash
mvn -pl scenario-messaging spring-boot:run
curl http://localhost:18085/api/messaging
```

## Jaeger

Service `scenario-messaging`. One trace:

```
GET /api/messaging
  messaging.request
    messaging.kafka.consume
    messaging.rabbit.consume
```

Kafka producer/consumer spans from auto-instrumentation may also appear around those hops.
