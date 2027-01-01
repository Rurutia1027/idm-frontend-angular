package demo.otel.messaging;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MessagingController {

    private final MessagingService messagingService;

    public MessagingController(MessagingService messagingService) {
        this.messagingService = messagingService;
    }

    @GetMapping("/api/messaging")
    public MessagingService.MessagingResult messaging() throws Exception {
        return messagingService.run();
    }
}
