package com.andre.ezycollect.support;

import org.testcontainers.containers.PostgreSQLContainer;

public final class PostgresTestContainer {
    public static final PostgreSQLContainer<?> INSTANCE =
        new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ezycollect")
            .withUsername("ezycollect")
            .withPassword("ezycollect");

    static { INSTANCE.start(); }

    private PostgresTestContainer() {}
}
