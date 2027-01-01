package demo.otel.circuitbreaker;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class DownstreamCallService {

    private static final ParameterizedTypeReference<Map<String, String>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final Tracer tracer;
    private final io.github.resilience4j.circuitbreaker.CircuitBreaker circuitBreaker;

    public DownstreamCallService(
            RestClient.Builder restClientBuilder,
            OpenTelemetry openTelemetry,
            CircuitBreakerRegistry circuitBreakerRegistry,
            @Value("${downstream.base-url}") String downstreamBaseUrl) {
        this.restClient = restClientBuilder.baseUrl(downstreamBaseUrl).build();
        this.tracer = openTelemetry.getTracer("scenario-circuit-breaker");
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("downstream");
    }

    @CircuitBreaker(name = "downstream", fallbackMethod = "fallback")
    public Map<String, String> call(boolean fail) {
        Span span = tracer.spanBuilder("circuit.downstream-call")
                .setAttribute("demo.keep", "true")
                .setAttribute("circuit.breaker.name", circuitBreaker.getName())
                .setAttribute("circuit.breaker.state", circuitBreaker.getState().name())
                .setAttribute("downstream.fail", fail)
                .startSpan();
        try (Scope ignored = span.makeCurrent()) {
            Map<String, String> body = restClient.get()
                    .uri("/internal/downstream?fail={fail}", fail)
                    .retrieve()
                    .body(MAP_TYPE);
            span.setAttribute("circuit.breaker.outcome", "success");
            return body == null ? Map.of("status", "empty") : body;
        } catch (RuntimeException ex) {
            span.recordException(ex);
            span.setStatus(StatusCode.ERROR, ex.getMessage());
            span.setAttribute("circuit.breaker.outcome", "failure");
            throw ex;
        } finally {
            span.end();
        }
    }

    public Map<String, String> fallback(boolean fail, Throwable error) {
        boolean open = error instanceof CallNotPermittedException;
        String spanName = open ? "circuit.breaker.open" : "circuit.fallback";
        Span span = tracer.spanBuilder(spanName)
                .setAttribute("demo.keep", "true")
                .setAttribute("circuit.breaker.name", circuitBreaker.getName())
                .setAttribute("circuit.breaker.state", circuitBreaker.getState().name())
                .setAttribute("circuit.breaker.outcome", open ? "rejected" : "fallback")
                .setAttribute("downstream.fail", fail)
                .startSpan();
        try (Scope ignored = span.makeCurrent()) {
            span.recordException(error);
            return Map.of(
                    "status", open ? "circuit-open" : "fallback",
                    "state", circuitBreaker.getState().name(),
                    "reason", error.getClass().getSimpleName());
        } finally {
            span.end();
        }
    }
}
