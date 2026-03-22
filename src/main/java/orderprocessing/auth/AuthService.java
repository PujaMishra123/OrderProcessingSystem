package orderprocessing.auth;

import orderprocessing.exception.AuthException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {

    private final UserRepository users;

    public AuthService(UserRepository users) {
        this.users = users;
    }

    public User signUp(String email, String password, String displayName) {
        String normalized = email == null ? "" : email.trim().toLowerCase();
        if (users.findByEmail(normalized).isPresent()) {
            throw new AuthException("An account already exists for this email");
        }
        User u = new User(normalized, displayName, password);
        return users.save(u);
    }

    public User login(String email, String password) {
        User u =
                users.findByEmail(email)
                        .orElseThrow(() -> new AuthException("Unknown email or wrong password"));
        if (!u.getPasswordPlain().equals(password)) {
            throw new AuthException("Unknown email or wrong password");
        }
        return u;
    }
}
