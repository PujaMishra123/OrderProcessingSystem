package orderprocessing.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import orderprocessing.exception.AuthException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    @InjectMocks
    private AuthService authService;

    @Test
    void signUp_normalizesEmailAndSavesWhenNew() {
        when(users.findByEmail("a@b.com")).thenReturn(Optional.empty());
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User created = authService.signUp("  A@B.COM  ", "secret", "Alex");

        assertThat(created.getEmail()).isEqualTo("a@b.com");
        assertThat(created.getDisplayName()).isEqualTo("Alex");
        assertThat(created.getPasswordPlain()).isEqualTo("secret");
        verify(users).save(any(User.class));
    }

    @Test
    void signUp_duplicateEmail_throwsAuthException() {
        User existing = User.persisted("id-1", "a@b.com", "Old", "x");
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.signUp("a@b.com", "pw", "New"))
                .isInstanceOf(AuthException.class)
                .hasMessageContaining("already exists");

        verify(users, never()).save(any());
    }

    @Test
    void signUp_nullEmail_leadsToInvalidUser() {
        when(users.findByEmail("")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.signUp(null, "pw", "N")).isInstanceOf(IllegalArgumentException.class);
        verify(users, never()).save(any());
    }

    @Test
    void login_returnsUserWhenCredentialsMatch() {
        User stored = User.persisted("u1", "a@b.com", "Alex", "correct");
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(stored));

        assertThat(authService.login("a@b.com", "correct")).isSameAs(stored);
    }

    @Test
    void login_unknownEmail_throwsAuthException() {
        when(users.findByEmail("missing@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login("missing@test.com", "pw"))
                .isInstanceOf(AuthException.class)
                .hasMessageContaining("Unknown email");
    }

    @Test
    void login_wrongPassword_throwsAuthException() {
        User stored = User.persisted("u1", "a@b.com", "Alex", "correct");
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> authService.login("a@b.com", "wrong"))
                .isInstanceOf(AuthException.class)
                .hasMessageContaining("Unknown email");
    }
}
