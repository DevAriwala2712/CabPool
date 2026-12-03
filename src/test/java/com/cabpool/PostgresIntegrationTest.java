package com.cabpool;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.io.IOException;

/** Runs the same booking and concurrency contract against actual PostgreSQL. */
class PostgresIntegrationTest extends PoolingIntegrationTest {
    private static final EmbeddedPostgres POSTGRES=start();
    private static EmbeddedPostgres start() {
        try {return EmbeddedPostgres.builder().start();}
        catch(IOException e){throw new ExceptionInInitializerError(e);}
    }
    @DynamicPropertySource static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url",()->POSTGRES.getJdbcUrl("postgres","postgres"));
        properties.add("spring.datasource.username",()->"postgres");
        properties.add("spring.datasource.password",()->"");
        properties.add("spring.datasource.driver-class-name",()->"org.postgresql.Driver");
    }
}
