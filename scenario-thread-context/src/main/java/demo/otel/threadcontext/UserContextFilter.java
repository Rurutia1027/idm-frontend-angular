package demo.otel.threadcontext;

import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.context.Scope;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class UserContextFilter extends OncePerRequestFilter {

    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_ID_KEY = "user.id";
    public static final String REQUEST_ID_KEY = "request.id";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String userId = request.getHeader(USER_ID_HEADER);
        if (userId == null || userId.isBlank()) {
            userId = "usr-" + UUID.randomUUID().toString().substring(0, 8);
        }
        String requestId = UUID.randomUUID().toString();

        Baggage baggage = Baggage.current().toBuilder()
                .put(USER_ID_KEY, userId)
                .put(REQUEST_ID_KEY, requestId)
                .build();

        try (Scope ignored = baggage.makeCurrent()) {
            Span.current().setAttribute(USER_ID_KEY, userId);
            Span.current().setAttribute(REQUEST_ID_KEY, requestId);
            Span.current().setAttribute("demo.keep", "true");
            response.setHeader(USER_ID_HEADER, userId);
            filterChain.doFilter(request, response);
        }
    }
}
