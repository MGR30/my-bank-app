package ru.yandex.practicum.mybankfront;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
		"spring.cloud.consul.enabled=false",
		"spring.cloud.consul.discovery.enabled=false",
		"spring.cloud.consul.config.enabled=false"
})
class MyBankFrontAppApplicationTests {

	@Test
	void contextLoads() {
	}

}
