package com.fortest.myorders.product;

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
@DisplayName("Tests unitaires : ProductService")
class ProductServiceTest {

    @Mock
    private ProductRepository repository;

    @InjectMocks
    private ProductService service;

    private final ProductRequest request = ProductRequest.builder()
                .name("Souris")
                .description("Souris sans fil")
                .build();

    private Product existing() {
        return Product.builder()
                .id(1)
                .name("Clavier")
                .description("Clavier AZERTY")
                .build();
    }

    @Test
    @DisplayName("la création copie les champs de la requête et enregistre")
    void create() {
        when(repository.saveAndFlush(any(Product.class))).thenAnswer(call -> call.getArgument(0));

        service.createProduct(request);

        ArgumentCaptor<Product> saved = ArgumentCaptor.forClass(Product.class);
        verify(repository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getId()).isNull();
        assertThat(saved.getValue().getName()).isEqualTo("Souris");
        assertThat(saved.getValue().getDescription()).isEqualTo("Souris sans fil");
    }

    @Test
    @DisplayName("la liste vient du repository")
    void getAll() {
        when(repository.findAll()).thenReturn(List.of(existing()));

        assertThat(service.getAllProducts()).containsExactly(existing());
    }

    @Test
    @DisplayName("la recherche par id retourne vide si l'id est inconnu")
    void getById() {
        when(repository.findById(1)).thenReturn(Optional.of(existing()));
        when(repository.findById(999)).thenReturn(Optional.empty());

        assertThat(service.getProductById(1)).contains(existing());
        assertThat(service.getProductById(999)).isEmpty();
    }

    @Test
    @DisplayName("la mise à jour modifie l'entité existante")
    void update() {
        when(repository.findById(1)).thenReturn(Optional.of(existing()));
        when(repository.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));

        Product updated = service.updateProduct(1, request);

        assertThat(updated.getId()).isEqualTo(1);
        assertThat(updated.getName()).isEqualTo("Souris");
        assertThat(updated.getDescription()).isEqualTo("Souris sans fil");
    }

    @Test
    @DisplayName("mettre à jour un id inconnu donne 404 et n'enregistre rien")
    void updateUnknown() {
        when(repository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateProduct(999, request))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("la suppression appelle le repository")
    void delete() {
        when(repository.existsById(1)).thenReturn(true);

        service.deleteProduct(1);

        verify(repository).deleteById(1);
    }

    @Test
    @DisplayName("supprimer un id inconnu donne 404")
    void deleteUnknown() {
        when(repository.existsById(999)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteProduct(999))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(repository, never()).deleteById(any());
    }
}
