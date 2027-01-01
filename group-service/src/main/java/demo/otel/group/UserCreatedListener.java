package demo.otel.group;

import demo.otel.common.DemoEvents;
import demo.otel.common.RabbitTrace;
import demo.otel.common.TraceSupport;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class UserCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(UserCreatedListener.class);

    private final GroupStore groupStore;
    private final RabbitTemplate rabbitTemplate;
    private final MessageConverter messageConverter;
    private final OpenTelemetry openTelemetry;

    public UserCreatedListener(
            GroupStore groupStore,
            RabbitTemplate rabbitTemplate,
            MessageConverter messageConverter,
            OpenTelemetry openTelemetry) {
        this.groupStore = groupStore;
        this.rabbitTemplate = rabbitTemplate;
        this.messageConverter = messageConverter;
        this.openTelemetry = openTelemetry;
    }

    @KafkaListener(topics = DemoEvents.USER_CREATED_TOPIC, groupId = "group-service")
    public void onUserCreated(DemoEvents.UserCreatedEvent event) {
        TraceSupport.markKeep("onboard");
        Span.current().setAttribute("user.id", event.userId());
        Span.current().setAttribute("group.id", event.groupId());
        assignGroup(event);
        publishOrgMembership(event);
        log.info("assigned user {} to group {} traceId={}", event.userId(), event.groupId(), TraceSupport.currentTraceId());
    }

    @WithSpan("group.assign")
    void assignGroup(DemoEvents.UserCreatedEvent event) {
        TraceSupport.markKeep("onboard");
        if (!groupStore.exists(event.groupId())) {
            throw new IllegalArgumentException("unknown group: " + event.groupId());
        }
        groupStore.add(event.userId(), event.groupId(), event.orgId());
        Span.current().addEvent("group.membership.saved");
    }

    @WithSpan(value = "group.publish-org-membership", kind = SpanKind.PRODUCER)
    void publishOrgMembership(DemoEvents.UserCreatedEvent event) {
        TraceSupport.markKeep("onboard");
        DemoEvents.OrgMembershipEvent payload = new DemoEvents.OrgMembershipEvent(
                event.userId(), event.orgId(), event.groupId());
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        RabbitTrace.inject(openTelemetry, properties);
        Message message = messageConverter.toMessage(payload, properties);
        rabbitTemplate.send(DemoEvents.ORG_MEMBERSHIP_EXCHANGE, DemoEvents.ORG_MEMBERSHIP_ROUTING_KEY, message);
        Span.current().addEvent("org.membership.published");
    }
}
