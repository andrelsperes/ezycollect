package com.andre.ezycollect.payment;

import com.andre.ezycollect.support.PostgresTestContainer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PaymentRepositoryTest {

    @DynamicPropertySource
    static void dataSource(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PostgresTestContainer.INSTANCE::getJdbcUrl);
        r.add("spring.datasource.username", PostgresTestContainer.INSTANCE::getUsername);
        r.add("spring.datasource.password", PostgresTestContainer.INSTANCE::getPassword);
    }

    @Autowired PaymentRepository repository;

    @Test
    void persistAndFind() {
        Payment p = Payment.builder()
            .id(UUID.randomUUID()).firstName("A").lastName("B").zipCode("00000")
            .cardLast4("1111").gatewayToken("tok_x").status(PaymentStatus.SUCCESS)
            .createdAt(OffsetDateTime.now(ZoneOffset.UTC)).build();
        repository.save(p);
        assertEquals("tok_x", repository.findById(p.getId()).orElseThrow().getGatewayToken());
    }
}
