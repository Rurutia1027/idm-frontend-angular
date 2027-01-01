package demo.otel.circuitbreaker;

import io.opentelemetry.api.trace.Span;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
public class DownstreamController {

    @GetMapping("/internal/downstream")
    public Map<String, String> downstream(@RequestParam(name = "fail", defaultValue = "false") boolean fail) {
        Span.current().setAttribute("demo.keep", "true");
        Span.current().setAttribute("downstream.fail", fail);
        if (fail) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "downstream failed");
        }
        return Map.of("status", "ok", "service", "scenario-circuit-breaker");
    }
}
