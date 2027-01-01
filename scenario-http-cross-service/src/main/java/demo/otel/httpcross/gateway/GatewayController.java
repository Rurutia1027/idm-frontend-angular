package demo.otel.httpcross.gateway;

import io.opentelemetry.api.trace.Span;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.Map;

@RestController
public class GatewayController {

    private final RestClient restClient;

    public GatewayController(RestClient.Builder builder, @Value("${downstream.base-url}") String downstreamBaseUrl) {
        this.restClient = builder.baseUrl(downstreamBaseUrl).build();
    }

    @GetMapping("/api/cross-service")
    public Map<?, ?> crossService() {
        Span.current().setAttribute("demo.keep", "true");
        return restClient.get().uri("/internal/hello").retrieve().body(Map.class);
    }
}
