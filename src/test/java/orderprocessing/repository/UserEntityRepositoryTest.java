package orderprocessing.repository;

import static org.assertj.core.api.Assertions.assertThat;

import orderprocessing.config.JpaTestApplication;
import orderprocessing.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = JpaTestApplication.class)
@Transactional
class UserEntityRepositoryTest {

    @Autowired
    private UserEntityRepository repository;

    @Test
    void findByEmailIgnoreCase_matchesRegardlessOfCase() {
        repository.save(new UserEntity("id-1", "Person@Example.COM", "P", "pw"));

        assertThat(repository.findByEmailIgnoreCase("person@example.com")).isPresent();
        assertThat(repository.findByEmailIgnoreCase("PERSON@EXAMPLE.COM")).isPresent();
    }
}
