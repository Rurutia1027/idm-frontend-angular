package demo.otel.httpcross.downstream;

import io.opentelemetry.api.trace.Span;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class DownstreamController {

    @GetMapping("/internal/hello")
    public Map<String, String> hello() {
        Span.current().setAttribute("demo.keep", "true");
        return Map.of("service", "http-downstream", "status", "ok");
    }
}
