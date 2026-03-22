package orderprocessing.auth;

import java.util.Objects;
import java.util.UUID;

/** Demo user row; password is plain text (not for production). */
public final class User {

    private final String id;
    private final String email;
    private final String displayName;
    private final String passwordPlain;

    public User(String email, String displayName, String passwordPlain) {
        this.id = UUID.randomUUID().toString();
        this.email = Objects.requireNonNull(email, "email").trim().toLowerCase();
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.passwordPlain = Objects.requireNonNull(passwordPlain, "passwordPlain");
        if (this.email.isEmpty()) {
            throw new IllegalArgumentException("email required");
        }
    }

    public static User persisted(String id, String email, String displayName, String passwordPlain) {
        return new User(id, email, displayName, passwordPlain, true);
    }

    private User(String id, String email, String displayName, String passwordPlain, boolean ignored) {
        this.id = Objects.requireNonNull(id, "id");
        this.email = Objects.requireNonNull(email, "email").trim().toLowerCase();
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.passwordPlain = Objects.requireNonNull(passwordPlain, "passwordPlain");
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPasswordPlain() {
        return passwordPlain;
    }
}
