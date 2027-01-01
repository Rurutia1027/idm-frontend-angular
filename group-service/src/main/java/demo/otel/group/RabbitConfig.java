package demo.otel.group;

import demo.otel.common.DemoEvents;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    DirectExchange orgMembershipExchange() {
        return new DirectExchange(DemoEvents.ORG_MEMBERSHIP_EXCHANGE);
    }

    @Bean
    Queue orgMembershipQueue() {
        return new Queue(DemoEvents.ORG_MEMBERSHIP_QUEUE, true);
    }

    @Bean
    Binding orgMembershipBinding(Queue orgMembershipQueue, DirectExchange orgMembershipExchange) {
        return BindingBuilder.bind(orgMembershipQueue)
                .to(orgMembershipExchange)
                .with(DemoEvents.ORG_MEMBERSHIP_ROUTING_KEY);
    }

    @Bean
    MessageConverter jacksonMessageConverter() {
        return new JacksonJsonMessageConverter("demo.otel.common");
    }
}
