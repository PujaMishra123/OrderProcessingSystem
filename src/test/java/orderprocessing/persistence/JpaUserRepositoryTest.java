package orderprocessing.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import orderprocessing.auth.User;
import orderprocessing.auth.UserRepository;
import orderprocessing.config.JpaTestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = JpaTestApplication.class)
@Import(JpaUserRepository.class)
@Transactional
class JpaUserRepositoryTest {

    @Autowired
    private UserRepository users;

    @Test
    void findByEmail_null_returnsEmpty() {
        assertThat(users.findByEmail(null)).isEmpty();
    }

    @Test
    void save_roundTrip_findByEmailIgnoreCase() {
        User created = new User("  Me@Example.ORG  ", "Me", "secret");
        users.save(created);

        assertThat(users.findByEmail("me@example.org")).isPresent().get().satisfies(u -> {
            assertThat(u.getId()).isEqualTo(created.getId());
            assertThat(u.getEmail()).isEqualTo("me@example.org");
            assertThat(u.getDisplayName()).isEqualTo("Me");
            assertThat(u.getPasswordPlain()).isEqualTo("secret");
        });

        assertThat(users.findByEmail("ME@EXAMPLE.ORG")).isPresent();
    }
}
