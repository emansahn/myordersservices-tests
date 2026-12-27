package com.fortest.myorders.order;

import com.fortest.myorders.order.client.CustomerClient;
import com.fortest.myorders.order.client.ProductClient;
import com.fortest.myorders.order.dto.CustomerDTO;
import com.fortest.myorders.order.dto.ProductDTO;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests unitaires : OrderService")
class OrderServiceTest {

    @Mock
    private OrderRepository repository;
    @Mock
    private CustomerClient customerClient;
    @Mock
    private ProductClient productClient;

    @InjectMocks
    private OrderService service;

    @Test
    @DisplayName("création : les articles sont liés à la commande")
    void create() {
        when(customerClient.getCustomerById(1)).thenReturn(new CustomerDTO());
        when(productClient.getProductById(any())).thenReturn(new ProductDTO());
        when(repository.save(any(Order.class))).thenAnswer(call -> call.getArgument(0));

        Order order = service.createOrder(request(1, item(10, 2.0), item(20, 1.5)));

        assertThat(order.getCustomerId()).isEqualTo(1);
        assertThat(order.getOrderItems()).extracting(OrderItem::getProductId).containsExactly(10, 20);
        assertThat(order.getOrderItems()).extracting(OrderItem::getQuantity).containsExactly(2.0, 1.5);
        assertThat(order.getOrderItems()).allMatch(i -> i.getOrder() == order);
    }

    @Test
    @DisplayName("client inconnu : 404, produits non vérifiés, rien n'est enregistré")
    void unknownCustomer() {
        when(customerClient.getCustomerById(999)).thenThrow(feignError(404));

        assertStatus(request(999, item(10, 1.0)), HttpStatus.NOT_FOUND);
        verifyNoInteractions(productClient);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("produit inconnu : 404 et rien n'est enregistré")
    void unknownProduct() {
        when(customerClient.getCustomerById(1)).thenReturn(new CustomerDTO());
        when(productClient.getProductById(999)).thenThrow(feignError(404));

        assertStatus(request(1, item(999, 1.0)), HttpStatus.NOT_FOUND);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("customer-service en panne : 502")
    void customerServiceDown() {
        when(customerClient.getCustomerById(1)).thenThrow(feignError(503));

        assertStatus(request(1, item(10, 1.0)), HttpStatus.BAD_GATEWAY);
    }

    @Test
    @DisplayName("product-service en panne : 502")
    void productServiceDown() {
        when(customerClient.getCustomerById(1)).thenReturn(new CustomerDTO());
        when(productClient.getProductById(10)).thenThrow(feignError(500));

        assertStatus(request(1, item(10, 1.0)), HttpStatus.BAD_GATEWAY);
    }

    @Test
    @DisplayName("mise à jour : les anciens articles sont remplacés")
    void update() {
        Order existing = Order.builder().id(5).customerId(1)
                .orderItems(new ArrayList<>(List.of(OrderItem.builder().id(1).productId(10).quantity(1.0).build())))
                .build();
        when(repository.findById(5)).thenReturn(Optional.of(existing));
        when(repository.save(any(Order.class))).thenAnswer(call -> call.getArgument(0));
        when(customerClient.getCustomerById(2)).thenReturn(new CustomerDTO());
        when(productClient.getProductById(20)).thenReturn(new ProductDTO());

        Optional<Order> updated = service.updateOrder(5, request(2, item(20, 3.0)));

        assertThat(updated).isPresent();
        assertThat(updated.get().getCustomerId()).isEqualTo(2);
        assertThat(updated.get().getOrderItems()).extracting(OrderItem::getProductId).containsExactly(20);
    }

    @Test
    @DisplayName("mettre à jour un id inconnu : résultat vide, aucun appel distant")
    void updateUnknown() {
        when(repository.findById(999)).thenReturn(Optional.empty());

        assertThat(service.updateOrder(999, request(1, item(10, 1.0)))).isEmpty();
        verifyNoInteractions(customerClient, productClient);
    }

    @Test
    @DisplayName("la suppression appelle le repository")
    void delete() {
        service.deleteOrder(5);

        verify(repository).deleteById(5);
    }

    @Test
    @DisplayName("toString et hashCode ne bouclent pas entre Order et OrderItem")
    void noInfiniteRecursion() {
        OrderItem item = OrderItem.builder().id(1).productId(10).quantity(1.0).build();
        Order order = Order.builder().id(5).customerId(1).orderItems(List.of(item)).build();
        item.setOrder(order);

        assertThat(order.toString()).contains("productId=10");
        assertThat(order.hashCode()).isEqualTo(order.hashCode());
    }

    private void assertStatus(OrderRequest request, HttpStatus expected) {
        assertThatThrownBy(() -> service.createOrder(request))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(expected));
    }

    private static OrderRequest request(Integer customerId, OrderItemRequest... items) {
        return new OrderRequest(customerId, List.of(items));
    }

    private static OrderItemRequest item(Integer productId, Double quantity) {
        return new OrderItemRequest(productId, quantity);
    }

    private static FeignException feignError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/", Map.of(), null, StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("client",
                Response.builder().status(status).request(request).headers(Map.of()).build());
    }
}
