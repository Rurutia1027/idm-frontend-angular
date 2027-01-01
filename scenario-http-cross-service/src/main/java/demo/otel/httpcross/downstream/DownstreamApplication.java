package demo.otel.httpcross.downstream;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DownstreamApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(DownstreamApplication.class);
        app.setAdditionalProfiles("downstream");
        app.run(args);
    }
}
