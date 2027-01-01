package demo.otel.circuitbreaker;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.opentelemetry.api.trace.Span;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class CircuitBreakerController {

    private final DownstreamCallService downstreamCallService;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    public CircuitBreakerController(
            DownstreamCallService downstreamCallService,
            CircuitBreakerRegistry circuitBreakerRegistry) {
        this.downstreamCallService = downstreamCallService;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
    }

    @GetMapping("/api/circuit/ok")
    public Map<String, String> ok() {
        Span.current().setAttribute("demo.keep", "true");
        return downstreamCallService.call(false);
    }

    @GetMapping("/api/circuit/fail")
    public Map<String, String> fail() {
        Span.current().setAttribute("demo.keep", "true");
        return downstreamCallService.call(true);
    }

    @GetMapping("/api/circuit/state")
    public Map<String, String> state() {
        var breaker = circuitBreakerRegistry.circuitBreaker("downstream");
        return Map.of(
                "name", breaker.getName(),
                "state", breaker.getState().name(),
                "failureRate", String.valueOf(breaker.getMetrics().getFailureRate()));
    }

    @PostMapping("/api/circuit/reset")
    public Map<String, String> reset() {
        circuitBreakerRegistry.circuitBreaker("downstream").reset();
        return state();
    }
}
