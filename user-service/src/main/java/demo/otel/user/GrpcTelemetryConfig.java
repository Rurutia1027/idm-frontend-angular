package demo.otel.user;

import io.grpc.ServerInterceptor;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.grpc.v1_6.GrpcTelemetry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.server.GlobalServerInterceptor;

@Configuration
public class GrpcTelemetryConfig {

    @Bean
    GrpcTelemetry grpcTelemetry(OpenTelemetry openTelemetry) {
        return GrpcTelemetry.create(openTelemetry);
    }

    @Bean
    @GlobalServerInterceptor
    ServerInterceptor grpcServerInterceptor(GrpcTelemetry grpcTelemetry) {
        return grpcTelemetry.createServerInterceptor();
    }
}
