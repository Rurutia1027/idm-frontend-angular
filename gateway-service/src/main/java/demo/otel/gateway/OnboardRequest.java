package demo.otel.gateway;

public record OnboardRequest(String name, String email, String orgId, String groupId, String tenantId) {
}
