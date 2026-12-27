package com.fortest.myorders.customer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests unitaires : CustomerService")
class CustomerServiceTest {

    @Mock
    private CustomerRepository repository;

    @InjectMocks
    private CustomerService service;

    private final CustomerRequest request = CustomerRequest.builder()
                .firstName("Lina")
                .lastName("Idrissi")
                .email("lina@example.com")
                .build();

    private Customer existing() {
        return Customer.builder()
                .id(1)
                .firstName("Sara")
                .lastName("Alami")
                .email("sara@example.com")
                .build();
    }

    @Test
    @DisplayName("la création copie les champs de la requête et enregistre")
    void create() {
        when(repository.saveAndFlush(any(Customer.class))).thenAnswer(call -> call.getArgument(0));

        service.createCustomer(request);

        ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
        verify(repository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getId()).isNull();
        assertThat(saved.getValue().getFirstName()).isEqualTo("Lina");
        assertThat(saved.getValue().getLastName()).isEqualTo("Idrissi");
        assertThat(saved.getValue().getEmail()).isEqualTo("lina@example.com");
    }

    @Test
    @DisplayName("la liste vient du repository")
    void getAll() {
        when(repository.findAll()).thenReturn(List.of(existing()));

        assertThat(service.getAllCustomers()).containsExactly(existing());
    }

    @Test
    @DisplayName("la recherche par id retourne vide si l'id est inconnu")
    void getById() {
        when(repository.findById(1)).thenReturn(Optional.of(existing()));
        when(repository.findById(999)).thenReturn(Optional.empty());

        assertThat(service.getCustomerById(1)).contains(existing());
        assertThat(service.getCustomerById(999)).isEmpty();
    }

    @Test
    @DisplayName("la mise à jour modifie l'entité existante")
    void update() {
        when(repository.findById(1)).thenReturn(Optional.of(existing()));
        when(repository.save(any(Customer.class))).thenAnswer(call -> call.getArgument(0));

        Customer updated = service.updateCustomer(1, request);

        assertThat(updated.getId()).isEqualTo(1);
        assertThat(updated.getFirstName()).isEqualTo("Lina");
        assertThat(updated.getLastName()).isEqualTo("Idrissi");
        assertThat(updated.getEmail()).isEqualTo("lina@example.com");
    }

    @Test
    @DisplayName("mettre à jour un id inconnu donne 404 et n'enregistre rien")
    void updateUnknown() {
        when(repository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateCustomer(999, request))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("la suppression appelle le repository")
    void delete() {
        when(repository.existsById(1)).thenReturn(true);

        service.deleteCustomer(1);

        verify(repository).deleteById(1);
    }

    @Test
    @DisplayName("supprimer un id inconnu donne 404")
    void deleteUnknown() {
        when(repository.existsById(999)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteCustomer(999))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(repository, never()).deleteById(any());
    }
}
