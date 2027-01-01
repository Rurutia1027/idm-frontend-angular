package demo.otel.org;

import io.opentelemetry.instrumentation.annotations.SpanAttribute;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class OrgStore {

    private final Map<String, OrgRecord> orgs = new ConcurrentHashMap<>();
    private final Map<String, List<OrgMembership>> memberships = new ConcurrentHashMap<>();

    public OrgStore() {
        orgs.put("org-1", new OrgRecord("org-1", "Acme"));
        orgs.put("org-2", new OrgRecord("org-2", "Globex"));
    }

    @WithSpan("org.store.get")
    public OrgRecord get(@SpanAttribute("org.id") String id) {
        OrgRecord org = orgs.get(id);
        if (org == null) {
            throw new OrgNotFoundException(id);
        }
        return org;
    }

    @WithSpan("org.store.add-membership")
    public OrgMembership addMembership(OrgMembership membership) {
        memberships.computeIfAbsent(membership.orgId(), key -> new ArrayList<>()).add(membership);
        return membership;
    }

    public List<OrgMembership> memberships(String orgId) {
        return List.copyOf(memberships.getOrDefault(orgId, List.of()));
    }
}
