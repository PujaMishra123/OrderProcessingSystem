package orderprocessing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_users")
public class UserEntity {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, unique = true, length = 320)
    private String email;

    @Column(nullable = false, length = 256)
    private String displayName;

    @Column(nullable = false, length = 256)
    private String passwordPlain;

    protected UserEntity() {}

    public UserEntity(String id, String email, String displayName, String passwordPlain) {
        this.id = id;
        this.email = email;
        this.displayName = displayName;
        this.passwordPlain = passwordPlain;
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
