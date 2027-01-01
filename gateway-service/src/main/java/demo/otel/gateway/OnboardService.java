package demo.otel.gateway;

import demo.otel.common.DemoEvents;
import demo.otel.common.TraceSupport;
import demo.otel.user.v1.CreateUserRequest;
import demo.otel.user.v1.User;
import demo.otel.user.v1.UserServiceGrpc;
import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.context.Scope;
import io.opentelemetry.instrumentation.annotations.SpanAttribute;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class OnboardService {

    private static final Logger log = LoggerFactory.getLogger(OnboardService.class);

    private final RestClient orgRestClient;
    private final UserServiceGrpc.UserServiceBlockingStub userStub;
    private final KafkaTemplate<String, DemoEvents.UserCreatedEvent> kafkaTemplate;

    public OnboardService(
            RestClient orgRestClient,
            UserServiceGrpc.UserServiceBlockingStub userStub,
            KafkaTemplate<String, DemoEvents.UserCreatedEvent> kafkaTemplate) {
        this.orgRestClient = orgRestClient;
        this.userStub = userStub;
        this.kafkaTemplate = kafkaTemplate;
    }

    @WithSpan("gateway.onboard")
    public OnboardResponse onboard(OnboardRequest request) {
        String tenantId = request.tenantId() == null || request.tenantId().isBlank() ? "acme" : request.tenantId();
        Baggage baggage = Baggage.current().toBuilder()
                .put("tenant.id", tenantId)
                .put("demo.scenario", "onboard")
                .build();

        try (Scope ignored = baggage.makeCurrent()) {
            TraceSupport.markKeep("onboard");
            Span.current().setAttribute("user.email", request.email());
            Span.current().setAttribute("org.id", request.orgId());
            Span.current().setAttribute("group.id", request.groupId());

            OrgView org = loadOrg(request.orgId());
            User user = createUser(request);
            publishUserCreated(user, request.groupId());

            log.info("onboarded user {} into org {} traceId={}", user.getId(), org.id(), TraceSupport.currentTraceId());
            return new OnboardResponse(user.getId(), org.id(), request.groupId(), TraceSupport.currentTraceId(), "accepted");
        } catch (RuntimeException error) {
            TraceSupport.recordError(error);
            throw error;
        }
    }

    @WithSpan("gateway.load-org")
    OrgView loadOrg(@SpanAttribute("org.id") String orgId) {
        TraceSupport.markKeep("onboard");
        return orgRestClient.get()
                .uri("/orgs/{id}", orgId)
                .retrieve()
                .body(OrgView.class);
    }

    @WithSpan("gateway.create-user")
    User createUser(OnboardRequest request) {
        TraceSupport.markKeep("onboard");
        return userStub.createUser(CreateUserRequest.newBuilder()
                .setName(request.name())
                .setEmail(request.email())
                .setOrgId(request.orgId())
                .build());
    }

    @WithSpan("gateway.publish-user-created")
    void publishUserCreated(User user, String groupId) {
        TraceSupport.markKeep("onboard");
        DemoEvents.UserCreatedEvent event = new DemoEvents.UserCreatedEvent(
                user.getId(), user.getName(), user.getEmail(), user.getOrgId(), groupId);
        kafkaTemplate.send(DemoEvents.USER_CREATED_TOPIC, user.getId(), event).join();
        Span.current().addEvent("user.created.published");
    }
}
