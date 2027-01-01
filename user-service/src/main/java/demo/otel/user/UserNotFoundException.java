package demo.otel.user;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(String id) {
        super("user not found: " + id);
    }
}
