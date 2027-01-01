package demo.otel.threadcontext;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@Service
public class ThreadFanoutService {

    private static final List<String> TASKS = List.of(
            "load-profile",
            "load-orders",
            "load-invoices",
            "load-preferences",
            "load-addresses",
            "load-payments",
            "load-notifications",
            "load-sessions",
            "load-audit",
            "load-entitlements");

    private final Tracer tracer;
    private final ExecutorService executor = Executors.newFixedThreadPool(10);

    public ThreadFanoutService(OpenTelemetry openTelemetry) {
        this.tracer = openTelemetry.getTracer("scenario-thread-context");
    }

    public FanoutResponse fanout() {
        String userId = Baggage.current().getEntryValue(UserContextFilter.USER_ID_KEY);
        String requestId = Baggage.current().getEntryValue(UserContextFilter.REQUEST_ID_KEY);

        Span parent = tracer.spanBuilder("thread.fanout")
                .setAttribute(UserContextFilter.USER_ID_KEY, userId)
                .setAttribute(UserContextFilter.REQUEST_ID_KEY, requestId)
                .setAttribute("demo.keep", "true")
                .startSpan();

        try (Scope ignored = parent.makeCurrent()) {
            Context parentContext = Context.current();
            List<Future<TaskResult>> futures = new ArrayList<>();
            for (int i = 0; i < TASKS.size(); i++) {
                String task = TASKS.get(i);
                int index = i;
                futures.add(executor.submit(parentContext.wrap(() -> runChildTask(task, index))));
            }

            List<TaskResult> results = new ArrayList<>();
            for (Future<TaskResult> future : futures) {
                results.add(future.get(5, TimeUnit.SECONDS));
            }

            parent.addEvent("thread.fanout.completed");
            return new FanoutResponse(userId, requestId, parent.getSpanContext().getTraceId(), results);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            parent.recordException(error);
            throw new IllegalStateException("fanout interrupted", error);
        } catch (ExecutionException | java.util.concurrent.TimeoutException error) {
            parent.recordException(error);
            throw new IllegalStateException("fanout failed", error);
        } finally {
            parent.end();
        }
    }

    private TaskResult runChildTask(String task, int index) {
        String userId = Baggage.current().getEntryValue(UserContextFilter.USER_ID_KEY);
        String requestId = Baggage.current().getEntryValue(UserContextFilter.REQUEST_ID_KEY);
        Span child = tracer.spanBuilder("thread.db." + task)
                .setAttribute(UserContextFilter.USER_ID_KEY, userId)
                .setAttribute(UserContextFilter.REQUEST_ID_KEY, requestId)
                .setAttribute("task.index", index)
                .setAttribute("thread.name", Thread.currentThread().getName())
                .setAttribute("db.system", "simulated")
                .startSpan();

        try (Scope ignored = child.makeCurrent()) {
            simulateDbAccess(index);
            child.addEvent("db.access.completed");
            return new TaskResult(task, userId, Thread.currentThread().getName());
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            child.recordException(error);
            throw new IllegalStateException("child task interrupted: " + task, error);
        } finally {
            child.end();
        }
    }

    private static void simulateDbAccess(int index) throws InterruptedException {
        Thread.sleep(20L + (index * 5L));
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    public record TaskResult(String task, String userId, String threadName) {
    }

    public record FanoutResponse(String userId, String requestId, String traceId, List<TaskResult> tasks) {
    }
}
