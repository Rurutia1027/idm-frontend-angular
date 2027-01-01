package demo.otel.messaging;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String QUEUE = "scenario.messaging";

    @Bean
    Queue messagingQueue() {
        return new Queue(QUEUE, true);
    }
}
