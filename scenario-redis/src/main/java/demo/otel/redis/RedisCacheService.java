package demo.otel.redis;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RedisCacheService {

    private static final String KEY = "user:user-42";

    private final StringRedisTemplate redisTemplate;
    private final Tracer tracer;

    public RedisCacheService(StringRedisTemplate redisTemplate, OpenTelemetry openTelemetry) {
        this.redisTemplate = redisTemplate;
        this.tracer = openTelemetry.getTracer("scenario-redis");
    }

    public Map<String, String> getOrSet() {
        Span span = tracer.spanBuilder("redis.cache.get-or-set")
                .setAttribute("demo.keep", "true")
                .setAttribute("db.system", "redis")
                .setAttribute("db.operation", "get-or-set")
                .startSpan();
        try (Scope ignored = span.makeCurrent()) {
            String cached = redisTemplate.opsForValue().get(KEY);
            boolean hit = cached != null;
            if (!hit) {
                cached = "Ada";
                redisTemplate.opsForValue().set(KEY, cached);
            }
            span.setAttribute("cache.hit", hit);
            return Map.of("key", KEY, "value", cached, "hit", Boolean.toString(hit));
        } finally {
            span.end();
        }
    }
}
