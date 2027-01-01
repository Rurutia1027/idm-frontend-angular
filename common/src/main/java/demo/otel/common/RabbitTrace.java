package demo.otel.common;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapGetter;
import io.opentelemetry.context.propagation.TextMapSetter;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.util.Map;

/**
 * Spring Boot starter does not auto-instrument RabbitMQ, and it does not
 * register the SDK as GlobalOpenTelemetry. Callers must pass the Spring
 * OpenTelemetry bean so W3C headers are injected and extracted correctly.
 */
public final class RabbitTrace {

    private static final TextMapSetter<MessageProperties> SETTER =
            (carrier, key, value) -> {
                if (carrier != null) {
                    carrier.setHeader(key, value);
                }
            };

    private static final TextMapGetter<Map<String, Object>> GETTER = new TextMapGetter<>() {
        @Override
        public Iterable<String> keys(Map<String, Object> carrier) {
            return carrier.keySet();
        }

        @Override
        public String get(Map<String, Object> carrier, String key) {
            if (carrier == null) {
                return null;
            }
            Object value = carrier.get(key);
            return value == null ? null : value.toString();
        }
    };

    private RabbitTrace() {
    }

    public static void inject(OpenTelemetry openTelemetry, MessageProperties properties) {
        openTelemetry.getPropagators()
                .getTextMapPropagator()
                .inject(Context.current(), properties, SETTER);
    }

    public static Context extract(OpenTelemetry openTelemetry, Message message) {
        return openTelemetry.getPropagators()
                .getTextMapPropagator()
                .extract(Context.current(), message.getMessageProperties().getHeaders(), GETTER);
    }
}
