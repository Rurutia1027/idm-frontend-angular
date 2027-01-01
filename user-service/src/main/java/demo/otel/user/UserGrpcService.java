package demo.otel.user;

import demo.otel.common.TraceSupport;
import demo.otel.user.v1.CreateUserRequest;
import demo.otel.user.v1.GetUserRequest;
import demo.otel.user.v1.User;
import demo.otel.user.v1.UserServiceGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import io.opentelemetry.api.trace.Span;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class UserGrpcService extends UserServiceGrpc.UserServiceImplBase {

    private final UserStore userStore;

    public UserGrpcService(UserStore userStore) {
        this.userStore = userStore;
    }

    @Override
    public void createUser(CreateUserRequest request, StreamObserver<User> responseObserver) {
        TraceSupport.markKeep("onboard");
        Span.current().setAttribute("user.email", request.getEmail());
        Span.current().setAttribute("org.id", request.getOrgId());
        try {
            if (request.getEmail().isBlank() || request.getName().isBlank()) {
                throw new IllegalArgumentException("name and email are required");
            }
            UserRecord created = userStore.create(request.getName(), request.getEmail(), request.getOrgId());
            responseObserver.onNext(toProto(created));
            responseObserver.onCompleted();
        } catch (RuntimeException error) {
            TraceSupport.recordError(error);
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription(error.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void getUser(GetUserRequest request, StreamObserver<User> responseObserver) {
        try {
            responseObserver.onNext(toProto(userStore.get(request.getId())));
            responseObserver.onCompleted();
        } catch (UserNotFoundException error) {
            TraceSupport.recordError(error);
            responseObserver.onError(Status.NOT_FOUND.withDescription(error.getMessage()).asRuntimeException());
        }
    }

    private static User toProto(UserRecord user) {
        return User.newBuilder()
                .setId(user.id())
                .setName(user.name())
                .setEmail(user.email())
                .setOrgId(user.orgId())
                .build();
    }
}
