package demo.otel.messaging;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class MessagingService {

    public static final String KAFKA_TOPIC = "scenario.messaging";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final OpenTelemetry openTelemetry;
    private final Tracer tracer;
    private final Map<String, CompletableFuture<String>> kafkaWaiters = new ConcurrentHashMap<>();
    private final Map<String, CompletableFuture<String>> rabbitWaiters = new ConcurrentHashMap<>();

    public MessagingService(
            KafkaTemplate<String, String> kafkaTemplate,
            RabbitTemplate rabbitTemplate,
            OpenTelemetry openTelemetry) {
        this.kafkaTemplate = kafkaTemplate;
        this.rabbitTemplate = rabbitTemplate;
        this.openTelemetry = openTelemetry;
        this.tracer = openTelemetry.getTracer("scenario-messaging");
    }

    public MessagingResult run() throws Exception {
        String requestId = UUID.randomUUID().toString();
        Span parent = tracer.spanBuilder("messaging.request")
                .setAttribute("demo.keep", "true")
                .setAttribute("request.id", requestId)
                .startSpan();
        try (Scope ignored = parent.makeCurrent()) {
            CompletableFuture<String> kafkaDone = new CompletableFuture<>();
            kafkaWaiters.put(requestId, kafkaDone);
            kafkaTemplate.send(KAFKA_TOPIC, requestId, requestId).get(5, TimeUnit.SECONDS);
            kafkaDone.get(10, TimeUnit.SECONDS);

            CompletableFuture<String> rabbitDone = new CompletableFuture<>();
            rabbitWaiters.put(requestId, rabbitDone);
            MessageProperties properties = new MessageProperties();
            properties.setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN);
            RabbitTrace.inject(openTelemetry, properties);
            rabbitTemplate.send("", RabbitConfig.QUEUE, new Message(requestId.getBytes(StandardCharsets.UTF_8), properties));
            rabbitDone.get(10, TimeUnit.SECONDS);

            return new MessagingResult(requestId, parent.getSpanContext().getTraceId());
        } finally {
            kafkaWaiters.remove(requestId);
            rabbitWaiters.remove(requestId);
            parent.end();
        }
    }

    @KafkaListener(topics = KAFKA_TOPIC, groupId = "messaging-demo")
    public void onKafka(String requestId) {
        Span span = tracer.spanBuilder("messaging.kafka.consume")
                .setSpanKind(SpanKind.CONSUMER)
                .setAttribute("demo.keep", "true")
                .setAttribute("request.id", requestId)
                .startSpan();
        try (Scope ignored = span.makeCurrent()) {
            CompletableFuture<String> waiter = kafkaWaiters.get(requestId);
            if (waiter != null) {
                waiter.complete(span.getSpanContext().getTraceId());
            }
        } finally {
            span.end();
        }
    }

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onRabbit(Message message) {
        Context extracted = RabbitTrace.extract(openTelemetry, message);
        try (Scope parent = extracted.makeCurrent()) {
            Span span = tracer.spanBuilder("messaging.rabbit.consume")
                    .setSpanKind(SpanKind.CONSUMER)
                    .setAttribute("demo.keep", "true")
                    .startSpan();
            try (Scope ignored = span.makeCurrent()) {
                String requestId = new String(message.getBody(), StandardCharsets.UTF_8);
                span.setAttribute("request.id", requestId);
                CompletableFuture<String> waiter = rabbitWaiters.get(requestId);
                if (waiter != null) {
                    waiter.complete(span.getSpanContext().getTraceId());
                }
            } finally {
                span.end();
            }
        }
    }

    public record MessagingResult(String requestId, String traceId) {
    }
}
