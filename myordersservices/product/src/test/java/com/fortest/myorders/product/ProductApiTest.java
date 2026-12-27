package com.fortest.myorders.product;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.LocalServerPort;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("API REST (RestAssured, vrai serveur HTTP) : /api/v1/products")
class ProductApiTest {

    private static final String URL = "/api/v1/products";

    @LocalServerPort
    private int port;

    @Test
    @DisplayName("cycle CRUD complet")
    void crud() {
        Integer id = given().port(port).contentType(ContentType.JSON)
                .body(Map.of("name", "Clavier", "description", "Clavier AZERTY"))
                .when().post(URL)
                .then().statusCode(201)
                .extract().path("id");

        given().port(port).contentType(ContentType.JSON)
                .body(Map.of("name", "Souris", "description", "Souris sans fil"))
                .when().put(URL + "/" + id)
                .then().statusCode(200);

        given().port(port).when().get(URL + "/" + id)
                .then().statusCode(200).contentType(ContentType.JSON)
                .body("id", equalTo(id))
                .body("name", equalTo("Souris"));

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
