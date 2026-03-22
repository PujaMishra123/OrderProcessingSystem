package orderprocessing.persistence;

import java.util.Optional;
import orderprocessing.auth.User;
import orderprocessing.auth.UserRepository;
import orderprocessing.entity.UserEntity;
import orderprocessing.repository.UserEntityRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class JpaUserRepository implements UserRepository {

    private final UserEntityRepository jpa;

    public JpaUserRepository(UserEntityRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public User save(User user) {
        UserEntity e =
                new UserEntity(user.getId(), user.getEmail(), user.getDisplayName(), user.getPasswordPlain());
        jpa.save(e);
        return user;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return jpa.findByEmailIgnoreCase(email.trim()).map(this::toDomain);
    }

    @Override
    public Optional<User> findById(String id) {
        return jpa.findById(id).map(this::toDomain);
    }

    private User toDomain(UserEntity e) {
        return User.persisted(e.getId(), e.getEmail(), e.getDisplayName(), e.getPasswordPlain());
    }
}
