package com.fortest.myorders.customer;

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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
@DisplayName("API REST (MockMvc) : /api/v1/customers")
class CustomerControllerTest {

    private static final String URL = "/api/v1/customers";
    private static final String VALID_JSON =
            "{\"firstName\": \"Sara\", \"lastName\": \"Alami\", \"email\": \"sara@example.com\"}";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private CustomerService service;

    private final Customer customer = Customer.builder()
            .id(1)
            .firstName("Sara")
            .lastName("Alami")
            .email("sara@example.com")
            .build();

    @Test
    @DisplayName("POST valide : 201 et JSON complet")
    void create() throws Exception {
        when(service.createCustomer(any())).thenReturn(customer);

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName").value("Sara"))
                .andExpect(jsonPath("$.lastName").value("Alami"))
                .andExpect(jsonPath("$.email").value("sara@example.com"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"firstName\": \"\", \"lastName\": \"Alami\", \"email\": \"sara@example.com\"}",
            "{\"firstName\": \"Sara\", \"lastName\": \"Alami\"}",
            "{\"firstName\": \"Sara\", \"lastName\": \"Alami\", \"email\": \"pas-un-email\"}"
    })
    @DisplayName("POST invalide : 400 et service non appelé")
    void createInvalid(String json) throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("GET liste : 200 et tableau JSON")
    void getAll() throws Exception {
        when(service.getAllCustomers()).thenReturn(List.of(customer));

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].firstName").value("Sara"));
    }

    @Test
    @DisplayName("GET par id : 200 ou 404")
    void getById() throws Exception {
        when(service.getCustomerById(1)).thenReturn(Optional.of(customer));
        when(service.getCustomerById(999)).thenReturn(Optional.empty());

        mvc.perform(get(URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        mvc.perform(get(URL + "/999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET avec un id non numérique : 400")
    void getByInvalidId() throws Exception {
        mvc.perform(get(URL + "/abc")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT : 200, ou 404 si l'id est inconnu")
    void update() throws Exception {
        when(service.updateCustomer(eq(1), any())).thenReturn(customer);
        when(service.updateCustomer(eq(999), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Sara"));
        mvc.perform(put(URL + "/999").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE : 204, ou 404 si l'id est inconnu")
    void deleteById() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(service).deleteCustomer(999);

        mvc.perform(delete(URL + "/1")).andExpect(status().isNoContent());
        verify(service).deleteCustomer(1);
        mvc.perform(delete(URL + "/999")).andExpect(status().isNotFound());
    }
}
