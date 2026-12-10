package org.springframework.samples.petclinic.quality;

import io.qameta.allure.Epic;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.samples.petclinic.quality.support.QualityTestBase;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Authentication and role boundaries")
@Tag("authorization")
class AuthorizationTest extends QualityTestBase {
    @ParameterizedTest(name = "anonymous GET {0} is rejected")
    @ValueSource(strings = {"/owners", "/pets", "/visits", "/vets", "/pettypes", "/specialties"})
    void anonymousReadsAreRejected(String path) {
        api.get(null, path).then().statusCode(401);
    }

    @ParameterizedTest(name = "anonymous POST {0} cannot write")
    @ValueSource(strings = {"/owners", "/pets", "/visits", "/vets", "/pettypes", "/specialties", "/users"})
    void anonymousWritesAreRejected(String path) {
        int owners = jdbc.queryForObject("SELECT COUNT(*) FROM owners", Integer.class);
        api.post(null, path, Map.of()).then().statusCode(401);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM owners", Integer.class)).isEqualTo(owners);
    }

    @ParameterizedTest(name = "account {0} cannot authenticate")
    @ValueSource(strings = {"unknown-account", "qadisabled"})
    void unknownAndDisabledAccountsAreRejected(String user) {
        api.get(user, "/owners").then().statusCode(401);
    }

    @ParameterizedTest(name = "{0} is allowed to GET {1}")
    @CsvSource({
        "qaowner,/owners", "qaowner,/pets", "qaowner,/visits", "qaowner,/pettypes",
        "qavet,/vets", "qavet,/specialties", "qavet,/pettypes"
    })
    void authorizedRoleMatrix(String user, String path) {
        api.get(user, path).then().statusCode(200);
    }

    @ParameterizedTest(name = "{0} must be forbidden from GET {1}")
    @Tag("defect")
    @CsvSource({
        "qaowner,/vets", "qaowner,/specialties", "qavet,/owners", "qavet,/pets",
        "qavet,/visits", "qaadmin,/owners", "qaadmin,/vets"
    })
    void unauthorizedRoleMatrix(String user, String path) {
        api.get(user, path).then().statusCode(403);
    }

    @Test
    @Tag("defect")
    void ownerRoleCannotCreateVeterinaryMetadata() {
        int before = jdbc.queryForObject("SELECT COUNT(*) FROM types", Integer.class);
        api.post("qaowner", "/pettypes", Map.of("name", "UnauthorizedType"))
            .then().statusCode(403);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM types", Integer.class)).isEqualTo(before);
    }
}
