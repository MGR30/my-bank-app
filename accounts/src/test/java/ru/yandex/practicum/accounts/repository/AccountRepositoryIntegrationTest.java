package ru.yandex.practicum.accounts.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;
import ru.yandex.practicum.accounts.model.Account;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:accounts_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS accounts",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.default_schema=accounts",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.cloud.consul.config.enabled=false"
})
class AccountRepositoryIntegrationTest {

    @Autowired
    private AccountRepository repository;

    @Test
    void savesAndReadsAccount() {
        Account account = new Account();
        account.setLogin("ivanov");
        account.setName("Иванов Иван");
        account.setBirthdate(LocalDate.of(1990, 1, 1));
        account.setSum(1000);

        repository.save(account);

        Account loaded = repository.findById("ivanov").orElseThrow();
        assertThat(loaded.getName()).isEqualTo("Иванов Иван");
        assertThat(loaded.getBirthdate()).isEqualTo(LocalDate.of(1990, 1, 1));
        assertThat(loaded.getSum()).isEqualTo(1000);
    }
}
