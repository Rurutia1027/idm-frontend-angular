package demo.otel.group;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class GroupController {

    private final GroupStore groupStore;

    public GroupController(GroupStore groupStore) {
        this.groupStore = groupStore;
    }

    @GetMapping("/groups/{id}/members")
    public List<GroupMembership> members(@PathVariable("id") String id) {
        return groupStore.list(id);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "group-service");
    }
}
