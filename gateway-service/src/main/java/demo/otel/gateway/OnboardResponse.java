package demo.otel.gateway;

public record OnboardResponse(String userId, String orgId, String groupId, String traceId, String status) {
}
