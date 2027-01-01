package demo.otel.jdbc;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class JdbcController {

    private final JdbcQueryService jdbcQueryService;

    public JdbcController(JdbcQueryService jdbcQueryService) {
        this.jdbcQueryService = jdbcQueryService;
    }

    @GetMapping("/api/jdbc")
    public Map<String, String> jdbc() {
        return jdbcQueryService.loadUser();
    }
}
