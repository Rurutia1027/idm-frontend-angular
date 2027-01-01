package demo.otel.gateway;

import demo.otel.common.TraceSupport;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class GatewayController {

    private final OnboardService onboardService;
    private final RestClient orgRestClient;

    public GatewayController(OnboardService onboardService, RestClient orgRestClient) {
        this.onboardService = onboardService;
        this.orgRestClient = orgRestClient;
    }

    @PostMapping("/onboard")
    public OnboardResponse onboard(@RequestBody OnboardRequest request) {
        if (request.name() == null || request.email() == null || request.orgId() == null || request.groupId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name, email, orgId, groupId are required");
        }
        return onboardService.onboard(request);
    }

    @GetMapping("/orgs/{id}")
    public OrgView org(@PathVariable("id") String id) {
        TraceSupport.markKeep("lookup");
        return orgRestClient.get().uri("/orgs/{id}", id).retrieve().body(OrgView.class);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "gateway-service");
    }
}
