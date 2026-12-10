package org.springframework.samples.petclinic.quality.support;

import java.util.LinkedHashMap;
import java.util.Map;
import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.samples.petclinic.PetClinicApplication;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = PetClinicApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "spring.datasource.url=jdbc:hsqldb:mem:quality",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.hsqldb.jdbc.JDBCDriver",
        "spring.jpa.hibernate.ddl-auto=none", "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=classpath:db/hsqldb/schema.sql",
        "spring.sql.init.data-locations=classpath:db/hsqldb/data.sql",
        "petclinic.security.enable=true", "server.address=127.0.0.1",
        "server.servlet.context-path=/petclinic", "logging.level.root=WARN",
        "logging.level.org.springframework=WARN", "logging.level.org.springframework.samples.petclinic=WARN",
        "spring.main.banner-mode=off"
    })
@ActiveProfiles({"hsqldb", "spring-data-jpa"})
@Execution(ExecutionMode.SAME_THREAD)
public abstract class QualityTestBase {
    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    @Autowired
    protected JdbcTemplate jdbc;

    protected ClinicApi api;

    @BeforeEach
    void prepareIsolatedFixtures() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getURL())
                .as("fixture reset must never run against an external database")
                .isEqualTo("jdbc:hsqldb:mem:quality");
        }
        resetFixtures();
        api = new ClinicApi(port);
    }

    @AfterEach
    void restoreAndVerifyFixtures() {
        if (api == null) {
            return; // A failed isolation check must not attempt cleanup.
        }
        resetFixtures();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM owners", Integer.class)).isEqualTo(10);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pets", Integer.class)).isEqualTo(13);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM visits", Integer.class)).isEqualTo(4);
    }

    private void resetFixtures() {
        new ResourceDatabasePopulator(
            new ClassPathResource("db/hsqldb/schema.sql"),
            new ClassPathResource("db/hsqldb/data.sql"),
            new ClassPathResource("quality/accounts.sql")
        ).execute(dataSource);
    }

    protected Map<String, Object> ownerBody() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("firstName", "Alice");
        result.put("lastName", "Quality");
        result.put("address", "42 Test Road");
        result.put("city", "Test City");
        result.put("telephone", "0123456789");
        return result;
    }

    protected int createOwner() {
        return api.post("qaowner", "/owners", ownerBody()).then()
            .statusCode(201).extract().path("id");
    }

    protected int createPet(int ownerId) {
        return api.post("qaowner", "/owners/" + ownerId + "/pets", Map.of(
            "name", "Orbit", "birthDate", "2020-03-01", "type", Map.of("id", 2, "name", "dog")
        )).then().statusCode(201).extract().path("id");
    }
}
