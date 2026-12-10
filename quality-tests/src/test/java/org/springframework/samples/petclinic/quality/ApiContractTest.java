package org.springframework.samples.petclinic.quality;

import io.qameta.allure.Epic;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.samples.petclinic.quality.support.QualityTestBase;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("API contract and smoke checks")
@Tag("smoke")
class ApiContractTest extends QualityTestBase {
    @ParameterizedTest(name = "GET {0}: seeded list contract")
    @ValueSource(strings = {"/owners", "/pets", "/visits", "/vets", "/pettypes", "/specialties"})
    void seededListsHaveIdentifiers(String path) {
        String role = path.equals("/vets") || path.equals("/specialties") ? "qavet" : "qaowner";
        var records = api.get(role, path).then().statusCode(200)
            .contentType("application/json").extract().jsonPath().getList("id", Integer.class);
        assertThat(records).isNotEmpty().doesNotHaveDuplicates().allMatch(id -> id > 0);
    }

    @ParameterizedTest(name = "GET {0}: detail identifier matches")
    @ValueSource(strings = {"/owners/1", "/pets/1", "/visits/1", "/vets/1", "/pettypes/1", "/specialties/1"})
    void seededDetailsHaveMatchingIdentifiers(String path) {
        String role = path.startsWith("/vets/") || path.startsWith("/specialties/") ? "qavet" : "qaowner";
        int id = api.get(role, path).then().statusCode(200).contentType("application/json")
            .extract().path("id");
        assertThat(id).isEqualTo(1);
    }

    @ParameterizedTest(name = "GET {0}: unknown record returns 404")
    @ValueSource(strings = {"/owners/999999", "/pets/999999", "/visits/999999", "/vets/999999", "/pettypes/999999", "/specialties/999999"})
    void unknownIdentifiersReturnNotFound(String path) {
        String role = path.startsWith("/vets/") || path.startsWith("/specialties/") ? "qavet" : "qaowner";
        api.get(role, path).then().statusCode(404);
    }

    @Test
    void ownerSearchReturnsOnlyMatchingLastNames() {
        var names = api.get("qaowner", "/owners?lastName=Davis").then().statusCode(200)
            .extract().jsonPath().getList("lastName", String.class);
        assertThat(names).hasSize(2).containsOnly("Davis");
    }

    @Test
    void ownerPetLookupRejectsARecordBelongingToAnotherOwner() {
        api.get("qaowner", "/owners/1/pets/2").then().statusCode(404);
    }
}
