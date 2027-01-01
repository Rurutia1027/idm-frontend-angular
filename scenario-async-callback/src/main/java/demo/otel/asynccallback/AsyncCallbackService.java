package demo.otel.asynccallback;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class AsyncCallbackService {

    private final Tracer tracer;

    public AsyncCallbackService(OpenTelemetry openTelemetry) {
        this.tracer = openTelemetry.getTracer("scenario-async-callback");
    }

    public AsyncResult run() throws Exception {
        Span parent = tracer.spanBuilder("async.request")
                .setAttribute("demo.keep", "true")
                .startSpan();
        try (Scope ignored = parent.makeCurrent()) {
            String parentTraceId = parent.getSpanContext().getTraceId();
            String lostTraceId = lostContextCallback().get();
            String restoredTraceId = restoredContextCallback().get();
            return new AsyncResult(parentTraceId, lostTraceId, restoredTraceId);
        } finally {
            parent.end();
        }
    }

    @Async("taskExecutor")
    public CompletableFuture<String> lostContextCallback() {
        Span span = tracer.spanBuilder("async.callback.lost").startSpan();
        try (Scope ignored = span.makeCurrent()) {
            return CompletableFuture.completedFuture(span.getSpanContext().getTraceId());
        } finally {
            span.end();
        }
    }

    public CompletableFuture<String> restoredContextCallback() {
        Context captured = Context.current();
        return CompletableFuture.supplyAsync(() -> {
            try (Scope parent = captured.makeCurrent()) {
                Span span = tracer.spanBuilder("async.callback.restored").startSpan();
                try (Scope ignored = span.makeCurrent()) {
                    return span.getSpanContext().getTraceId();
                } finally {
                    span.end();
                }
            }
        });
    }

    public record AsyncResult(String parentTraceId, String lostCallbackTraceId, String restoredCallbackTraceId) {
    }
}
