package demo.otel.gateway;

import io.grpc.ClientInterceptor;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.grpc.v1_6.GrpcTelemetry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.client.GlobalClientInterceptor;

@Configuration
public class GrpcTelemetryConfig {

    @Bean
    GrpcTelemetry grpcTelemetry(OpenTelemetry openTelemetry) {
        return GrpcTelemetry.create(openTelemetry);
    }

    @Bean
    @GlobalClientInterceptor
    ClientInterceptor grpcClientInterceptor(GrpcTelemetry grpcTelemetry) {
        return grpcTelemetry.createClientInterceptor();
    }
}
