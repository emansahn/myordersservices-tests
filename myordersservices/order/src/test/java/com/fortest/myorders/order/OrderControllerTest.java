package com.fortest.myorders.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@DisplayName("API REST (MockMvc) : /api/v1/orders")
class OrderControllerTest {

    private static final String URL = "/api/v1/orders";
    private static final String VALID_JSON =
            "{\"customerId\": 1, \"orderItems\": [{\"productId\": 10, \"quantity\": 2}]}";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private OrderService service;

    private static Order order() {
        OrderItem item = OrderItem.builder().id(1).productId(10).quantity(2.0).build();
        Order order = Order.builder().id(5).customerId(1).orderItems(List.of(item)).build();
        item.setOrder(order);
        return order;
    }

    @Test
    @DisplayName("POST valide : 201, articles inclus, pas de boucle JSON")
    void create() throws Exception {
        when(service.createOrder(any())).thenReturn(order());

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.orderItems[0].productId").value(10))
                .andExpect(jsonPath("$.orderItems[0].quantity").value(2.0))
                .andExpect(jsonPath("$.orderItems[0].order").doesNotExist());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"customerId\": 1}",
            "{\"customerId\": 1, \"orderItems\": []}",
            "{\"customerId\": null, \"orderItems\": [{\"productId\": 10, \"quantity\": 2}]}",
            "{\"customerId\": 1, \"orderItems\": [{\"productId\": null, \"quantity\": 2}]}",
            "{\"customerId\": 1, \"orderItems\": [{\"productId\": 10, \"quantity\": 0}]}",
            "{\"customerId\": 1, \"orderItems\": [{\"productId\": 10, \"quantity\": -3}]}"
    })
    @DisplayName("POST invalide : 400 et service non appelé")
    void createInvalid(String json) throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("POST : les erreurs métier deviennent 404 et 502")
    void createBusinessErrors() throws Exception {
        when(service.createOrder(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isNotFound());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isBadGateway());
    }

    @Test
    @DisplayName("GET liste : 200 et tableau JSON")
    void getAll() throws Exception {
        when(service.getAllOrders()).thenReturn(List.of(order()));

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(5));
    }

    @Test
    @DisplayName("GET par id : 200 ou 404")
    void getById() throws Exception {
        when(service.getOrderById(5)).thenReturn(Optional.of(order()));
        when(service.getOrderById(999)).thenReturn(Optional.empty());

        mvc.perform(get(URL + "/5")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(5));
        mvc.perform(get(URL + "/999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT : 200, ou 404 si l'id est inconnu")
    void update() throws Exception {
        when(service.updateOrder(eq(5), any())).thenReturn(Optional.of(order()));
        when(service.updateOrder(eq(999), any())).thenReturn(Optional.empty());

        mvc.perform(put(URL + "/5").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isOk());
        mvc.perform(put(URL + "/999").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE : 204, ou 404 si l'id est inconnu")
    void deleteById() throws Exception {
        when(service.getOrderById(5)).thenReturn(Optional.of(order()));
        when(service.getOrderById(999)).thenReturn(Optional.empty());

        mvc.perform(delete(URL + "/5")).andExpect(status().isNoContent());
        verify(service).deleteOrder(5);
        mvc.perform(delete(URL + "/999")).andExpect(status().isNotFound());
        verify(service, never()).deleteOrder(999);
    }
}
