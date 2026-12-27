package com.fortest.myorders.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Parcours complet à travers l'API Gateway. Les cinq applications doivent être démarrées.
 * Lancement : mvn -pl e2e-tests test -De2e=true
 */
@EnabledIfSystemProperty(named = "e2e", matches = "true")
@DisplayName("End-to-end : parcours d'une commande via l'API Gateway")
class OrderJourneyTest {

    private static final String GATEWAY = System.getProperty("gateway.url", "http://localhost:8080");

    private final TestRestTemplate http = new TestRestTemplate();

    @Test
    @DisplayName("création -> commande -> consultation -> modification -> suppression")
    void fullJourney() {
        int customerId = create("/api/v1/customers",
                Map.of("firstName", "Sara", "lastName", "Alami", "email", "sara@example.com"));
        int keyboardId = create("/api/v1/products", Map.of("name", "Clavier", "description", "AZERTY"));
        int mouseId = create("/api/v1/products", Map.of("name", "Souris", "description", "Sans fil"));

        int orderId = create("/api/v1/orders", order(customerId, keyboardId, 2));
        String orderUrl = "/api/v1/orders/" + orderId;

        JsonNode order = call(HttpMethod.GET, orderUrl, null, HttpStatus.OK);
        assertThat(order.get("customerId").asInt()).isEqualTo(customerId);
        assertThat(order.get("orderItems")).hasSize(1);
        assertThat(order.get("orderItems").get(0).get("productId").asInt()).isEqualTo(keyboardId);

        call(HttpMethod.PUT, orderUrl, order(customerId, mouseId, 5), HttpStatus.OK);
        order = call(HttpMethod.GET, orderUrl, null, HttpStatus.OK);
        assertThat(order.get("orderItems")).hasSize(1);
        assertThat(order.get("orderItems").get(0).get("productId").asInt()).isEqualTo(mouseId);

        call(HttpMethod.DELETE, orderUrl, null, HttpStatus.NO_CONTENT);
        call(HttpMethod.GET, orderUrl, null, HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("commander un produit supprimé est refusé : 404")
    void orderDeletedProduct() {
        int customerId = create("/api/v1/customers",
                Map.of("firstName", "Lina", "lastName", "Idrissi", "email", "lina@example.com"));
        int productId = create("/api/v1/products", Map.of("name", "Écran", "description", "24 pouces"));
        call(HttpMethod.DELETE, "/api/v1/products/" + productId, null, HttpStatus.NO_CONTENT);

        call(HttpMethod.POST, "/api/v1/orders", order(customerId, productId, 1), HttpStatus.NOT_FOUND);
    }

    private int create(String path, Object body) {
        return call(HttpMethod.POST, path, body, HttpStatus.CREATED).get("id").asInt();
    }

    private JsonNode call(HttpMethod method, String path, Object body, HttpStatus expected) {
        ResponseEntity<JsonNode> response =
                http.exchange(GATEWAY + path, method, new HttpEntity<>(body), JsonNode.class);
        assertThat(response.getStatusCode()).as(method + " " + path).isEqualTo(expected);
        return response.getBody();
    }

    private static Map<String, Object> order(int customerId, int productId, int quantity) {
        return Map.of("customerId", customerId,
                "orderItems", List.of(Map.of("productId", productId, "quantity", quantity)));
    }
}
