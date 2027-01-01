package demo.otel.asynccallback;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AsyncCallbackController {

    private final AsyncCallbackService asyncCallbackService;

    public AsyncCallbackController(AsyncCallbackService asyncCallbackService) {
        this.asyncCallbackService = asyncCallbackService;
    }

    @GetMapping("/api/async")
    public AsyncCallbackService.AsyncResult async() throws Exception {
        return asyncCallbackService.run();
    }
}
