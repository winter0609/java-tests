package org.springframework.samples.petclinic.quality;

import io.qameta.allure.Epic;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.samples.petclinic.quality.support.QualityTestBase;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Error mapping and relationship integrity")
@Tag("robustness")
@Tag("defect")
class RobustnessTest extends QualityTestBase {
    @Test
    void malformedJsonIsAClientErrorAndDoesNotPersistAnOwner() {
        api.post("qaowner", "/owners", "{broken").then().statusCode(400);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM owners", Integer.class)).isEqualTo(10);
    }

    @ParameterizedTest(name = "{0}: noninteger identifier is a client error")
    @ValueSource(strings = {"/owners/not-an-id", "/pets/not-an-id", "/visits/not-an-id"})
    void nonintegerIdentifiersAreClientErrors(String path) {
        api.get("qaowner", path).then().statusCode(400);
    }

    @Test
    void visitCreationCannotUseAnUnrelatedOwnerInThePath() {
        int ownerId = createOwner();
        int petId = createPet(ownerId);
        int before = jdbc.queryForObject("SELECT COUNT(*) FROM visits", Integer.class);
        // owner 1 exists, but this newly created pet belongs to ownerId instead.
        api.post("qaowner", "/owners/1/pets/" + petId + "/visits",
            Map.of("date", "2024-01-15", "description", "Wrong relationship"))
            .then().statusCode(404);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM visits", Integer.class)).isEqualTo(before);
    }

    @Test
    void documentedTelephoneLengthIsConsistentWithPersistenceValidation() {
        var body = ownerBody();
        body.put("telephone", "1".repeat(20));
        api.post("qaowner", "/owners", body).then().statusCode(201);
    }
}
