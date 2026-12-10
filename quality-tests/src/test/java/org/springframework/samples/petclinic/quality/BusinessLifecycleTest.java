package org.springframework.samples.petclinic.quality;

import io.qameta.allure.Epic;
import java.sql.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.samples.petclinic.quality.support.QualityTestBase;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Customer, pet and consultation lifecycle")
@Tag("business")
class BusinessLifecycleTest extends QualityTestBase {
    @Test
    void registrationConsultationUpdateAndDeletionStayConsistentWithTheDatabase() {
        int ownerId = createOwner();
        assertThat(jdbc.queryForMap("SELECT first_name,last_name,telephone FROM owners WHERE id = ?", ownerId))
            .containsEntry("FIRST_NAME", "Alice").containsEntry("LAST_NAME", "Quality")
            .containsEntry("TELEPHONE", "0123456789");

        int petId = createPet(ownerId);
        assertThat(jdbc.queryForMap("SELECT name,owner_id,type_id FROM pets WHERE id = ?", petId))
            .containsEntry("NAME", "Orbit").containsEntry("OWNER_ID", ownerId).containsEntry("TYPE_ID", 2);

        int visitId = api.post("qaowner", "/owners/" + ownerId + "/pets/" + petId + "/visits",
            Map.of("date", "2024-01-15", "description", "Annual examination"))
            .then().statusCode(201).extract().path("id");
        assertThat(jdbc.queryForMap("SELECT pet_id,visit_date,description FROM visits WHERE id = ?", visitId))
            .containsEntry("PET_ID", petId).containsEntry("VISIT_DATE", Date.valueOf("2024-01-15"))
            .containsEntry("DESCRIPTION", "Annual examination");

        var owner = api.get("qaowner", "/owners/" + ownerId).then().statusCode(200).extract().jsonPath();
        assertThat(owner.getList("pets.id", Integer.class)).containsExactly(petId);
        assertThat(owner.getList("pets[0].visits.id", Integer.class)).containsExactly(visitId);

        var updated = ownerBody();
        updated.put("city", "Updated City");
        api.put("qaowner", "/owners/" + ownerId, updated).then().statusCode(204);
        assertThat(jdbc.queryForObject("SELECT city FROM owners WHERE id = ?", String.class, ownerId)).isEqualTo("Updated City");

        api.delete("qaowner", "/visits/" + visitId).then().statusCode(204);
        api.get("qaowner", "/visits/" + visitId).then().statusCode(404);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM visits WHERE id = ?", Integer.class, visitId)).isZero();
        api.delete("qaowner", "/pets/" + petId).then().statusCode(204);
        api.get("qaowner", "/pets/" + petId).then().statusCode(404);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pets WHERE id = ?", Integer.class, petId)).isZero();
        api.delete("qaowner", "/owners/" + ownerId).then().statusCode(204);
        api.get("qaowner", "/owners/" + ownerId).then().statusCode(404);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM owners WHERE id = ?", Integer.class, ownerId)).isZero();
    }

    @Test
    void unicodeAddressAndLeadingZeroTelephoneArePreserved() {
        var body = ownerBody();
        body.put("address", "测试路42号");
        body.put("city", "上海");
        var response = api.post("qaowner", "/owners", body).then().statusCode(201).extract().response();
        int id = response.path("id");
        assertThat(response.path("address").toString()).isEqualTo("测试路42号");
        assertThat(api.get("qaowner", "/owners/" + id).path("telephone").toString()).isEqualTo("0123456789");
        assertThat(jdbc.queryForObject("SELECT city FROM owners WHERE id = ?", String.class, id)).isEqualTo("上海");
    }

    @Test
    void metadataCanBeCreatedUpdatedAndDeletedByVeterinaryRole() {
        int id = api.post("qavet", "/pettypes", Map.of("name", "QualityType"))
            .then().statusCode(201).extract().path("id");
        assertThat(jdbc.queryForObject("SELECT name FROM types WHERE id = ?", String.class, id)).isEqualTo("QualityType");
        api.put("qavet", "/pettypes/" + id, Map.of("id", id, "name", "UpdatedType"))
            .then().statusCode(204);
        assertThat(api.get("qaowner", "/pettypes/" + id).path("name").toString()).isEqualTo("UpdatedType");
        api.delete("qavet", "/pettypes/" + id).then().statusCode(204);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM types WHERE id = ?", Integer.class, id)).isZero();
    }

    @Test
    void aCreatedUserReceivesOnlyItsConfiguredRole() {
        api.post("qaadmin", "/users", Map.of(
            "username", "newowner", "password", "qatest", "enabled", true,
            "roles", List.of(Map.of("name", "OWNER_ADMIN"))
        )).then().statusCode(201);
        assertThat(jdbc.queryForObject("SELECT enabled FROM users WHERE username = ?", Boolean.class, "newowner")).isTrue();
        assertThat(jdbc.queryForList("SELECT role FROM roles WHERE username = ?", String.class, "newowner"))
            .containsExactly("ROLE_OWNER_ADMIN");
        api.get("newowner", "/owners").then().statusCode(200);
    }
}
