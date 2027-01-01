# OTel in Action

A simple `user` / `group` / `org` domain, used to walk through OpenTelemetry from SDK instrumentation and context
collection, to cross-service propagation, then Collector sampling and Jaeger storage.

Trace storage sand viewing go through **Jaeger**. Applications do not write to Jaeger directly:

```
Spring SDK -- OTLP --> OTel Collecttor --OTLP--> Jaeger (storage + UI)
```

```
/*
 * OTel in Action — component communication
 *
 * Business path (one POST /api/onboard):
 *
 *   Client
 *     |
 *     | HTTP :18080  POST /api/onboard
 *     v
 *   gateway-service
 *     | \
 *     |  \ HTTP :18083  GET /orgs/{id}
 *     |   \----------------------------> org-service
 *     |
 *     | gRPC :19091  UserService.CreateUser
 *     +--------------------------------> user-service
 *     |
 *     | Kafka topic  user.created
 *     +------------> Kafka :9092 / :19092
 *                         |
 *                         | consume
 *                         v
 *                    group-service
 *                         |
 *                         | RabbitMQ exchange org.membership
 *                         | queue org.membership.queue
 *                         v
 *                      RabbitMQ :5672
 *                         |
 *                         | consume
 *                         v
 *                    org-service
 *
 * Also available, not on the onboard path:
 *   gateway-service --HTTP--> org-service     GET /api/orgs/{id}
 *   user-service              HTTP :18081     GET /users/{id}
 *   group-service             HTTP :18082     GET /groups/{id}/members
 *   org-service               HTTP :18083     GET /orgs/{id}/members
 *
 * Telemetry path:
 *
 *   gateway-service --+
 *   user-service -----+  OTLP gRPC :4317
 *   group-service ----+----------------> OTel Collector
 *   org-service ------+                      |
 *                                            | OTLP traces
 *                                            v
 *                                         Jaeger
 *                                            |
 *                                            | UI :16686
 *                                            v
 *                                          Browser
 *
 *   Collector debug exporter prints metrics/logs to Collector logs.
 *   Apps never write to Jaeger directly.
 */
```

## How the project is split

| Project           | Port               | Communication                                              | OTel topic                                                                   |
|-------------------|--------------------|------------------------------------------------------------|------------------------------------------------------------------------------|
| `gateway-service` | 18080              | HTTP entry; calls org over HTTP, user over gRPC, and Kafka | head sampling, baggage, W3C propagation, orchestration spans                 |
| `user-service`    | 18081 / gRPC 19091 | gRPC                                                       | gRPC interceptor, manual spans, attributes, events, exception recording      |
| `group-service`   | 18082              | Kafka consume, RabbitMQ produce                            | Kafka auto-instrumentation, async trace continuation, RabbitMQ manual inject |
| `org-service`     | 18083              | HTTP + RabbitMQ consume                                    | HTTP auto-instrumentation, RabbitMQ manual extract, consumer spans           |
| `proto`           | -                  | `user.v1.UserService`                                      | gRPC contract                                                                |
| `common`          | -                  | events and tracing helpers                                 | RabbitMQ context inject / extract                                            |

Cross-service path for one onboard request:

``` 
POST /api/onboard 
  --> gateway-service 
     --> HTTP org-service GET /orgs/{id}
     --> gRPC user-service CreateUser 
     --> Kafka user.created 
         -> group-service join group 
         -> RabbitMQ org.membership
            -> org-service record org membership  
```

In Jaeger you should see the same trace pass through `gateway-service`, `org-service`, `user-service`, and
`group-service`.

## Start

Requires Docker, Java 17+, and Maven

Start infrastructure only (Kafka, RabbitMQ, Collector, Jaeger):

```bash 
docker compose up -d 
```

```bash 
./scripts/run-local.sh 
```

Or bring up the apps together with Compose:

```bash 
docker compose --profile apps up -d --build 
```

Run the business flow:

```bash 
./scripts/demo.sh
```

Open the Jaeger UI: [http://localhost:16686](http://localhost:16686), and select Service `gateway-service`.

Stop local processes:

```bash
./scripts/stop-local.sh
```

## Sampling

- **Head sampling (SDK)**: `gateway-service` / `org-service` use `parentbased_traceidratio`. The default is `1.0` so the
  first run can show a complete trace in Jaeger. Override the ratio with an environment variable:

```bash
OTEL_TRACES_SAMPLER_ARG=0.2 ./scripts/run-local.sh
```

- **Tail sampling (Collector)**: error traces, business traces with `demo.keep=true`, and slow requests are kept;
  everything else is sampled at 20%. Requests such as `/health` are more likely to be dropped.

## Propagation

- HTTP / gRPC / Kafka: W3C `tracecontext` + `baggage`
- Gateway writes baggage: `tenant.id`, `demo.scenario`
- RabbitMQ: the Starter does not auto-instrument it, so `common` manually writes and reads context on AMQP headers

## Collection

Each service sends traces, metrics, and logs to the Collector on `:4317` via OTLP gRPC.

- traces: after tail sampling, they go to Jaeger
- metrics / logs: the Collector `debug` exporter prints them to Collector logs; locally, inspect with
  `docker compose logs -f otel-collector`

## Common URLs

| Component      | URL                                 |
|----------------|-------------------------------------|
| Gateway        | http://localhost:18080              |
| Jaeger UI      | http://localhost:16686              |
| RabbitMQ UI    | http://localhost:15672  guest/guest |
| Collector OTLP | localhost:4317 / 4318               |
