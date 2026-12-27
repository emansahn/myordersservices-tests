package com.fortest.myorders.product;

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

@WebMvcTest(ProductController.class)
@DisplayName("API REST (MockMvc) : /api/v1/products")
class ProductControllerTest {

    private static final String URL = "/api/v1/products";
    private static final String VALID_JSON =
            "{\"name\": \"Clavier\", \"description\": \"Clavier AZERTY\"}";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private ProductService service;

    private final Product product = Product.builder()
            .id(1)
            .name("Clavier")
            .description("Clavier AZERTY")
            .build();

    @Test
    @DisplayName("POST valide : 201 et JSON complet")
    void create() throws Exception {
        when(service.createProduct(any())).thenReturn(product);

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Clavier"))
                .andExpect(jsonPath("$.description").value("Clavier AZERTY"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"name\": \"  \"}",
            "{\"description\": \"sans nom\"}"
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
        when(service.getAllProducts()).thenReturn(List.of(product));

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Clavier"));
    }

    @Test
    @DisplayName("GET par id : 200 ou 404")
    void getById() throws Exception {
        when(service.getProductById(1)).thenReturn(Optional.of(product));
        when(service.getProductById(999)).thenReturn(Optional.empty());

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
        when(service.updateProduct(eq(1), any())).thenReturn(product);
        when(service.updateProduct(eq(999), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Clavier"));
        mvc.perform(put(URL + "/999").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE : 204, ou 404 si l'id est inconnu")
    void deleteById() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(service).deleteProduct(999);

        mvc.perform(delete(URL + "/1")).andExpect(status().isNoContent());
        verify(service).deleteProduct(1);
        mvc.perform(delete(URL + "/999")).andExpect(status().isNotFound());
    }
}
