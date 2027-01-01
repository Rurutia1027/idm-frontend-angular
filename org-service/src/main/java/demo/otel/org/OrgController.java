package demo.otel.org;

import demo.otel.common.TraceSupport;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
public class OrgController {

    private final OrgStore orgStore;

    public OrgController(OrgStore orgStore) {
        this.orgStore = orgStore;
    }

    @GetMapping("/orgs/{id}")
    public OrgRecord get(@PathVariable("id") String id) {
        TraceSupport.markKeep("onboard");
        try {
            return orgStore.get(id);
        } catch (OrgNotFoundException error) {
            TraceSupport.recordError(error);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, error.getMessage());
        }
    }

    @GetMapping("/orgs/{id}/members")
    public List<OrgMembership> members(@PathVariable("id") String id) {
        orgStore.get(id);
        return orgStore.memberships(id);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "org-service");
    }
}
