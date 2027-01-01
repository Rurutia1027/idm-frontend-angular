package demo.otel.common;

import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;

public final class TraceSupport {

    public static final AttributeKey<String> DEMO_KEEP = AttributeKey.stringKey("demo.keep");
    public static final AttributeKey<String> DEMO_SCENARIO = AttributeKey.stringKey("demo.scenario");
    public static final AttributeKey<String> TENANT_ID = AttributeKey.stringKey("tenant.id");

    private TraceSupport() {
    }

    public static void markKeep(String scenario) {
        Span span = Span.current();
        span.setAttribute(DEMO_KEEP, "true");
        span.setAttribute(DEMO_SCENARIO, scenario);
        String tenantId = Baggage.current().getEntryValue("tenant.id");
        if (tenantId != null) {
            span.setAttribute(TENANT_ID, tenantId);
        }
    }

    public static void recordError(Throwable error) {
        Span span = Span.current();
        span.recordException(error);
        span.setStatus(StatusCode.ERROR, error.getMessage());
    }

    public static String currentTraceId() {
        return Span.current().getSpanContext().getTraceId();
    }
}
