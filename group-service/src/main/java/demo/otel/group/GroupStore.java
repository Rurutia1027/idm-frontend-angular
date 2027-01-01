package demo.otel.group;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GroupStore {

    private final Map<String, String> groups = new ConcurrentHashMap<>();
    private final Map<String, List<GroupMembership>> memberships = new ConcurrentHashMap<>();

    public GroupStore() {
        groups.put("group-1", "org-1");
        groups.put("group-2", "org-1");
    }

    public boolean exists(String groupId) {
        return groups.containsKey(groupId);
    }

    public String orgId(String groupId) {
        return groups.get(groupId);
    }

    public GroupMembership add(String userId, String groupId, String orgId) {
        GroupMembership membership = new GroupMembership(userId, groupId, orgId);
        memberships.computeIfAbsent(groupId, key -> new ArrayList<>()).add(membership);
        return membership;
    }

    public List<GroupMembership> list(String groupId) {
        return List.copyOf(memberships.getOrDefault(groupId, List.of()));
    }
}
