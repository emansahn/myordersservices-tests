package com.fortest.myorders.order;

import com.fortest.myorders.order.client.CustomerClient;
import com.fortest.myorders.order.client.ProductClient;
import com.fortest.myorders.order.dto.CustomerDTO;
import com.fortest.myorders.order.dto.ProductDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Vraie base de données ; seuls les appels aux autres microservices sont simulés. */
@SpringBootTest
@Transactional
@DisplayName("Intégration : OrderService + OrderRepository (H2)")
class OrderIntegrationTest {

    @Autowired
    private OrderService service;
    @Autowired
    private OrderRepository repository;
    @Autowired
    private EntityManager entityManager;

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
    @DisplayName("une commande est enregistrée avec ses articles")
    void createThenRead() {
        Integer id = service.createOrder(request(1, 10, 20)).getId();
        writeAndForget();

        Order found = service.getOrderById(id).orElseThrow();
        assertThat(found.getCustomerId()).isEqualTo(1);
        assertThat(found.getOrderItems()).extracting(OrderItem::getProductId)
                .containsExactlyInAnyOrder(10, 20);
    }

    @Test
    @DisplayName("mise à jour : les anciens articles disparaissent de la base")
    void updateReplacesItems() {
        Integer id = service.createOrder(request(1, 10)).getId();
        writeAndForget();

        service.updateOrder(id, request(2, 20));
        writeAndForget();

        Order found = service.getOrderById(id).orElseThrow();
        assertThat(found.getCustomerId()).isEqualTo(2);
        assertThat(found.getOrderItems()).extracting(OrderItem::getProductId).containsExactly(20);
        assertThat(countItems()).isEqualTo(1);
    }

    @Test
    @DisplayName("la suppression retire aussi les articles (cascade)")
    void deleteCascades() {
        Integer id = service.createOrder(request(1, 10, 20)).getId();
        writeAndForget();

        service.deleteOrder(id);
        writeAndForget();

        assertThat(repository.existsById(id)).isFalse();
        assertThat(countItems()).isZero();
    }

    /** Envoie le SQL puis vide le cache JPA, pour que la lecture suivante vienne de la base. */
    private void writeAndForget() {
        entityManager.flush();
        entityManager.clear();
    }

    private long countItems() {
        return entityManager.createQuery("select count(i) from OrderItem i", Long.class).getSingleResult();
    }

    private static OrderRequest request(Integer customerId, Integer... productIds) {
        List<OrderItemRequest> items = new ArrayList<>();
        for (Integer productId : productIds) {
            items.add(new OrderItemRequest(productId, 1.0));
        }
        return new OrderRequest(customerId, items);
    }
}
