package org.springframework.samples.petclinic.quality;

import io.qameta.allure.Epic;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.samples.petclinic.quality.support.QualityTestBase;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Input constraints and persistence protection")
@Tag("validation")
class InputValidationTest extends QualityTestBase {
    static Stream<Arguments> requiredOwnerFields() {
        return Stream.of("firstName", "lastName", "address", "city", "telephone")
            .flatMap(field -> Stream.of("missing", "null", "empty")
                .map(mode -> Arguments.of(field, mode)));
    }

    @ParameterizedTest(name = "owner {0} {1}: reject and do not persist")
    @MethodSource("requiredOwnerFields")
    void requiredFieldsRejectMissingNullAndEmptyValues(String field, String mode) {
        Map<String, Object> body = ownerBody();
        if (mode.equals("missing")) {
            body.remove(field);
        } else {
            body.put(field, mode.equals("null") ? null : "");
        }
        api.post("qaowner", "/owners", body).then().statusCode(400);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM owners", Integer.class)).isEqualTo(10);
    }

    @ParameterizedTest(name = "owner {0}: reject length above {1}")
    @CsvSource({"firstName,30", "lastName,30", "address,255", "city,80", "telephone,20"})
    void oversizedFieldsAreRejected(String field, int maximum) {
        var body = ownerBody();
        body.put(field, (field.equals("telephone") ? "1" : "A").repeat(maximum + 1));
        api.post("qaowner", "/owners", body).then().statusCode(400);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM owners", Integer.class)).isEqualTo(10);
    }

    @ParameterizedTest(name = "owner {0}: accept documented boundary {1}")
    @CsvSource({"firstName,30", "lastName,30", "address,255", "city,80", "telephone,10"})
    void validBoundaryValuesRoundTripThroughTheDatabase(String field, int size) {
        var body = ownerBody();
        String value = (field.equals("telephone") ? "1" : "A").repeat(size);
        body.put(field, value);
        int id = api.post("qaowner", "/owners", body).then().statusCode(201).extract().path("id");
        assertThat(api.get("qaowner", "/owners/" + id).path(field).toString()).isEqualTo(value);
        // The column is selected exclusively from this fixed test-data whitelist.
        String column = Map.of("firstName", "first_name", "lastName", "last_name", "address", "address", "city", "city", "telephone", "telephone").get(field);
        assertThat(jdbc.queryForObject("SELECT " + column + " FROM owners WHERE id = ?", String.class, id)).isEqualTo(value);
    }

    @ParameterizedTest(name = "owner {0}: reject illegal format")
    @CsvSource({"firstName,Alice1", "lastName,Quality!", "telephone,123abc"})
    void illegalFieldFormatsAreRejected(String field, String value) {
        var body = ownerBody();
        body.put(field, value);
        api.post("qaowner", "/owners", body).then().statusCode(400);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM owners", Integer.class)).isEqualTo(10);
    }

    @Test
    void invalidUpdateDoesNotChangeTheExistingOwner() {
        var body = ownerBody();
        body.put("telephone", "invalid");
        api.put("qaowner", "/owners/1", body).then().statusCode(400);
        assertThat(jdbc.queryForObject("SELECT telephone FROM owners WHERE id = 1", String.class)).isEqualTo("6085551023");
        assertThat(jdbc.queryForObject("SELECT first_name FROM owners WHERE id = 1", String.class)).isEqualTo("George");
    }

    @ParameterizedTest(name = "visit description {0} is rejected")
    @ValueSource(strings = {"missing", "empty", "null"})
    void visitDescriptionIsRequired(String mode) {
        var body = new java.util.LinkedHashMap<String, Object>();
        body.put("date", "2024-01-15");
        if (!mode.equals("missing")) {
            body.put("description", mode.equals("null") ? null : "");
        }
        api.post("qaowner", "/owners/1/pets/1/visits", body).then().statusCode(400);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM visits", Integer.class)).isEqualTo(4);
    }
}
