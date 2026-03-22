package orderprocessing.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class UserTest {

    @Test
    void constructor_normalizesEmail() {
        User u = new User("  Mix@Case.COM ", "Name", "pw");
        assertThat(u.getEmail()).isEqualTo("mix@case.com");
    }

    @Test
    void constructor_rejectsBlankEmail() {
        assertThatThrownBy(() -> new User("   ", "N", "p")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void persisted_preservesIdAndEmail() {
        User u = User.persisted("fixed-id", "a@b.com", "N", "pw");
        assertThat(u.getId()).isEqualTo("fixed-id");
        assertThat(u.getEmail()).isEqualTo("a@b.com");
    }
}
