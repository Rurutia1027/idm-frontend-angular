package demo.otel.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    RestClient orgRestClient(RestClient.Builder builder, @Value("${org.base-url}") String orgBaseUrl) {
        return builder.baseUrl(orgBaseUrl).build();
    }
}
