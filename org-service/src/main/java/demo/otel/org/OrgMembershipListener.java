package demo.otel.org;

import demo.otel.common.DemoEvents;
import demo.otel.common.RabbitTrace;
import demo.otel.common.TraceSupport;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.stereotype.Component;

@Component
public class OrgMembershipListener {

    private static final Logger log = LoggerFactory.getLogger(OrgMembershipListener.class);

    private final OrgStore orgStore;
    private final MessageConverter messageConverter;
    private final Tracer tracer;
    private final OpenTelemetry openTelemetry;

    public OrgMembershipListener(OrgStore orgStore, MessageConverter messageConverter, OpenTelemetry openTelemetry) {
        this.orgStore = orgStore;
        this.messageConverter = messageConverter;
        this.openTelemetry = openTelemetry;
        this.tracer = openTelemetry.getTracer("org-service");
    }

    @RabbitListener(queues = DemoEvents.ORG_MEMBERSHIP_QUEUE)
    public void onMembership(Message message) {
        Context extracted = RabbitTrace.extract(openTelemetry, message);
        try (Scope parent = extracted.makeCurrent()) {
            Span span = tracer.spanBuilder("org.membership process")
                    .setSpanKind(SpanKind.CONSUMER)
                    .startSpan();
            try (Scope ignored = span.makeCurrent()) {
                TraceSupport.markKeep("onboard");
                DemoEvents.OrgMembershipEvent event =
                        (DemoEvents.OrgMembershipEvent) messageConverter.fromMessage(message);
                span.setAttribute("user.id", event.userId());
                span.setAttribute("org.id", event.orgId());
                span.setAttribute("group.id", event.groupId());
                orgStore.addMembership(new OrgMembership(event.userId(), event.orgId(), event.groupId()));
                span.addEvent("org.membership.saved");
                log.info("recorded org membership user={} org={} traceId={}",
                        event.userId(), event.orgId(), TraceSupport.currentTraceId());
            } catch (RuntimeException error) {
                TraceSupport.recordError(error);
                throw error;
            } finally {
                span.end();
            }
        }
    }
}
