package demo.otel.threadcontext;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ThreadFanoutController {

    private final ThreadFanoutService fanoutService;

    public ThreadFanoutController(ThreadFanoutService fanoutService) {
        this.fanoutService = fanoutService;
    }

    @GetMapping("/api/fanout")
    public ThreadFanoutService.FanoutResponse fanout() {
        return fanoutService.fanout();
    }
}
