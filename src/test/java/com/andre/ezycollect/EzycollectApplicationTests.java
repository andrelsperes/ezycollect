package com.andre.ezycollect;

import com.andre.ezycollect.support.PostgresTestContainer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class EzycollectApplicationTests {

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PostgresTestContainer.INSTANCE::getJdbcUrl);
        r.add("spring.datasource.username", PostgresTestContainer.INSTANCE::getUsername);
        r.add("spring.datasource.password", PostgresTestContainer.INSTANCE::getPassword);
    }

    @Test
    void contextLoads() {}

}
