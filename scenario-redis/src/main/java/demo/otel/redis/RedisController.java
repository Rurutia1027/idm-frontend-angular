package demo.otel.redis;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RedisController {

    private final RedisCacheService redisCacheService;

    public RedisController(RedisCacheService redisCacheService) {
        this.redisCacheService = redisCacheService;
    }

    @GetMapping("/api/redis")
    public Map<String, String> redis() {
        return redisCacheService.getOrSet();
    }
}
