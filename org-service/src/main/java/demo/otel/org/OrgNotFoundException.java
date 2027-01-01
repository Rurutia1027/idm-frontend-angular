package demo.otel.org;

public class OrgNotFoundException extends RuntimeException {

    public OrgNotFoundException(String id) {
        super("org not found: " + id);
    }
}
