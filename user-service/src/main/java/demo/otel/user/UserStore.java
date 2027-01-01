package demo.otel.user;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.instrumentation.annotations.SpanAttribute;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UserStore {

    private final Map<String, UserRecord> users = new ConcurrentHashMap<>();

    @WithSpan("user.store.create")
    public UserRecord create(String name, String email, @SpanAttribute("org.id") String orgId) {
        String id = "usr-" + UUID.randomUUID().toString().substring(0, 8);
        UserRecord user = new UserRecord(id, name, email, orgId);
        users.put(id, user);
        Span.current().setAttribute("user.id", id);
        Span.current().addEvent("user.persisted");
        return user;
    }

    @WithSpan("user.store.get")
    public UserRecord get(@SpanAttribute("user.id") String id) {
        UserRecord user = users.get(id);
        if (user == null) {
            throw new UserNotFoundException(id);
        }
        return user;
    }
}
