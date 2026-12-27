package com.fortest.myorders.order;

import com.fortest.myorders.order.client.CustomerClient;
import com.fortest.myorders.order.client.ProductClient;
import com.fortest.myorders.order.dto.CustomerDTO;
import com.fortest.myorders.order.dto.ProductDTO;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.web.server.LocalServerPort;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("API REST (RestAssured, vrai serveur HTTP) : /api/v1/orders")
class OrderApiTest {

    private static final String URL = "/api/v1/orders";

    @LocalServerPort
    private int port;

    @MockBean
    private CustomerClient customerClient;
    @MockBean
    private ProductClient productClient;

    @BeforeEach
    void remoteServicesAnswer() {
        when(customerClient.getCustomerById(any())).thenReturn(new CustomerDTO());
        when(productClient.getProductById(any())).thenReturn(new ProductDTO());
    }

    @Test
    @DisplayName("cycle CRUD complet")
    void crud() {
        Integer id = given().port(port).contentType(ContentType.JSON).body(body(10, 2))
                .when().post(URL)
                .then().statusCode(201).body("orderItems.productId", contains(10))
                .extract().path("id");

        given().port(port).contentType(ContentType.JSON).body(body(20, 5))
                .when().put(URL + "/" + id)
                .then().statusCode(200);

        given().port(port).when().get(URL + "/" + id)
                .then().statusCode(200)
                .body("id", equalTo(id))
                .body("orderItems.productId", contains(20));

        given().port(port).when().delete(URL + "/" + id).then().statusCode(204);
        given().port(port).when().get(URL + "/" + id).then().statusCode(404);
    }

    private static Map<String, Object> body(int productId, int quantity) {
        return Map.of("customerId", 1,
                "orderItems", List.of(Map.of("productId", productId, "quantity", quantity)));
    }
}
