package demo.otel.asynccallback;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
public class AsyncCallbackApplication {

    public static void main(String[] args) {
        SpringApplication.run(AsyncCallbackApplication.class, args);
    }
}
