package com.fortest.myorders.customer;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.LocalServerPort;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("API REST (RestAssured, vrai serveur HTTP) : /api/v1/customers")
class CustomerApiTest {

    private static final String URL = "/api/v1/customers";

    @LocalServerPort
    private int port;

    @Test
    @DisplayName("cycle CRUD complet")
    void crud() {
        Integer id = given().port(port).contentType(ContentType.JSON)
                .body(Map.of("firstName", "Sara", "lastName", "Alami", "email", "sara@example.com"))
                .when().post(URL)
                .then().statusCode(201)
                .extract().path("id");

        given().port(port).contentType(ContentType.JSON)
                .body(Map.of("firstName", "Lina", "lastName", "Idrissi", "email", "lina@example.com"))
                .when().put(URL + "/" + id)
                .then().statusCode(200);

        given().port(port).when().get(URL + "/" + id)
                .then().statusCode(200).contentType(ContentType.JSON)
                .body("id", equalTo(id))
                .body("firstName", equalTo("Lina"));

        given().port(port).when().delete(URL + "/" + id).then().statusCode(204);
        given().port(port).when().get(URL + "/" + id).then().statusCode(404);
        given().port(port).when().delete(URL + "/" + id).then().statusCode(404);
    }

    @Test
    @DisplayName("une requête vide est refusée : 400")
    void emptyRequest() {
        given().port(port).contentType(ContentType.JSON).body("{}")
                .when().post(URL)
                .then().statusCode(400);
    }
}
