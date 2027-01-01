package demo.otel.jdbc;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class JdbcQueryService {

    private final JdbcTemplate jdbcTemplate;
    private final Tracer tracer;

    public JdbcQueryService(JdbcTemplate jdbcTemplate, OpenTelemetry openTelemetry) {
        this.jdbcTemplate = jdbcTemplate;
        this.tracer = openTelemetry.getTracer("scenario-jdbc");
    }

    public Map<String, String> loadUser() {
        Span span = tracer.spanBuilder("jdbc.load-user")
                .setAttribute("demo.keep", "true")
                .setAttribute("db.system", "h2")
                .startSpan();
        try (Scope ignored = span.makeCurrent()) {
            return jdbcTemplate.queryForObject(
                    "SELECT id, name FROM users WHERE id = ?",
                    (rs, rowNum) -> Map.of("id", rs.getString("id"), "name", rs.getString("name")),
                    "user-42");
        } finally {
            span.end();
        }
    }
}
