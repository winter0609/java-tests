package org.springframework.samples.petclinic.quality.support;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import io.qameta.allure.Allure;

import static io.restassured.RestAssured.given;

/** Test-only HTTP client. It cannot target a remote or production service. */
public final class ClinicApi {
    private final int port;

    public ClinicApi(int port) {
        this.port = port;
    }

    public Response request(String user, String method, String path, Object body) {
        RequestSpecification request = given().baseUri("http://127.0.0.1")
            .port(port).basePath("/petclinic/api").redirects().follow(false)
            .accept("application/json");
        if (user != null) {
            request.auth().preemptive().basic(user, "qatest");
        }
        if (body != null) {
            request.contentType("application/json").body(body);
        }
        Response response = request.request(method, path);
        // Deliberately omit credentials, headers, request/response bodies and host.
        Allure.addAttachment("HTTP exchange", method + " " + path + " -> " + response.statusCode());
        return response;
    }

    public Response get(String user, String path) {
        return request(user, "GET", path, null);
    }

    public Response post(String user, String path, Object body) {
        return request(user, "POST", path, body);
    }

    public Response put(String user, String path, Object body) {
        return request(user, "PUT", path, body);
    }

    public Response delete(String user, String path) {
        return request(user, "DELETE", path, null);
    }
}
