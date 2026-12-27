package com.fortest.myorders.product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DisplayName("Intégration : ProductService + ProductRepository (H2)")
class ProductIntegrationTest {

    @Autowired
    private ProductService service;

    @Autowired
    private ProductRepository repository;

    private final ProductRequest request = ProductRequest.builder()
                .name("Clavier")
                .description("Clavier AZERTY")
                .build();

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("un élément créé est relu depuis la base")
    void createThenRead() {
        Product created = service.createProduct(request);

        assertThat(created.getId()).isNotNull();
        assertThat(service.getProductById(created.getId())).contains(created);
        assertThat(service.getAllProducts()).hasSize(1);
    }

    @Test
    @DisplayName("la mise à jour est persistée sans créer de doublon")
    void updateIsPersisted() {
        Integer id = service.createProduct(request).getId();

        service.updateProduct(id, ProductRequest.builder()
                .name("Souris")
                .description("Souris sans fil")
                .build());

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findById(id)).get()
                .extracting(Product::getName).isEqualTo("Souris");
    }

    @Test
    @DisplayName("la suppression retire la ligne")
    void deleteRemovesRow() {
        Integer id = service.createProduct(request).getId();

        service.deleteProduct(id);

        assertThat(repository.existsById(id)).isFalse();
    }
}
