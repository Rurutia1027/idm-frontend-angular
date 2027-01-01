package demo.otel.common;

public final class DemoEvents {

    public static final String USER_CREATED_TOPIC = "user.created";
    public static final String ORG_MEMBERSHIP_EXCHANGE = "org.membership";
    public static final String ORG_MEMBERSHIP_QUEUE = "org.membership.queue";
    public static final String ORG_MEMBERSHIP_ROUTING_KEY = "org.membership";

    private DemoEvents() {
    }

    public record UserCreatedEvent(String userId, String name, String email, String orgId, String groupId) {
    }

    public record OrgMembershipEvent(String userId, String orgId, String groupId) {
    }
}
