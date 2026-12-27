package com.fortest.myorders.customer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DisplayName("Intégration : CustomerService + CustomerRepository (H2)")
class CustomerIntegrationTest {

    @Autowired
    private CustomerService service;

    @Autowired
    private CustomerRepository repository;

    private final CustomerRequest request = CustomerRequest.builder()
                .firstName("Sara")
                .lastName("Alami")
                .email("sara@example.com")
                .build();

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("un élément créé est relu depuis la base")
    void createThenRead() {
        Customer created = service.createCustomer(request);

        assertThat(created.getId()).isNotNull();
        assertThat(service.getCustomerById(created.getId())).contains(created);
        assertThat(service.getAllCustomers()).hasSize(1);
    }

    @Test
    @DisplayName("la mise à jour est persistée sans créer de doublon")
    void updateIsPersisted() {
        Integer id = service.createCustomer(request).getId();

        service.updateCustomer(id, CustomerRequest.builder()
                .firstName("Lina")
                .lastName("Idrissi")
                .email("lina@example.com")
                .build());

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findById(id)).get()
                .extracting(Customer::getFirstName).isEqualTo("Lina");
    }

    @Test
    @DisplayName("la suppression retire la ligne")
    void deleteRemovesRow() {
        Integer id = service.createCustomer(request).getId();

        service.deleteCustomer(id);

        assertThat(repository.existsById(id)).isFalse();
    }
}
